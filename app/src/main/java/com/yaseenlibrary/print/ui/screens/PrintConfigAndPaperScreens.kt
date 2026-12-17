package com.yaseenlibrary.print.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.yaseenlibrary.print.core.utilities.AppLanguage
import com.yaseenlibrary.print.domain.models.*
import com.yaseenlibrary.print.ui.components.WarningBanner
import com.yaseenlibrary.print.ui.components.YaseenTopBar
import com.yaseenlibrary.print.ui.navigation.Screen
import com.yaseenlibrary.print.ui.viewmodel.MainViewModel

@Composable
fun PrintConfigScreen(vm: MainViewModel, nav: NavHostController) {
    val context = LocalContext.current
    val isAr = vm.preferences.collectAsState().value.language == AppLanguage.ARABIC
    val config by vm.printConfig.collectAsState()
    val printer by vm.selectedPrinter.collectAsState()
    val caps = printer?.capabilities

    val a5Unsupported = config.paperSize.id == "A5" && caps?.isVerifiedFromPrinter == true && !caps.supportsA5

    Scaffold(
        topBar = { YaseenTopBar(if (isAr) "إعدادات الطباعة" else "Print Configuration", onBack = { nav.popBackStack() }) }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (a5Unsupported) {
                item {
                    WarningBanner(
                        if (isAr) "تحذير: الطابعة لم تؤكد دعم ورق A5 (148×210 مم). لن يتم التحويل إلى A4 تلقائياً."
                        else "Warning: Selected printer did not confirm A5 (148×210 mm) support. Will not silently switch to A4."
                    )
                }
            }

            item {
                ElevatedCard(Modifier.fillMaxWidth().clickable { nav.navigate(Screen.PaperSizeSelection.route) }) {
                    ListItem(
                        headlineContent = { Text(if (isAr) "مقاس الورق" else "Paper Size") },
                        supportingContent = { Text("${config.paperSize.nameEn} (${config.paperSize.dimensionsText(config.orientation)})") }
                    )
                }
            }

            item {
                ElevatedCard(Modifier.fillMaxWidth().clickable { nav.navigate(Screen.A5Orientation.route) }) {
                    ListItem(
                        headlineContent = { Text(if (isAr) "الاتجاه / وضع A5" else "Orientation / A5 Mode") },
                        supportingContent = { Text(if (isAr) config.orientation.labelAr else config.orientation.labelEn) }
                    )
                }
            }

            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(if (isAr) "عدد النسخ:" else "Copies:", fontWeight = FontWeight.SemiBold)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedButton(onClick = { vm.updatePrintConfig { it.copy(copies = (it.copies - 1).coerceAtLeast(1)) } }) { Text("-") }
                        Text("  ${config.copies}  ", fontWeight = FontWeight.Bold)
                        OutlinedButton(onClick = { vm.updatePrintConfig { it.copy(copies = (it.copies + 1).coerceAtMost(99)) } }) { Text("+") }
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = config.pageRangeText,
                    onValueChange = { txt -> vm.updatePrintConfig { it.copy(pageRangeText = txt) } },
                    label = { Text(if (isAr) "نطاق الصفحات (مثال: All أو 1-3,5)" else "Page Range (e.g. All or 1-3,5)") },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            item {
                Text(if (isAr) "وضع الألوان" else "Color Mode", fontWeight = FontWeight.SemiBold)
                val colorAllowed = caps?.isVerifiedFromPrinter != true || caps.supportsColor
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = config.colorMode == ColorMode.MONOCHROME,
                        onClick = { vm.updatePrintConfig { it.copy(colorMode = ColorMode.MONOCHROME) } },
                        label = { Text(if (isAr) ColorMode.MONOCHROME.labelAr else ColorMode.MONOCHROME.labelEn) }
                    )
                    FilterChip(
                        selected = config.colorMode == ColorMode.COLOR,
                        enabled = colorAllowed,
                        onClick = { vm.updatePrintConfig { it.copy(colorMode = ColorMode.COLOR) } },
                        label = { Text(if (isAr) ColorMode.COLOR.labelAr else ColorMode.COLOR.labelEn) }
                    )
                }
            }

            item {
                Text(if (isAr) "التحجيم" else "Scaling", fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ScalingMode.entries.forEach { mode ->
                        FilterChip(
                            selected = config.scaling == mode,
                            onClick = { vm.updatePrintConfig { it.copy(scaling = mode) } },
                            label = { Text(if (isAr) mode.labelAr else mode.labelEn) }
                        )
                    }
                }
            }

            item {
                Text(if (isAr) "الطباعة على الوجهين" else "Duplex", fontWeight = FontWeight.SemiBold)
                val duplexAllowed = caps?.isVerifiedFromPrinter != true || caps.supportsDuplex
                Column {
                    DuplexMode.entries.forEach { d ->
                        val enabled = d == DuplexMode.SINGLE_SIDED || duplexAllowed
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(
                                selected = config.duplex == d,
                                enabled = enabled,
                                onClick = { vm.updatePrintConfig { it.copy(duplex = d) } }
                            )
                            Text(if (isAr) d.labelAr else d.labelEn)
                        }
                    }
                }
            }

            item {
                OutlinedButton(onClick = { nav.navigate(Screen.PrintingProfiles.route) }, modifier = Modifier.fillMaxWidth()) {
                    Text(if (isAr) "تطبيق ملف طباعة محفوظ" else "Apply Saved Printing Profile")
                }
            }

            item {
                Button(
                    onClick = {
                        vm.executePrintJob(context, useAndroidPrintServiceFallback = false)
                        nav.navigate(Screen.PrintingProgress.route)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (isAr) "بدء الطباعة المباشرة" else "Print Directly")
                }
                Spacer(Modifier.height(6.dp))
                OutlinedButton(
                    onClick = {
                        vm.executePrintJob(context, useAndroidPrintServiceFallback = true)
                        nav.navigate(Screen.PrintingProgress.route)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (isAr) "طباعة عبر خدمة أندرويد" else "Print via Android Print Service")
                }
            }
        }
    }
}

