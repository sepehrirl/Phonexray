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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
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
    val hasSeenPrivacyNotice by viewModel.hasSeenPrivacyNotice.collectAsStateWithLifecycle()
    val needsDeviceConsent by viewModel.needsDeviceConsent.collectAsStateWithLifecycle()
    var showPrivacyNotice by rememberSaveable { mutableStateOf(!hasSeenPrivacyNotice) }
    var draft by rememberSaveable { mutableStateOf("") }
    var pendingMessage by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingRetry by rememberSaveable { mutableStateOf(false) }
    var waitingForMessageConsent by rememberSaveable { mutableStateOf(false) }
    var waitingForHealthSharing by rememberSaveable { mutableStateOf(false) }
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

    fun resolveConsent(allow: Boolean) {
        viewModel.resolveDeviceConsent(allow)
        waitingForMessageConsent = false
    }

    fun requestDraftSend() {
        if (draft.isBlank() || status == AiServiceStatus.SENDING) return
        pendingRetry = false
        pendingMessage = draft
        waitingForMessageConsent = true
        if (!needsDeviceConsent) viewModel.requestDeviceConsent()
    }

    LaunchedEffect(pendingMessage, waitingForMessageConsent, needsDeviceConsent, includeDiagnostics, diagnosticsContext, status) {
        val message = pendingMessage
        if (message != null && !needsDeviceConsent && !waitingForMessageConsent && status != AiServiceStatus.SENDING) {
            val sent = viewModel.send(message, if (includeDiagnostics) diagnosticsContext else null)
            pendingMessage = null
            if (sent) {
                viewModel.markIntroSeen()
                showPrivacyNotice = false
                draft = ""
            }
        }
    }

    LaunchedEffect(pendingRetry, waitingForMessageConsent, needsDeviceConsent, includeDiagnostics, diagnosticsContext, status) {
        if (pendingRetry && !needsDeviceConsent && !waitingForMessageConsent && status != AiServiceStatus.SENDING) {
            viewModel.retryLast(if (includeDiagnostics) diagnosticsContext else null)
            pendingRetry = false
        }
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
                val hasTrailingContent = status == AiServiceStatus.SENDING ||
                    (status != AiServiceStatus.SENDING && messages.lastOrNull()?.role == "assistant")
                val lastIndex = messages.size - 1 + if (hasTrailingContent) 1 else 0
                listState.animateScrollToItem(lastIndex)
            }
        }
    }

    if (needsDeviceConsent) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { resolveConsent(false) },
            title = { Text(if (fa) "پاسخ‌های دقیق‌تر با اطلاعات گوشی تو" else "Get more accurate answers with device context") },
            text = {
                Text(
                    if (fa) "ببین داداش، اگر اجازه بدهی خلاصه‌ای از مشخصات و وضعیت فنی گوشی‌ات همراه همین پیام برای PhoneXray AI فرستاده می‌شود. این‌طوری دستیار مدل گوشی و داده‌های واقعی مثل باتری، حافظه، پردازنده، نمایشگر و شبکه را می‌شناسد و می‌تواند جواب‌های دقیق‌تر و متناسب با دستگاهت بدهد. اطلاعات شخصی مثل مخاطبین، پیامک‌ها، تماس‌ها، موقعیت مکانی، برنامه‌های نصب‌شده و فایل‌ها ارسال نمی‌شوند؛ مقدارهای ناموجود هم حدس زده نمی‌شوند. این اجازه فقط برای همین پیام است؛ قبل از ارسال پیام بعدی دوباره از تو می‌پرسیم."
                    else "If you allow it, a compact summary of your phone's technical specifications and readings will accompany this message to PhoneXray AI. This helps the assistant understand your model and real device data—such as battery, storage, processor, display, and network—so it can give more accurate answers. Personal data such as contacts, SMS, calls, location, installed apps, and private files are not sent; unavailable values are never guessed. This permission applies only to this message; we'll ask again before the next message.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                TextButton(onClick = { resolveConsent(true) }) {
                    Text(if (fa) "بله، اطلاعات فنی را بفرست" else "Yes, share device context")
                }
            },
            dismissButton = {
                TextButton(onClick = { resolveConsent(false) }) {
                    Text(if (fa) "نه، بدون اطلاعات دستگاه ادامه بده" else "No, continue without sharing")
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
            modifier = Modifier.phoneXrayMotion().fillMaxWidth(),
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
                        modifier = Modifier.phoneXrayMotion().padding(10.dp).size(23.dp)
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
                IconButton(onClick = { viewModel.clearConversation(); draft = "" }, modifier = Modifier.size(42.dp)) {
                    Icon(Icons.Default.AddComment, contentDescription = if (fa) "گفت‌وگوی جدید" else "New chat")
                }
            }
        }

        AnimatedVisibility(
            visible = showPrivacyNotice,
            enter = fadeIn(tween(180)) + slideInVertically(tween(220)) { -it / 4 },
            exit = fadeOut(tween(140)) + slideOutVertically(tween(160)) { -it / 4 }
        ) {
            Surface(
                modifier = Modifier.phoneXrayMotion().fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.secondaryContainer
            ) {
                Column(modifier = Modifier.padding(13.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(if (fa) "حریم خصوصی دستیار" else "Assistant privacy", color = MaterialTheme.colorScheme.onSecondaryContainer, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Text(
                        if (fa) "پیام‌ها برای پاسخ‌گویی به Worker ابری PhoneXray فرستاده می‌شوند. در صورت نیاز به اطلاعات به‌روز، دستیار ممکن است عبارت جست‌وجوی مرتبط را از طریق Cloudflare AI Gateway به ارائه‌دهنده جست‌وجو بفرستد و لینک منابع را در پاسخ نمایش دهد. خلاصه فنی گوشی فقط در صورت رضایت تو همراه درخواست می‌رود. پیام‌ها و مشخصات دستگاه در پایگاه داده گفت‌وگو ذخیره نمی‌شوند."
                        else "Messages are sent to the PhoneXray Cloudflare Worker. When current information is needed, the assistant may send a relevant search query through Cloudflare AI Gateway to a search provider and include source links in its reply. A technical device summary is included only with your consent. Messages and device facts are not stored in a conversation database.",
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        fontSize = 11.sp,
                        lineHeight = 16.sp
                    )
                }
            }
        }

        if (waitingForHealthSharing && !includeDiagnostics && !needsDeviceConsent) {
            Surface(
                modifier = Modifier.phoneXrayMotion().fillMaxWidth(),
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
                                            modifier = Modifier.phoneXrayMotion().weight(1f).clickable { draft = prompt },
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
                        AiMessageBubble(
                            message = message,
                            isPersian = fa,
                            onCopy = { clipboard.setText(AnnotatedString(message.content)) },
                            onEdit = { if (message.role == "user") draft = message.content }
                        )
                    }
                    if (status == AiServiceStatus.SENDING) item { AiTypingIndicator(isPersian = fa) }
                    val latestQuestion = messages.lastOrNull { it.role == "user" }?.content.orEmpty()
                    if (status != AiServiceStatus.SENDING && messages.lastOrNull()?.role == "assistant") {
                        item(key = "ai-follow-up-suggestions") {
                            AiSuggestedPrompts(
                                suggestions = suggestedPromptsFor(latestQuestion, fa),
                                isPersian = fa,
                                onSelect = { draft = it }
                            )
                        }
                    }
                }
            }
            val jumpScale by animateFloatAsState(
                targetValue = if (showJumpToLatest && messages.isNotEmpty()) 1f else 0f,
                animationSpec = spring(dampingRatio = 0.62f, stiffness = 420f),
                label = "jump-to-latest-scale"
            )
            FilledIconButton(
                onClick = {
                    val lastIndex = (listState.layoutInfo.totalItemsCount - 1).coerceAtLeast(0)
                    scope.launch { listState.animateScrollToItem(lastIndex) }
                },
                enabled = showJumpToLatest && messages.isNotEmpty(),
                modifier = Modifier.align(Alignment.BottomEnd).padding(10.dp).size(44.dp)
                    .graphicsLayer { alpha = jumpScale; scaleX = jumpScale; scaleY = jumpScale }
            ) {
                Icon(Icons.Default.ExpandMore, contentDescription = if (fa) "رفتن به آخر گفتگو" else "Jump to latest")
            }
        }

        AnimatedVisibility(
            visible = error != null,
            enter = fadeIn(tween(160)) + slideInVertically(tween(180)) { it / 3 },
            exit = fadeOut(tween(120)) + slideOutVertically(tween(140)) { it / 3 }
        ) {
            Surface(
                modifier = Modifier.phoneXrayMotion().fillMaxWidth(),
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
                        TextButton(onClick = {
                            pendingMessage = null
                            pendingRetry = true
                            waitingForMessageConsent = true
                            if (!needsDeviceConsent) viewModel.requestDeviceConsent()
                        }) {
                            Text(if (fa) "تلاش دوباره" else "Retry")
                        }
                    }
                }
            }
        }

        Surface(
            modifier = Modifier.phoneXrayMotion().fillMaxWidth(),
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
                                requestDraftSend()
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
                                requestDraftSend()
                            })
                        )
                    }
                }
            }
        }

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

