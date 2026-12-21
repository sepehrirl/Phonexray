package com.sepehrirl.phonexray.ui

import android.content.Intent
import android.os.Build

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sepehrirl.phonexray.data.SavedHealthAssessment
import com.sepehrirl.phonexray.data.DeviceHealthPdfExporter
import com.sepehrirl.phonexray.domain.DeviceHealthAssessment
import com.sepehrirl.phonexray.domain.HealthCategory
import com.sepehrirl.phonexray.domain.HealthCategoryResult
import com.sepehrirl.phonexray.domain.HealthDataStatus
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun DeviceHealthScreen(
    viewModel: DeviceHealthViewModel,
    isPersian: Boolean,
    onAnalyzeWithAi: () -> Unit,
    modifier: Modifier = Modifier
) {
    val assessment by viewModel.assessment.collectAsStateWithLifecycle()
    val history by viewModel.history.collectAsStateWithLifecycle()
    val isScanning by viewModel.isScanning.collectAsStateWithLifecycle()
    val isRunningSensorTest by viewModel.isRunningSensorTest.collectAsStateWithLifecycle()
    val error by viewModel.error.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isExporting by remember { mutableStateOf(false) }
    var exportError by remember { mutableStateOf<String?>(null) }
    var confirmClearHistory by remember { mutableStateOf(false) }
    var showDisplayTest by remember { mutableStateOf(false) }

    if (confirmClearHistory) {
        AlertDialog(
            onDismissRequest = { confirmClearHistory = false },
            title = { Text(if (isPersian) "پاک‌کردن تاریخچه سلامت؟" else "Clear health history?") },
            text = { Text(if (isPersian) "تمام بررسی‌های ذخیره‌شده از این دستگاه حذف می‌شوند." else "All saved health assessments will be deleted from this device.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteAllHistory()
                    confirmClearHistory = false
                }) { Text(if (isPersian) "حذف همه" else "Delete all") }
            },
            dismissButton = {
                TextButton(onClick = { confirmClearHistory = false }) {
                    Text(if (isPersian) "انصراف" else "Cancel")
                }
            }
        )
    }

    if (showDisplayTest) {
        AlertDialog(
            onDismissRequest = { showDisplayTest = false },
            title = { Text(if (isPersian) "آزمایش دستی نمایشگر" else "Manual display check") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        if (isPersian) "رنگ‌ها و ناحیه‌های لمسی را بررسی کن. اگر نقطه غیرعادی، تغییر رنگ یا اختلال لمس دیدی، گزینه وجود مشکل را انتخاب کن."
                        else "Review the color panels and touch areas. Choose the issue option if you notice unusual pixels, color changes, or touch problems.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    listOf(
                        Color.Black to "BLACK",
                        Color.White to "WHITE",
                        Color.Red to "RED",
                        Color.Green to "GREEN",
                        Color.Blue to "BLUE"
                    ).forEach { (color, label) ->
                        Surface(
                            modifier = Modifier.fillMaxWidth().height(34.dp),
                            color = color,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(label, color = if (color == Color.White || color == Color.Green) Color.Black else Color.White, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.recordDisplayTest(false)
                    showDisplayTest = false
                }) { Text(if (isPersian) "مشکل مشاهده کردم" else "I noticed an issue") }
            },
            dismissButton = {
                TextButton(onClick = {
                    viewModel.recordDisplayTest(true)
                    showDisplayTest = false
                }) { Text(if (isPersian) "مشکل مشخصی نبود" else "No obvious issue") }
            }
        )
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(
            start = 18.dp, top = 18.dp, end = 18.dp, bottom = 116.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(
                    if (isPersian) "سلامت دستگاه" else "DEVICE HEALTH",
                    color = MaterialTheme.colorScheme.primary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp
                )
                Text(
                    if (isPersian) "ارزیابی هوشمند وضعیت دستگاه" else "Understand your device condition",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    if (isPersian) "امتیاز فقط از داده‌های قابل‌اندازه‌گیری محاسبه می‌شود؛ بخش‌های بررسی‌نشده از محاسبه کنار گذاشته می‌شوند."
                    else "Scores use measurable evidence only. Unsupported and untested categories are excluded.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            HealthScoreCard(assessment, isPersian)
        }

        if (assessment != null) {
            item {
                OutlinedButton(
                    onClick = {
                        if (isExporting) return@OutlinedButton
                        isExporting = true
                        exportError = null
                        scope.launch {
                            try {
                                val uri = withContext(Dispatchers.IO) {
                                    DeviceHealthPdfExporter(context).export(
                                        deviceLabel = "${Build.MANUFACTURER} ${Build.MODEL}",
                                        assessment = assessment!!
                                    )
                                }
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "application/pdf"
                                    putExtra(Intent.EXTRA_STREAM, uri)
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                context.startActivity(Intent.createChooser(
                                    shareIntent,
                                    if (isPersian) "اشتراک‌گذاری گزارش سلامت" else "Share health report"
                                ))
                            } catch (exception: Exception) {
                                exportError = exception.localizedMessage ?: "PDF export failed."
                            } finally {
                                isExporting = false
                            }
                        }
                    },
                    enabled = !isExporting,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (isExporting) {
                        if (isPersian) "در حال ساخت PDF…" else "Creating PDF…"
                    } else {
                        if (isPersian) "خروجی PDF گزارش سلامت" else "Export health report PDF"
                    })
                }
                exportError?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        if (assessment != null) {
            item {
                OutlinedButton(
                    onClick = onAnalyzeWithAi,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (isPersian) "تحلیل گزارش با PhoneXray AI" else "Continue to PhoneXray AI")
                }
                Text(
                    if (isPersian) "گزارش سلامت فقط در صورت فعال‌بودن رضایت اشتراک‌گذاری اطلاعات تشخیصی در بخش AI ارسال می‌شود."
                    else "The health report is included only when diagnostic-sharing consent is enabled in the AI screen.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }

        item {
            Button(
                onClick = viewModel::runAssessment,
                enabled = !isScanning && !isRunningSensorTest,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp)
            ) {
                if (isScanning) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(Modifier.size(10.dp))
                } else {
                    Icon(Icons.Default.Refresh, contentDescription = null)
                    Spacer(Modifier.size(8.dp))
                }
                Text(
                    if (isScanning) {
                        if (isPersian) "در حال بررسی…" else "Assessing device…"
                    } else {
                        if (isPersian) "شروع بررسی سلامت" else "Start health check"
                    }
                )
            }
            error?.let {
                Text(
                    text = (if (isPersian) "بررسی ناموفق بود: " else "Assessment failed: ") + it,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        }

        item {
            Text(
                if (isPersian) "وضعیت بخش‌ها" else "COMPONENT BREAKDOWN",
                color = MaterialTheme.colorScheme.primary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.1.sp
            )
        }

        val categories = assessment?.categories.orEmpty()
        if (categories.isEmpty()) {
            item {
                EmptyHealthCard(isPersian)
            }
        } else {
            items(categories, key = { it.category.name }) { result ->
                HealthCategoryCard(
                    result = result,
                    isPersian = isPersian,
                    isBusy = isScanning || isRunningSensorTest,
                    isRunningSensorTest = isRunningSensorTest,
                    onRunSensorTest = viewModel::runSensorTest,
                    onOpenDisplayTest = { showDisplayTest = true }
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.History, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.size(8.dp))
                Text(
                    if (isPersian) "تاریخچه بررسی‌ها" else "ASSESSMENT HISTORY",
                    color = MaterialTheme.colorScheme.primary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.1.sp,
                    modifier = Modifier.weight(1f)
                )
                if (history.isNotEmpty()) {
                    IconButton(onClick = { confirmClearHistory = true }) {
                        Icon(Icons.Default.Delete, contentDescription = if (isPersian) "پاک‌کردن تاریخچه" else "Clear history")
                    }
                }
            }
        }

        if (history.isEmpty()) {
            item {
                Text(
                    if (isPersian) "پس از اولین بررسی، نتیجه‌ها اینجا ذخیره می‌شوند." else "Your completed assessments will appear here.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        } else {
            items(history, key = { it.id }) { saved ->
                HealthHistoryCard(saved, isPersian, onDelete = { viewModel.deleteHistory(saved.id) })
            }
        }

        item {
            Text(
                if (isPersian) "امتیاز سلامت، تشخیص قطعی خرابی سخت‌افزار نیست. RAM و حافظه بر اساس فشار لحظه‌ای سنجیده می‌شوند و سلامت فیزیکی تراشه‌ها قابل استنتاج نیست."
                else "This score is not a definitive hardware diagnosis. RAM and storage reflect current resource pressure, not physical chip wear.",
                color = MaterialTheme.colorScheme.outline,
                style = MaterialTheme.typography.labelSmall
            )
        }
    }
}

@Composable
private fun HealthScoreCard(assessment: DeviceHealthAssessment?, isPersian: Boolean) {
    val score = assessment?.overallScore
    val scoreColor = when {
        score == null -> MaterialTheme.colorScheme.outline
        score >= 85 -> Color(0xFF269D72)
        score >= 65 -> MaterialTheme.colorScheme.primary
        score >= 40 -> Color(0xFFE0A03B)
        else -> MaterialTheme.colorScheme.error
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Box(
                modifier = Modifier.size(142.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(
                    progress = { (score ?: 0) / 100f },
                    modifier = Modifier.fillMaxSize(),
                    color = scoreColor,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    strokeWidth = 10.dp
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(score?.toString() ?: "—", fontSize = 38.sp, fontWeight = FontWeight.ExtraBold, color = scoreColor)
                    Text(if (isPersian) "از ۱۰۰" else "OUT OF 100", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Text(
                when {
                    score == null -> if (isPersian) "امتیاز در دسترس نیست" else "Score unavailable"
                    score >= 85 -> if (isPersian) "وضعیت مطلوب" else "Looking good"
                    score >= 65 -> if (isPersian) "نیازمند توجه" else "Some attention needed"
                    score >= 40 -> if (isPersian) "نیازمند بررسی" else "Needs a closer look"
                    else -> if (isPersian) "وضعیت نامطلوب" else "Poor measured status"
                },
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(if (isPersian) "پوشش بررسی" else "Assessment coverage", color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("${assessment?.coveragePercent ?: 0}%", fontWeight = FontWeight.Bold)
            }
            LinearProgressIndicator(
                progress = { (assessment?.coveragePercent ?: 0) / 100f },
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )
            Text(
                if (assessment == null) {
                    if (isPersian) "هنوز بررسی‌ای انجام نشده است." else "No assessment has been run yet."
                } else {
                    if (isPersian) "اطمینان کلی: ${(assessment.overallConfidence * 100).toInt()}٪ • الگوریتم ${assessment.algorithmVersion}"
                    else "Overall confidence: ${(assessment.overallConfidence * 100).toInt()}% • Algorithm ${assessment.algorithmVersion}"
                },
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.labelSmall
            )
        }
    }
}

@Composable
private fun HealthCategoryCard(
    result: HealthCategoryResult,
    isPersian: Boolean,
    isBusy: Boolean,
    isRunningSensorTest: Boolean,
    onRunSensorTest: () -> Unit,
    onOpenDisplayTest: () -> Unit
) {
    val label = when (result.category) {
        HealthCategory.BATTERY -> if (isPersian) "باتری" else "Battery"
        HealthCategory.STORAGE -> if (isPersian) "فضای ذخیره‌سازی" else "Storage"
        HealthCategory.RAM -> "RAM"
        HealthCategory.THERMAL -> if (isPersian) "وضعیت حرارتی" else "Thermal"
        HealthCategory.SENSORS -> if (isPersian) "سنسورها" else "Sensors"
        HealthCategory.DISPLAY -> if (isPersian) "نمایشگر" else "Display"
    }
    val statusText = when (result.status) {
        HealthDataStatus.AVAILABLE -> if (isPersian) "قابل ارزیابی" else "Assessed"
        HealthDataStatus.UNKNOWN -> if (isPersian) "نامشخص" else "Unknown"
        HealthDataStatus.RESTRICTED -> if (isPersian) "محدودشده" else "Restricted"
        HealthDataStatus.UNSUPPORTED -> if (isPersian) "پشتیبانی نمی‌شود" else "Unsupported"
        HealthDataStatus.ERROR -> if (isPersian) "خطا" else "Error"
        HealthDataStatus.NOT_TESTED -> if (isPersian) "تست نشده" else "Not tested"
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(label, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Text(
                    result.score?.let { "$it/100" } ?: statusText,
                    color = if (result.score == null) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                    style = MaterialTheme.typography.labelMedium
                )
            }
            if (result.score != null) {
                LinearProgressIndicator(
                    progress = { result.score / 100f },
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
                Text(statusText, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
            }
            result.note?.let {
                Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            }
            when (result.category) {
                HealthCategory.SENSORS -> OutlinedButton(
                    onClick = onRunSensorTest,
                    enabled = !isBusy,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (isRunningSensorTest) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.size(8.dp))
                    }
                    Text(if (isRunningSensorTest) {
                        if (isPersian) "در حال آزمایش سنسورها…" else "Observing sensors…"
                    } else {
                        if (isPersian) "اجرای تست سنسورها" else "Run sensor test"
                    })
                }
                HealthCategory.DISPLAY -> OutlinedButton(
                    onClick = onOpenDisplayTest,
                    enabled = !isBusy,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (isPersian) "اجرای تست نمایشگر" else "Run display check")
                }
                else -> Unit
            }
        }
    }
}

@Composable
private fun EmptyHealthCard(isPersian: Boolean) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    ) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Icon(Icons.Default.Favorite, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text(if (isPersian) "آماده بررسی" else "Ready to assess", fontWeight = FontWeight.Bold)
            Text(
                if (isPersian) "برای دریافت نخستین ارزیابی، بررسی سلامت را شروع کن." else "Run your first assessment to see measured component status.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

@Composable
private fun HealthHistoryCard(
    saved: SavedHealthAssessment,
    isPersian: Boolean,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 15.dp, top = 12.dp, end = 6.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    saved.assessment.overallScore?.let { "$it/100" } ?: if (isPersian) "نامشخص" else "Unknown",
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    SimpleDateFormat("yyyy/MM/dd  HH:mm", Locale.getDefault())
                        .format(Date(saved.assessment.assessedAtEpochMs)),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.labelSmall
                )
                Text(
                    if (isPersian) "پوشش ${saved.assessment.coveragePercent}٪" else "${saved.assessment.coveragePercent}% coverage",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.labelSmall
                )
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, contentDescription = if (isPersian) "حذف بررسی" else "Delete assessment")
            }
        }
    }
}
