package com.yaseenlibrary.print.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.yaseenlibrary.print.BuildConfig
import com.yaseenlibrary.print.core.utilities.AppLanguage
import com.yaseenlibrary.print.core.utilities.AppThemeMode
import com.yaseenlibrary.print.domain.models.ColorMode
import com.yaseenlibrary.print.domain.models.PageOrientation
import com.yaseenlibrary.print.ui.components.YaseenTopBar
import com.yaseenlibrary.print.ui.navigation.Screen
import com.yaseenlibrary.print.ui.viewmodel.MainViewModel

@Composable
fun ComprehensiveSettingsScreen(vm: MainViewModel, nav: NavHostController) {
    val prefs by vm.preferences.collectAsState()
    val isAr = prefs.language == AppLanguage.ARABIC
    var cacheClearedMsg by remember { mutableStateOf<String?>(null) }

    Scaffold(
        topBar = { YaseenTopBar(if (isAr) "مركز الإعدادات" else "Settings Center", onBack = { nav.popBackStack() }) }
    ) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding)) {
            item {
                ListItem(
                    headlineContent = { Text(if (isAr) "إعدادات الطابعات" else "Printer Settings") },
                    supportingContent = { Text(if (isAr) "إضافة، حذف، افتراضية، اختبار الاتصال" else "Add, remove, default printer, test connection") },
                    leadingContent = { Icon(Icons.Default.Print, contentDescription = null) },
                    modifier = Modifier.clickable { nav.navigate(Screen.PrinterSettings.route) }
                )
            }
            item {
                ListItem(
                    headlineContent = { Text(if (isAr) "تفضيلات الطباعة" else "Printing Preferences") },
                    supportingContent = { Text(if (isAr) "المقاس الافتراضي، الألوان، النسخ، الجودة" else "Default paper size, color, copies, quality") },
                    leadingContent = { Icon(Icons.Default.Tune, contentDescription = null) },
                    modifier = Modifier.clickable { nav.navigate(Screen.PrintingPreferences.route) }
                )
            }
            item {
                ListItem(
                    headlineContent = { Text(if (isAr) "اللغة (العربية / English)" else "Language (Arabic / English)") },
                    supportingContent = { Text(if (isAr) prefs.language.displayNameAr else prefs.language.displayNameEn) },
                    leadingContent = { Icon(Icons.Default.Language, contentDescription = null) },
                    modifier = Modifier.clickable { nav.navigate(Screen.LanguageSettings.route) }
                )
            }
            item {
                ListItem(
                    headlineContent = { Text(if (isAr) "المظهر (فاتح / داكن / النظام)" else "Theme (Light / Dark / System)") },
                    supportingContent = { Text(prefs.themeMode.key) },
                    leadingContent = { Icon(Icons.Default.Palette, contentDescription = null) },
                    modifier = Modifier.clickable { nav.navigate(Screen.ThemeSettings.route) }
                )
            }
            item {
                ListItem(
                    headlineContent = { Text(if (isAr) "الإعدادات المتقدمة" else "Advanced Settings") },
                    supportingContent = { Text(if (isAr) "مهلة الاتصال، إعادة المحاولة، إعادة الاتصال التلقائي" else "Connection timeout, retries, auto-reconnect") },
                    leadingContent = { Icon(Icons.Default.Engineering, contentDescription = null) },
                    modifier = Modifier.clickable { nav.navigate(Screen.AdvancedSettings.route) }
                )
            }
            item {
                ListItem(
                    headlineContent = { Text(if (isAr) "التشخيص وسجل الأخطاء" else "Diagnostics & Error Logs") },
                    leadingContent = { Icon(Icons.Default.BugReport, contentDescription = null) },
                    modifier = Modifier.clickable { nav.navigate(Screen.Diagnostics.route) }
                )
            }
            item {
                ListItem(
                    headlineContent = { Text(if (isAr) "مسح الملفات المؤقتة" else "Clear Temporary Files") },
                    supportingContent = { cacheClearedMsg?.let { Text(it) } },
                    leadingContent = { Icon(Icons.Default.CleaningServices, contentDescription = null) },
                    modifier = Modifier.clickable {
                        val removed = vm.clearTempCache()
                        cacheClearedMsg = if (isAr) "تم مسح $removed ملف" else "Cleared $removed temp items"
                    }
                )
            }
            item {
                ListItem(
                    headlineContent = { Text(if (isAr) "إعادة تعيين الإعدادات" else "Reset Preferences") },
                    leadingContent = { Icon(Icons.Default.Restore, contentDescription = null) },
                    modifier = Modifier.clickable { vm.resetAllPreferences() }
                )
            }
            item {
                ListItem(
                    headlineContent = { Text(if (isAr) "حول التطبيق" else "About Application") },
                    leadingContent = { Icon(Icons.Default.Info, contentDescription = null) },
                    modifier = Modifier.clickable { nav.navigate(Screen.AboutApp.route) }
                )
            }
        }
    }
}

