package com.sepehrirl.phonexray.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddComment
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsStateWithLifecycle
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sepehrirl.phonexray.ai.AiChatMessage
import com.sepehrirl.phonexray.ai.AiServiceStatus
import com.sepehrirl.phonexray.ai.PhoneXrayAiViewModel

@Composable
fun PhoneXrayAiScreen(
    viewModel: PhoneXrayAiViewModel,
    isPersian: Boolean,
    diagnosticsContext: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    autoAnalyzeHealthReport: Boolean = false,
    healthReportContext: String = "",
    onHealthAnalysisHandled: () -> Unit = {}
) {
    val status by viewModel.status.collectAsStateWithLifecycle()
    val messages by viewModel.messages.collectAsStateWithLifecycle()
    val error by viewModel.error.collectAsStateWithLifecycle()
    val includeDiagnostics by viewModel.includeDiagnostics.collectAsStateWithLifecycle()
    val hasSeenIntro by viewModel.hasSeenIntro.collectAsStateWithLifecycle()
    val hasSeenPrivacyNotice by viewModel.hasSeenPrivacyNotice.collectAsStateWithLifecycle()
    val needsDeviceConsent by viewModel.needsDeviceConsent.collectAsStateWithLifecycle()
    var showPrivacyNotice by rememberSaveable { mutableStateOf(!hasSeenPrivacyNotice) }
    var draft by rememberSaveable { mutableStateOf("") }
    var waitingForHealthSharing by rememberSaveable { mutableStateOf(false) }
    var showContextDetails by rememberSaveable { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val showJumpToLatest by remember {
        derivedStateOf {
            val info = listState.layoutInfo
            val last = info.visibleItemsInfo.lastOrNull()?.index ?: -1
            info.totalItemsCount > 0 && last >= 0 && info.totalItemsCount - 1 - last > 2
        }
    }
    val clipboard = LocalClipboardManager.current
    val fa = isPersian

    LaunchedEffect(Unit) {
        if (showPrivacyNotice) viewModel.markPrivacyNoticeSeen()
    }

    LaunchedEffect(
        autoAnalyzeHealthReport,
        waitingForHealthSharing,
        needsDeviceConsent,
        includeDiagnostics,
        status
    ) {
        if (
            shouldRequestHealthSharingForAnalysis(
                requestPending = autoAnalyzeHealthReport,
                waitingForSharing = waitingForHealthSharing,
                consentDialogVisible = needsDeviceConsent,
                diagnosticsEnabled = includeDiagnostics
            )
        ) {
            waitingForHealthSharing = true
            onHealthAnalysisHandled()
            return@LaunchedEffect
        }

        if (
            shouldAutoSubmitHealthAnalysis(
                requestPending = autoAnalyzeHealthReport,
                waitingForSharing = waitingForHealthSharing,
                consentDialogVisible = needsDeviceConsent,
                diagnosticsEnabled = includeDiagnostics,
                aiReady = status == AiServiceStatus.READY
            )
        ) {
            if (viewModel.send(healthAnalysisPrompt(fa), listOf(diagnosticsContext, healthReportContext).filter { it.isNotBlank() }.joinToString("\n\n"))) {
                viewModel.markIntroSeen()
                showPrivacyNotice = false
                waitingForHealthSharing = false
                onHealthAnalysisHandled()
            }
        }
    }

    val statusLabel = when (status) {
        AiServiceStatus.CHECKING -> if (fa) "در حال بررسی" else "Checking"
        AiServiceStatus.OFFLINE -> if (fa) "بدون اینترنت" else "Offline"
        AiServiceStatus.SERVICE_UNAVAILABLE -> if (fa) "سرور در دسترس نیست" else "Service unavailable"
        AiServiceStatus.READY -> if (fa) "آماده پاسخ‌گویی" else "Ready"
        AiServiceStatus.SENDING -> if (fa) "در حال پاسخ…" else "Replying…"
        AiServiceStatus.ERROR -> if (fa) "خطا در ارسال" else "Request error"
    }
    val statusColor = when (status) {
        AiServiceStatus.READY -> MaterialTheme.colorScheme.primary
        AiServiceStatus.CHECKING, AiServiceStatus.SENDING -> MaterialTheme.colorScheme.tertiary
        else -> MaterialTheme.colorScheme.error
    }
    val prompts = if (fa) listOf(
        "گوشی من را کامل بررسی کن",
        "چرا باتری زود خالی می‌شود؟",
        "علت کندی و داغی گوشی چیست؟",
        "وضعیت وای‌فای و شبکه را تحلیل کن"
    ) else listOf(
        "Analyze my device",
        "Why does my battery drain quickly?",
        "Why is my phone slow or hot?",
        "Analyze Wi-Fi and network status"
    )

    LaunchedEffect(messages.size, status) {
        if (messages.isNotEmpty()) {
            val layoutInfo = listState.layoutInfo
            val lastVisibleIndex = layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1
            if (shouldAutoScrollToLatest(lastVisibleIndex, layoutInfo.totalItemsCount)) {
                val lastIndex = messages.size - 1 + if (status == AiServiceStatus.SENDING) 1 else 0
                listState.animateScrollToItem(lastIndex)
            }
        }
    }

    if (needsDeviceConsent) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { viewModel.resolveDeviceConsent(false) },
            title = { Text(if (fa) "فعال‌سازی پیش‌فرض ارسال خلاصه دستگاه؟" else "Enable device summary by default?") },
            text = {
                Text(
                    if (fa) "با فعال‌سازی، خلاصه‌ای از اطلاعات فنی‌ای که PhoneXray از Android جمع‌آوری کرده همراه هر پیام ارسال می‌شود: سازنده و مدل، نسخه اندروید، پردازنده، RAM و حافظه، باتری و دما، نمایشگر، قابلیت‌های سخت‌افزاری، دوربین، شبکه و حسگرهای شناسایی‌شده؛ البته فقط هرجا دستگاه مقدار را ارائه کند. مقادیر ناموجود حدس زده نمی‌شوند. شناسه‌های یکتای ساخت، مخاطبین، پیامک‌ها، تماس‌ها، مکان، برنامه‌های نصب‌شده و فایل‌های خصوصی ارسال نمی‌شوند. تحلیل گزارش سلامت نیز فقط با انتخاب خودت، امتیازها و وضعیت‌های همان گزارش را اضافه می‌کند. هر زمان بخواهی می‌توانی اشتراک‌گذاری را خاموش کنی."
                    else "When enabled, each message includes a compact summary of technical data PhoneXray has collected from Android: manufacturer and model, Android version, processor, RAM and storage, battery and temperature, display, hardware capabilities, cameras, network, and detected sensors where the device exposes them. Unavailable values are never guessed. Unique build identifiers, contacts, SMS, calls, location, installed apps, and private files are not sent. A Health report is included only when you explicitly choose its analysis. You can turn sharing off at any time.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                TextButton(onClick = { viewModel.resolveDeviceConsent(true) }) {
                    Text(if (fa) "فعال‌سازی پیش‌فرض" else "Enable by default")
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.resolveDeviceConsent(false) }) {
                    Text(if (fa) "ادامه بدون ارسال" else "Continue without sharing")
                }
            }
        )
    }

    Column(
        modifier = modifier.fillMaxSize()
            .imePadding()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Compact in-screen toolbar. The app-level bars are hidden while this screen is active.
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Default.ArrowBack, contentDescription = if (fa) "بازگشت" else "Back")
            }
            Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                Icon(
                    Icons.Default.AutoAwesome,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(9.dp).size(22.dp)
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text("PhoneXray AI", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    when (status) {
                        AiServiceStatus.CHECKING, AiServiceStatus.SENDING ->
                            CircularProgressIndicator(Modifier.size(10.dp), strokeWidth = 1.5.dp)
                        AiServiceStatus.READY ->
                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = statusColor, modifier = Modifier.size(11.dp))
                        AiServiceStatus.OFFLINE ->
                            Icon(Icons.Default.WifiOff, contentDescription = null, tint = statusColor, modifier = Modifier.size(11.dp))
                        else ->
                            Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = statusColor, modifier = Modifier.size(11.dp))
                    }
                    Text(statusLabel, color = statusColor, fontSize = 10.sp, maxLines = 1)
                }
            }
            IconButton(onClick = viewModel::refreshStatus, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Default.Refresh, contentDescription = if (fa) "بررسی اتصال" else "Refresh connection")
            }
            IconButton(onClick = viewModel::clearConversation, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Default.AddComment, contentDescription = if (fa) "گفت‌وگوی جدید" else "New chat")
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = includeDiagnostics,
                onClick = { viewModel.setIncludeDiagnostics(!includeDiagnostics) },
                label = {
                    Text(
                        if (fa) "اطلاعات دستگاه" else "Device context",
                        fontSize = 11.sp
                    )
                }
            )
            Text(
                if (fa) {
                    if (includeDiagnostics && diagnosticsContext.isNotBlank()) "خلاصه فنی فعلی همراه هر پیام ارسال می‌شود"
                    else if (includeDiagnostics) "در حال آماده‌سازی اطلاعات دستگاه…"
                    else "اشتراک‌گذاری خاموش است؛ اطلاعات دستگاه ارسال نمی‌شود"
                } else {
                    if (includeDiagnostics && diagnosticsContext.isNotBlank()) "Current device snapshot is attached to every message"
                    else if (includeDiagnostics) "Preparing device diagnostics…"
                    else "Sharing is off; device data is not attached"
                },
                modifier = Modifier.weight(1f),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 10.sp,
                lineHeight = 14.sp
            )
        }

        if (showPrivacyNotice) Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.secondaryContainer
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    if (fa) "اطلاع‌رسانی حریم خصوصی دستیار هوشمند" else "AI privacy notice",
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
                Text(
                    if (fa) "پیام‌ها برای تولید پاسخ به سرور PhoneXray روی Cloudflare فرستاده می‌شوند. اگر اشتراک‌گذاری دستگاه روشن باشد، خلاصه فنی فعلی گوشی هم همراه هر پیام ارسال می‌شود. IP درخواست فقط به‌صورت موقت در حافظه Worker برای محدودسازی درخواست‌ها استفاده می‌شود و در پایگاه داده برنامه ذخیره نمی‌شود."
                    else "Messages are sent to the PhoneXray Cloudflare Worker to generate replies. If device sharing is enabled, the current technical device summary is sent with each message. The request IP is used temporarily in Worker memory for rate limiting and is not stored in the app database.",
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    fontSize = 14.sp,
                    lineHeight = 20.sp
                )
                Text(
                    if (fa) "پس از تأیید اولیه، این گزینه به‌طور پیش‌فرض روشن می‌ماند و خلاصه محدود مشخصات فنی همراه پیام‌ها ارسال می‌شود. هر زمان بخواهی می‌توانی خاموشش کنی؛ گفت‌وگو بدون آن هم کار می‌کند."
                    else "After your first approval, this option stays on by default and sends a limited technical summary with messages. You can turn it off at any time; chat works without it.",
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    fontSize = 14.sp,
                    lineHeight = 20.sp
                )
            }
        }

        if (waitingForHealthSharing && !includeDiagnostics && !needsDeviceConsent) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(15.dp),
                color = MaterialTheme.colorScheme.tertiaryContainer
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        if (fa) "برای تحلیل گزارش سلامت، اشتراک‌گذاری داده‌های تشخیصی لازم است."
                        else "Diagnostic sharing is required to analyze the health report.",
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                        style = MaterialTheme.typography.bodySmall
                    )
                    TextButton(
                        onClick = { viewModel.setIncludeDiagnostics(true) },
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp)
                    ) {
                        Text(if (fa) "تأیید و تحلیل گزارش" else "Allow and analyze report")
                    }
                }
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(top = 4.dp, bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (messages.isEmpty()) {
                if (!hasSeenIntro) {
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 3.dp),
                            shape = RoundedCornerShape(22.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(17.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(13.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.primary
                                ) {
                                    Icon(
                                        Icons.Default.AutoAwesome,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.padding(12.dp).size(25.dp)
                                    )
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        if (fa) "سلام! من دستیار PhoneXray هستم." else "Hi! I'm PhoneXray's assistant.",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Text(
                                        if (fa) {
                                            if (includeDiagnostics && diagnosticsContext.isNotBlank()) "خلاصه فعلی گوشی را دارم و می‌توانم بر اساس داده‌های واقعی راهنمایی‌ات کنم."
                                            else "درباره گوشی، اندروید و ابزارهای PhoneXray کمکت می‌کنم."
                                        } else {
                                            if (includeDiagnostics && diagnosticsContext.isNotBlank()) "I have the current device snapshot and can use its reported readings."
                                            else "I can help with your phone, Android, and PhoneXray tools."
                                        },
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.82f),
                                        style = MaterialTheme.typography.bodySmall,
                                        lineHeight = 18.sp
                                    )
                                }
                            }
                        }
                    }
                }
                item {
                    Text(
                        if (fa) "سؤال‌های پیشنهادی" else "Suggested questions",
                        color = MaterialTheme.colorScheme.primary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(top = 5.dp)
                    )
                }
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(7.dp), contentPadding = PaddingValues(vertical = 2.dp)) {
                        items(prompts) { prompt ->
                            Surface(
                                onClick = { draft = prompt },
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Text(
                                    prompt,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            } else {
                items(messages, key = { it.id }) { message ->
                    AiMessageBubble(
                        message = message,
                        isPersian = fa,
                        onCopy = { clipboard.setText(AnnotatedString(message.content)) }
                    )
                }
                if (status == AiServiceStatus.SENDING) {
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(Modifier.size(13.dp), strokeWidth = 1.8.dp)
                            Text(if (fa) "در حال آماده‌کردن پاسخ…" else "Preparing reply…", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
                        }
                    }
                }
            }
        }

        if (error != null) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.errorContainer,
                shape = RoundedCornerShape(13.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        aiErrorMessage(error.orEmpty(), fa),
                        modifier = Modifier.weight(1f),
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        fontSize = 14.sp
                    )
                    if (error != "out_of_scope" && messages.lastOrNull()?.role == "user" && status != AiServiceStatus.SENDING) {
                        TextButton(onClick = { viewModel.retryLast(if (includeDiagnostics) diagnosticsContext else null) }) {
                            Text(if (fa) "تلاش دوباره" else "Retry")
                        }
                    }
                }
            }
        }

        androidx.compose.runtime.CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                FilledIconButton(
                    onClick = {
                        if (draft.isNotBlank() && status != AiServiceStatus.SENDING) {
                            if (viewModel.send(draft, if (includeDiagnostics) diagnosticsContext else null)) { viewModel.markIntroSeen(); showPrivacyNotice = false; draft = "" }
                        }
                    },
                    enabled = draft.isNotBlank() && status != AiServiceStatus.SENDING,
                    modifier = Modifier.size(50.dp),
                    shape = RoundedCornerShape(17.dp)
                ) {
                    Icon(Icons.Default.Send, contentDescription = if (fa) "ارسال پیام" else "Send")
                }
                OutlinedTextField(
                    value = draft,
                    onValueChange = { if (it.length <= 4_000) draft = it },
                    modifier = Modifier.weight(1f),
                    placeholder = { Text(if (fa) "درباره گوشی یا اندروید بپرس…" else "Ask about your phone or Android…", fontSize = 12.sp) },
                    shape = RoundedCornerShape(18.dp),
                    maxLines = 4,
                    textStyle = androidx.compose.ui.text.TextStyle(
                        textAlign = if (fa) TextAlign.Right else TextAlign.Left,
                        fontSize = 13.sp,
                        lineHeight = 19.sp
                    ),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = {
                        if (draft.isNotBlank() && status != AiServiceStatus.SENDING) {
                            if (viewModel.send(draft, if (includeDiagnostics) diagnosticsContext else null)) { viewModel.markIntroSeen(); showPrivacyNotice = false; draft = "" }
                        }
                    })
                )
            }
        }
    }
}

