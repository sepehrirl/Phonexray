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
                    Text(
                        if (fa) "حریم خصوصی دستیار" else "Assistant privacy",
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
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

        if (waitingForHealthSharing && !includeDiagnostics && !needsDeviceConsent) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(15.dp),
                color = MaterialTheme.colorScheme.tertiaryContainer
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        if (fa) "برای تحلیل گزارش سلامت، اشتراک‌گذاری داده لازم است."
                        else "Device sharing is required to analyze this health report.",
                        modifier = Modifier.weight(1f),
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                        style = MaterialTheme.typography.bodySmall
                    )
                    TextButton(onClick = { viewModel.setIncludeDiagnostics(true) }) {
                        Text(if (fa) "تأیید" else "Allow")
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
                            onAnalyze = { draft = if (fa) "گوشی من را بر اساس اطلاعات واقعی PhoneXray کامل بررسی کن و نکات مهم را بگو." else "Analyze my phone using the current PhoneXray device snapshot and highlight important findings." }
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
                                            border = androidx.compose.foundation.BorderStroke(
                                                1.dp,
                                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.42f)
                                            )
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
                            if (fa) "پاسخ‌ها بر اساس گزارش واقعی دستگاه و اطلاعاتی هستند که اجازه اشتراک‌گذاری‌شان را داده‌ای." else "Answers are grounded in device readings you have chosen to share.",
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
                    if (status == AiServiceStatus.SENDING) {
                        item {
                            AiTypingIndicator(isPersian = fa)
                        }
                    }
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
            border = androidx.compose.foundation.BorderStroke(
                1.dp,
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
            )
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
                    Text(
                        "${draft.length}/4000",
                        fontSize = 9.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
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
                                if (sending) {
                                    CircularProgressIndicator(Modifier.size(19.dp), strokeWidth = 2.dp)
                                } else {
                                    Icon(Icons.Default.Send, contentDescription = if (fa) "ارسال پیام" else "Send")
                                }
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
