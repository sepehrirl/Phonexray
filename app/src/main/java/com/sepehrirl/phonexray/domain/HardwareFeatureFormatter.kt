package com.sepehrirl.phonexray.domain

object HardwareFeatureFormatter {
    fun normalize(features: List<String>): List<String> =
        features.filter(String::isNotBlank).distinct().sorted()
}
