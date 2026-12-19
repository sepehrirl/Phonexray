package com.sepehrirl.phonexray.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.weight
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
    modifier: Modifier = Modifier
) {
    val status by viewModel.status.collectAsStateWithLifecycle()
    val messages by viewModel.messages.collectAsState()
    val error by viewModel.error.collectAsState()
    val includeDiagnostics by viewModel.includeDiagnostics.collectAsState()
    var draft by rememberSaveable { mutableStateOf("") }
    val listState = rememberLazyListState()
    val clipboard = LocalClipboardManager.current
    val fa = isPersian

    val statusLabel = when (status) {
        AiServiceStatus.CHECKING -> if (fa) "در حال بررسی اتصال…" else "Checking connection…"
        AiServiceStatus.OFFLINE -> if (fa) "اینترنت تأییدشده در دسترس نیست" else "No validated internet connection"
        AiServiceStatus.SERVICE_UNAVAILABLE -> if (fa) "سرور AI پاسخ نمی‌دهد" else "AI server is unreachable"
        AiServiceStatus.READY -> if (fa) "سرور AI در دسترس است" else "AI server is reachable"
        AiServiceStatus.SENDING -> if (fa) "در حال دریافت پاسخ…" else "Generating a reply…"
        AiServiceStatus.ERROR -> if (fa) "درخواست ناموفق بود" else "Request failed"
    }
    val statusColor = when (status) {
        AiServiceStatus.READY -> MaterialTheme.colorScheme.primary
        AiServiceStatus.CHECKING, AiServiceStatus.SENDING -> MaterialTheme.colorScheme.tertiary
        else -> MaterialTheme.colorScheme.error
    }
    val prompts = if (fa) listOf(
        "وضعیت باتری گوشی من را توضیح بده",
        "چطور دمای گوشی را بررسی کنم؟",
        "مشخصات پردازنده یعنی چه؟",
        "برای افزایش عمر باتری چه کنم؟",
        "نتایج PhoneXray را تحلیل کن"
    ) else listOf(
        "Explain my phone battery status",
        "How should I check phone temperature?",
        "What do these CPU specs mean?",
        "How can I improve battery longevity?",
        "Help interpret my PhoneXray results"
    )

    LaunchedEffect(messages.size, status) {
        if (messages.isNotEmpty()) listState.animateScrollToItem((messages.size - 1) + if (status == AiServiceStatus.SENDING) 1 else 0)
    }

    Column(
        modifier = modifier.fillMaxSize().imePadding().navigationBarsPadding().padding(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 15.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.primary.copy(alpha = 0.13f)) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(10.dp).size(25.dp))
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("PhoneXray AI", color = MaterialTheme.colorScheme.onSurface, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold)
                        Text(if (fa) "دستیار فنی آنلاین دستگاهت" else "Your online device assistant", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
                    }
                    IconButton(onClick = viewModel::refreshStatus) {
                        Icon(Icons.Default.Refresh, contentDescription = if (fa) "بررسی اتصال" else "Check connection")
                    }
                    IconButton(onClick = viewModel::clearConversation) {
                        Icon(Icons.Default.AddComment, contentDescription = if (fa) "گفت‌وگوی جدید" else "New conversation")
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    when (status) {
                        AiServiceStatus.CHECKING, AiServiceStatus.SENDING -> CircularProgressIndicator(Modifier.size(13.dp), strokeWidth = 2.dp)
                        AiServiceStatus.READY -> Icon(Icons.Default.CheckCircle, contentDescription = null, tint = statusColor, modifier = Modifier.size(15.dp))
                        AiServiceStatus.OFFLINE -> Icon(Icons.Default.WifiOff, contentDescription = null, tint = statusColor, modifier = Modifier.size(15.dp))
                        else -> Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = statusColor, modifier = Modifier.size(15.dp))
                    }
                    Text(statusLabel, color = statusColor, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.weight(1f))
                    Text(if (fa) "Cloudflare AI" else "Cloudflare AI", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
                }
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (messages.isEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(9.dp), modifier = Modifier.padding(top = 5.dp)) {
                        Text(if (fa) "چه کاری از دستم برمیاد؟" else "What can I help with?", fontWeight = FontWeight.Bold, fontSize = 17.sp, color = MaterialTheme.colorScheme.onSurface)
                        Text(
                            if (fa) "درباره سخت‌افزار، باتری، حسگرها و عیب‌یابی اندروید سؤال بپرس."
                            else "Ask about hardware, battery, sensors, and Android troubleshooting.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 12.sp,
                            lineHeight = 18.sp
                        )
                    }
                }
                items(prompts) { prompt ->
                    Surface(
                        onClick = { draft = prompt },
                        shape = RoundedCornerShape(15.dp),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(Modifier.padding(horizontal = 13.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(10.dp))
                            Text(prompt, color = MaterialTheme.colorScheme.onSurface, fontSize = 12.sp)
                        }
                    }
                }
            } else {
                items(messages, key = { it.id }) { message ->
                    AiMessageBubble(message, fa, onCopy = { clipboard.setText(AnnotatedString(message.content)) })
                }
                if (status == AiServiceStatus.SENDING) {
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                            Text(if (fa) "در حال فکر کردن…" else "Thinking…", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        if (error != null) {
            ElevatedCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
            ) {
                Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(aiErrorMessage(error.orEmpty(), fa), color = MaterialTheme.colorScheme.onErrorContainer, fontSize = 11.sp)
                    if (messages.lastOrNull()?.role == "user" && status != AiServiceStatus.SENDING) {
                        TextButton(onClick = { viewModel.retryLast(if (includeDiagnostics) diagnosticsContext else null) }) {
                            Text(if (fa) "ارسال دوباره پیام" else "Retry message")
                        }
                    }
                }
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(if (fa) "افزودن خلاصه سخت‌افزار" else "Attach hardware summary", color = MaterialTheme.colorScheme.onSurface, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                Text(if (fa) "اختیاری؛ فقط هنگام ارسال پیام" else "Optional; sent only with your message", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 9.sp)
            }
            Switch(checked = includeDiagnostics, onCheckedChange = viewModel::setIncludeDiagnostics)
        }

        androidx.compose.runtime.CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = {
                        if (draft.isNotBlank() && status != AiServiceStatus.SENDING) {
                            viewModel.send(draft, if (includeDiagnostics) diagnosticsContext else null)
                            draft = ""
                        }
                    },
                    enabled = draft.isNotBlank() && status != AiServiceStatus.SENDING,
                    modifier = Modifier.padding(bottom = 5.dp).size(52.dp),
                    shape = RoundedCornerShape(17.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
                ) {
                    Icon(Icons.Default.Send, contentDescription = if (fa) "ارسال پیام" else "Send message")
                }
                OutlinedTextField(
                    value = draft,
                    onValueChange = { if (it.length <= 4_000) draft = it },
                    modifier = Modifier.weight(1f),
                    placeholder = { Text(if (fa) "پیامت رو بنویس…" else "Message PhoneXray AI…", fontSize = 12.sp) },
                    shape = RoundedCornerShape(18.dp),
                    maxLines = 4,
                    textStyle = androidx.compose.ui.text.TextStyle(
                        textAlign = if (fa) TextAlign.Right else TextAlign.Left
                    ),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = {
                        if (draft.isNotBlank() && status != AiServiceStatus.SENDING) {
                            viewModel.send(draft, if (includeDiagnostics) diagnosticsContext else null)
                            draft = ""
                        }
                    })
                )
            }
        }
        Text(
            if (fa) "پاسخ‌ها با هوش مصنوعی آنلاین تولید می‌شوند؛ اطلاعات حساس را ارسال نکن."
            else "Replies are generated online. Do not send sensitive information.",
            color = MaterialTheme.colorScheme.outline,
            fontSize = 9.sp,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun AiMessageBubble(message: AiChatMessage, isPersian: Boolean, onCopy: () -> Unit) {
    val user = message.role == "user"
    Row(Modifier.fillMaxWidth(), horizontalArrangement = if (user) Arrangement.End else Arrangement.Start) {
        Surface(
            color = if (user) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(19.dp),
            modifier = Modifier.fillMaxWidth(0.94f)
        ) {
            Column(Modifier.padding(horizontal = 13.dp, vertical = 11.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        if (user) (if (isPersian) "شما" else "You") else "PhoneXray AI",
                        modifier = Modifier.weight(1f),
                        color = if (user) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.primary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                    if (!user) {
                        IconButton(onClick = onCopy, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Default.ContentCopy, contentDescription = if (isPersian) "کپی پاسخ" else "Copy reply", modifier = Modifier.size(16.dp))
                        }
                    }
                }
                Text(
                    message.content,
                    color = if (user) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                    fontSize = 13.sp,
                    lineHeight = 21.sp
                )
            }
        }
    }
}

private fun aiErrorMessage(code: String, fa: Boolean): String = when (code) {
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
    else -> if (fa) "ارسال پیام ناموفق بود ($code). اتصال را بررسی و دوباره امتحان کن." else "Message failed ($code). Check the connection and retry."
}
