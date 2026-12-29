package com.sepehrirl.phonexray.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sepehrirl.phonexray.data.SpeedTestResult
import com.sepehrirl.phonexray.data.NetworkStabilityResult
import java.util.Locale

@Composable
fun NetworkHealthScreen(
    viewModel: NetworkHealthViewModel,
    isPersian: Boolean,
    modifier: Modifier = Modifier
) {
    val snapshot by viewModel.snapshot.collectAsStateWithLifecycle()
    val connectivityReport by viewModel.connectivityReport.collectAsStateWithLifecycle()
    val isChecking by viewModel.isChecking.collectAsStateWithLifecycle()
    val isSpeedTestRunning by viewModel.isSpeedTestRunning.collectAsStateWithLifecycle()
    val progress by viewModel.speedTestProgress.collectAsStateWithLifecycle()
    val result by viewModel.speedTestResult.collectAsStateWithLifecycle()
    val isStabilityTestRunning by viewModel.isStabilityTestRunning.collectAsStateWithLifecycle()
    val stabilityProgress by viewModel.stabilityProgress.collectAsStateWithLifecycle()
    val stabilityResult by viewModel.stabilityResult.collectAsStateWithLifecycle()
    val error by viewModel.error.collectAsStateWithLifecycle()
    var showSpeedTestPrivacy by remember { mutableStateOf(false) }
    var pendingTestMode by remember { mutableStateOf("speed") }
    var showTechnicalDetails by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(viewModel) {
        viewModel.refresh()
    }

    if (showSpeedTestPrivacy) {
        AlertDialog(
            onDismissRequest = { showSpeedTestPrivacy = false },
            title = { Text(if (isPersian) "اطلاع‌رسانی آزمایش شبکه" else "Network test privacy") },
            text = {
                Text(
                    if (isPersian) {
                        "برای آزمایش شبکه، درخواست‌هایی به سرویس فهرست سرورها و سرورهای عمومی LibreSpeed ارسال می‌شود. اپراتورهای مربوطه می‌توانند IP عمومی اتصال و حجم تبادل‌شده را مشاهده کنند و ممکن است طبق سیاست خودشان گزارش شبکه نگه دارند. PhoneXray نتیجه را به سرویس آمار یا AI ارسال نمی‌کند و نتیجه‌ها فقط در حافظه نشست فعلی برنامه می‌مانند. تست سرعت می‌تواند تا حدود ۱۹۲ مگابایت داده مصرف کند؛ تست پایداری داده بسیار کمی مصرف می‌کند."
                    } else {
                        "Network tests send requests to the LibreSpeed server directory and public test servers. Their operators can see your public IP address and the amount of data transferred, and may log connection details under their own policies. PhoneXray does not send results to telemetry or AI services; results stay only in the current app session. A speed test may use up to about 192 MB; the stability test uses very little data."
                    }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showSpeedTestPrivacy = false
                    if (pendingTestMode == "stability") viewModel.startStabilityTest()
                    else viewModel.startSpeedTest()
                }) { Text(if (isPersian) "متوجه شدم و شروع کن" else "Continue and start") }
            },
            dismissButton = {
                TextButton(onClick = { showSpeedTestPrivacy = false }) {
                    Text(if (isPersian) "انصراف" else "Cancel")
                }
            }
        )
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 116.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.linearGradient(
                            listOf(
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                                MaterialTheme.colorScheme.surfaceVariant
                            )
                        ),
                        RoundedCornerShape(26.dp)
                    )
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.Wifi, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(
                        if (isPersian) "سلامت شبکه" else "NETWORK HEALTH",
                        color = MaterialTheme.colorScheme.primary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.1.sp
                    )
                }
                Text(
                    if (isPersian) "وضعیت اتصال، کیفیت و سرعت اینترنت" else "Connection, quality and internet speed",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    if (isPersian) "اطلاعات زنده از Android به‌همراه تست واقعی دانلود و آپلود." else "Live Android network data with real download and upload measurements.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }

        item {
            ConnectionSummaryCard(
                connected = snapshot.connected,
                validated = snapshot.validated,
                captivePortal = snapshot.captivePortal,
                hasInternet = snapshot.hasInternetCapability,
                transport = transportLabel(snapshot.transport, isPersian),
                isPersian = isPersian,
                onRefresh = viewModel::refresh,
                refreshing = isChecking || isSpeedTestRunning || isStabilityTestRunning
            )
        }

        item {
            NetworkSectionCard(
                title = if (isPersian) "جزئیات Wi‑Fi و شبکه" else "Wi-Fi and network details",
                icon = Icons.Default.Dns
            ) {
                NetworkInfoRow(if (isPersian) "قدرت سیگنال Wi‑Fi" else "Wi-Fi signal", snapshot.wifiRssiDbm?.let { it.toString() + " dBm · " + wifiSignalLabel(it, isPersian) } ?: "—")
                OutlinedButton(onClick = { showTechnicalDetails = !showTechnicalDetails }, modifier = Modifier.fillMaxWidth()) {
                    Icon(if (showTechnicalDetails) Icons.Default.ExpandLess else Icons.Default.ExpandMore, contentDescription = null)
                    Spacer(Modifier.size(7.dp))
                    Text(if (showTechnicalDetails) { if (isPersian) "بستن جزئیات فنی" else "Hide technical details" } else { if (isPersian) "نمایش جزئیات فنی" else "Show technical details" })
                }
                AnimatedVisibility(visible = showTechnicalDetails) {
                    Column(modifier = Modifier.animateContentSize(), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                        NetworkInfoRow(if (isPersian) "تخمین دانلود سیستم" else "System downlink estimate", bandwidth(snapshot.downstreamEstimateKbps))
                        NetworkInfoRow(if (isPersian) "تخمین آپلود سیستم" else "System uplink estimate", bandwidth(snapshot.upstreamEstimateKbps))
                        NetworkInfoRow(if (isPersian) "شبکه هزینه‌دار" else "Metered network", yesNo(snapshot.metered, isPersian))
                        NetworkInfoRow(if (isPersian) "رومینگ" else "Roaming", yesNo(snapshot.roaming, isPersian))
                        NetworkInfoRow(if (isPersian) "VPN فعال" else "VPN active", yesNo(snapshot.vpnActive, isPersian))
                        NetworkInfoRow(if (isPersian) "پروکسی تنظیم‌شده" else "Proxy configured", yesNo(snapshot.proxyConfigured, isPersian))
                        NetworkInfoRow(if (isPersian) "سرعت لینک Wi‑Fi" else "Wi-Fi link rate", snapshot.wifiLinkSpeedMbps?.let { "$it Mbps" } ?: "—")
                        NetworkInfoRow(if (isPersian) "فرکانس Wi‑Fi" else "Wi-Fi frequency", snapshot.wifiFrequencyMhz?.let { "$it MHz" } ?: "—")
                        NetworkInfoRow(if (isPersian) "رابط شبکه" else "Network interface", snapshot.interfaceName ?: "—")
                        NetworkInfoRow(if (isPersian) "Private DNS" else "Private DNS", snapshot.privateDnsActive?.let { yesNo(it, isPersian) } ?: "—")
                        NetworkInfoRow(if (isPersian) "درگاه ورود شبکه" else "Captive portal", yesNo(snapshot.captivePortal, isPersian))
                        if (snapshot.dnsServers.isNotEmpty()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                    Text(if (isPersian) "سرورهای DNS" else "DNS servers", fontWeight = FontWeight.SemiBold)
                    snapshot.dnsServers.forEach { Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall) }
                }
                        if (snapshot.localAddresses.isNotEmpty()) {
                            Text(if (isPersian) "نشانی‌های محلی دستگاه" else "Device local addresses", fontWeight = FontWeight.SemiBold)
                            snapshot.localAddresses.forEach { Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall) }
                        }
                    }
                }
            }
        }

        item {
            NetworkSectionCard(
                title = if (isPersian) "آزمایش اینترنت و DNS" else "Internet and DNS checks",
                icon = Icons.Default.Dns
            ) {
                Text(
                    if (isPersian) "بررسی مستقل DNS و دسترسی HTTPS به دو مقصد عمومی؛ نتیجه هر مقصد جدا نمایش داده می‌شود." else "Independent DNS resolution and HTTPS reachability checks against two public endpoints.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall
                )
                Button(
                    onClick = viewModel::runConnectivityChecks,
                    enabled = !isChecking && !isSpeedTestRunning && !isStabilityTestRunning,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (isChecking) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                    else Icon(Icons.Default.Dns, contentDescription = null)
                    Spacer(Modifier.size(8.dp))
                    Text(if (isPersian) "بررسی اتصال و DNS" else "Check internet and DNS")
                }
                connectivityReport?.let { report ->
                    NetworkInfoRow(
                        if (isPersian) "DNS" else "DNS",
                        if (report.dnsResolved) (if (isPersian) "موفق" else "Resolved") + " · " + report.dnsLatencyMillis + " ms · " + report.resolvedAddressCount + " IP"
                        else if (isPersian) "ناموفق" else "Failed"
                    )
                    report.endpoints.forEach { endpoint ->
                        NetworkInfoRow(
                            endpoint.name,
                            if (endpoint.success) "HTTP " + endpoint.responseCode + " · " + endpoint.latencyMillis + " ms"
                            else if (isPersian) "در دسترس نیست" else "Unavailable"
                        )
                    }
                }
            }
        }

        item {
            NetworkSectionCard(
                title = if (isPersian) "آزمایش پایداری اتصال" else "Connection stability test",
                icon = Icons.Default.Wifi
            ) {
                Text(
                    if (isPersian) "۲۰ نمونه تأخیر با فاصله یک‌ثانیه‌ای از یک سرور نزدیک‌تر؛ مناسب برای بررسی نوسان و قطع‌ووصلی. مصرف داده بسیار کم است." else "Twenty one-second-spaced latency probes to a nearby test server, useful for spotting variation and intermittent failures. Data usage is very small.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { pendingTestMode = "stability"; showSpeedTestPrivacy = true },
                        enabled = !isStabilityTestRunning && !isSpeedTestRunning && !isChecking && snapshot.validated,
                        modifier = Modifier.weight(1f)
                    ) {
                        if (isStabilityTestRunning) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                        else Icon(Icons.Default.Wifi, contentDescription = null)
                        Spacer(Modifier.size(7.dp))
                        Text(if (isPersian) "شروع تست پایداری" else "Start stability test")
                    }
                    if (isStabilityTestRunning) {
                        OutlinedButton(onClick = viewModel::cancelStabilityTest) {
                            Text(if (isPersian) "توقف" else "Stop")
                        }
                    }
                }
                if (isStabilityTestRunning && stabilityProgress != null) {
                    Text(
                        (if (isPersian) "نمونه " else "Sample ") +
                            stabilityProgress!!.completedSamples + "/" + stabilityProgress!!.totalSamples +
                            " · " + (stabilityProgress!!.currentLatencyMillis?.let { String.format(Locale.US, "%.1f ms", it) } ?: "—"),
                        fontWeight = FontWeight.SemiBold
                    )
                    LinearProgressIndicator(
                        progress = stabilityProgress!!.fraction,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                stabilityResult?.let { StabilityResultCard(it, isPersian) }
            }
        }

        item {
            NetworkSectionCard(
                title = if (isPersian) "تست واقعی سرعت" else "Real speed test",
                icon = Icons.Default.Speed
            ) {
                Text(
                    if (isPersian) "سرور مناسب به‌صورت خودکار با کمترین تأخیر انتخاب می‌شود. تست شامل تأخیر HTTP، نوسان تأخیر، اتلاف درخواست‌های HTTP، دانلود و آپلود چنداتصالی است." else "The server is selected automatically by lowest measured latency. The test measures HTTP latency, jitter, HTTP probe loss, multi-stream download and upload.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { pendingTestMode = "speed"; showSpeedTestPrivacy = true },
                        enabled = !isSpeedTestRunning && !isStabilityTestRunning && snapshot.validated,
                        modifier = Modifier.weight(1f)
                    ) {
                        if (isSpeedTestRunning) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                        else Icon(Icons.Default.Speed, contentDescription = null)
                        Spacer(Modifier.size(7.dp))
                        Text(if (isPersian) "شروع تست سرعت" else "Start speed test")
                    }
                    if (isSpeedTestRunning) {
                        OutlinedButton(onClick = viewModel::cancelSpeedTest) {
                            Text(if (isPersian) "توقف" else "Stop")
                        }
                    }
                }
                if (isSpeedTestRunning && progress != null) {
                    Text(
                        speedStage(progress!!.stage, isPersian) + " · " + String.format(Locale.US, "%.1f", progress!!.currentMbps) + " Mbps",
                        fontWeight = FontWeight.SemiBold
                    )
                    LinearProgressIndicator(
                        progress = progress!!.fraction,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        (if (isPersian) "داده جابه‌جا‌شده: " else "Transferred: ") + formatBytes(progress!!.transferredBytes),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                result?.let { SpeedTestResultCard(it, isPersian) }
                error?.let {
                    Text(
                        (if (isPersian) "خطا: " else "Error: ") + it,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }

        item {
            Text(
                if (isPersian) "نکته دقت: سرعت نهایی به سرور انتخاب‌شده، شلوغی شبکه، Wi‑Fi، VPN و محدودیت‌های اپراتور وابسته است. تخمین Android جایگزین تست واقعی نیست؛ اگر سقف داده آزمایش پر شود، کنار نتیجه مشخص می‌شود." else "Accuracy note: results depend on the selected server, network load, Wi-Fi, VPN and carrier limits. Android bandwidth estimates are not measured speeds; data-capped results are explicitly marked.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }
    }
}


@Composable
private fun ConnectionSummaryCard(
    connected: Boolean,
    validated: Boolean,
    captivePortal: Boolean,
    hasInternet: Boolean,
    transport: String,
    isPersian: Boolean,
    onRefresh: () -> Unit,
    refreshing: Boolean
) {
    val healthy = connected && validated && !captivePortal
    Card(
        modifier = Modifier.phoneXrayMotion().fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (healthy) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(17.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = if (healthy) MaterialTheme.colorScheme.primary.copy(alpha = 0.13f) else MaterialTheme.colorScheme.error.copy(alpha = 0.10f)
            ) {
                Icon(
                    if (healthy) Icons.Default.CheckCircle else Icons.Default.Warning,
                    contentDescription = null,
                    tint = if (healthy) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(11.dp).size(25.dp)
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    when {
                        !connected -> if (isPersian) "اتصال برقرار نیست" else "Disconnected"
                        captivePortal -> if (isPersian) "نیازمند ورود به شبکه" else "Sign-in required"
                        validated -> if (isPersian) "اینترنت در دسترس است" else "Internet is available"
                        hasInternet -> if (isPersian) "اتصال برقرار؛ اینترنت تأیید نشده" else "Connected, not validated"
                        else -> if (isPersian) "شبکه قابلیت اینترنت ندارد" else "No internet capability"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    (if (isPersian) "اتصال از طریق " else "Connected via ") + transport,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall
                )
            }
            IconButton(onClick = onRefresh, enabled = !refreshing) {
                if (refreshing) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                else Icon(Icons.Default.Refresh, contentDescription = if (isPersian) "به‌روزرسانی" else "Refresh")
            }
        }
    }
}

@Composable
private fun StabilityResultCard(result: NetworkStabilityResult, isPersian: Boolean) {
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
    Text(if (isPersian) "نتیجه پایداری" else "Stability result", fontWeight = FontWeight.Bold)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        SpeedMetric(if (isPersian) "کمینه" else "Minimum", result.minimumLatencyMillis, Modifier.weight(1f), "ms")
        SpeedMetric(if (isPersian) "میانگین" else "Average", result.averageLatencyMillis, Modifier.weight(1f), "ms")
        SpeedMetric(if (isPersian) "بیشینه" else "Maximum", result.maximumLatencyMillis, Modifier.weight(1f), "ms")
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        SpeedMetric("Jitter", result.jitterMillis, Modifier.weight(1f), "ms")
        SpeedMetric(if (isPersian) "اتلاف درخواست" else "HTTP loss", result.requestLossPercent, Modifier.weight(1f), "%")
    }
    NetworkInfoRow(if (isPersian) "سرور" else "Server", result.serverName)
    NetworkInfoRow(
        if (isPersian) "پاسخ‌های موفق" else "Successful probes",
        result.successfulSamples.toString() + "/" + result.totalSamples
    )
    NetworkInfoRow(
        if (isPersian) "مدت آزمایش" else "Test duration",
        String.format(Locale.US, "%.1f s", result.durationMillis / 1_000.0)
    )
}

@Composable
private fun SpeedTestResultCard(result: SpeedTestResult, isPersian: Boolean) {
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
    Text(if (isPersian) "نتیجه تست" else "Test result", fontWeight = FontWeight.Bold)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        SpeedMetric(if (isPersian) "دانلود" else "Download", result.downloadMbps, Modifier.weight(1f))
        SpeedMetric(if (isPersian) "آپلود" else "Upload", result.uploadMbps, Modifier.weight(1f))
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        SpeedMetric("HTTP Ping", result.pingMillis, Modifier.weight(1f), "ms")
        SpeedMetric("Jitter", result.jitterMillis, Modifier.weight(1f), "ms")
        SpeedMetric(if (isPersian) "اتلاف درخواست" else "HTTP loss", result.packetLossPercent, Modifier.weight(1f), "%")
    }
    NetworkInfoRow(if (isPersian) "سرور تست" else "Test server", result.serverName)
    NetworkInfoRow(if (isPersian) "میزبان" else "Host", result.serverHost)
    result.serverSponsor?.let { NetworkInfoRow(if (isPersian) "ارائه‌دهنده سرور" else "Server sponsor", it) }
    NetworkInfoRow(if (isPersian) "مدت تست" else "Test duration", String.format(Locale.US, "%.1f s", result.durationMillis / 1_000.0))
    NetworkInfoRow(if (isPersian) "حجم داده تست" else "Test data", formatBytes(result.transferredBytes))
    if (result.downloadDataLimitReached || result.uploadDataLimitReached) {
        Text(
            if (isPersian) "سقف حجم آزمایش پر شد؛ نتیجه این بخش ممکن است در اتصال‌های بسیار سریع کوتاه‌تر از نمونه کامل باشد." else "The test data cap was reached; this segment may be shorter than a full sample on very fast connections.",
            color = MaterialTheme.colorScheme.tertiary,
            style = MaterialTheme.typography.bodySmall
        )
    }
}

@Composable
private fun SpeedMetric(label: String, value: Double, modifier: Modifier = Modifier, unit: String = "Mbps") {
    Column(
        modifier = modifier
            .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(15.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
        Text(String.format(Locale.US, "%.1f", value), fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
        Text(unit, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun NetworkSectionCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = Modifier.phoneXrayMotion().fillMaxWidth().animateContentSize(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                    Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(8.dp).size(20.dp))
                }
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
            content()
        }
    }
}

@Composable
private fun NetworkInfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
        Text(value, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
    }
}

private fun transportLabel(value: String, isPersian: Boolean): String = when (value) {
    "Wi-Fi" -> "Wi-Fi"
    "Mobile" -> if (isPersian) "اینترنت همراه" else "Mobile data"
    "Ethernet" -> if (isPersian) "اترنت" else "Ethernet"
    "VPN" -> "VPN"
    "Bluetooth" -> if (isPersian) "بلوتوث" else "Bluetooth"
    "None" -> if (isPersian) "قطع" else "Disconnected"
    else -> if (isPersian) "سایر" else "Other"
}

private fun yesNo(value: Boolean, isPersian: Boolean) =
    if (value) (if (isPersian) "بله" else "Yes") else (if (isPersian) "خیر" else "No")

private fun bandwidth(kbps: Int?): String =
    kbps?.let { if (it >= 1_000) String.format(Locale.US, "%.1f Mbps", it / 1_000.0) else "$it Kbps" } ?: "—"

private fun wifiSignalLabel(rssi: Int, isPersian: Boolean): String = when {
    rssi >= -50 -> if (isPersian) "عالی" else "Excellent"
    rssi >= -60 -> if (isPersian) "خیلی خوب" else "Very good"
    rssi >= -67 -> if (isPersian) "خوب" else "Good"
    rssi >= -70 -> if (isPersian) "متوسط" else "Fair"
    else -> if (isPersian) "ضعیف" else "Weak"
}

private fun speedStage(stage: String, isPersian: Boolean): String = when (stage) {
    "server" -> if (isPersian) "انتخاب سرور" else "Selecting server"
    "ping" -> "Ping"
    "download" -> if (isPersian) "اندازه‌گیری دانلود" else "Measuring download"
    "upload" -> if (isPersian) "اندازه‌گیری آپلود" else "Measuring upload"
    else -> if (isPersian) "تکمیل شد" else "Completed"
}

private fun formatBytes(bytes: Long): String {
    val mb = bytes / 1024.0 / 1024.0
    return if (mb >= 1024.0) String.format(Locale.US, "%.2f GB", mb / 1024.0)
    else String.format(Locale.US, "%.1f MB", mb)
}