@Composable
fun PrinterSettingsScreen(vm: MainViewModel, nav: NavHostController) {
    val isAr = vm.preferences.collectAsState().value.language == AppLanguage.ARABIC
    val printers by vm.savedPrinters.collectAsState()

    Scaffold(
        topBar = { YaseenTopBar(if (isAr) "إعدادات الطابعات" else "Printer Settings", onBack = { nav.popBackStack() }) }
    ) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                Button(onClick = { nav.navigate(Screen.AddPrinter.route) }, modifier = Modifier.fillMaxWidth()) {
                    Text(if (isAr) "إضافة طابعة جديدة" else "Add New Printer")
                }
            }
            items(printers) { p ->
                ElevatedCard(Modifier.fillMaxWidth().clickable {
                    vm.selectAndConnectPrinter(p)
                    nav.navigate(Screen.PrinterDetails.route)
                }) {
                    ListItem(
                        headlineContent = { Text(p.name + if (p.isDefault) " ★" else "") },
                        supportingContent = { Text("${p.ipAddress}:${p.port} • ${p.connectionMethod.labelEn}") }
                    )
                }
            }
        }
    }
}

@Composable
fun PrintingPreferencesScreen(vm: MainViewModel, nav: NavHostController) {
    val prefs by vm.preferences.collectAsState()
    val isAr = prefs.language == AppLanguage.ARABIC

    Scaffold(
        topBar = { YaseenTopBar(if (isAr) "تفضيلات الطباعة الافتراضية" else "Printing Preferences", onBack = { nav.popBackStack() }) }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(if (isAr) "مقاس الورق الافتراضي" else "Default Paper Size", fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("A3", "A4", "A5", "A6", "LETTER", "LEGAL").forEach { id ->
                    FilterChip(
                        selected = prefs.defaultPaperSizeId == id,
                        onClick = { vm.updatePrintingDefaults(paperSizeId = id) },
                        label = { Text(id) }
                    )
                }
            }
            Text(if (isAr) "الاتجاه الافتراضي" else "Default Orientation", fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PageOrientation.entries.forEach { o ->
                    FilterChip(
                        selected = prefs.defaultOrientation == o,
                        onClick = { vm.updatePrintingDefaults(orientation = o) },
                        label = { Text(if (isAr) o.labelAr else o.labelEn) }
                    )
                }
            }
            Text(if (isAr) "وضع الألوان الافتراضي" else "Default Color Mode", fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ColorMode.entries.forEach { c ->
                    FilterChip(
                        selected = prefs.defaultColorMode == c,
                        onClick = { vm.updatePrintingDefaults(colorMode = c) },
                        label = { Text(if (isAr) c.labelAr else c.labelEn) }
                    )
                }
            }
        }
    }
}

@Composable
fun LanguageSettingsScreen(vm: MainViewModel, nav: NavHostController) {
    val prefs by vm.preferences.collectAsState()
    val isAr = prefs.language == AppLanguage.ARABIC

    Scaffold(
        topBar = { YaseenTopBar(if (isAr) "إعدادات اللغة" else "Language Settings", onBack = { nav.popBackStack() }) }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
            AppLanguage.entries.forEach { lang ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().clickable { vm.setLanguage(lang) }.padding(vertical = 8.dp)
                ) {
                    RadioButton(selected = prefs.language == lang, onClick = { vm.setLanguage(lang) })
                    Text("${lang.displayNameAr} (${lang.displayNameEn})")
                }
            }
        }
    }
}

