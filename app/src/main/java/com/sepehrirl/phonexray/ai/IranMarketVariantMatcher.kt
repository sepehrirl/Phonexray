package com.sepehrirl.phonexray.ai

import java.util.Locale

private val persianDigits = "۰۱۲۳۴۵۶۷۸۹"
private val arabicDigits = "٠١٢٣٤٥٦٧٨٩"

internal fun isExactDigikalaVariant(
    title: String,
    brand: String,
    model: String,
    ramGb: Int,
    storageGb: Int
): Boolean {
    if (title.isBlank() || brand.isBlank() || model.isBlank() || ramGb <= 0 || storageGb <= 0) return false
    val normalizedTitle = normalizeMarketMatchText(title)
    if (isUsedMarketProductTitle(normalizedTitle)) return false
    if (!brandAliases(brand).any { normalizeMarketMatchText(it) in normalizedTitle }) return false

    val normalizedModelCode = normalizeMarketMatchText(model).replace(" ", "")
    if (normalizedModelCode == "sma155f" && "5g" in normalizedTitle) return false
    val modelAliases = modelAliases(model)
    if (modelAliases.none { normalizeMarketMatchText(it) in normalizedTitle }) return false

    val ramPattern = Regex("(?<!\\d)$ramGb\\s*(?:gb|گیگ(?:ابایت)?)(?![\\p{L}\\d])|(?:ram|رم)\\s*$ramGb(?!\\d)")
    val storagePattern = Regex("(?<!\\d)$storageGb\\s*(?:gb|گیگ(?:ابایت)?)(?![\\p{L}\\d])|(?:storage|حافظه|ظرفیت)\\s*$storageGb(?!\\d)")
    val slashVariant = Regex("(?<!\\d)$ramGb(?:\\s*gb)?\\s+$storageGb(?:\\s*gb)?(?!\\d)|(?<!\\d)$storageGb(?:\\s*gb)?\\s+$ramGb(?:\\s*gb)?(?!\\d)").containsMatchIn(normalizedTitle)
    val ramMatches = slashVariant || ramPattern.containsMatchIn(normalizedTitle)
    val storageMatches = slashVariant || storagePattern.containsMatchIn(normalizedTitle)
    return ramMatches && storageMatches
}

internal fun isKnownDigikalaModelCode(model: String): Boolean {
    val normalized = normalizeMarketMatchText(model).replace(" ", "")
    return normalized == "sma155f" || normalized == "sma156b"
}

internal fun isUsedMarketProductTitle(title: String): Boolean {
    val normalized = normalizeMarketMatchText(title)
    return listOf("کارکرده", "دست دوم", "استوک", "used", "refurbished", "renewed")
        .any { normalizeMarketMatchText(it) in normalized }
}

internal fun normalizeMarketMatchText(value: String): String {
    val convertedDigits = buildString(value.length) {
        value.forEach { character ->
            val persianIndex = persianDigits.indexOf(character)
            val arabicIndex = arabicDigits.indexOf(character)
            append(
                when {
                    persianIndex >= 0 -> persianIndex.toString()
                    arabicIndex >= 0 -> arabicIndex.toString()
                    else -> character
                }
            )
        }
    }
    return convertedDigits
        .lowercase(Locale.ROOT)
        .replace('ي', 'ی')
        .replace('ك', 'ک')
        .replace(Regex("[^\\p{L}\\p{N}]+"), " ")
        .trim()
        .replace(Regex("\\s+"), " ")
}

private fun brandAliases(brand: String): List<String> {
    return when (normalizeMarketMatchText(brand).replace(" ", "")) {
        "samsung" -> listOf("Samsung", "سامسونگ")
        "xiaomi" -> listOf("Xiaomi", "شیائومی", "شیاومی")
        "apple" -> listOf("Apple", "اپل")
        "huawei" -> listOf("Huawei", "هواوی")
        "honor" -> listOf("Honor", "آنر")
        "motorola" -> listOf("Motorola", "موتورولا")
        "oppo" -> listOf("Oppo", "اوپو")
        "vivo" -> listOf("Vivo", "ویوو")
        "realme" -> listOf("Realme", "ریلمی")
        "nokia" -> listOf("Nokia", "نوکیا")
        "oneplus" -> listOf("OnePlus", "وان پلاس")
        "nothing" -> listOf("Nothing", "ناتینگ")
        else -> listOf(brand)
    }
}

private fun modelAliases(model: String): List<String> {
    return when (normalizeMarketMatchText(model).replace(" ", "")) {
        "sma155f" -> listOf("Galaxy A15 4G", "گلکسی A15 4G", "A15 4G", "A15")
        "sma156b" -> listOf("Galaxy A15 5G", "گلکسی A15 5G")
        else -> listOf(model)
    }
}
