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
import com.yaseenlibrary.print.core.utilities.AppLanguage
import com.yaseenlibrary.print.domain.models.ConnectionMethod
import com.yaseenlibrary.print.domain.models.ConnectionStatus
import com.yaseenlibrary.print.domain.models.PrinterInfo
import com.yaseenlibrary.print.ui.components.ConnectionStatusChip
import com.yaseenlibrary.print.ui.components.YaseenTopBar
import com.yaseenlibrary.print.ui.navigation.Screen
import com.yaseenlibrary.print.ui.viewmodel.MainViewModel

@Composable
fun PrinterDiscoveryScreen(vm: MainViewModel, nav: NavHostController) {
    val isAr = vm.preferences.collectAsState().value.language == AppLanguage.ARABIC
    val discovered by vm.discoveredPrinters.collectAsState()
    val saved by vm.savedPrinters.collectAsState()
    val usbPrinters by vm.usbPrinters.collectAsState()
    val isDiscovering by vm.isDiscovering.collectAsState()

    LaunchedEffect(Unit) {
        vm.startPrinterDiscovery()
        vm.refreshUsbPrinters()
    }
    DisposableEffect(Unit) {
        onDispose { vm.stopPrinterDiscovery() }
    }

    Scaffold(
        topBar = {
            YaseenTopBar(
                title = if (isAr) "اكتشاف الطابعات" else "Printer Discovery",
                onBack = { nav.popBackStack() },
                actions = {
                    IconButton(onClick = { nav.navigate(Screen.AddPrinter.route) }) {
                        Icon(Icons.Default.Add, contentDescription = "Add Printer")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { vm.startPrinterDiscovery() }) {
                        Text(if (isAr) "إعادة البحث" else "Scan Network")
                    }
                    OutlinedButton(onClick = { nav.navigate(Screen.ManualIpConfig.route) }) {
                        Text(if (isAr) "إدخال IP يدوياً" else "Manual IP")
                    }
                }
            }

            if (isDiscovering) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        Text(if (isAr) "جارٍ البحث عبر mDNS / IPP / LPD…" else "Searching via mDNS / IPP / LPD…")
                    }
                }
            }

            if (discovered.isNotEmpty()) {
                item { Text(if (isAr) "طابعات مكتشفة" else "Discovered Printers", fontWeight = FontWeight.Bold) }
                items(discovered) { printer ->
                    PrinterListCard(printer, isAr) {
                        vm.selectAndConnectPrinter(printer)
                        nav.navigate(Screen.PrinterConnection.route)
                    }
                }
            }

            if (usbPrinters.isNotEmpty()) {
                item { Text(if (isAr) "طابعات USB OTG" else "USB OTG Printers", fontWeight = FontWeight.Bold) }
                items(usbPrinters) { usb ->
                    Card(modifier = Modifier.fillMaxWidth().clickable {
                        if (!usb.hasPermission) vm.usbPrinterManager.requestPermission(usb.device)
                    }) {
                        ListItem(
                            headlineContent = { Text(usb.displayName) },
                            supportingContent = { Text("VID:${usb.vendorId} PID:${usb.productId} • Permission: ${usb.hasPermission}") },
                            leadingContent = { Icon(Icons.Default.Usb, contentDescription = null) }
                        )
                    }
                }
            }

            item { Text(if (isAr) "الطابعات المحفوظة" else "Saved Printers", fontWeight = FontWeight.Bold) }
            items(saved) { printer ->
                PrinterListCard(printer, isAr) {
                    vm.selectAndConnectPrinter(printer)
                    nav.navigate(Screen.PrinterDetails.route)
                }
            }
        }
    }
}

@Composable
private fun PrinterListCard(printer: PrinterInfo, isAr: Boolean, onClick: () -> Unit) {
    ElevatedCard(modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        ListItem(
            headlineContent = { Text(printer.name, fontWeight = FontWeight.SemiBold) },
            supportingContent = { Text("${printer.ipAddress}:${printer.port} • ${if (isAr) printer.connectionMethod.labelAr else printer.connectionMethod.labelEn}") },
            trailingContent = { ConnectionStatusChip(printer.status, isAr) },
            leadingContent = { Icon(Icons.Default.Print, contentDescription = null) }
        )
    }
}