internal enum class AiSuggestionIcon { DEVICE, BATTERY, PERFORMANCE, NETWORK, STORAGE, DIAGNOSTICS }

internal data class AiSuggestedPrompt(val text: String, val icon: AiSuggestionIcon)

internal fun suggestedPromptsFor(lastQuestion: String, isPersian: Boolean): List<AiSuggestedPrompt> {
    val question = lastQuestion.lowercase()
    val batteryTopic = listOf("باتری", "شارژ", "داغ", "battery", "charge", "heat", "hot").any { question.contains(it) }
    val networkTopic = listOf("وای", "شبکه", "اینترنت", "wifi", "wi-fi", "network", "signal", "internet").any(question::contains)
    return when {
        batteryTopic && isPersian -> listOf(
            AiSuggestedPrompt("سلامت و ظرفیت باتری را بررسی کن", AiSuggestionIcon.BATTERY),
            AiSuggestedPrompt("چرا گوشی هنگام شارژ داغ می‌شود؟", AiSuggestionIcon.PERFORMANCE),
            AiSuggestedPrompt("چطور مصرف باتری را کمتر کنم؟", AiSuggestionIcon.BATTERY),
            AiSuggestedPrompt("وضعیت حافظه و فضای خالی را تحلیل کن", AiSuggestionIcon.STORAGE),
            AiSuggestedPrompt("عملکرد RAM و پردازنده را بررسی کن", AiSuggestionIcon.PERFORMANCE),
            AiSuggestedPrompt("چه تست دیگری برای گوشی پیشنهاد می‌کنی؟", AiSuggestionIcon.DIAGNOSTICS)
        )
        networkTopic && isPersian -> listOf(
            AiSuggestedPrompt("وضعیت وای‌فای و قدرت سیگنال را بررسی کن", AiSuggestionIcon.NETWORK),
            AiSuggestedPrompt("چرا اینترنت گوشی قطع و وصل می‌شود؟", AiSuggestionIcon.NETWORK),
            AiSuggestedPrompt("تنظیمات شبکه را چطور بهینه کنم؟", AiSuggestionIcon.DIAGNOSTICS),
            AiSuggestedPrompt("مصرف باتری هنگام استفاده از شبکه چقدر است؟", AiSuggestionIcon.BATTERY),
            AiSuggestedPrompt("عملکرد گوشی و پردازنده را بررسی کن", AiSuggestionIcon.PERFORMANCE),
            AiSuggestedPrompt("یک گزارش کامل از وضعیت گوشی بده", AiSuggestionIcon.DEVICE)
        )
        isPersian -> listOf(
            AiSuggestedPrompt("مدل و مشخصات سخت‌افزاری گوشی من چیست؟", AiSuggestionIcon.DEVICE),
            AiSuggestedPrompt("سلامت باتری و وضعیت شارژ را بررسی کن", AiSuggestionIcon.BATTERY),
            AiSuggestedPrompt("عملکرد پردازنده و RAM چطور است؟", AiSuggestionIcon.PERFORMANCE),
            AiSuggestedPrompt("وضعیت وای‌فای و شبکه را تحلیل کن", AiSuggestionIcon.NETWORK),
            AiSuggestedPrompt("فضای ذخیره‌سازی را بررسی و راهکار بده", AiSuggestionIcon.STORAGE),
            AiSuggestedPrompt("چه آزمایش‌هایی برای گوشی انجام بدهم؟", AiSuggestionIcon.DIAGNOSTICS)
        )
        batteryTopic -> listOf(
            AiSuggestedPrompt("Check battery health and estimated capacity", AiSuggestionIcon.BATTERY),
            AiSuggestedPrompt("Why does my phone heat up while charging?", AiSuggestionIcon.PERFORMANCE),
            AiSuggestedPrompt("How can I reduce battery drain?", AiSuggestionIcon.BATTERY),
            AiSuggestedPrompt("Analyze storage and free space", AiSuggestionIcon.STORAGE),
            AiSuggestedPrompt("Check RAM and processor performance", AiSuggestionIcon.PERFORMANCE),
            AiSuggestedPrompt("What other device test do you recommend?", AiSuggestionIcon.DIAGNOSTICS)
        )
        networkTopic -> listOf(
            AiSuggestedPrompt("Check Wi-Fi status and signal strength", AiSuggestionIcon.NETWORK),
            AiSuggestedPrompt("Why does my mobile internet disconnect?", AiSuggestionIcon.NETWORK),
            AiSuggestedPrompt("How can I optimize network settings?", AiSuggestionIcon.DIAGNOSTICS),
            AiSuggestedPrompt("How does network use affect battery life?", AiSuggestionIcon.BATTERY),
            AiSuggestedPrompt("Analyze processor and device performance", AiSuggestionIcon.PERFORMANCE),
            AiSuggestedPrompt("Give me a complete device status report", AiSuggestionIcon.DEVICE)
        )
        else -> listOf(
            AiSuggestedPrompt("What is my phone model and hardware?", AiSuggestionIcon.DEVICE),
            AiSuggestedPrompt("Check battery health and charging", AiSuggestionIcon.BATTERY),
            AiSuggestedPrompt("Analyze processor and RAM performance", AiSuggestionIcon.PERFORMANCE),
            AiSuggestedPrompt("Analyze Wi-Fi and network status", AiSuggestionIcon.NETWORK),
            AiSuggestedPrompt("Check storage and available space", AiSuggestionIcon.STORAGE),
            AiSuggestedPrompt("Which diagnostic tests should I run?", AiSuggestionIcon.DIAGNOSTICS)
        )
    }
}