@Composable
fun ThemeSettingsScreen(vm: MainViewModel, nav: NavHostController) {
    val prefs by vm.preferences.collectAsState()
    val isAr = prefs.language == AppLanguage.ARABIC

    Scaffold(
        topBar = { YaseenTopBar(if (isAr) "إعدادات المظهر" else "Theme Settings", onBack = { nav.popBackStack() }) }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
            listOf(
                AppThemeMode.SYSTEM to (if (isAr) "افتراضي النظام" else "System Default"),
                AppThemeMode.LIGHT to (if (isAr) "الوضع الفاتح" else "Light Mode"),
                AppThemeMode.DARK to (if (isAr) "الوضع الداكن" else "Dark Mode")
            ).forEach { (mode, label) ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().clickable { vm.setThemeMode(mode) }.padding(vertical = 8.dp)
                ) {
                    RadioButton(selected = prefs.themeMode == mode, onClick = { vm.setThemeMode(mode) })
                    Text(label)
                }
            }
        }
    }
}

@Composable
fun AdvancedSettingsScreen(vm: MainViewModel, nav: NavHostController) {
    val prefs by vm.preferences.collectAsState()
    val isAr = prefs.language == AppLanguage.ARABIC
    val net by vm.networkStatus.collectAsState()

    Scaffold(
        topBar = { YaseenTopBar(if (isAr) "الإعدادات المتقدمة" else "Advanced Settings", onBack = { nav.popBackStack() }) }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("${if (isAr) "حالة الشبكة:" else "Network:"} ${net.transportLabel}", fontWeight = FontWeight.Bold)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(if (isAr) "إعادة الاتصال التلقائي" else "Automatic Reconnection")
                Switch(checked = prefs.autoReconnect, onCheckedChange = { vm.updateAdvancedSettings(autoReconnect = it) })
            }
            Text("${if (isAr) "مهلة الاتصال:" else "Connection Timeout:"} ${prefs.connectionTimeoutMs} ms")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(3000, 5000, 10000).forEach { ms ->
                    FilterChip(
                        selected = prefs.connectionTimeoutMs == ms,
                        onClick = { vm.updateAdvancedSettings(timeoutMs = ms) },
                        label = { Text("${ms / 1000}s") }
                    )
                }
            }
            Text(if (isAr) "البروتوكولات المدعومة: IPP 2.0, IPPS, LPD/LPR, RAW 9100, USB OTG, Android Print Service" else "Supported Protocols: IPP 2.0, IPPS, LPD/LPR, RAW 9100, USB OTG, Android Print Service")
        }
    }
}

@Composable
fun DiagnosticsScreen(vm: MainViewModel, nav: NavHostController) {
    val isAr = vm.preferences.collectAsState().value.language == AppLanguage.ARABIC
    val logs by vm.diagnosticsLogs.collectAsState()

    Scaffold(
        topBar = { YaseenTopBar(if (isAr) "التشخيص وسجل الأخطاء" else "Diagnostics", onBack = { nav.popBackStack() }) }
    ) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(logs) { entry ->
                Text("[${entry.level}] ${entry.source}: ${entry.message}", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
fun AboutAppScreen(vm: MainViewModel, nav: NavHostController) {
    val isAr = vm.preferences.collectAsState().value.language == AppLanguage.ARABIC
    Scaffold(
        topBar = { YaseenTopBar(if (isAr) "حول التطبيق" else "About Application", onBack = { nav.popBackStack() }) }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("مكتبة ياسين | Yaseen Library Print", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text("Package: ${BuildConfig.APPLICATION_ID}")
            Text("Version: ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
            Text(if (isAr) "الحد الأدنى لأندرويد: Android 10 (API 29)" else "Minimum Android: Android 10 (API 29)")
            Spacer(Modifier.height(8.dp))
            Text(
                if (isAr) "تطبيق طباعة محمول أصلي يدعم الطباعة المحلية عبر IPP/IPPS/LPD/USB وخدمة طباعة أندرويد مع دعم كامل لمقاسات A3/A4/A5/A6/Letter/Legal واللغة العربية."
                else "Native mobile printing application supporting local IPP/IPPS/LPD/USB and Android Print Service with full A3/A4/A5/A6/Letter/Legal and Arabic/English RTL/LTR support."
            )
        }
    }
}
