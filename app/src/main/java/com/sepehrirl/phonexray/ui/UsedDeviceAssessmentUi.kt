package com.sepehrirl.phonexray.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sepehrirl.phonexray.ai.UsedDeviceAssessmentAnswers
import com.sepehrirl.phonexray.ai.UsedDeviceBuybackEstimate

private data class UsedDeviceQuestion(
    val key: String,
    val titleFa: String,
    val titleEn: String,
    val hintFa: String,
    val hintEn: String,
    val options: List<Triple<String, String, String>>
)

private fun usedDeviceQuestions(answers: UsedDeviceAssessmentAnswers): List<UsedDeviceQuestion> =
    buildList {
        add(
            UsedDeviceQuestion(
                "battery", "باتری گوشی چه وضعیتی دارد؟", "How is the battery?",
                "اگر مطمئن نیستی، «نمی‌دانم» را انتخاب کن.",
                "Choose unknown if you are not sure.",
                listOf(
                    Triple("good", "خوب و قابل‌قبول", "Good"),
                    Triple("worn", "زود خالی می‌شود", "Drains quickly"),
                    Triple("replaced", "تعویض شده", "Replaced"),
                    Triple("unknown", "نمی‌دانم", "Not sure")
                )
            )
        )
        add(
            UsedDeviceQuestion(
                "screen", "وضعیت نمایشگر چطور است؟", "What is the display condition?",
                "ترک، شکستگی، لکه یا خط‌وخش را در نظر بگیر.",
                "Consider cracks, spots, burn-in, and scratches.",
                listOf(
                    Triple("good", "سالم و تمیز", "Good"),
                    Triple("fair", "خط‌وخش جزئی", "Minor scratches"),
                    Triple("replaced", "تعویض شده", "Replaced"),
                    Triple("damaged", "ترک‌خورده یا آسیب‌دیده", "Cracked or damaged"),
                    Triple("unknown", "نمی‌دانم", "Not sure")
                )
            )
        )
        if (answers.screen == "damaged") {
            add(
                UsedDeviceQuestion(
                    "screenUsability", "با وجود آسیب، نمایشگر و تاچ کار می‌کنند؟", "Does the damaged display still work?",
                    "این پاسخ روی برآورد اثر زیادی دارد.",
                    "This answer can significantly affect the estimate.",
                    listOf(
                        Triple("works", "تصویر و تاچ سالم‌اند", "Image and touch work"),
                        Triple("touch_issue", "تاچ مشکل دارد", "Touch has issues"),
                        Triple("not_working", "تصویر یا تاچ کار نمی‌کند", "Image or touch does not work"),
                        Triple("unknown", "نمی‌دانم", "Not sure")
                    )
                )
            )
        }
        add(
            UsedDeviceQuestion(
                "body", "بدنهٔ گوشی در چه وضعیتی است؟", "How is the phone body?",
                "ظاهر قاب و فریم را ارزیابی کن.",
                "Check the frame and back cover.",
                listOf(
                    Triple("good", "تمیز و سالم", "Clean"),
                    Triple("fair", "خط‌وخش یا ساییدگی", "Scratches or wear"),
                    Triple("damaged", "ضربه یا فرورفتگی", "Dents or impact damage"),
                    Triple("unknown", "نمی‌دانم", "Not sure")
                )
            )
        )
        add(
            UsedDeviceQuestion(
                "functionality", "بخش‌های اصلی گوشی درست کار می‌کنند؟", "Do the main phone functions work?",
                "دوربین، شارژ، صدا، دکمه‌ها و حسگر اثرانگشت را در نظر بگیر.",
                "Consider cameras, charging, audio, buttons, and fingerprint sensor.",
                listOf(
                    Triple("all_work", "همه‌چیز سالم است", "Everything works"),
                    Triple("minor_issue", "یک ایراد جزئی دارد", "One minor issue"),
                    Triple("major_issue", "ایراد مهم دارد", "Major issue"),
                    Triple("unknown", "همه را بررسی نکرده‌ام", "Not fully checked")
                )
            )
        )
        add(
            UsedDeviceQuestion(
                "repairHistory", "سابقهٔ تعمیر یا تماس با آب و رطوبت دارد؟", "Has it been repaired or exposed to liquid?",
                "فقط چیزی را انتخاب کن که از آن مطمئنی.",
                "Choose only what you know.",
                listOf(
                    Triple("none", "خیر، موردی نداشته", "No known issue"),
                    Triple("repaired", "تعمیر شده", "Repaired"),
                    Triple("liquid_damage", "تماس با آب یا رطوبت", "Liquid exposure"),
                    Triple("unknown", "اطلاع ندارم", "Not sure")
                )
            )
        )
        if (answers.repairHistory == "repaired") {
            add(
                UsedDeviceQuestion(
                    "repairComponent", "کدام قطعه تعمیر یا تعویض شده؟", "Which component was repaired?",
                    "اگر چند مورد بوده، مهم‌ترین مورد را انتخاب کن.",
                    "If there were several, choose the most significant.",
                    listOf(
                        Triple("battery", "باتری", "Battery"),
                        Triple("screen", "نمایشگر", "Display"),
                        Triple("board", "برد اصلی", "Mainboard"),
                        Triple("other", "قطعهٔ دیگر", "Other component"),
                        Triple("unknown", "نمی‌دانم", "Not sure")
                    )
                )
            )
        }
        add(
            UsedDeviceQuestion(
                "accessories", "چه لوازمی همراه گوشی هست؟", "Which accessories are included?",
                "جعبه، شارژر و کابل را در نظر بگیر.",
                "Consider the box, charger, and cable.",
                listOf(
                    Triple("complete", "جعبه و لوازم کامل", "Box and accessories"),
                    Triple("partial", "بعضی لوازم موجود نیست", "Some items missing"),
                    Triple("unknown", "مشخص نیست", "Not sure")
                )
            )
        )
    }

