package com.yaseenlibrary.print.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import com.yaseenlibrary.print.core.utilities.TempFileManager
import com.yaseenlibrary.print.domain.models.DocumentType
import com.yaseenlibrary.print.ui.components.PaperPreviewSheet
import com.yaseenlibrary.print.ui.components.WarningBanner
import com.yaseenlibrary.print.ui.components.YaseenTopBar
import com.yaseenlibrary.print.ui.navigation.Screen
import com.yaseenlibrary.print.ui.viewmodel.MainViewModel

@Composable
fun DocumentBrowserScreen(vm: MainViewModel, nav: NavHostController) {
    val isAr = vm.preferences.collectAsState().value.language == AppLanguage.ARABIC
    val recent by vm.recentDocuments.collectAsState()
    var search by remember { mutableStateOf("") }

    val docLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let {
            vm.openDocument(it)
            nav.navigate(Screen.PrintConfig.route)
        }
    }

    Scaffold(
        topBar = { YaseenTopBar(if (isAr) "متصفح المستندات" else "Document Browser", onBack = { nav.popBackStack() }) }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(
                onClick = {
                    docLauncher.launch(
                        arrayOf(
                            "application/pdf",
                            "image/jpeg",
                            "image/png",
                            "text/plain",
                            "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                            "application/vnd.openxmlformats-officedocument.presentationml.presentation"
                        )
                    )
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.FolderOpen, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(if (isAr) "اختيار ملف من الجهاز (SAF)" else "Pick File from Device (SAF)")
            }

            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                label = { Text(if (isAr) "بحث في المستندات الأخيرة" else "Search Recent Documents") },
                modifier = Modifier.fillMaxWidth()
            )

            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(recent.filter { it.displayName.contains(search, ignoreCase = true) }) { doc ->
                    ElevatedCard(
                        modifier = Modifier.fillMaxWidth().clickable {
                            vm.openDocument(android.net.Uri.parse(doc.uriString))
                            val target = when (doc.documentType) {
                                DocumentType.PDF -> Screen.PdfPreview.route
                                DocumentType.IMAGE -> Screen.ImagePreview.route
                                else -> Screen.OfficePreview.route
                            }
                            nav.navigate(target)
                        }
                    ) {
                        ListItem(
                            headlineContent = { Text(doc.displayName) },
                            supportingContent = { Text("${doc.documentType.labelEn} • ${TempFileManager.formatFileSize(doc.sizeBytes)}") },
                            leadingContent = { Icon(Icons.Default.InsertDriveFile, contentDescription = null) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PdfPreviewScreen(vm: MainViewModel, nav: NavHostController) {
    val isAr = vm.preferences.collectAsState().value.language == AppLanguage.ARABIC
    val bitmap by vm.previewBitmap.collectAsState()
    val pageIdx by vm.previewPdfPageIndex.collectAsState()
    val totalPages by vm.previewPdfTotalPages.collectAsState()
    val config by vm.printConfig.collectAsState()

    Scaffold(
        topBar = { YaseenTopBar(if (isAr) "معاينة PDF" else "PDF Preview", onBack = { nav.popBackStack() }) }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            PaperPreviewSheet(
                paperSize = config.paperSize,
                orientation = config.orientation,
                scalingMode = config.scaling,
                previewBitmap = bitmap,
                modifier = Modifier.weight(1f)
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(onClick = { vm.loadPdfPage(pageIdx - 1) }, enabled = pageIdx > 0) {
                    Text(if (isAr) "السابق" else "Prev")
                }
                Text("${pageIdx + 1} / $totalPages", fontWeight = FontWeight.Bold)
                OutlinedButton(onClick = { vm.loadPdfPage(pageIdx + 1) }, enabled = pageIdx + 1 < totalPages) {
                    Text(if (isAr) "التالي" else "Next")
                }
            }
            Button(onClick = { nav.navigate(Screen.PrintConfig.route) }, modifier = Modifier.fillMaxWidth()) {
                Text(if (isAr) "إعدادات الطباعة" else "Configure Print")
            }
        }
    }
}

@Composable
fun ImagePreviewScreen(vm: MainViewModel, nav: NavHostController) {
    val isAr = vm.preferences.collectAsState().value.language == AppLanguage.ARABIC
    val bitmap by vm.previewBitmap.collectAsState()
    val config by vm.printConfig.collectAsState()
    val selectedImages by vm.selectedImageUris.collectAsState()

    Scaffold(
        topBar = { YaseenTopBar(if (isAr) "معاينة الصورة" else "Image Preview", onBack = { nav.popBackStack() }) }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                if (isAr) "عدد الصور المحددة: ${selectedImages.size}" else "Selected images: ${selectedImages.size}",
                style = MaterialTheme.typography.labelLarge
            )
            PaperPreviewSheet(
                paperSize = config.paperSize,
                orientation = config.orientation,
                scalingMode = config.scaling,
                previewBitmap = bitmap,
                modifier = Modifier.weight(1f)
            )
            Button(onClick = { nav.navigate(Screen.PrintConfig.route) }, modifier = Modifier.fillMaxWidth()) {
                Text(if (isAr) "متابعة لإعدادات الطباعة" else "Continue to Print Settings")
            }
        }
    }
}

@Composable
fun OfficePreviewScreen(vm: MainViewModel, nav: NavHostController) {
    val isAr = vm.preferences.collectAsState().value.language == AppLanguage.ARABIC
    val officeContent by vm.officeContent.collectAsState()
    val config by vm.printConfig.collectAsState()

    Scaffold(
        topBar = { YaseenTopBar(if (isAr) "معاينة مستند Office" else "Office Document Preview", onBack = { nav.popBackStack() }) }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            officeContent?.warningMessage?.let { WarningBanner(it) }
            PaperPreviewSheet(
                paperSize = config.paperSize,
                orientation = config.orientation,
                scalingMode = config.scaling,
                previewBitmap = null,
                previewLines = officeContent?.sections ?: emptyList(),
                modifier = Modifier.weight(1f)
            )
            Button(
                onClick = { nav.navigate(Screen.PrintConfig.route) },
                enabled = officeContent?.isSupported == true,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (isAr) "إعدادات الطباعة" else "Configure Print")
            }
        }
    }
}
