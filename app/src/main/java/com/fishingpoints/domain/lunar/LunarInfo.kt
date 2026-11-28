package com.fishingpoints.domain.lunar

import com.fishingpoints.presentation.screens.main.solunar.SolunarPeriod
import java.time.LocalDate
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter


data class LunarInfo(

    val phase: MoonPhase,
    val phaseName: String,
    val illumination: Double,
    val recommendation: String,

    val moonrise: ZonedDateTime?,
    val moonset: ZonedDateTime?,

    val isAboveHorizon: Boolean,
    val moonAltitude: Double,

    val nextEventName: String,
    val nextEventTime: ZonedDateTime?,

    // Солунарные периоды
    val majorPeriods: List<SolunarPeriod>,
    val minorPeriods: List<SolunarPeriod>,

    val fishingForecast: LunarFishingForecast


)

enum class SolunarActivityStatus {
    ACTIVE,
    UPCOMING,
    FINISHED,
    NO_PERIODS
}



data class LunarFishingForecast(
    val title: String,
    val description: String,
    val currentActivity: Boolean,
    val nextPeriodName: String?,
    val nextPeriodStart: ZonedDateTime?,
    val todayPeriodsCount: Int
)

enum class SolunarActivityLevel {
    MAJOR,
    MINOR,
    NONE
}

data class SolunarInfluence(
    val level: SolunarActivityLevel,
    val coefficient: Double,
    val description: String
)