internal fun shouldAutoScrollToLatest(
    lastVisibleItemIndex: Int,
    totalItemsCount: Int,
    threshold: Int = 2
): Boolean = totalItemsCount <= 0 ||
    (lastVisibleItemIndex >= 0 && totalItemsCount - 1 - lastVisibleItemIndex <= threshold)

@Composable
private fun AiMessageBubble(message: AiChatMessage, isPersian: Boolean, onCopy: () -> Unit) {
    val user = message.role == "user"
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (user) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            color = if (user) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
            shape = RoundedCornerShape(if (user) 18.dp else 18.dp),
            modifier = Modifier.fillMaxWidth(0.92f).widthIn(max = 560.dp)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        if (user) (if (isPersian) "شما" else "You") else "PhoneXray AI",
                        modifier = Modifier.weight(1f),
                        color = if (user) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.primary,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold
                    )
                    if (!user) {
                        IconButton(onClick = onCopy, modifier = Modifier.size(27.dp)) {
                            Icon(Icons.Default.ContentCopy, contentDescription = if (isPersian) "کپی پاسخ" else "Copy reply", modifier = Modifier.size(14.dp))
                        }
                    }
                }
                Text(
                    formatAiMessage(message.content),
                    color = if (user) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )
            }
        }
    }
}