private fun aiSuggestionIcon(icon: AiSuggestionIcon): ImageVector = when (icon) {
    AiSuggestionIcon.DEVICE -> Icons.Default.Devices
    AiSuggestionIcon.BATTERY -> Icons.Default.BatteryChargingFull
    AiSuggestionIcon.PERFORMANCE -> Icons.Default.Speed
    AiSuggestionIcon.NETWORK -> Icons.Default.Wifi
    AiSuggestionIcon.STORAGE -> Icons.Default.Storage
    AiSuggestionIcon.DIAGNOSTICS -> Icons.Default.AutoAwesome
}

@Composable
private fun AiSuggestedPrompts(
    suggestions: List<AiSuggestedPrompt>,
    isPersian: Boolean,
    onSelect: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(if (isPersian) "ادامه‌ی پیشنهادی گفتگو" else "Suggested follow-ups", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
        suggestions.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                pair.forEach { suggestion ->
                    Surface(
                        modifier = Modifier.phoneXrayMotion().weight(1f).clickable { onSelect(suggestion.text) },
                        shape = RoundedCornerShape(15.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.78f),
                        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.42f))
                    ) {
                        Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                            Icon(aiSuggestionIcon(suggestion.icon), contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            Text(suggestion.text, fontSize = 10.sp, lineHeight = 14.sp, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
                        }
                    }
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
        modifier = Modifier.phoneXrayMotion().fillMaxWidth().animateContentSize(),
        color = if (user) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.82f),
        shape = RoundedCornerShape(topStart = 21.dp, topEnd = 21.dp, bottomStart = if (user) 21.dp else 6.dp, bottomEnd = if (user) 6.dp else 21.dp),
        border = if (user) null else androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.38f))
    ) {
        Column(modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = CircleShape,
                    color = if (user) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f) else MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.phoneXrayMotion().size(23.dp)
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
    "response_too_large" -> if (fa) "پاسخ سرور بیش از حد بزرگ بود. کمی بعد دوباره تلاش کن." else "The server response was too large. Please retry shortly."
    else -> if (fa) "ارسال پیام انجام نشد. کمی بعد دوباره تلاش کن." else "Message could not be sent. Please try again later."
}