@Composable
fun PaperSizeSelectionScreen(vm: MainViewModel, nav: NavHostController) {
    val isAr = vm.preferences.collectAsState().value.language == AppLanguage.ARABIC
    val config by vm.printConfig.collectAsState()
    val customSizes by vm.customPaperSizes.collectAsState()

    var customName by remember { mutableStateOf("") }
    var customW by remember { mutableStateOf("") }
    var customH by remember { mutableStateOf("") }
    var unit by remember { mutableStateOf(PaperUnit.MM) }

    Scaffold(
        topBar = { YaseenTopBar(if (isAr) "اختيار مقاس الورق" else "Paper Size Selection", onBack = { nav.popBackStack() }) }
    ) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(StandardPaperSizes.ALL_STANDARD) { size ->
                val selected = config.paperSize.id == size.id
                ElevatedCard(
                    modifier = Modifier.fillMaxWidth().clickable {
                        vm.updatePrintConfig { it.copy(paperSize = size) }
                        nav.popBackStack()
                    }
                ) {
                    ListItem(
                        headlineContent = { Text(if (isAr) size.nameAr else size.nameEn, fontWeight = FontWeight.Bold) },
                        supportingContent = { Text("${size.widthMm} × ${size.heightMm} mm") },
                        trailingContent = { if (selected) Icon(Icons.Default.Check, contentDescription = null) }
                    )
                }
            }

            if (customSizes.isNotEmpty()) {
                item { Text(if (isAr) "مقاسات مخصصة" else "Custom Paper Sizes", fontWeight = FontWeight.Bold) }
                items(customSizes) { cSize ->
                    ElevatedCard(
                        modifier = Modifier.fillMaxWidth().clickable {
                            vm.updatePrintConfig { it.copy(paperSize = cSize) }
                            nav.popBackStack()
                        }
                    ) {
                        ListItem(
                            headlineContent = { Text(cSize.nameEn) },
                            supportingContent = { Text("${cSize.widthMm} × ${cSize.heightMm} mm") }
                        )
                    }
                }
            }

            item {
                HorizontalDivider()
                Text(if (isAr) "إضافة مقاس مخصص" else "Add Custom Paper Size", fontWeight = FontWeight.Bold)
                OutlinedTextField(value = customName, onValueChange = { customName = it }, label = { Text(if (isAr) "الاسم" else "Name") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = customW, onValueChange = { customW = it }, label = { Text(if (isAr) "العرض" else "Width") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = customH, onValueChange = { customH = it }, label = { Text(if (isAr) "الارتفاع" else "Height") }, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = unit == PaperUnit.MM, onClick = { unit = PaperUnit.MM }, label = { Text("mm") })
                    FilterChip(selected = unit == PaperUnit.INCH, onClick = { unit = PaperUnit.INCH }, label = { Text("inch") })
                }
                Button(onClick = {
                    val w = customW.toFloatOrNull() ?: return@Button
                    val h = customH.toFloatOrNull() ?: return@Button
                    if (vm.addCustomPaperSize(customName.ifBlank { "Custom" }, w, h, unit)) {
                        customName = ""; customW = ""; customH = ""
                    }
                }) {
                    Text(if (isAr) "حفظ المقاس المخصص" else "Save Custom Size")
                }
            }
        }
    }
}

