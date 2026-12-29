package com.sepehrirl.phonexray.ai

/**
 * Creates a stable Iranian-market lookup key only from Android-reported identity fields.
 * It deliberately does not infer storage, region, RAM, or a commercial retail variant.
 */
internal fun buildIranMarketModelKey(
    manufacturer: String?,
    model: String?
): String? {
    val normalizedModel = model?.trim()?.lowercase()?.replace(Regex("[^a-z0-9]+"), "-")?.trim('-')
        ?.takeIf { it.isNotBlank() } ?: return null
    val normalizedManufacturer = manufacturer?.trim()?.lowercase()
        ?.replace(Regex("[^a-z0-9]+"), "-")?.trim('-')
        ?.takeIf { it.isNotBlank() }
    return listOfNotNull(normalizedManufacturer, normalizedModel)
        .joinToString("-")
        .take(120)
        .takeIf { it.length >= 2 }
}

internal fun buildIranMarketModelLabel(manufacturer: String?, model: String?): String? {
    val modelName = model?.trim()?.takeIf { it.isNotBlank() } ?: return null
    return listOfNotNull(manufacturer?.trim()?.takeIf { it.isNotBlank() }, modelName)
        .joinToString(" ")
        .take(160)
}
