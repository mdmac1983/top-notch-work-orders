package com.topnotchlock.workorder

import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.NoteAdd
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.topnotchlock.workorder.ui.MainViewModel
import com.topnotchlock.workorder.ui.components.ClipboardBackground
import com.topnotchlock.workorder.ui.components.DeadboltNavBar
import com.topnotchlock.workorder.ui.components.DeadboltNavRail
import com.topnotchlock.workorder.ui.components.LocalSnackbar
import com.topnotchlock.workorder.ui.components.LocalWidthClass
import com.topnotchlock.workorder.ui.components.NavTab
import com.topnotchlock.workorder.ui.components.WidthClass
import com.topnotchlock.workorder.ui.nav.Routes
import com.topnotchlock.workorder.ui.screens.CompanyEditScreen
import com.topnotchlock.workorder.ui.screens.HistoryScreen
import com.topnotchlock.workorder.ui.screens.NewWorkOrderScreen
import com.topnotchlock.workorder.ui.screens.PdfViewerScreen
import com.topnotchlock.workorder.ui.screens.ReviewEditScreen
import com.topnotchlock.workorder.ui.screens.SettingsScreen
import com.topnotchlock.workorder.ui.screens.VendorEditScreen
import com.topnotchlock.workorder.ui.screens.VendorListScreen
import com.topnotchlock.workorder.ui.theme.Orion
import com.topnotchlock.workorder.ui.theme.TopNotchTheme

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        // The clipboard board is dark in both themes, so system bar icons are always light.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)
        handleIncomingIntent(intent)

        setContent {
            val widthClass = when (calculateWindowSizeClass(this).widthSizeClass) {
                WindowWidthSizeClass.Compact -> WidthClass.Compact
                WindowWidthSizeClass.Medium -> WidthClass.Medium
                else -> WidthClass.Expanded
            }
            TopNotchTheme(viewModel.appearance) {
                TnlApp(viewModel, widthClass)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    /** Captures content shared in via Android's Share sheet (Gmail, Outlook, screenshot apps, etc). */
    private fun handleIncomingIntent(intent: Intent?) {
        if (intent == null || intent.action != Intent.ACTION_SEND) return
        val type = intent.type ?: return
        when {
            type == "text/plain" ->
                intent.getStringExtra(Intent.EXTRA_TEXT)?.let { viewModel.receivePendingShareText(it) }
            type.startsWith("image/") -> sharedStream(intent)?.let { viewModel.receivePendingShareImage(it) }
            type == "application/pdf" -> sharedStream(intent)?.let { viewModel.receivePendingSharePdf(it) }
        }
    }

    private fun sharedStream(intent: Intent): Uri? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(Intent.EXTRA_STREAM)
        }
}

private val TABS = listOf(
    NavTab(Routes.NEW_WORK_ORDER, "New", Icons.Filled.NoteAdd),
    NavTab(Routes.HISTORY, "History", Icons.Filled.History),
    NavTab(Routes.VENDORS, "Vendors", Icons.Filled.Storefront),
    NavTab(Routes.SETTINGS, "Settings", Icons.Filled.Settings)
)

private fun NavHostController.switchTab(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

/**
 * App shell. Compact widths get the bottom deadbolt bar (hidden on pushed screens and
 * while the keyboard is up); medium widths get the rail; expanded widths get the
 * permanent side navigation. The shell owns the side and bottom window insets.
 */
@Composable
fun TnlApp(viewModel: MainViewModel, widthClass: WidthClass) {
    val navController = rememberNavController()
    val snackbar = remember { SnackbarHostState() }
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    // Which tab the bolt sits on. Pushed screens keep the tab they were opened from.
    var selectedTab by rememberSaveable { mutableStateOf(0) }
    LaunchedEffect(currentRoute) {
        val index = Routes.TOP_LEVEL.indexOf(currentRoute)
        if (index >= 0) selectedTab = index
    }

    // Content shared into the app always lands on New Work Order.
    LaunchedEffect(viewModel.hasPendingShare()) {
        if (viewModel.hasPendingShare() && currentRoute != Routes.NEW_WORK_ORDER) {
            navController.switchTab(Routes.NEW_WORK_ORDER)
        }
    }

    val onTab: (Int) -> Unit = { index ->
        selectedTab = index
        navController.switchTab(Routes.TOP_LEVEL[index])
    }

    CompositionLocalProvider(LocalWidthClass provides widthClass, LocalSnackbar provides snackbar) {
        ClipboardBackground {
            if (widthClass == WidthClass.Compact) {
                // Keyboard up = bar away, so it never floats over the form being typed in.
                val keyboardUp = WindowInsets.ime.getBottom(LocalDensity.current) > 0
                val barVisible = currentRoute in Routes.TOP_LEVEL && !keyboardUp
                Column(Modifier.fillMaxSize()) {
                    Box(
                        Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .windowInsetsPadding(
                                WindowInsets.safeDrawing.only(
                                    if (barVisible) WindowInsetsSides.Horizontal
                                    else WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom
                                )
                            )
                    ) {
                        TnlNavHost(navController, viewModel)
                        AppSnackbar(snackbar, Modifier.align(Alignment.BottomCenter))
                    }
                    AnimatedVisibility(
                        visible = barVisible,
                        enter = slideInVertically(tween(220)) { it } + fadeIn(tween(220)),
                        exit = slideOutVertically(tween(160)) { it } + fadeOut(tween(160))
                    ) {
                        DeadboltNavBar(TABS, selectedTab, onTab)
                    }
                }
            } else {
                Row(Modifier.fillMaxSize()) {
                    DeadboltNavRail(
                        tabs = TABS,
                        selectedIndex = selectedTab,
                        onSelect = onTab,
                        wide = widthClass == WidthClass.Expanded,
                        title = "TNL Work Orders"
                    )
                    Box(
                        Modifier
                            .weight(1f)
                            .fillMaxSize()
                            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.End + WindowInsetsSides.Bottom))
                    ) {
                        TnlNavHost(navController, viewModel)
                        AppSnackbar(snackbar, Modifier.align(Alignment.BottomCenter))
                    }
                }
            }
        }
    }
}

