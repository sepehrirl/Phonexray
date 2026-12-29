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
 * Mirrors Android's StorageManager primary-capacity rounding without calling hidden APIs.
 * The input must be the combined /data + /system capacity, never free space or /data alone.
 */
internal fun roundPrimaryStorageCapacityBytes(sizeBytes: Long): Long? {
    if (sizeBytes <= 0L) return null
    var value = 1L
    var multiplier = 1L
    while (value <= Long.MAX_VALUE / multiplier && value * multiplier < sizeBytes) {
        value *= 2L
        if (value > 512L) {
            value = 1L
            if (multiplier > Long.MAX_VALUE / 1_000L) return null
            multiplier *= 1_000L
        }
    }
    return value * multiplier
}

/**
 * Reads only device-reported capacity fields.
 * ActivityManager.totalMem is mapped to a nominal RAM class only when exactly one standard
 * class is plausible. Internal storage is accepted only from the Android primary-capacity
 * field generated from /data + /system. StatFs /data alone is deliberately rejected.
 */
internal fun extractIranMarketDeviceVariant(deviceFacts: String): IranMarketDeviceVariant? {
    fun explicitGb(labels: String): Int? {
        val pattern = Regex(
            "(?im)^(?:$labels)\\s*[:=]\\s*(\\d{1,4})\\s*(?:gb|gib)\\b"
        )
        return pattern.find(deviceFacts)?.groupValues?.getOrNull(1)
            ?.toIntOrNull()?.takeIf { it in 1..4096 }
    }

    fun bytes(label: String): Long? {
        val pattern = Regex("(?im)^$label\\s*[:=]\\s*(\\d{1,19})\\s*$")
        return pattern.find(deviceFacts)?.groupValues?.getOrNull(1)?.toLongOrNull()?.takeIf { it > 0L }
    }

    val explicitRam = explicitGb("installed\\s+ram|physical\\s+ram|ram\\s+capacity")
    val memoryBytes = bytes("Total memory \\(bytes\\)")
    val detectedRam = explicitRam ?: memoryBytes?.let(::nominalRamClassGb) ?: return null

    val explicitStorage = explicitGb("internal\\s+storage\\s+capacity|storage\\s+capacity")
    val storageBytes = bytes("Internal storage capacity \\(bytes\\)")
    val detectedStorage = explicitStorage ?: storageBytes?.let(::nominalStorageClassGb) ?: return null

    if (detectedRam > 512 || detectedStorage > 4096) return null
    return IranMarketDeviceVariant(ramGb = detectedRam, storageGb = detectedStorage)
}

private fun nominalRamClassGb(memoryBytes: Long): Int? {
    val candidates = listOf(2, 3, 4, 6, 8, 12, 16, 24, 32)
        .map { gb -> gb to memoryBytes.toDouble() / (gb * 1_000_000_000.0) }
        .filter { (_, ratio) -> ratio in 0.80..1.02 }
        .sortedBy { (_, ratio) -> kotlin.math.abs(1.0 - ratio) }
    val best = candidates.firstOrNull() ?: return null
    val second = candidates.getOrNull(1)
    if (second != null && kotlin.math.abs(1.0 - second.second) - kotlin.math.abs(1.0 - best.second) < 0.08) {
        return null
    }
    return best.first
}

private fun nominalStorageClassGb(storageBytes: Long): Int? {
    val candidates = listOf(16, 32, 64, 128, 256, 512, 1_000, 2_000)
    return candidates.firstOrNull { candidate ->
        storageBytes == candidate.toLong() * 1_000_000_000L
    }
}
