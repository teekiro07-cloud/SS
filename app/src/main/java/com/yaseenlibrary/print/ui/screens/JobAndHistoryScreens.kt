package com.yaseenlibrary.print.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Error
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.yaseenlibrary.print.core.utilities.AppLanguage
import com.yaseenlibrary.print.domain.models.PrintJobStatus
import com.yaseenlibrary.print.ui.components.YaseenTopBar
import com.yaseenlibrary.print.ui.navigation.Screen
import com.yaseenlibrary.print.ui.viewmodel.MainViewModel
import java.text.DateFormat
import java.util.Date

@Composable
fun PrintingProgressScreen(vm: MainViewModel, nav: NavHostController) {
    val isAr = vm.preferences.collectAsState().value.language == AppLanguage.ARABIC
    val status by vm.currentJobStatus.collectAsState()
    val msg by vm.currentJobMessage.collectAsState()
    val config by vm.printConfig.collectAsState()
    val printer by vm.selectedPrinter.collectAsState()

    LaunchedEffect(status) {
        if (status in listOf(PrintJobStatus.SUBMITTED, PrintJobStatus.COMPLETED, PrintJobStatus.FAILED, PrintJobStatus.UNKNOWN)) {
            nav.navigate(Screen.PrintingResult.route) {
                popUpTo(Screen.PrintingProgress.route) { inclusive = true }
            }
        }
    }

    Scaffold(
        topBar = { YaseenTopBar(if (isAr) "جاري الطباعة" else "Printing Progress", onBack = { nav.popBackStack() }) }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            CircularProgressIndicator()
            Spacer(Modifier.height(16.dp))
            Text(config.documentName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text("${printer?.name ?: "Print Service"} • ${config.paperSize.nameEn} • x${config.copies}")
            Spacer(Modifier.height(8.dp))
            Text(if (isAr) status.labelAr else status.labelEn, color = MaterialTheme.colorScheme.primary)
            Text(msg, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
fun PrintingResultScreen(vm: MainViewModel, nav: NavHostController) {
    val context = LocalContext.current
    val isAr = vm.preferences.collectAsState().value.language == AppLanguage.ARABIC
    val status by vm.currentJobStatus.collectAsState()
    val msg by vm.currentJobMessage.collectAsState()
    val config by vm.printConfig.collectAsState()

    val isFail = status == PrintJobStatus.FAILED

    Scaffold(
        topBar = { YaseenTopBar(if (isAr) "نتيجة الطباعة" else "Printing Result", onBack = { nav.popBackStack() }) }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = if (isFail) Icons.Default.Error else Icons.Default.CheckCircle,
                contentDescription = null,
                tint = if (isFail) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(64.dp)
            )
            Spacer(Modifier.height(12.dp))
            Text(if (isAr) status.labelAr else status.labelEn, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            Text(config.documentName)
            Text(msg, style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.height(20.dp))
            if (isFail) {
                Button(onClick = {
                    vm.executePrintJob(context, false)
                    nav.navigate(Screen.PrintingProgress.route)
                }, modifier = Modifier.fillMaxWidth()) {
                    Text(if (isAr) "إعادة المحاولة" else "Retry")
                }
                Spacer(Modifier.height(8.dp))
            }
            OutlinedButton(onClick = {
                nav.popBackStack(Screen.Dashboard.route, false)
            }, modifier = Modifier.fillMaxWidth()) {
                Text(if (isAr) "العودة للرئيسية" else "Back to Dashboard")
            }
        }
    }
}

@Composable
fun PrintingHistoryScreen(vm: MainViewModel, nav: NavHostController) {
    val isAr = vm.preferences.collectAsState().value.language == AppLanguage.ARABIC
    val jobs by vm.jobHistory.collectAsState()
    var query by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            YaseenTopBar(
                title = if (isAr) "سجل الطباعة" else "Printing History",
                onBack = { nav.popBackStack() },
                actions = {
                    if (jobs.isNotEmpty()) {
                        TextButton(onClick = { vm.clearHistory() }) {
                            Text(if (isAr) "مسح الكل" else "Clear All")
                        }
                    }
                }
            )
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text(if (isAr) "بحث في السجل" else "Search History") },
                modifier = Modifier.fillMaxWidth()
            )
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(jobs.filter {
                    it.documentName.contains(query, true) || it.printerName.contains(query, true)
                }) { job ->
                    ElevatedCard(Modifier.fillMaxWidth()) {
                        ListItem(
                            headlineContent = { Text(job.documentName, fontWeight = FontWeight.SemiBold) },
                            supportingContent = {
                                val dateStr = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(job.timestamp))
                                Text("${job.printerName} • ${job.settingsSummary}\n$dateStr • ${job.status}")
                            },
                            trailingContent = {
                                IconButton(onClick = { vm.deleteHistoryJob(job) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete")
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}