@Composable
private fun AppSnackbar(state: SnackbarHostState, modifier: Modifier = Modifier) {
    val colors = Orion.colors
    SnackbarHost(state, modifier.padding(bottom = 4.dp)) { data ->
        Snackbar(
            snackbarData = data,
            containerColor = colors.ink,
            contentColor = colors.paper,
            actionColor = colors.accent
        )
    }
}

@Composable
private fun TnlNavHost(navController: NavHostController, viewModel: MainViewModel) {
    NavHost(
        navController = navController,
        startDestination = Routes.NEW_WORK_ORDER,
        enterTransition = { fadeIn(tween(200)) },
        exitTransition = { fadeOut(tween(140)) },
        popEnterTransition = { fadeIn(tween(200)) },
        popExitTransition = { fadeOut(tween(140)) }
    ) {
        composable(Routes.NEW_WORK_ORDER) {
            NewWorkOrderScreen(
                viewModel = viewModel,
                onExtracted = { navController.navigate(Routes.REVIEW) { launchSingleTop = true } },
                onEditVendor = { id -> navController.navigate(Routes.vendorEdit(id)) }
            )
        }
        composable(Routes.REVIEW) {
            ReviewEditScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
                onDone = { navController.popBackStack(Routes.NEW_WORK_ORDER, inclusive = false) },
                onOpenPdf = { file -> navController.navigate(Routes.pdfView(file.absolutePath)) },
                onAddCompany = { navController.navigate(Routes.companyEdit(Routes.NEW_COMPANY)) }
            )
        }
        composable(Routes.HISTORY) {
            HistoryScreen(
                viewModel = viewModel,
                onOpenPdf = { file -> navController.navigate(Routes.pdfView(file.absolutePath)) },
                onNewWorkOrder = { navController.switchTab(Routes.NEW_WORK_ORDER) }
            )
        }
        composable(Routes.VENDORS) {
            VendorListScreen(
                viewModel = viewModel,
                onEditVendor = { vendorId -> navController.navigate(Routes.vendorEdit(vendorId)) }
            )
        }
        composable(
            Routes.VENDOR_EDIT,
            arguments = listOf(navArgument("vendorId") { type = NavType.StringType })
        ) { entry ->
            VendorEditScreen(
                viewModel = viewModel,
                vendorId = entry.arguments?.getString("vendorId").orEmpty(),
                onBack = { navController.popBackStack() }
            )
        }
        composable(Routes.SETTINGS) {
            SettingsScreen(
                viewModel = viewModel,
                onEditCompany = { id -> navController.navigate(Routes.companyEdit(id)) }
            )
        }
        composable(
            Routes.COMPANY_EDIT,
            arguments = listOf(navArgument("companyId") { type = NavType.StringType })
        ) { entry ->
            CompanyEditScreen(
                viewModel = viewModel,
                companyId = entry.arguments?.getString("companyId").orEmpty(),
                onBack = { navController.popBackStack() }
            )
        }
        composable(
            Routes.PDF_VIEW,
            arguments = listOf(navArgument("path") { type = NavType.StringType })
        ) { entry ->
            PdfViewerScreen(
                viewModel = viewModel,
                filePath = entry.arguments?.getString("path").orEmpty(),
                onBack = { navController.popBackStack() }
            )
        }
    }
}