@Composable
internal fun UsedDeviceAssessmentPanel(
    answers: UsedDeviceAssessmentAnswers,
    step: Int,
    isStarted: Boolean,
    showResult: Boolean,
    isAnalyzing: Boolean,
    estimate: UsedDeviceBuybackEstimate?,
    aiNote: String?,
    errorMessage: String?,
    hasMarketBasis: Boolean,
    isPersian: Boolean,
    onStart: () -> Unit,
    onSelectAnswer: (String, String) -> Unit,
    onBack: () -> Unit,
    onNext: () -> Unit,
    onCalculate: () -> Unit,
    onEditAnswers: () -> Unit,
    modifier: Modifier = Modifier
) {
    val questions = usedDeviceQuestions(answers)
    val currentStep = step.coerceIn(0, questions.lastIndex)
    val question = questions[currentStep]

    Card(
        modifier = modifier.fillMaxWidth().animateContentSize(),
        shape = RoundedCornerShape(26.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(17.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                androidx.compose.material3.Icon(
                    imageVector = Icons.Default.Assessment,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        if (isPersian) "ارزیابی هوشمند گوشی خودت" else "AI phone condition check",
                        color = MaterialTheme.colorScheme.onSurface,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        if (isPersian) "چند سؤال کوتاه؛ برای برآورد قیمت خرید گوشی" else "A few questions to estimate a buyback range",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            if (!isStarted) {
                Text(
                    if (isPersian) "وضعیت گوشی را مرحله‌به‌مرحله بررسی می‌کنیم. پاسخ‌ها برای تحلیل هوشمند استفاده می‌شوند و لازم نیست چیزی را که نمی‌دانی حدس بزنی." else "We will check your phone step by step. Your answers are used for an AI-assisted assessment; never guess an answer you do not know.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium,
                    lineHeight = 22.sp
                )
                Button(
                    onClick = onStart,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text(if (isPersian) "شروع ارزیابی گوشی" else "Start assessment")
                }
            } else if (showResult) {
                BuybackEstimateResult(
                    estimate = estimate,
                    aiNote = aiNote,
                    errorMessage = errorMessage,
                    hasMarketBasis = hasMarketBasis,
                    isPersian = isPersian,
                    isAnalyzing = isAnalyzing,
                    onEditAnswers = onEditAnswers
                )
            } else {
                Text(
                    if (isPersian) "مرحلهٔ ${currentStep + 1} از ${questions.size}" else "Step ${currentStep + 1} of ${questions.size}",
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                LinearProgressIndicator(
                    progress = { (currentStep + 1).toFloat() / questions.size.toFloat() },
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
                AnimatedContent(
                    targetState = question.key,
                    transitionSpec = {
                        (fadeIn(tween(180)) + slideInHorizontally(tween(180)) { it / 8 }) togetherWith
                            (fadeOut(tween(120)) + slideOutHorizontally(tween(120)) { -it / 8 })
                    },
                    label = "used device question"
                ) { key ->
                    val activeQuestion = questions.first { it.key == key }
                    Column(verticalArrangement = Arrangement.spacedBy(11.dp)) {
                        Text(
                            if (isPersian) activeQuestion.titleFa else activeQuestion.titleEn,
                            color = MaterialTheme.colorScheme.onSurface,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.semantics { heading() }
                        )
                        Text(
                            if (isPersian) activeQuestion.hintFa else activeQuestion.hintEn,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodySmall,
                            lineHeight = 18.sp
                        )
                        activeQuestion.options.forEach { option ->
                            val selected = when (activeQuestion.key) {
                                "battery" -> answers.battery
                                "screen" -> answers.screen
                                "screenUsability" -> answers.screenUsability
                                "body" -> answers.body
                                "functionality" -> answers.functionality
                                "repairHistory" -> answers.repairHistory
                                "repairComponent" -> answers.repairComponent
                                "accessories" -> answers.accessories
                                else -> "unknown"
                            } == option.first
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectAnswer(activeQuestion.key, option.first) },
                                label = {
                                    Text(
                                        if (isPersian) option.second else option.third,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    )
                                },
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onBack,
                        enabled = currentStep > 0,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                        shape = RoundedCornerShape(15.dp)
                    ) { Text(if (isPersian) "قبلی" else "Back") }
                    Button(
                        onClick = if (currentStep == questions.lastIndex) onCalculate else onNext,
                        enabled = !isAnalyzing,
                        modifier = Modifier.weight(1.3f).heightIn(min = 48.dp),
                        shape = RoundedCornerShape(15.dp)
                    ) {
                        Text(if (isPersian) { if (currentStep == questions.lastIndex) "محاسبهٔ برآورد" else "سؤال بعدی" } else { if (currentStep == questions.lastIndex) "Calculate estimate" else "Next question" })
                    }
                }
                Text(
                    if (isPersian) "قیمت نهایی پس از بررسی حضوری ممکن است تغییر کند." else "The final offer may change after an in-person inspection.",
                    color = MaterialTheme.colorScheme.outline,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

@Composable
private fun BuybackEstimateResult(
    estimate: UsedDeviceBuybackEstimate?,
    aiNote: String?,
    errorMessage: String?,
    hasMarketBasis: Boolean,
    isPersian: Boolean,
    isAnalyzing: Boolean,
    onEditAnswers: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (isAnalyzing) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                androidx.compose.material3.CircularProgressIndicator(modifier = Modifier.padding(3.dp), strokeWidth = 2.dp)
                Text(
                    if (isPersian) "هوش مصنوعی در حال بررسی پاسخ‌هاست…" else "AI is reviewing your answers…",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
        AnimatedVisibility(visible = estimate != null) {
            estimate?.let { result ->
                Card(
                    modifier = Modifier.fillMaxWidth().animateContentSize(),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Column(Modifier.padding(17.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                        Text(
                            if (isPersian) "برآورد قیمت خرید گوشی شما" else "Estimated phone buyback range",
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            formatMarketPriceDisplay(result.lowToman, isPersian) + (if (isPersian) " تا " else " – ") +
                                formatMarketPriceDisplay(result.highToman, isPersian),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Black,
                            lineHeight = 36.sp
                        )
                        Text(
                            if (isPersian) "سطح اطمینان: پایین • مبنا: قیمت بازار نو و وضعیت اعلام‌شده" else "Confidence: Low • Based on new-market price and reported condition",
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.84f),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (result.factors.isNotEmpty()) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.18f))
                            Text(
                                if (isPersian) "عوامل اثرگذار" else "Price factors",
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            result.factors.forEach { factor ->
                                Text(
                                    "• $factor",
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                        Text(
                            result.disclaimer,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.88f),
                            style = MaterialTheme.typography.bodySmall,
                            lineHeight = 19.sp
                        )
                    }
                }
            }
        }
        if (estimate == null && !isAnalyzing) {
            Text(
                if (hasMarketBasis) {
                    if (isPersian) "برای اعلام برآورد، پاسخ‌های بیشتری لازم است. موارد نامشخص را می‌توانی اصلاح کنی." else "More condition details are needed. You can revise any unknown answers."
                } else {
                    if (isPersian) "برای محاسبهٔ برآورد، ابتدا باید قیمت معتبر نسخهٔ دقیق گوشی در بازار دریافت شود. فعلاً عددی حدس نمی‌زنیم." else "A verified market price for the exact phone variant is required before estimating. No number is guessed."
                },
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
                lineHeight = 21.sp
            )
        }
        aiNote?.takeIf { it.isNotBlank() }?.let {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(17.dp)
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(
                        if (isPersian) "توضیح هوش مصنوعی" else "AI assessment",
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        it,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium,
                        lineHeight = 21.sp
                    )
                }
            }
        }
        errorMessage?.let {
            Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
        OutlinedButton(
            onClick = onEditAnswers,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            shape = RoundedCornerShape(15.dp)
        ) {
            Text(if (isPersian) "اصلاح پاسخ‌ها" else "Edit answers")
        }
    }
}
