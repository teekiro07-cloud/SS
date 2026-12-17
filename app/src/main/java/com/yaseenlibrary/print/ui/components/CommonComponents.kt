package com.yaseenlibrary.print.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import android.graphics.Bitmap
import com.yaseenlibrary.print.core.errors.PrintError
import com.yaseenlibrary.print.domain.models.ConnectionStatus
import com.yaseenlibrary.print.domain.models.PageOrientation
import com.yaseenlibrary.print.domain.models.PaperSize
import com.yaseenlibrary.print.domain.models.ScalingMode

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun YaseenTopBar(
    title: String,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {}
) {
    TopAppBar(
        title = { Text(title, fontWeight = FontWeight.SemiBold) },
        navigationIcon = {
            if (onBack != null) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
            }
        },
        actions = actions,
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    )
}

@Composable
fun ConnectionStatusChip(status: ConnectionStatus, isArabic: Boolean) {
    val (label, color) = when (status) {
        ConnectionStatus.NOT_CONNECTED -> (if (isArabic) "غير متصل" else "Not Connected") to Color(0xFF757575)
        ConnectionStatus.SEARCHING -> (if (isArabic) "جارٍ البحث…" else "Searching…") to Color(0xFF0288D1)
        ConnectionStatus.CONNECTING -> (if (isArabic) "جارٍ الاتصال…" else "Connecting…") to Color(0xFFF57C00)
        ConnectionStatus.CONNECTED -> (if (isArabic) "متصل" else "Connected") to Color(0xFF2E7D32)
        ConnectionStatus.DISCONNECTED -> (if (isArabic) "تم قطع الاتصال" else "Disconnected") to Color(0xFF616161)
        ConnectionStatus.CONNECTION_FAILED -> (if (isArabic) "فشل الاتصال" else "Connection Failed") to Color(0xFFC62828)
        ConnectionStatus.UNSUPPORTED_PRINTER -> (if (isArabic) "طابعة غير مدعومة" else "Unsupported Printer") to Color(0xFFAD1457)
        ConnectionStatus.UNKNOWN -> (if (isArabic) "حالة غير معروفة" else "Unknown Status") to Color(0xFF5D4037)
    }
    Surface(
        color = color.copy(alpha = 0.14f),
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.dp, color.copy(alpha = 0.5f))
    ) {
        Text(
            text = label,
            color = color,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun ErrorBannerCard(
    error: PrintError,
    isArabic: Boolean,
    onRetry: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                Text(error.title(isArabic), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }
            Text(error.explanation(isArabic), style = MaterialTheme.typography.bodySmall)
            Text(error.correctiveAction(isArabic), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
            error.details?.takeIf { it.isNotBlank() }?.let {
                Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.7f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (error.isRetryable && onRetry != null) {
                    Button(onClick = onRetry) {
                        Text(if (isArabic) "إعادة المحاولة" else "Retry")
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text(if (isArabic) "إغلاق" else "Dismiss")
                }
            }
        }
    }
}

/**
 * Renders an aspect-ratio-accurate physical paper sheet preview (especially for A5 148x210 / 210x148)
 * without stretching the underlying document or image.
 */
@Composable
fun PaperPreviewSheet(
    paperSize: PaperSize,
    orientation: PageOrientation,
    scalingMode: ScalingMode,
    previewBitmap: Bitmap?,
    previewLines: List<String> = emptyList(),
    modifier: Modifier = Modifier
) {
    val ratio = paperSize.aspectRatio(orientation).coerceIn(0.4f, 2.2f)
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "${paperSize.nameEn} • ${orientation.labelEn} (${paperSize.dimensionsText(orientation)})",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(Modifier.height(8.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth(0.84f)
                .aspectRatio(ratio)
                .clip(RoundedCornerShape(6.dp))
                .background(Color.White)
                .border(1.5.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(6.dp))
                .padding(12.dp),
            contentAlignment = Alignment.Center
        ) {
            if (previewBitmap != null) {
                val scaleType = when (scalingMode) {
                    ScalingMode.FIT_TO_PAGE -> ContentScale.Fit
                    ScalingMode.FILL_PAGE -> ContentScale.Crop
                    ScalingMode.ACTUAL_SIZE -> ContentScale.Inside
                }
                Image(
                    bitmap = previewBitmap.asImageBitmap(),
                    contentDescription = "Page Preview",
                    contentScale = scaleType,
                    modifier = Modifier.fillMaxSize()
                )
            } else if (previewLines.isNotEmpty()) {
                Column(modifier = Modifier.fillMaxSize()) {
                    previewLines.take(18).forEach { line ->
                        Text(line, color = Color.Black, style = MaterialTheme.typography.bodySmall, maxLines = 2)
                    }
                }
            } else {
                Icon(
                    Icons.Default.Print,
                    contentDescription = null,
                    tint = Color.LightGray,
                    modifier = Modifier.size(48.dp)
                )
            }
        }
    }
}

@Composable
fun WarningBanner(text: String) {
    Surface(
        color = Color(0xFFFFF8E1),
        border = BorderStroke(1.dp, Color(0xFFFFB300)),
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Default.WarningAmber, contentDescription = null, tint = Color(0xFFE65100))
            Text(text, style = MaterialTheme.typography.bodySmall, color = Color(0xFF4E342E))
        }
    }
}
