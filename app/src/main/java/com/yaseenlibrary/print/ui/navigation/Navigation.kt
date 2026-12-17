package com.yaseenlibrary.print.ui.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.yaseenlibrary.print.ui.screens.*
import com.yaseenlibrary.print.ui.viewmodel.MainViewModel

sealed class Screen(val route: String) {
    data object Splash : Screen("splash")                       // 01
    data object Dashboard : Screen("dashboard")                 // 02
    data object PrinterDiscovery : Screen("printer_discovery")  // 03
    data object AddPrinter : Screen("add_printer")              // 04
    data object ManualIpConfig : Screen("manual_ip_config")     // 05
    data object PrinterConnection : Screen("printer_connection")// 06
    data object PrinterDetails : Screen("printer_details")      // 07
    data object PrinterCapabilities : Screen("printer_caps")    // 08
    data object DocumentBrowser : Screen("document_browser")    // 09
    data object PdfPreview : Screen("pdf_preview")              // 10
    data object ImagePreview : Screen("image_preview")          // 11
    data object OfficePreview : Screen("office_preview")        // 12
    data object PrintConfig : Screen("print_config")            // 13
    data object PaperSizeSelection : Screen("paper_size")       // 14
    data object A5Orientation : Screen("a5_orientation")        // 15
    data object PrintingProfiles : Screen("printing_profiles")  // 16
    data object CreateProfile : Screen("create_profile")        // 17
    data object PrintingProgress : Screen("printing_progress")  // 18
    data object PrintingResult : Screen("printing_result")      // 19
    data object PrintingHistory : Screen("printing_history")    // 20
    data object ComprehensiveSettings : Screen("settings")      // 21
    data object PrinterSettings : Screen("printer_settings")    // 22
    data object PrintingPreferences : Screen("print_prefs")     // 23
    data object LanguageSettings : Screen("language_settings")  // 24
    data object ThemeSettings : Screen("theme_settings")        // 25
    data object AdvancedSettings : Screen("advanced_settings")  // 26
    data object Diagnostics : Screen("diagnostics")             // 27
    data object AboutApp : Screen("about_app")                  // 28
}

@Composable
fun YaseenNavHost(navController: NavHostController, vm: MainViewModel) {
    NavHost(navController = navController, startDestination = Screen.Splash.route) {
        composable(Screen.Splash.route) {
            SplashScreen(vm = vm, onFinished = {
                navController.navigate(Screen.Dashboard.route) {
                    popUpTo(Screen.Splash.route) { inclusive = true }
                }
            })
        }
        composable(Screen.Dashboard.route) { DashboardScreen(vm, navController) }
        composable(Screen.PrinterDiscovery.route) { PrinterDiscoveryScreen(vm, navController) }
        composable(Screen.AddPrinter.route) { AddPrinterScreen(vm, navController) }
        composable(Screen.ManualIpConfig.route) { ManualIpConfigScreen(vm, navController) }
        composable(Screen.PrinterConnection.route) { PrinterConnectionScreen(vm, navController) }
        composable(Screen.PrinterDetails.route) { PrinterDetailsScreen(vm, navController) }
        composable(Screen.PrinterCapabilities.route) { PrinterCapabilitiesScreen(vm, navController) }
        composable(Screen.DocumentBrowser.route) { DocumentBrowserScreen(vm, navController) }
        composable(Screen.PdfPreview.route) { PdfPreviewScreen(vm, navController) }
        composable(Screen.ImagePreview.route) { ImagePreviewScreen(vm, navController) }
        composable(Screen.OfficePreview.route) { OfficePreviewScreen(vm, navController) }
        composable(Screen.PrintConfig.route) { PrintConfigScreen(vm, navController) }
        composable(Screen.PaperSizeSelection.route) { PaperSizeSelectionScreen(vm, navController) }
        composable(Screen.A5Orientation.route) { A5OrientationScreen(vm, navController) }
        composable(Screen.PrintingProfiles.route) { PrintingProfilesScreen(vm, navController) }
        composable(Screen.CreateProfile.route) { CreateProfileScreen(vm, navController) }
        composable(Screen.PrintingProgress.route) { PrintingProgressScreen(vm, navController) }
        composable(Screen.PrintingResult.route) { PrintingResultScreen(vm, navController) }
        composable(Screen.PrintingHistory.route) { PrintingHistoryScreen(vm, navController) }
        composable(Screen.ComprehensiveSettings.route) { ComprehensiveSettingsScreen(vm, navController) }
        composable(Screen.PrinterSettings.route) { PrinterSettingsScreen(vm, navController) }
        composable(Screen.PrintingPreferences.route) { PrintingPreferencesScreen(vm, navController) }
        composable(Screen.LanguageSettings.route) { LanguageSettingsScreen(vm, navController) }
        composable(Screen.ThemeSettings.route) { ThemeSettingsScreen(vm, navController) }
        composable(Screen.AdvancedSettings.route) { AdvancedSettingsScreen(vm, navController) }
        composable(Screen.Diagnostics.route) { DiagnosticsScreen(vm, navController) }
        composable(Screen.AboutApp.route) { AboutAppScreen(vm, navController) }
    }
}
