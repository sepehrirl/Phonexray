package com.sepehrirl.phonexray.ai

import kotlin.math.roundToLong

/**
 * Owner-reported condition answers used by the guided buyback assessment.
 * These are self-reported inputs, not hardware measurements.
 */
data class UsedDeviceAssessmentAnswers(
    val battery: String = "unknown",
    val body: String = "unknown",
    val screen: String = "unknown",
    val functionality: String = "unknown",
    val repairHistory: String = "unknown",
    val accessories: String = "unknown",
    val screenUsability: String = "unknown",
    val repairComponent: String = "unknown"
) {
    fun hasAnyKnownAnswer(): Boolean = listOf(
        battery, body, screen, functionality, repairHistory, accessories
    ).any { it != "unknown" } ||
        (screen == "damaged" && screenUsability != "unknown") ||
        (repairHistory == "repaired" && repairComponent != "unknown")

    fun toLegacyCondition(): UsedDeviceCondition = UsedDeviceCondition(
        battery = when (battery) {
            "good" -> "good"
            "worn", "replaced" -> "worn"
            else -> "unknown"
        },
        body = when (body) {
            "good" -> "good"
            "fair" -> "fair"
            "damaged" -> "damaged"
            else -> "unknown"
        },
        screen = when (screen) {
            "good" -> "good"
            "fair", "replaced" -> "fair"
            "damaged" -> "damaged"
            else -> "unknown"
        },
        accessories = when (accessories) {
            "complete" -> "complete"
            "partial" -> "partial"
            else -> "unknown"
        },
        functionality = functionality,
        repairHistory = repairHistory,
        screenUsability = screenUsability,
        repairComponent = repairComponent
    )

    fun toAiContext(isPersian: Boolean): String = if (isPersian) {
        buildString {
            appendLine("ارزیابی خوداظهاری گوشی کارکرده (اندازه‌گیری سخت‌افزاری نیست):")
            appendLine("باتری: $battery")
            appendLine("بدنه: $body")
            appendLine("نمایشگر: $screen")
            appendLine("عملکرد: $functionality")
            appendLine("سابقه تعمیر یا رطوبت: $repairHistory")
            appendLine("لوازم همراه: $accessories")
            appendLine("کارکرد نمایشگر آسیب‌دیده: $screenUsability")
            appendLine("قطعهٔ تعمیرشده: $repairComponent")
        }.trim()
    } else {
        buildString {
            appendLine("Owner-reported used-device condition (not hardware measurements):")
            appendLine("Battery: $battery")
            appendLine("Body: $body")
            appendLine("Display: $screen")
            appendLine("Functionality: $functionality")
            appendLine("Repair or liquid history: $repairHistory")
            appendLine("Accessories: $accessories")
            appendLine("Damaged display usability: $screenUsability")
            appendLine("Repaired component: $repairComponent")
        }.trim()
    }
}

data class UsedDeviceBuybackEstimate(
    val lowToman: Long,
    val highToman: Long,
    val confidence: String,
    val basis: String,
    val factors: List<String>,
    val disclaimer: String
)

/**
 * Conservative first-pass dealer-buyback heuristic.
 *
 * The available market endpoint currently returns new-phone listings, not dealer buyback quotes.
 * The 52–66% baseline and condition deductions are therefore explicitly heuristic, low-confidence
 * assumptions. They must not be presented as a binding offer or as observed used-phone prices.
 * A verified used-comparable dataset should replace this policy when it becomes available.
 */
