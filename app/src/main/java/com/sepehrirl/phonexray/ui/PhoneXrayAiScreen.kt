package com.sepehrirl.phonexray.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.TextButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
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
    val status by viewModel.status.collectAsState()
    val messages by viewModel.messages.collectAsState()
    val error by viewModel.error.collectAsState()
    val includeDiagnostics by viewModel.includeDiagnostics.collectAsState()
    var draft by rememberSaveable { mutableStateOf("") }
    val fa = isPersian

    val statusLabel = when (status) {
        AiServiceStatus.CHECKING -> if (fa) "در حال بررسی اتصال…" else "Checking connection…"
        AiServiceStatus.OFFLINE -> if (fa) "اینترنت در دسترس نیست" else "No internet connection"
        AiServiceStatus.SERVICE_UNAVAILABLE -> if (fa) "سرویس هوش مصنوعی در دسترس نیست" else "AI service unavailable"
        AiServiceStatus.READY -> if (fa) "اتصال به سرویس برقرار است" else "AI service reachable"
        AiServiceStatus.SENDING -> if (fa) "در حال دریافت پاسخ…" else "Generating response…"
        AiServiceStatus.ERROR -> if (fa) "خطا در دریافت پاسخ" else "Response error"
    }
    val statusColor = when (status) {
        AiServiceStatus.READY -> MaterialTheme.colorScheme.primary
        AiServiceStatus.CHECKING, AiServiceStatus.SENDING -> MaterialTheme.colorScheme.tertiary
        else -> MaterialTheme.colorScheme.error
    }

    Column(modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(shape = RoundedCornerShape(15.dp), color = MaterialTheme.colorScheme.primary.copy(alpha = 0.13f)) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(12.dp).size(25.dp))
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("PhoneXray AI", color = MaterialTheme.colorScheme.onSurface, fontSize = 21.sp, fontWeight = FontWeight.ExtraBold)
                        Text(if (fa) "دستیار هوشمند دستگاه شما" else "Your device intelligence assistant", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                    }
                    IconButton(onClick = viewModel::refreshStatus) {
                        Icon(Icons.Default.Refresh, contentDescription = if (fa) "بررسی دوباره اتصال" else "Check connection again")
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (status == AiServiceStatus.CHECKING || status == AiServiceStatus.SENDING) {
                        CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                    } else {
                        Surface(shape = CircleShape, color = statusColor, modifier = Modifier.size(8.dp)) {}
                    }
                    Text(statusLabel, color = statusColor, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
                Text(
                    if (fa) "پیام‌ها برای تولید پاسخ به سرویس Cloudflare ارسال می‌شوند. اطلاعات دستگاه فقط با فعال‌کردن گزینه زیر و هنگام ارسال پیام همراه آن فرستاده می‌شود."
                    else "Messages are sent to Cloudflare to generate replies. Device details are included only when you enable the option below and send a message.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 11.sp,
                    lineHeight = 17.sp
                )
            }
        }

        if (messages.isEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(if (fa) "از کجا شروع کنیم؟" else "What would you like to explore?", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                val prompts = if (fa) listOf("چطور از باتری گوشی بهتر مراقبت کنم؟", "مشخصات CPU گوشی من چه معنایی دارند؟", "دمای گوشی را چطور ارزیابی کنم؟") else listOf("How can I take better care of my battery?", "What do my phone's CPU specs mean?", "How should I understand phone temperature?")
                prompts.forEach { prompt ->
                    Surface(
                        onClick = { draft = prompt },
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(prompt, modifier = Modifier.padding(13.dp), color = MaterialTheme.colorScheme.onSurface, fontSize = 12.sp)
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                items(messages, key = { it.id }) { message ->
                    AiMessageBubble(message, fa)
                }
                if (status == AiServiceStatus.SENDING) {
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            Text(if (fa) "در حال فکر کردن…" else "Thinking…", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        if (error != null) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    when (error) {
                        "rate_limited" -> if (fa) "تعداد درخواست‌ها زیاد است؛ کمی بعد دوباره امتحان کن." else "Too many requests. Please try again shortly."
                        "message_too_long" -> if (fa) "پیام بیش از حد طولانی است." else "Your message is too long."
                        "empty_message" -> if (fa) "اول یک پیام بنویس." else "Write a message first."
                        else -> if (fa) "پاسخ دریافت نشد. اتصال را بررسی کن و دوباره تلاش کن." else "No reply received. Check the connection and try again."
                    },
                    color = MaterialTheme.colorScheme.error,
                    fontSize = 11.sp
                )
                if (error == "request_failed" || error == "service_unavailable" || error == "rate_limited") {
                    TextButton(onClick = { viewModel.retryLast(if (includeDiagnostics) diagnosticsContext else null) }) {
                        Text(if (fa) "تلاش دوباره" else "Try again")
                    }
                }
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(if (fa) "اشتراک‌گذاری خلاصه سخت‌افزار" else "Share a hardware summary", color = MaterialTheme.colorScheme.onSurface, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Text(if (fa) "اختیاری؛ فقط چند مقدار فنی عمومی" else "Optional; only a few general technical readings", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
            }
            Switch(checked = includeDiagnostics, onCheckedChange = viewModel::setIncludeDiagnostics)
        }

        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = draft,
                onValueChange = { if (it.length <= 4_000) draft = it },
                modifier = Modifier.weight(1f),
                placeholder = { Text(if (fa) "پیامت رو بنویس…" else "Ask PhoneXray AI…", fontSize = 13.sp) },
                shape = RoundedCornerShape(18.dp),
                maxLines = 4,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = {
                    if (draft.isNotBlank() && status != AiServiceStatus.SENDING) {
                        viewModel.send(draft, if (includeDiagnostics) diagnosticsContext else null)
                        draft = ""
                    }
                })
            )
            Button(
                onClick = {
                    if (draft.isNotBlank() && status != AiServiceStatus.SENDING) {
                        viewModel.send(draft, if (includeDiagnostics) diagnosticsContext else null)
                        draft = ""
                    }
                },
                enabled = draft.isNotBlank() && status != AiServiceStatus.SENDING && status != AiServiceStatus.OFFLINE && status != AiServiceStatus.SERVICE_UNAVAILABLE,
                modifier = Modifier.padding(bottom = 4.dp),
                shape = RoundedCornerShape(15.dp)
            ) {
                Icon(Icons.Default.Send, contentDescription = if (fa) "ارسال" else "Send")
            }
        }
    }
}

@Composable
private fun AiMessageBubble(message: AiChatMessage, isPersian: Boolean) {
    val user = message.role == "user"
    Row(Modifier.fillMaxWidth(), horizontalArrangement = if (user) Arrangement.End else Arrangement.Start) {
        Surface(
            color = if (user) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth(0.9f)
        ) {
            Column(Modifier.padding(13.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    if (user) (if (isPersian) "شما" else "You") else "PhoneXray AI",
                    color = if (user) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.primary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(message.content, color = if (user) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface, fontSize = 13.sp, lineHeight = 20.sp)
            }
        }
    }
}