internal fun aiErrorMessage(code: String, fa: Boolean): String = when (code) {
    "out_of_scope" -> if (fa) "من فقط درباره PhoneXray، گوشی‌ها و اندروید کمک می‌کنم. یک سؤال مرتبط بپرس." else "I can only help with PhoneXray, phones, and Android. Ask a related question."
    "rate_limited" -> if (fa) "درخواست‌های زیادی ارسال شده؛ کمی بعد دوباره امتحان کن." else "Too many requests. Try again shortly."
    "message_too_long" -> if (fa) "پیامت بیش از حد طولانی است." else "Your message is too long."
    "empty_message" -> if (fa) "اول یک پیام بنویس." else "Write a message first."
    "offline" -> if (fa) "اتصال اینترنت برقرار نیست. اینترنت را بررسی کن." else "No internet connection. Check your network."
    "ai_not_configured" -> if (fa) "سرویس هوش مصنوعی روی سرور پیکربندی نشده است." else "AI is not configured on the server."
    "ai_unavailable" -> if (fa) "مدل هوش مصنوعی موقتاً پاسخ‌گو نیست. کمی بعد تلاش کن." else "The AI model is temporarily unavailable. Try again shortly."
    "empty_model_response" -> if (fa) "مدل پاسخ خالی برگرداند. دوباره امتحان کن." else "The model returned an empty reply. Try again."
    "network_error" -> if (fa) "ارتباط با سرور قطع شد. اینترنت را بررسی و دوباره ارسال کن." else "Connection to the server failed. Check your network and retry."
    "timeout" -> if (fa) "پاسخ‌گویی سرور بیش از حد طول کشید. دوباره تلاش کن." else "The server took too long to reply. Please retry."
    "invalid_response" -> if (fa) "پاسخ سرور قابل‌خواندن نبود. لطفاً دوباره تلاش کن." else "The server response could not be read. Please retry."
    "request_too_large", "invalid_request" -> if (fa) "درخواست معتبر نیست یا بیش از حد بزرگ است." else "The request is invalid or too large."
    else -> if (fa) "ارسال پیام انجام نشد. کمی بعد دوباره تلاش کن." else "Message could not be sent. Please try again later."
}