@Composable
fun AddPrinterScreen(vm: MainViewModel, nav: NavHostController) {
    val isAr = vm.preferences.collectAsState().value.language == AppLanguage.ARABIC
    Scaffold(
        topBar = { YaseenTopBar(if (isAr) "إضافة طابعة" else "Add Printer", onBack = { nav.popBackStack() }) }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            ElevatedCard(Modifier.fillMaxWidth().clickable { nav.navigate(Screen.PrinterDiscovery.route) }) {
                ListItem(
                    headlineContent = { Text(if (isAr) "بحث تلقائي على الشبكة" else "Automatic Network Discovery") },
                    supportingContent = { Text("mDNS / DNS-SD / IPP / IPPS") },
                    leadingContent = { Icon(Icons.Default.WifiFind, contentDescription = null) }
                )
            }
            ElevatedCard(Modifier.fillMaxWidth().clickable { nav.navigate(Screen.ManualIpConfig.route) }) {
                ListItem(
                    headlineContent = { Text(if (isAr) "إضافة عبر عنوان IP يدوياً" else "Manual IP Configuration") },
                    supportingContent = { Text("IPP, IPPS, LPD, RAW 9100") },
                    leadingContent = { Icon(Icons.Default.SettingsEthernet, contentDescription = null) }
                )
            }
            ElevatedCard(Modifier.fillMaxWidth().clickable {
                vm.selectAndConnectPrinter(
                    PrinterInfo(name = "Android System Print Service", connectionMethod = ConnectionMethod.ANDROID_PRINT_SERVICE)
                )
                nav.navigate(Screen.PrinterConnection.route)
            }) {
                ListItem(
                    headlineContent = { Text(if (isAr) "خدمة طباعة أندرويد للنظام" else "Android System Print Service") },
                    supportingContent = { Text(if (isAr) "استخدام خدمات الطباعة المثبتة على الجهاز" else "Use installed Android Print Services") },
                    leadingContent = { Icon(Icons.Default.Android, contentDescription = null) }
                )
            }
        }
    }
}