fun calculateUsedDeviceBuybackEstimate(
    marketMedianToman: Long?,
    answers: UsedDeviceAssessmentAnswers,
    isPersian: Boolean = true
): UsedDeviceBuybackEstimate? {
    val median = marketMedianToman?.takeIf { it in 100_000L..1_000_000_000_000L } ?: return null
    if (!answers.hasAnyKnownAnswer()) return null

    val valid = answers.battery in setOf("unknown", "good", "worn", "replaced") &&
        answers.body in setOf("unknown", "good", "fair", "damaged") &&
        answers.screen in setOf("unknown", "good", "fair", "replaced", "damaged") &&
        answers.functionality in setOf("unknown", "all_work", "minor_issue", "major_issue") &&
        answers.repairHistory in setOf("unknown", "none", "repaired", "liquid_damage") &&
        answers.accessories in setOf("unknown", "complete", "partial") &&
        answers.screenUsability in setOf("unknown", "works", "touch_issue", "not_working") &&
        answers.repairComponent in setOf("unknown", "battery", "screen", "board", "other")
    if (!valid) return null

    var penalty = 0.0
    val factors = mutableListOf<String>()

    when (answers.battery) {
        "worn" -> { penalty += 0.05; factors += if (isPersian) "باتری فرسوده" else "Worn battery" }
        "replaced" -> { penalty += 0.025; factors += if (isPersian) "باتری تعویض‌شده" else "Replaced battery" }
        "unknown" -> { penalty += 0.02; factors += if (isPersian) "سلامت باتری نامشخص" else "Battery health unknown" }
    }
    when (answers.body) {
        "fair" -> { penalty += 0.04; factors += if (isPersian) "خط‌وخش بدنه" else "Body wear" }
        "damaged" -> { penalty += 0.10; factors += if (isPersian) "آسیب بدنه" else "Body damage" }
        "unknown" -> { penalty += 0.02; factors += if (isPersian) "وضعیت بدنه نامشخص" else "Body condition unknown" }
    }
    when (answers.screen) {
        "fair" -> { penalty += 0.05; factors += if (isPersian) "خط‌وخش نمایشگر" else "Display scratches" }
        "replaced" -> { penalty += 0.07; factors += if (isPersian) "نمایشگر تعویض‌شده" else "Replaced display" }
        "damaged" -> { penalty += 0.17; factors += if (isPersian) "آسیب نمایشگر" else "Display damage" }
        "unknown" -> { penalty += 0.03; factors += if (isPersian) "وضعیت نمایشگر نامشخص" else "Display condition unknown" }
    }
    when (answers.functionality) {
        "minor_issue" -> { penalty += 0.06; factors += if (isPersian) "ایراد جزئی عملکردی" else "Minor functional issue" }
        "major_issue" -> { penalty += 0.16; factors += if (isPersian) "ایراد مهم عملکردی" else "Major functional issue" }
        "unknown" -> { penalty += 0.03; factors += if (isPersian) "عملکرد کامل بررسی نشده" else "Functionality not fully checked" }
    }
    when (answers.repairHistory) {
        "repaired" -> { penalty += 0.04; factors += if (isPersian) "سابقه تعمیر" else "Repair history" }
        "liquid_damage" -> { penalty += 0.14; factors += if (isPersian) "سابقه تماس با رطوبت" else "Liquid exposure history" }
        "unknown" -> { penalty += 0.02; factors += if (isPersian) "سابقه تعمیر نامشخص" else "Repair history unknown" }
    }
    if (answers.screen == "damaged") {
        when (answers.screenUsability) {
            "touch_issue" -> { penalty += 0.04; factors += if (isPersian) "اختلال تاچ نمایشگر" else "Display touch issue" }
            "not_working" -> { penalty += 0.12; factors += if (isPersian) "نمایشگر یا تاچ از کار افتاده" else "Display or touch not working" }
            "unknown" -> { penalty += 0.02; factors += if (isPersian) "کارکرد نمایشگر آسیب‌دیده نامشخص" else "Damaged display usability unknown" }
        }
    }
    if (answers.repairHistory == "repaired") {
        when (answers.repairComponent) {
            "screen" -> { penalty += 0.03; factors += if (isPersian) "تعمیر نمایشگر" else "Display repair" }
            "board" -> { penalty += 0.10; factors += if (isPersian) "تعمیر برد" else "Mainboard repair" }
            "battery" -> { penalty += 0.02; factors += if (isPersian) "تعمیر باتری" else "Battery repair" }
            "other" -> { penalty += 0.04; factors += if (isPersian) "تعمیر قطعه" else "Component repair" }
            "unknown" -> { penalty += 0.01; factors += if (isPersian) "قطعهٔ تعمیرشده نامشخص" else "Repaired component unknown" }
        }
    }
    when (answers.accessories) {
        "partial" -> { penalty += 0.01; factors += if (isPersian) "لوازم همراه ناقص" else "Incomplete accessories" }
        "unknown" -> { penalty += 0.01; factors += if (isPersian) "لوازم همراه مشخص نیست" else "Accessories unknown" }
    }

    val lowFactor = (0.52 - penalty).coerceIn(0.18, 0.52)
    val highFactor = (0.66 - penalty).coerceIn(0.30, 0.66)
    val low = (median * lowFactor).roundToNearestHundredThousand()
    val high = (median * highFactor).roundToNearestHundredThousand().coerceAtLeast(low)

    return UsedDeviceBuybackEstimate(
        lowToman = low,
        highToman = high,
        confidence = "low",
        basis = "new_market_heuristic",
        factors = factors,
        disclaimer = if (isPersian) {
            "این فقط برآورد اولیه بر پایهٔ قیمت بازار گوشی نو و پاسخ‌های شماست؛ پیشنهاد قطعی خرید نیست و پس از بررسی حضوری ممکن است تغییر کند."
        } else {
            "This is a preliminary estimate based on the new-market price and your answers, not a binding buyback offer. An in-person inspection may change it."
        }
    )
}

private fun Double.roundToNearestHundredThousand(): Long =
    (this / 100_000.0).roundToLong() * 100_000L
