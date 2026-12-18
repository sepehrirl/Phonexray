package com.sepehrirl.phonexray.domain

object SensorTypeLabels {
    fun label(type: Int): String = when (type) {
        1 -> "Accelerometer"
        2 -> "Magnetic field"
        3 -> "Orientation (legacy)"
        4 -> "Gyroscope"
        5 -> "Light"
        6 -> "Pressure"
        8 -> "Proximity"
        9 -> "Gravity"
        10 -> "Linear acceleration"
        11 -> "Rotation vector"
        12 -> "Relative humidity"
        13 -> "Ambient temperature"
        14 -> "Magnetic field (uncalibrated)"
        15 -> "Game rotation vector"
        16 -> "Gyroscope (uncalibrated)"
        17 -> "Significant motion"
        18 -> "Step detector"
        19 -> "Step counter"
        20 -> "Geomagnetic rotation vector"
        21 -> "Heart rate"
        28 -> "Motion detect"
        29 -> "Heart beat"
        30 -> "Dynamic sensor metadata"
        31 -> "Additional information"
        else -> "Sensor type $type"
    }
}
