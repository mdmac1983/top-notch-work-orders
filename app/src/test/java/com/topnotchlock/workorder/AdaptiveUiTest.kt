package com.topnotchlock.workorder

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.captureRoboImage
import com.topnotchlock.workorder.ui.MainViewModel
import com.topnotchlock.workorder.ui.components.WidthClass
import com.topnotchlock.workorder.ui.theme.Appearance
import com.topnotchlock.workorder.ui.theme.ThemeMode
import com.topnotchlock.workorder.ui.theme.TopNotchTheme
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Drives the real app shell at phone and tablet sizes, in both orientations: every tab
 * of the deadbolt navigation must work, the three built-in company profiles must be
 * there, and the paste -> review flow must reach the Review screen. Each step also
 * writes a screenshot to app/build/shots for a visual check.
 */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = Application::class)
class AdaptiveUiTest(private val device: Device) {

    data class Device(val name: String, val widthDp: Int, val heightDp: Int, val dark: Boolean = false) {
        val qualifiers get() = "w${widthDp}dp-h${heightDp}dp-${if (widthDp > heightDp) "land" else "port"}-xhdpi"
        val widthClass
            get() = when {
                widthDp < 600 -> WidthClass.Compact
                widthDp < 840 -> WidthClass.Medium
                else -> WidthClass.Expanded
            }
        override fun toString() = name
    }

    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun devices() = listOf(
            Device("phone360_portrait", 360, 780),
            Device("phone360_landscape", 780, 360),
            Device("phone360_dark", 360, 780, dark = true),
            Device("tablet600_portrait", 600, 960),
            Device("tablet600_landscape", 960, 600),
            Device("tablet840_portrait", 840, 1280),
            Device("tablet840_landscape", 1280, 840)
        )
    }

    @get:Rule val compose = createEmptyComposeRule()
    private var scenario: ActivityScenario<ComponentActivity>? = null
    private lateinit var viewModel: MainViewModel

    private fun launch() {
        RuntimeEnvironment.setQualifiers(device.qualifiers)
        viewModel = MainViewModel(ApplicationProvider.getApplicationContext())
        viewModel.updateAppearance(
            Appearance(themeMode = if (device.dark) ThemeMode.DARK else ThemeMode.LIGHT, ambientMotion = false)
        )
        scenario = ActivityScenario.launch(ComponentActivity::class.java).also { s ->
            s.onActivity { activity ->
                activity.setContent {
                    TopNotchTheme(viewModel.appearance) { TnlApp(viewModel, device.widthClass) }
                }
            }
        }
        compose.waitForIdle()
    }

    private fun shot(step: String) {
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("build/shots/${device.name}__$step.png")
    }

    @After
    fun tearDown() {
        scenario?.close()
        com.topnotchlock.workorder.data.db.AppDatabase.resetForTests()
    }

    @Test
    fun everyTabOpensItsScreen() {
        launch()
        compose.onNodeWithText("New Work Order").assertIsDisplayed()
        shot("1_new")

        compose.onNodeWithText("History").performClick()
        compose.onNodeWithText("No work orders yet").assertIsDisplayed()
        shot("2_history_empty")

        compose.onNodeWithText("Vendors").performClick()
        compose.onNodeWithText("Add vendor").assertIsDisplayed()
        assertEquals(6, viewModel.vendors.size)
        shot("3_vendors")

        compose.onNodeWithText("Settings").performClick()
        compose.onNodeWithText("COMPANY PROFILES").assertIsDisplayed()
        listOf("The Top Notch Lock", "Top Notch Lock LLC", "Done Right Locksmith LLC").forEach {
            compose.onNodeWithText(it).performScrollTo().assertIsDisplayed()
        }
        shot("4_settings")

        compose.onNodeWithText("Done Right Locksmith LLC").performScrollTo().performClick()
        compose.onNodeWithText("Company profile").assertIsDisplayed()
        compose.onAllNodesWithText("Fort Worth TX 76110", substring = true).onFirst().assertExists()
        shot("5_company_profile")
    }

    @Test
    fun pastedRequestReachesReview() {
        launch()
        compose.onNode(hasSetTextAction()).performTextInput(
            "Site Name: Test Store 42\nAddress: 100 Main St, Austin TX\nContact: Pat\nPhone: 555-0100\nProblem: Front door lock sticks"
        )
        compose.onNodeWithText("Extract from pasted text").performScrollTo().performClick()
        compose.onNodeWithText("Review Work Order").assertIsDisplayed()
        // The default built-in profile is on the header, address included.
        assertEquals("The Top Notch Lock", viewModel.draft.companyName)
        assertEquals("14425 Falcon Head Blvd\nBuilding E Suite 100\nAustin TX 78378", viewModel.draft.companyAddress)
        compose.mainClock.advanceTimeBy(1500)
        shot("6_review")
    }
}
