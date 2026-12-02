package com.topnotchlock.workorder

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.captureRoboImage
import com.topnotchlock.workorder.data.Company
import com.topnotchlock.workorder.data.CompanyRepository
import com.topnotchlock.workorder.data.LogoStore
import com.topnotchlock.workorder.data.WorkOrder
import com.topnotchlock.workorder.data.db.AppDatabase
import com.topnotchlock.workorder.data.db.WorkOrderEntity
import com.topnotchlock.workorder.pdfgen.WorkOrderPdfGenerator
import com.topnotchlock.workorder.ui.MainViewModel
import com.topnotchlock.workorder.ui.components.ClipboardBackground
import com.topnotchlock.workorder.ui.components.IssuedStamp
import com.topnotchlock.workorder.ui.components.Note
import com.topnotchlock.workorder.ui.components.PaperSheet
import com.topnotchlock.workorder.ui.components.SectionLabel
import com.topnotchlock.workorder.ui.components.WidthClass
import com.topnotchlock.workorder.ui.theme.Appearance
import com.topnotchlock.workorder.ui.theme.ThemeMode
import com.topnotchlock.workorder.ui.theme.TopNotchTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

/**
 * The printed page and what follows it: the work order header for each built-in company
 * profile, History with rows in it (phone list, tablet list + detail), and the ISSUED stamp.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = Application::class)
class IssueWorkOrderTest {

    @get:Rule val compose = createEmptyComposeRule()

    @org.junit.Before
    @org.junit.After
    fun freshDatabase() = AppDatabase.resetForTests()

    private val context: Context get() = ApplicationProvider.getApplicationContext()

    private fun orderFor(company: Company, problem: String = "Front door lock sticks. Rekey and replace cylinder.") = WorkOrder(
        woNumber = "TNL-1042", date = "12/02/2026",
        companyId = company.id, companyName = company.name, companyPhone = company.phone, companyAddress = company.address,
        siteName = "Test Store 42", siteId = "0042", address = "100 Main St, Austin TX 78701",
        contact = "Pat Lee", phone = "555-0100", arriveBy = "12/03/2026 9:00 AM", completeBy = "12/03/2026 5:00 PM",
        problem = problem, vendorId = "cbre", vendorName = "CBRE"
    )

    /** Draws the exact PDF page for [order] into a 2x bitmap and saves it for a visual check. */
    private fun renderPage(name: String, order: WorkOrder, company: Company?) {
        val scale = 2
        val bitmap = Bitmap.createBitmap(WorkOrderPdfGenerator.PAGE_WIDTH_PT * scale, WorkOrderPdfGenerator.PAGE_HEIGHT_PT * scale, Bitmap.Config.ARGB_8888)
        bitmap.eraseColor(Color.WHITE)
        val canvas = Canvas(bitmap).apply { scale(scale.toFloat(), scale.toFloat()) }
        val logo = LogoStore.load(context, company)
        WorkOrderPdfGenerator.drawPage(canvas, order, logo, company?.headerLogo == true, company?.watermark == true)
        val out = File("build/shots/pdf__$name.png").apply { parentFile?.mkdirs() }
        FileOutputStream(out).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test
    fun headerPrintsEachProfilesNamePhoneAndAddress() {
        val repo = CompanyRepository(context)
        repo.listCompanies().forEach { company -> renderPage(company.id, orderFor(company), company) }
        // No phone on the profile -> none printed; nothing borrowed from another company (the 1.7 rule).
        val doneRight = repo.getCompany(Company.DONE_RIGHT_ID)!!
        assertEquals("", orderFor(doneRight).companyPhone)
        // A very long problem description still fits the single page via shrink-to-fit.
        val long = orderFor(repo.getCompany(Company.TNL_AUSTIN_ID)!!, problem = "Lock issue reported by store manager. ".repeat(60))
        assertTrue(WorkOrderPdfGenerator.fitsOnOnePage(long, logoAspect = 0.7f))
        renderPage("long_problem", long, repo.getCompany(Company.TNL_AUSTIN_ID))
    }

    private fun historyAt(name: String, qualifiers: String, widthClass: WidthClass) {
        RuntimeEnvironment.setQualifiers(qualifiers)
        val austin = CompanyRepository(context).getCompany(Company.TNL_AUSTIN_ID)!!
        val doneRight = CompanyRepository(context).getCompany(Company.DONE_RIGHT_ID)!!
        runBlocking {
            val dao = AppDatabase.getInstance(context).workOrderDao()
            dao.insert(WorkOrderEntity.fromWorkOrder(orderFor(austin), 1_796_000_000_000, "/missing/a.pdf"))
            dao.insert(WorkOrderEntity.fromWorkOrder(orderFor(doneRight).copy(woNumber = "TNL-1043", siteName = "Riverside Plaza", vendorName = "Nest"), 1_796_100_000_000, "/missing/b.pdf"))
        }
        val viewModel = MainViewModel(ApplicationProvider.getApplicationContext())
        viewModel.updateAppearance(Appearance(themeMode = ThemeMode.LIGHT, ambientMotion = false))
        ActivityScenario.launch(ComponentActivity::class.java).use { scenario ->
            scenario.onActivity { it.setContent { TopNotchTheme(viewModel.appearance) { TnlApp(viewModel, widthClass) } } }
            compose.onNodeWithText("History").performClick()
            waitForHistory(viewModel, 2)
            compose.onNodeWithText("Riverside Plaza").assertIsDisplayed()
            compose.onNodeWithText("Test Store 42").assertIsDisplayed()
            compose.onRoot().captureRoboImage("build/shots/${name}__8_history.png")

            // The delete button does the same as the swipe: row goes, Undo is offered.
            compose.onNodeWithContentDescription("Delete TNL-1043").performClick()
            waitForHistory(viewModel, 1)
            compose.onNodeWithText("Undo").assertIsDisplayed().performClick()
            waitForHistory(viewModel, 2)
        }
    }

    /** Room reports changes through the main looper, which Robolectric only runs when asked. */
    private fun waitForHistory(viewModel: MainViewModel, size: Int) {
        compose.waitUntil(10_000) {
            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
            viewModel.history.value.size == size
        }
    }

    @Test fun history_phone() = historyAt("phone360_portrait", "w360dp-h780dp-port-xhdpi", WidthClass.Compact)

    @Test fun history_tablet() = historyAt("tablet840_landscape", "w1280dp-h840dp-land-xhdpi", WidthClass.Expanded)

    @Test
    fun issuedStampLands() {
        RuntimeEnvironment.setQualifiers("w360dp-h300dp-xhdpi")
        ActivityScenario.launch(ComponentActivity::class.java).use { scenario ->
            scenario.onActivity {
                it.setContent {
                    TopNotchTheme(Appearance(themeMode = ThemeMode.LIGHT, ambientMotion = false)) {
                        ClipboardBackground {
                            PaperSheet(Modifier.padding(16.dp)) {
                                SectionLabel("Issue the work order")
                                Box(Modifier.fillMaxWidth().padding(top = 16.dp)) {
                                    Note("Work order saved")
                                    IssuedStamp(Modifier.align(Alignment.TopEnd).padding(end = 6.dp), detail = "TNL-1042")
                                }
                            }
                        }
                    }
                }
            }
            compose.mainClock.advanceTimeBy(2000)
            compose.onNodeWithContentDescription("ISSUED TNL-1042").assertIsDisplayed()
            compose.onRoot().captureRoboImage("build/shots/stamp.png")
        }
    }
}
