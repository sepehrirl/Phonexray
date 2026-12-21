package com.sepehrirl.phonexray.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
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
import kotlinx.coroutines.launch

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
    val scope = rememberCoroutineScope()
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
            if (viewModel.send(healthAnalysisPrompt(fa), listOf(healthReportContext, diagnosticsContext).filter { it.isNotBlank() }.joinToString("\n\n"))) {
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
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.62f)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                IconButton(onClick = onBack, modifier = Modifier.size(44.dp)) {
                    Icon(Icons.Default.ArrowBack, contentDescription = if (fa) "بازگشت" else "Back")
                }
                Surface(shape = RoundedCornerShape(15.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                    Icon(
                        Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(10.dp).size(23.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("PhoneXray AI", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Surface(shape = CircleShape, color = statusColor, modifier = Modifier.size(7.dp)) {}
                        AnimatedContent(targetState = status, label = "assistant-status") { target ->
                            Text(
                                when (target) {
                                    AiServiceStatus.CHECKING -> if (fa) "در حال اتصال" else "Connecting"
                                    AiServiceStatus.OFFLINE -> if (fa) "آفلاین" else "Offline"
                                    AiServiceStatus.SERVICE_UNAVAILABLE -> if (fa) "سرویس در دسترس نیست" else "Unavailable"
                                    AiServiceStatus.READY -> if (fa) "آماده گفت‌وگو" else "Ready to chat"
                                    AiServiceStatus.SENDING -> if (fa) "در حال فکر کردن…" else "Thinking…"
                                    AiServiceStatus.ERROR -> if (fa) "نیازمند بررسی" else "Needs attention"
                                },
                                color = statusColor,
                                fontSize = 10.sp,
                                maxLines = 1
                            )
                        }
                    }
                }
                IconButton(onClick = viewModel::refreshStatus, modifier = Modifier.size(42.dp)) {
                    Icon(Icons.Default.Refresh, contentDescription = if (fa) "بررسی اتصال" else "Refresh connection")
                }
                IconButton(onClick = viewModel::clearConversation, modifier = Modifier.size(42.dp)) {
                    Icon(Icons.Default.AddComment, contentDescription = if (fa) "گفت‌وگوی جدید" else "New chat")
                }
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth().animateContentSize(),
            shape = RoundedCornerShape(19.dp),
            color = if (includeDiagnostics) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.78f)
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.68f)
        ) {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(
                        Icons.Default.Devices,
                        contentDescription = null,
                        tint = if (includeDiagnostics) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(19.dp)
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(if (fa) "هوش دستگاه" else "Device intelligence", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Text(
                            if (fa) {
                                if (includeDiagnostics && diagnosticsContext.isNotBlank()) "خلاصه فنی آماده است و همراه پیام ارسال می‌شود"
                                else if (includeDiagnostics) "در حال آماده‌سازی خلاصه فنی…"
                                else "اشتراک‌گذاری اطلاعات دستگاه خاموش است"
                            } else {
                                if (includeDiagnostics && diagnosticsContext.isNotBlank()) "Device snapshot ready and attached to messages"
                                else if (includeDiagnostics) "Preparing device snapshot…"
                                else "Device context sharing is off"
                            },
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            lineHeight = 14.sp
                        )
                    }
                    FilterChip(
                        selected = includeDiagnostics,
                        onClick = { viewModel.setIncludeDiagnostics(!includeDiagnostics) },
                        label = { Text(if (fa) "ارسال" else "Share", fontSize = 10.sp) }
                    )
                    IconButton(onClick = { showContextDetails = !showContextDetails }, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Default.ExpandMore, contentDescription = if (fa) "جزئیات اطلاعات" else "Context details")
                    }
                }
                AnimatedVisibility(
                    visible = showContextDetails,
                    enter = fadeIn(tween(160)) + slideInVertically(tween(180)) { -it / 3 },
                    exit = fadeOut(tween(120)) + slideOutVertically(tween(140)) { -it / 3 }
                ) {
                    Text(
                        if (fa) "فقط مقادیر فنی‌ای که خود PhoneXray از Android دریافت کرده ارسال می‌شوند؛ اطلاعات شخصی و شناسه‌های یکتای ساخت دستگاه ارسال نمی‌شوند. خلاصه و تاریخچه گفتگو به‌صورت خودکار محدود می‌شوند تا درخواست بیش از حد بزرگ نشود."
                        else "Only technical readings collected by PhoneXray from Android are shared. Personal data and unique build identifiers are excluded. The device snapshot and conversation history are automatically bounded to prevent oversized requests.",
                        modifier = Modifier.padding(top = 8.dp, start = 27.dp, end = 4.dp),
                        fontSize = 10.sp,
                        lineHeight = 15.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = showPrivacyNotice,
            enter = fadeIn(tween(180)) + slideInVertically(tween(220)) { -it / 4 },
            exit = fadeOut(tween(140)) + slideOutVertically(tween(160)) { -it / 4 }
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.secondaryContainer
            ) {
                Column(modifier = Modifier.padding(13.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(if (fa) "حریم خصوصی دستیار" else "Assistant privacy", color = MaterialTheme.colorScheme.onSecondaryContainer, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Text(
                        if (fa) "پیام‌ها برای پاسخ‌گویی به Worker ابری PhoneXray فرستاده می‌شوند. در صورت روشن بودن اشتراک‌گذاری، خلاصه محدود و فنی گوشی نیز همراه درخواست می‌رود. این داده‌ها برای ساخت پاسخ استفاده می‌شوند و در پایگاه داده گفت‌وگو ذخیره نمی‌شوند."
                        else "Messages are sent to the PhoneXray Cloudflare Worker. When sharing is enabled, a bounded technical device summary is included. These facts are used to generate the reply and are not stored in a conversation database.",
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        fontSize = 11.sp,
                        lineHeight = 16.sp
                    )
                }
            }
        }

        if (waitingForHealthSharing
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

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = 5.dp, bottom = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (messages.isEmpty()) {
                    item {
                        AiWelcomeHero(
                            isPersian = fa,
                            hasDeviceContext = includeDiagnostics && diagnosticsContext.isNotBlank(),
                            onAnalyze = {
                                draft = if (fa) "گوشی من را بر اساس اطلاعات واقعی PhoneXray کامل بررسی کن و نکات مهم را بگو."
                                else "Analyze my phone using the current PhoneXray device snapshot and highlight important findings."
                            }
                        )
                    }
                    item {
                        Text(
                            if (fa) "از کجا شروع کنیم؟" else "Explore your device",
                            color = MaterialTheme.colorScheme.onSurface,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            prompts.chunked(2).forEachIndexed { index, pair ->
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    pair.forEachIndexed { itemIndex, prompt ->
                                        val icon = when ((index * 2) + itemIndex) {
                                            0 -> Icons.Default.Devices
                                            1 -> Icons.Default.BatteryChargingFull
                                            2 -> Icons.Default.Speed
                                            else -> Icons.Default.Wifi
                                        }
                                        Surface(
                                            modifier = Modifier.weight(1f).clickable { draft = prompt },
                                            shape = RoundedCornerShape(17.dp),
                                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.76f),
                                            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.42f))
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 13.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(19.dp))
                                                Text(prompt, fontSize = 11.sp, lineHeight = 15.sp, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
                                            }
                                        }
                                    }
                                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                    item {
                        Text(
                            if (fa) "پاسخ‌ها بر اساس گزارش واقعی دستگاه و اطلاعاتی هستند که اجازه اشتراک‌گذاری‌شان را داده‌ای."
                            else "Answers are grounded in device readings you have chosen to share.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 10.sp,
                            lineHeight = 15.sp,
                            modifier = Modifier.padding(top = 2.dp, bottom = 4.dp)
                        )
                    }
                } else {
                    items(messages, key = { it.id }) { message ->
                        AnimatedVisibility(
                            visible = true,
                            enter = fadeIn(tween(190)) + slideInVertically(tween(220)) { it / 7 },
                            exit = fadeOut(tween(120)) + scaleOut(tween(120), targetScale = 0.98f)
                        ) {
                            AiMessageBubble(
                                message = message,
                                isPersian = fa,
                                onCopy = { clipboard.setText(AnnotatedString(message.content)) },
                                onEdit = { if (message.role == "user") draft = message.content }
                            )
                        }
                    }
                    if (status == AiServiceStatus.SENDING) item { AiTypingIndicator(isPersian = fa) }
                }
            }
            AnimatedVisibility(
                visible = showJumpToLatest && messages.isNotEmpty(),
                modifier = Modifier.align(Alignment.BottomEnd).padding(10.dp),
                enter = fadeIn(tween(160)) + scaleIn(tween(180)),
                exit = fadeOut(tween(120)) + scaleOut(tween(120))
            ) {
                FilledIconButton(
                    onClick = {
                        val lastIndex = (listState.layoutInfo.totalItemsCount - 1).coerceAtLeast(0)
                        scope.launch { listState.animateScrollToItem(lastIndex) }
                    },
                    modifier = Modifier.size(44.dp)
                ) {
                    Icon(Icons.Default.ExpandMore, contentDescription = if (fa) "رفتن به آخر گفتگو" else "Jump to latest")
                }
            }
        }

        AnimatedVisibility(
            visible = error != null,
            enter = fadeIn(tween(160)) + slideInVertically(tween(180)) { it / 3 },
            exit = fadeOut(tween(120)) + slideOutVertically(tween(140)) { it / 3 }
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.errorContainer,
                shape = RoundedCornerShape(16.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = MaterialTheme.colorScheme.onErrorContainer)
                    Text(
                        aiErrorMessage(error.orEmpty(), fa),
                        modifier = Modifier.weight(1f),
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        fontSize = 11.sp,
                        lineHeight = 15.sp
                    )
                    if (error != "out_of_scope" && messages.lastOrNull()?.role == "user" && status != AiServiceStatus.SENDING) {
                        TextButton(onClick = { viewModel.retryLast(if (includeDiagnostics) diagnosticsContext else null) }) {
                            Text(if (fa) "تلاش دوباره" else "Retry")
                        }
                    }
                }
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(25.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.82f),
            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
        ) {
            Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp))
                    Text(
                        if (fa) "پرسش از PhoneXray AI" else "Message PhoneXray AI",
                        modifier = Modifier.weight(1f).padding(start = 5.dp),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text("${draft.length}/4000", fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        val sendScale by animateFloatAsState(
                            targetValue = if (draft.isNotBlank() && status != AiServiceStatus.SENDING) 1f else 0.92f,
                            animationSpec = spring(dampingRatio = 0.62f, stiffness = 420f),
                            label = "send-button-scale"
                        )
                        FilledIconButton(
                            onClick = {
                                if (draft.isNotBlank() && status != AiServiceStatus.SENDING) {
                                    if (viewModel.send(draft, if (includeDiagnostics) diagnosticsContext else null)) {
                                        viewModel.markIntroSeen()
                                        showPrivacyNotice = false
                                        draft = ""
                                    }
                                }
                            },
                            enabled = draft.isNotBlank() && status != AiServiceStatus.SENDING,
                            modifier = Modifier.size(50.dp).graphicsLayer { scaleX = sendScale; scaleY = sendScale },
                            shape = RoundedCornerShape(18.dp)
                        ) {
                            AnimatedContent(targetState = status == AiServiceStatus.SENDING, label = "send-state") { sending ->
                                if (sending) CircularProgressIndicator(Modifier.size(19.dp), strokeWidth = 2.dp)
                                else Icon(Icons.Default.Send, contentDescription = if (fa) "ارسال پیام" else "Send")
                            }
                        }
                        OutlinedTextField(
                            value = draft,
                            onValueChange = { if (it.length <= 4_000) draft = it },
                            modifier = Modifier.weight(1f),
                            placeholder = { Text(if (fa) "سؤالت را اینجا بنویس…" else "Ask anything about your device…", fontSize = 12.sp) },
                            shape = RoundedCornerShape(19.dp),
                            maxLines = 4,
                            textStyle = androidx.compose.ui.text.TextStyle(
                                textAlign = if (fa) TextAlign.Right else TextAlign.Left,
                                fontSize = 13.sp,
                                lineHeight = 19.sp
                            ),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                            keyboardActions = KeyboardActions(onSend = {
                                if (draft.isNotBlank() && status != AiServiceStatus.SENDING) {
                                    if (viewModel.send(draft, if (includeDiagnostics) diagnosticsContext else null)) {
                                        viewModel.markIntroSeen()
                                        showPrivacyNotice = false
                                        draft = ""
                                    }
                                }
                            })
                        )
                    }
                }
            }
        }

    }
}