@Composable
fun ManualIpConfigScreen(vm: MainViewModel, nav: NavHostController) {
    val isAr = vm.preferences.collectAsState().value.language == AppLanguage.ARABIC
    var name by remember { mutableStateOf("") }
    var ip by remember { mutableStateOf("") }
    var method by remember { mutableStateOf(ConnectionMethod.WIFI_IPP) }
    var portText by remember { mutableStateOf("631") }
    var resourcePath by remember { mutableStateOf("/ipp/print") }
    var setDefault by remember { mutableStateOf(true) }

    Scaffold(
        topBar = { YaseenTopBar(if (isAr) "إعداد IP يدوياً" else "Manual IP Configuration", onBack = { nav.popBackStack() }) }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(if (isAr) "اسم الطابعة" else "Printer Name") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
            item {
                OutlinedTextField(
                    value = ip,
                    onValueChange = { ip = it },
                    label = { Text(if (isAr) "عنوان IP أو المضيف" else "IP Address / Hostname") },
                    placeholder = { Text("192.168.1.50") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
            item {
                Text(if (isAr) "بروتوكول الاتصال" else "Connection Protocol", fontWeight = FontWeight.SemiBold)
                Column {
                    listOf(
                        ConnectionMethod.WIFI_IPP,
                        ConnectionMethod.IPPS,
                        ConnectionMethod.LPD,
                        ConnectionMethod.RAW_TCP
                    ).forEach { m ->
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().clickable {
                            method = m
                            portText = m.defaultPort.toString()
                        }) {
                            RadioButton(selected = method == m, onClick = {
                                method = m
                                portText = m.defaultPort.toString()
                            })
                            Text(if (isAr) m.labelAr else m.labelEn)
                        }
                    }
                }
            }
            item {
                OutlinedTextField(
                    value = portText,
                    onValueChange = { portText = it },
                    label = { Text(if (isAr) "المنفذ (Port)" else "Port") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (method == ConnectionMethod.WIFI_IPP || method == ConnectionMethod.IPPS) {
                item {
                    OutlinedTextField(
                        value = resourcePath,
                        onValueChange = { resourcePath = it },
                        label = { Text("IPP Resource Path") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = setDefault, onCheckedChange = { setDefault = it })
                    Text(if (isAr) "تعيين كطابعة افتراضية" else "Set as Default Printer")
                }
            }
            item {
                Button(
                    onClick = {
                        val port = portText.toIntOrNull() ?: method.defaultPort
                        if (vm.addManualPrinter(name, ip, port, method, resourcePath, setDefault)) {
                            nav.navigate(Screen.PrinterConnection.route)
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (isAr) "اختبار الاتصال والحفظ" else "Test Connection & Save")
                }
            }
        }
    }
}

@Composable
fun PrinterConnectionScreen(vm: MainViewModel, nav: NavHostController) {
    val isAr = vm.preferences.collectAsState().value.language == AppLanguage.ARABIC
    val printer by vm.selectedPrinter.collectAsState()
    Scaffold(
        topBar = { YaseenTopBar(if (isAr) "اتصال الطابعة" else "Printer Connection", onBack = { nav.popBackStack() }) }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (printer == null) {
                Text(if (isAr) "لم يتم اختيار طابعة" else "No printer selected.")
            } else {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(printer!!.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        ConnectionStatusChip(printer!!.status, isAr)
                        Text("${if (isAr) "العنوان:" else "Address:"} ${printer!!.ipAddress}:${printer!!.port}")
                        Text("${if (isAr) "الطريقة:" else "Method:"} ${if (isAr) printer!!.connectionMethod.labelAr else printer!!.connectionMethod.labelEn}")
                        if (printer!!.model.isNotBlank()) {
                            Text("${if (isAr) "الموديل:" else "Model:"} ${printer!!.model}")
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { vm.selectAndConnectPrinter(printer!!) }) {
                        Text(if (isAr) "إعادة الاتصال" else "Reconnect")
                    }
                    OutlinedButton(onClick = { nav.navigate(Screen.PrinterCapabilities.route) }) {
                        Text(if (isAr) "عرض القدرات" else "Capabilities")
                    }
                }
            }
        }
    }
}

@Composable
fun PrinterDetailsScreen(vm: MainViewModel, nav: NavHostController) {
    val isAr = vm.preferences.collectAsState().value.language == AppLanguage.ARABIC
    val printer by vm.selectedPrinter.collectAsState()
    Scaffold(
        topBar = { YaseenTopBar(if (isAr) "تفاصيل الطابعة" else "Printer Details", onBack = { nav.popBackStack() }) }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            printer?.let { p ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(p.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("IP: ${p.ipAddress}:${p.port}")
                        Text("Path: ${p.resourcePath}")
                        Text("Model: ${p.model.ifBlank { "Unknown" }}")
                        ConnectionStatusChip(p.status, isAr)
                    }
                }
                Button(onClick = { nav.navigate(Screen.PrinterCapabilities.route) }, modifier = Modifier.fillMaxWidth()) {
                    Text(if (isAr) "فحص قدرات الطابعة (A5 / الألوان / الوجهين)" else "Inspect Printer Capabilities")
                }
                OutlinedButton(onClick = { vm.setDefaultPrinter(p) }, modifier = Modifier.fillMaxWidth()) {
                    Text(if (isAr) "تعيين كطابعة افتراضية" else "Set as Default")
                }
                OutlinedButton(onClick = {
                    vm.removePrinter(p)
                    nav.popBackStack()
                }, modifier = Modifier.fillMaxWidth()) {
                    Text(if (isAr) "حذف الطابعة" else "Remove Printer", color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

@Composable
fun PrinterCapabilitiesScreen(vm: MainViewModel, nav: NavHostController) {
    val isAr = vm.preferences.collectAsState().value.language == AppLanguage.ARABIC
    val printer by vm.selectedPrinter.collectAsState()
    val caps = printer?.capabilities
    Scaffold(
        topBar = { YaseenTopBar(if (isAr) "قدرات الطابعة" else "Printer Capabilities", onBack = { nav.popBackStack() }) }
    ) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (caps == null) {
                item { Text(if (isAr) "لا توجد قدرات متاحة" else "No capabilities available.") }
            } else {
                item {
                    Text(
                        if (caps.isVerifiedFromPrinter)
                            (if (isAr) "تم التحقق مباشرة من الطابعة عبر IPP" else "Verified directly from printer via IPP")
                        else
                            (if (isAr) "القدرات غير مؤكدة (اتصل عبر IPP لجلب القدرات)" else "Capabilities unverified (connect via IPP to query)"),
                        fontWeight = FontWeight.Bold
                    )
                }
                item { Text("A3: ${caps.supportsA3} | A4: ${caps.supportsA4} | A5: ${caps.supportsA5} | A6: ${caps.supportsA6}") }
                item { Text("Letter: ${caps.supportsLetter} | Legal: ${caps.supportsLegal}") }
                item { Text("${if (isAr) "دعم الألوان:" else "Color:"} ${caps.supportsColor} | ${if (isAr) "الوجهين:" else "Duplex:"} ${caps.supportsDuplex}") }
                caps.a5TrayNote?.let { note ->
                    item { Text(note, color = MaterialTheme.colorScheme.primary) }
                }
                if (caps.supportedTrays.isNotEmpty()) {
                    item { Text("Trays: ${caps.supportedTrays.joinToString(", ")}") }
                }
                if (caps.supportedMediaSizes.isNotEmpty()) {
                    item { Text("Media: ${caps.supportedMediaSizes.joinToString(", ")}") }
                }
            }
        }
    }
}
