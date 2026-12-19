package com.sepehrirl.phonexray.ai

import java.util.Locale

/**
 * A cheap, deterministic client-side boundary. Unrelated prompts are rejected
 * before PhoneXray creates a network request; the Worker repeats this check.
 */
object PhoneXrayAiScopeGuard {
    private val persianTopics = listOf(
        "گوشی", "گوشیم", "گوشی من", "گوشی ام", "موبایل", "تلفن", "اندروید", "باتری", "باتریم", "شارژم", "شارژ", "داغ", "دما",
        "حرارت", "پردازنده", "حافظه", "ذخیره سازی", "نمایشگر", "صفحه نمایش",
        "روشنایی", "نرخ نوسازی", "حسگر", "سنسور", "دوربین", "شبکه", "وای فای",
        "بلوتوث", "آنتن", "سیگنال", "سیستم عامل", "فونیکس", "فونیکس ری",
        "فونیکسری", "phonexray", "گزارش", "تشخیص", "عیب یابی", "مشکل گوشی",
        "خطای گوشی", "کند", "هنگ", "خاموش", "روشن نمی", "کار نمی کند",
        "تنظیمات گوشی", "به روزرسانی اندروید", "آپدیت گوشی", "نصب برنامه",
        "مجوز برنامه", "اسپیکر", "بلندگو", "میکروفون", "میکروفن", "تاچ",
        "لمس", "شارژر", "کابل", "سیم کارت", "سیمکارت", "usb", "otg",
        "هوش مصنوعی فونیکس", "دستیار فونیکس"
    )
    private val englishTopics = setOf(
        "android", "phone", "phones", "mobile", "smartphone", "battery",
        "charging", "charger", "overheating", "temperature", "cpu", "gpu",
        "ram", "storage", "display", "screen", "sensor", "camera", "wifi",
        "bluetooth", "signal", "network", "phonexray", "xray", "diagnostic",
        "diagnostics", "troubleshoot", "troubleshooting", "crash", "reboot",
        "restart", "boot", "permission", "update", "speaker", "microphone",
        "touchscreen", "usb", "otg", "sim", "settings"
    )
    private val introductions = listOf(
        "سلام", "درود", "صبح بخیر", "عصر بخیر", "شب بخیر",
        "تو کی هستی", "شما کی هستید", "خودت رو معرفی", "خودت را معرفی",
        "چه کاری انجام میدی", "چه کارهایی بلدی", "چه کمکی می کنی",
        "چه کمکی میکنی", "hello", "hi", "hey", "who are you",
        "what can you do", "introduce yourself"
    )
    private val followUps = listOf(
        "چرا", "چطور", "چجوری", "بیشتر توضیح بده", "یعنی چی", "مثال بزن",
        "راه حلش چیه", "چیکار کنم", "چه کار کنم", "بعدش چی", "این یعنی چی",
        "کدوم بهتره", "چقدر", "ادامه بده", "متوجه نشدم", "واضح تر",
        "خلاصه کن", "چطور بررسی کنم", "چطور تست کنم", "چطور درستش کنم",
        "چطور حلش کنم", "چطور بفهمم", "چطور انجام بدم", "باید چیکار کنم",
        "میشه بیشتر توضیح بدی", "ساده تر بگو", "why", "how so", "explain more",
        "what does that mean", "give an example", "what should i do",
        "which is better", "how do i check", "how do i test", "how can i fix it",
        "what next", "continue", "summarize", "more detail"
    )

    fun isAllowed(question: String, previousMessages: List<AiChatMessage> = emptyList()): Boolean {
        val normalized = normalize(question)
        if (normalized.isBlank()) return false
        val greetings = listOf("سلام", "درود", "صبح بخیر", "عصر بخیر", "شب بخیر")
        val isGreeting = greetings.any { normalized == normalize(it) }
        val isIntroduction = introductions.filterNot { it in greetings }.any { term ->
            val candidate = normalize(term)
            normalized == candidate || (candidate.length > 5 && normalized.contains(candidate))
        }
        if (matchesTopic(normalized) || isGreeting || isIntroduction) return true
        val isFollowUp = followUps.any { normalized == normalize(it) }
        return isFollowUp && previousMessages.any { it.role == "user" && matchesTopic(normalize(it.content)) }
    }

    private fun matchesTopic(normalized: String): Boolean {
        if (persianTopics.any { normalized.contains(normalize(it)) }) return true
        val words = normalized.split(' ').toSet()
        return englishTopics.any { it in words }
    }

    private fun normalize(value: String): String = value
        .lowercase(Locale.ROOT)
        .replace('ي', 'ی')
        .replace('ك', 'ک')
        .replace('\u200c', ' ')
        .replace(Regex("[^\\p{L}\\p{N}]+"), " ")
        .trim()
        .replace(Regex("\\s+"), " ")
}