internal fun shouldAutoScrollToLatest
    }
}

@Composable
private fun AiWelcomeHero(isPersian: Boolean, hasDeviceContext: Boolean, onAnalyze: () -> Unit) {
    val motion = rememberInfiniteTransition(label = "ai-welcome-motion")
    val pulse by motion.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(tween(1_650), repeatMode = RepeatMode.Reverse),
        label = "ai-orb-pulse"
    )
    val orbit by motion.animateFloat(
        initialValue = -8f,
        targetValue = 8f,
        animationSpec = infiniteRepeatable(tween(3_200), repeatMode = RepeatMode.Reverse),
        label = "ai-orb-orbit"
    )
    Box(
        modifier = Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(29.dp))
            .background(Brush.linearGradient(listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.tertiary, MaterialTheme.colorScheme.primaryContainer)))
            .padding(18.dp)
    ) {
        Box(
            modifier = Modifier.align(Alignment.TopEnd).padding(top = 4.dp, end = 2.dp)
                .size(108.dp).graphicsLayer { scaleX = pulse; scaleY = pulse; rotationZ = orbit }
                .border(1.dp, MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.24f), CircleShape)
        )
        Box(
            modifier = Modifier.align(Alignment.TopEnd).padding(top = 18.dp, end = 16.dp)
                .size(78.dp).graphicsLayer { scaleX = 1.08f / pulse; scaleY = 1.08f / pulse }
                .border(1.dp, MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.18f), CircleShape)
        )
        Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.16f)) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.padding(12.dp).size(28.dp))
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(if (isPersian) "هوش همراه گوشی تو" else "Your device intelligence", color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.82f), fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                    Text("PhoneXray AI", color = MaterialTheme.colorScheme.onPrimary, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold)
                }
            }
            Text(
                if (isPersian) "گوشی‌ات را بهتر بشناس؛ از داده‌های واقعی تا راه‌حل‌های کاربردی."
                else "Understand your phone, turn real diagnostics into useful answers.",
                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.92f),
                fontSize = 12.sp,
                lineHeight = 18.sp,
                modifier = Modifier.widthIn(max = 280.dp)
            )
            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.16f)) {
                Row(modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Icon(Icons.Default.Devices, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(13.dp))
                    Text(
                        if (isPersian) { if (hasDeviceContext) "متصل به اطلاعات گوشی" else "آماده برای راهنمایی" }
                        else { if (hasDeviceContext) "Device context connected" else "Ready to assist" },
                        color = MaterialTheme.colorScheme.onPrimary,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
            Surface(
                onClick = onAnalyze,
                shape = RoundedCornerShape(15.dp),
                color = MaterialTheme.colorScheme.onPrimary,
                contentColor = MaterialTheme.colorScheme.primary
            ) {
                Row(modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text(if (isPersian) "تحلیل هوشمند گوشی من" else "Analyze my device", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun AiTypingIndicator(isPersian: Boolean) {
    val motion = rememberInfiniteTransition(label = "ai-typing")
    Row(modifier = Modifier.padding(start = 4.dp, top = 2.dp, bottom = 5.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
        Surface(shape = RoundedCornerShape(17.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
            Row(modifier = Modifier.padding(horizontal = 13.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                repeat(3) { index ->
                    val scale by motion.animateFloat(
                        initialValue = 0.55f,
                        targetValue = 1.25f,
                        animationSpec = infiniteRepeatable(tween(520, delayMillis = index * 130), repeatMode = RepeatMode.Reverse),
                        label = "typing-dot-$index"
                    )
                    Box(modifier = Modifier.size(7.dp).graphicsLayer { scaleX = scale; scaleY = scale }.background(MaterialTheme.colorScheme.primary, CircleShape))
                }
            }
        }
        Text(if (isPersian) "در حال تحلیل…" else "Analyzing…", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
    }
}

internal fun shouldAutoScrollToLatest(
    lastVisibleItemIndex: Int,
    totalItemsCount: Int,
    threshold: Int = 2
): Boolean = totalItemsCount <= 0 ||
    (lastVisibleItemIndex >= 0 && totalItemsCount - 1 - lastVisibleItemIndex <= threshold)

@Composable
private fun AiMessageBubble(
    message: AiChatMessage,
    isPersian: Boolean,
    onCopy: () -> Unit,
    onEdit: () -> Unit
) {
    val user = message.role == "user"
    Surface(
        modifier = Modifier.fillMaxWidth().animateContentSize(),
        color = if (user) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.82f),
        shape = RoundedCornerShape(topStart = 21.dp, topEnd = 21.dp, bottomStart = if (user) 21.dp else 6.dp, bottomEnd = if (user) 6.dp else 21.dp),
        border = if (user) null else androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.38f))
    ) {
        Column(modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = CircleShape,
                    color = if (user) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f) else MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(23.dp)
                ) {
                    Icon(
                        if (user) Icons.Default.Devices else Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(5.dp)
                    )
                }
                Text(
                    if (user) (if (isPersian) "شما" else "You") else "PhoneXray AI",
                    modifier = Modifier.weight(1f).padding(start = 7.dp),
                    color = if (user) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.primary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
                if (user) {
                    IconButton(onClick = onEdit, modifier = Modifier.size(30.dp)) {
                        Icon(Icons.Default.Edit, contentDescription = if (isPersian) "ویرایش پیام" else "Edit message", modifier = Modifier.size(14.dp))
                    }
                } else {
                    IconButton(onClick = onCopy, modifier = Modifier.size(30.dp)) {
                        Icon(Icons.Default.ContentCopy, contentDescription = if (isPersian) "کپی پاسخ" else "Copy reply", modifier = Modifier.size(14.dp))
                    }
                }
            }
            Text(
                formatAiMessage(message.content),
                color = if (user) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                fontSize = 13.sp,
                lineHeight = 20.sp
            )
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
