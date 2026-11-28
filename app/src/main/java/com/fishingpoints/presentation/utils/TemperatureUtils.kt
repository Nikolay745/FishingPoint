package com.fishingpoints.presentation.utils

import com.fishingpoints.presentation.screens.settings.TemperatureUnit

fun Double.toDisplayTemperature(unit: TemperatureUnit): Double {
    return when (unit) {
        TemperatureUnit.CELSIUS -> this
        TemperatureUnit.FAHRENHEIT -> this * 9.0 / 5.0 + 32.0
    }
}

fun Double.toCelsius(unit: TemperatureUnit): Double {
    return when (unit) {
        TemperatureUnit.CELSIUS -> this
        TemperatureUnit.FAHRENHEIT -> (this - 32.0) * 5.0 / 9.0
    }
}

fun TemperatureUnit.symbol(): String {
    return when (this) {
        TemperatureUnit.CELSIUS -> "°C"
        TemperatureUnit.FAHRENHEIT -> "°F"
    }
}

fun TemperatureUnit.minTemperature(): Double {
    return when (this) {
        TemperatureUnit.CELSIUS -> -2.0
        TemperatureUnit.FAHRENHEIT -> 28.4
    }
}

fun TemperatureUnit.maxTemperature(): Double {
    return when (this) {
        TemperatureUnit.CELSIUS -> 35.0
        TemperatureUnit.FAHRENHEIT -> 95.0
    }
}
