package com.sepehrirl.phonexray.ai

/**
 * Creates a stable app-side identity from Android-reported values.
 * It does not infer a commercial name or a retail variant.
 */
internal fun buildIranMarketModelKey(manufacturer: String?, model: String?): String? {
    val normalizedModel = model?.trim()?.lowercase()?.replace(Regex("[^a-z0-9]+"), "-")?.trim('-')
        ?.takeIf { it.isNotBlank() } ?: return null
    val normalizedManufacturer = manufacturer?.trim()?.lowercase()
        ?.replace(Regex("[^a-z0-9]+"), "-")?.trim('-')
        ?.takeIf { it.isNotBlank() }
    return listOfNotNull(normalizedManufacturer, normalizedModel).joinToString("-")
        .take(120).takeIf { it.length >= 2 }
}

internal fun buildIranMarketModelLabel(manufacturer: String?, model: String?): String? {
    val modelName = model?.trim()?.takeIf { it.isNotBlank() } ?: return null
    return listOfNotNull(manufacturer?.trim()?.takeIf { it.isNotBlank() }, modelName)
        .joinToString(" ").take(160)
}

internal data class IranMarketDeviceVariant(val ramGb: Int, val storageGb: Int)

/**
 * Reads only explicit installed-capacity fields from the diagnostics context.
 * Available/free memory and used storage are deliberately not treated as capacities.
 */
internal fun extractIranMarketDeviceVariant(deviceFacts: String): IranMarketDeviceVariant? {
    fun find(pattern: Regex): Int? = pattern.find(deviceFacts)?.groupValues?.getOrNull(1)
        ?.toIntOrNull()?.takeIf { it in 1..4096 }

    val ram = find(Regex(
        "(?im)^(?:installed\\s+ram|physical\\s+ram|ram\\s+capacity|total\\s+ram)\\s*[:=]\\s*(\\d{1,4})\\s*(?:gb|gib)\\b"
    )) ?: return null
    val storage = find(Regex(
        "(?im)^(?:internal\\s+storage\\s+capacity|storage\\s+capacity|total\\s+storage)\\s*[:=]\\s*(\\d{1,4})\\s*(?:gb|gib)\\b"
    )) ?: return null
    if (ram > 512 || storage > 4096) return null
    return IranMarketDeviceVariant(ramGb = ram, storageGb = storage)
}
