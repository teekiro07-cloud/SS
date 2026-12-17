package com.yaseenlibrary.print.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.yaseenlibrary.print.core.utilities.AppLanguage
import com.yaseenlibrary.print.domain.models.ConnectionStatus
import com.yaseenlibrary.print.domain.models.DocumentType
import com.yaseenlibrary.print.ui.components.ConnectionStatusChip
import com.yaseenlibrary.print.ui.components.ErrorBannerCard
import com.yaseenlibrary.print.ui.navigation.Screen
import com.yaseenlibrary.print.ui.viewmodel.MainViewModel
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(vm: MainViewModel, onFinished: () -> Unit) {
    var visible by remember { mutableStateOf(false) }
    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(600),
        label = "splash_alpha"
    )

    LaunchedEffect(Unit) {
        visible = true
        delay(950)
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.primary)
            .alpha(alpha),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.15f),
                modifier = Modifier.size(96.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Print,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(56.dp)
                    )
                }
            }
            Text(
                text = "مكتبة ياسين",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimary
            )
            Text(
                text = "Yaseen Library Print",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f)
            )
            Spacer(Modifier.height(16.dp))
            LinearProgressIndicator(
                modifier = Modifier.width(140.dp),
                color = MaterialTheme.colorScheme.onPrimary,
                trackColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.25f)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(vm: MainViewModel, nav: NavHostController) {
    val prefs by vm.preferences.collectAsState()
    val isAr = prefs.language == AppLanguage.ARABIC
    val selectedPrinter by vm.selectedPrinter.collectAsState()
    val recentDocs by vm.recentDocuments.collectAsState()
    val jobs by vm.jobHistory.collectAsState()
    val activeError by vm.activeError.collectAsState()

    val pdfPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let {
            vm.openDocument(it)
            nav.navigate(Screen.PdfPreview.route)
        }
    }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) {
            vm.openMultipleImages(uris)
            nav.navigate(Screen.ImagePreview.route)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Default.Print, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Column {
                            Text(if (isAr) "مكتبة ياسين" else "Yaseen Library Print", fontWeight = FontWeight.Bold)
                            Text(
                                if (isAr) "نظام الطباعة المحمول" else "Mobile Printing Suite",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                actions = {
                    IconButton(onClick = { nav.navigate(Screen.ComprehensiveSettings.route) }) {
                        Icon(Icons.Default.Settings, contentDescription = "Settings")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            contentPadding = PaddingValues(vertical = 12.dp)
        ) {
            activeError?.let { err ->
                item {
                    ErrorBannerCard(
                        error = err,
                        isArabic = isAr,
                        onRetry = { selectedPrinter?.let { vm.selectAndConnectPrinter(it) } },
                        onDismiss = { vm.dismissError() }
                    )
                }
            }

            // Selected Printer Status Card (No fake status!)
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { nav.navigate(Screen.PrinterConnection.route) },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f))
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = selectedPrinter?.name ?: (if (isAr) "لم يتم اختيار طابعة" else "No Printer Selected"),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            ConnectionStatusChip(
                                status = selectedPrinter?.status ?: ConnectionStatus.NOT_CONNECTED,
                                isArabic = isAr
                            )
                        }
                        if (selectedPrinter != null) {
                            Text(
                                text = "${selectedPrinter?.connectionMethod?.let { if (isAr) it.labelAr else it.labelEn }} • ${selectedPrinter?.ipAddress?.ifBlank { "Local" }}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { nav.navigate(Screen.PrinterDiscovery.route) }) {
                                Text(if (isAr) "اختيار / بحث طابعة" else "Select / Discover")
                            }
                            if (selectedPrinter != null) {
                                Button(onClick = { vm.selectAndConnectPrinter(selectedPrinter!!) }) {
                                    Text(if (isAr) "اتصال" else "Connect")
                                }
                            }
                        }
                    }
                }
            }

            // Quick Actions Grid
            item {
                Text(
                    text = if (isAr) "إجراءات الطباعة السريعة" else "Quick Printing Actions",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        DashboardTile(
                            title = if (isAr) "طباعة PDF" else "Print PDF",
                            icon = Icons.Default.PictureAsPdf,
                            modifier = Modifier.weight(1f)
                        ) { pdfPicker.launch(arrayOf("application/pdf")) }

                        DashboardTile(
                            title = if (isAr) "طباعة الصور" else "Print Photos",
                            icon = Icons.Default.PhotoLibrary,
                            modifier = Modifier.weight(1f)
                        ) { imagePicker.launch(arrayOf("image/jpeg", "image/png")) }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        DashboardTile(
                            title = if (isAr) "مستندات Office" else "Print Office Docs",
                            icon = Icons.Default.Description,
                            modifier = Modifier.weight(1f)
                        ) { nav.navigate(Screen.DocumentBrowser.route) }

                        DashboardTile(
                            title = if (isAr) "تصفح المستندات" else "Browse Documents",
                            icon = Icons.Default.FolderOpen,
                            modifier = Modifier.weight(1f)
                        ) { nav.navigate(Screen.DocumentBrowser.route) }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        DashboardTile(
                            title = if (isAr) "إدارة الطابعات" else "Printer Management",
                            icon = Icons.Default.Print,
                            modifier = Modifier.weight(1f)
                        ) { nav.navigate(Screen.PrinterDiscovery.route) }

                        DashboardTile(
                            title = if (isAr) "ملفات الطباعة" else "Printing Profiles",
                            icon = Icons.Default.Tune,
                            modifier = Modifier.weight(1f)
                        ) { nav.navigate(Screen.PrintingProfiles.route) }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        DashboardTile(
                            title = if (isAr) "سجل الطباعة" else "Printing History",
                            icon = Icons.Default.History,
                            modifier = Modifier.weight(1f)
                        ) { nav.navigate(Screen.PrintingHistory.route) }

                        DashboardTile(
                            title = if (isAr) "الإعدادات" else "Settings",
                            icon = Icons.Default.Settings,
                            modifier = Modifier.weight(1f)
                        ) { nav.navigate(Screen.ComprehensiveSettings.route) }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        DashboardTile(
                            title = if (isAr) "إعدادات A5" else "A5 Printing Mode",
                            icon = Icons.Default.AspectRatio,
                            modifier = Modifier.weight(1f)
                        ) { nav.navigate(Screen.A5Orientation.route) }

                        DashboardTile(
                            title = if (isAr) "حول التطبيق" else "About App",
                            icon = Icons.Default.Info,
                            modifier = Modifier.weight(1f)
                        ) { nav.navigate(Screen.AboutApp.route) }
                    }
                }
            }

            if (recentDocs.isNotEmpty()) {
                item {
                    Text(
                        text = if (isAr) "المستندات الأخيرة" else "Recent Documents",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                items(recentDocs.take(4)) { doc ->
                    ListItem(
                        headlineContent = { Text(doc.displayName) },
                        supportingContent = { Text(if (isAr) doc.documentType.labelAr else doc.documentType.labelEn) },
                        leadingContent = { Icon(Icons.Default.InsertDriveFile, contentDescription = null) },
                        modifier = Modifier.clickable {
                            vm.openDocument(android.net.Uri.parse(doc.uriString))
                            val target = when (doc.documentType) {
                                DocumentType.PDF -> Screen.PdfPreview.route
                                DocumentType.IMAGE -> Screen.ImagePreview.route
                                else -> Screen.OfficePreview.route
                            }
                            nav.navigate(target)
                        }
                    )
                }
            }

            if (jobs.isNotEmpty()) {
                item {
                    Text(
                        text = if (isAr) "آخر مهام الطباعة" else "Recent Print Jobs",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                items(jobs.take(3)) { job ->
                    ListItem(
                        headlineContent = { Text(job.documentName) },
                        supportingContent = { Text("${job.printerName} • ${job.settingsSummary}") },
                        trailingContent = { Text(job.status, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }
        }
    }
}

@Composable
private fun DashboardTile(
    title: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    ElevatedCard(
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, maxLines = 2)
        }
    }
}