@Composable
fun A5OrientationScreen(vm: MainViewModel, nav: NavHostController) {
    val isAr = vm.preferences.collectAsState().value.language == AppLanguage.ARABIC
    val config by vm.printConfig.collectAsState()

    Scaffold(
        topBar = { YaseenTopBar(if (isAr) "اتجاه ومقاس A5" else "A5 Orientation Selection", onBack = { nav.popBackStack() }) }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                if (isAr) "وضع طباعة A5 المخصص (148 × 210 مم)" else "Dedicated A5 Printing Mode (148 × 210 mm)",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            ElevatedCard(
                modifier = Modifier.fillMaxWidth().clickable {
                    vm.updatePrintConfig { it.copy(paperSize = StandardPaperSizes.A5, orientation = PageOrientation.PORTRAIT) }
                    nav.popBackStack()
                }
            ) {
                ListItem(
                    headlineContent = { Text(if (isAr) "A5 عمودي (Portrait)" else "A5 Portrait") },
                    supportingContent = { Text("148 × 210 mm") },
                    trailingContent = {
                        if (config.paperSize.id == "A5" && config.orientation == PageOrientation.PORTRAIT) {
                            Icon(Icons.Default.Check, contentDescription = null)
                        }
                    }
                )
            }
            ElevatedCard(
                modifier = Modifier.fillMaxWidth().clickable {
                    vm.updatePrintConfig { it.copy(paperSize = StandardPaperSizes.A5, orientation = PageOrientation.LANDSCAPE) }
                    nav.popBackStack()
                }
            ) {
                ListItem(
                    headlineContent = { Text(if (isAr) "A5 أفقي (Landscape)" else "A5 Landscape") },
                    supportingContent = { Text("210 × 148 mm") },
                    trailingContent = {
                        if (config.paperSize.id == "A5" && config.orientation == PageOrientation.LANDSCAPE) {
                            Icon(Icons.Default.Check, contentDescription = null)
                        }
                    }
                )
            }
        }
    }
}

@Composable
fun PrintingProfilesScreen(vm: MainViewModel, nav: NavHostController) {
    val isAr = vm.preferences.collectAsState().value.language == AppLanguage.ARABIC
    val profiles by vm.profiles.collectAsState()

    Scaffold(
        topBar = {
            YaseenTopBar(
                title = if (isAr) "ملفات الطباعة" else "Printing Profiles",
                onBack = { nav.popBackStack() },
                actions = {
                    IconButton(onClick = { nav.navigate(Screen.CreateProfile.route) }) {
                        Icon(Icons.Default.Add, contentDescription = "Create Profile")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(profiles) { profile ->
                ElevatedCard(
                    modifier = Modifier.fillMaxWidth().clickable {
                        vm.applyProfile(profile)
                        nav.popBackStack()
                    }
                ) {
                    ListItem(
                        headlineContent = { Text(profile.name, fontWeight = FontWeight.SemiBold) },
                        supportingContent = { Text("${profile.paperSizeId} • ${profile.orientation.labelEn} • ${profile.colorMode.labelEn} • x${profile.copies}") },
                        trailingContent = {
                            if (!profile.isBuiltIn) {
                                IconButton(onClick = { vm.deleteProfile(profile) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete")
                                }
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun CreateProfileScreen(vm: MainViewModel, nav: NavHostController) {
    val isAr = vm.preferences.collectAsState().value.language == AppLanguage.ARABIC
    var name by remember { mutableStateOf("") }
    var paperId by remember { mutableStateOf("A5") }
    var orientation by remember { mutableStateOf(PageOrientation.PORTRAIT) }
    var colorMode by remember { mutableStateOf(ColorMode.MONOCHROME) }

    Scaffold(
        topBar = { YaseenTopBar(if (isAr) "إنشاء ملف طباعة" else "Create Printing Profile", onBack = { nav.popBackStack() }) }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(if (isAr) "اسم الملف" else "Profile Name") }, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("A3", "A4", "A5", "A6").forEach { id ->
                    FilterChip(selected = paperId == id, onClick = { paperId = id }, label = { Text(id) })
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PageOrientation.entries.forEach { o ->
                    FilterChip(selected = orientation == o, onClick = { orientation = o }, label = { Text(if (isAr) o.labelAr else o.labelEn) })
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ColorMode.entries.forEach { c ->
                    FilterChip(selected = colorMode == c, onClick = { colorMode = c }, label = { Text(if (isAr) c.labelAr else c.labelEn) })
                }
            }
            Button(
                onClick = {
                    vm.saveProfile(
                        PrintingProfile(
                            name = name.ifBlank { "$paperId ${colorMode.labelEn}" },
                            paperSizeId = paperId,
                            orientation = orientation,
                            colorMode = colorMode
                        )
                    )
                    nav.popBackStack()
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (isAr) "حفظ الملف" else "Save Profile")
            }
        }
    }
}
