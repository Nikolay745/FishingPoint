package com.fishingpoints.domain.utils

import com.fishingpoints.data.local.entity.LocationEntity
import com.fishingpoints.data.local.enums.Season
import com.fishingpoints.data.local.enums.TimeOfDay
import java.time.Clock
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import java.time.Month
import java.time.ZonedDateTime
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FishingCalendar @Inject constructor(
    private val clock: Clock
) {

    /**
     * ============================================================
     * CURRENT TIME текущее время
     * ============================================================
     *
     * Получает текущее время именно в часовом поясе локации.
     */
    fun now(location: LocationEntity): ZonedDateTime {
        return ZonedDateTime.now(clock)
            .withZoneSameInstant(location.zoneId)
    }

    /**
     * ============================================================
     * DAY INFO
     * ============================================================
     */
    fun getDayInfo(
        location: LocationEntity,
        date: LocalDate = now(location).toLocalDate()
    ): DayInfo {

        val currentDateTime = now(location)

        val currentLocalTime =
            if (currentDateTime.toLocalDate() == date) {
                currentDateTime.toLocalTime()
            } else {
                LocalTime.NOON
            }

        val solarTimes = SolarCalculator.calculate(
            latitude = location.lat,
            longitude = location.lon,
            date = date
        )

        return DayInfo(
            date = date,

            sunrise = solarTimes.sunrise
                ?.atZone(location.zoneId),

            sunset = solarTimes.sunset
                ?.atZone(location.zoneId),

            solarNoon = solarTimes.solarNoon
                .atZone(location.zoneId),

            currentLocalTime = currentLocalTime,

            dayLength = solarTimes.dayLength,

            season = getSeason(date),

            solarCondition = solarTimes.condition
        )
    }


    /**
     * ============================================================
     * TIME OF DAY к какому периоду суток относится указанное время
     * ============================================================
     */
    fun getTimeOfDay(
        location: LocationEntity,
        dateTime: ZonedDateTime = now(location)
    ): TimeOfDay {

        val localDateTime =
            dateTime.withZoneSameInstant(location.zoneId)

        val dayInfo = getDayInfo(
            location = location,
            date = localDateTime.toLocalDate()
        )

        return determineTimeOfDay(
            currentTime = localDateTime,
            dayInfo = dayInfo
        )
    }


    /**
     * ============================================================
     * TIME OF DAY CALCULATION Здесь происходит разделение суток на семь периодов
     * ============================================================
     */

    private fun determineTimeOfDay(
        currentTime: ZonedDateTime,
        dayInfo: DayInfo
    ): TimeOfDay {

        // Полярная ночь.
        if (dayInfo.solarCondition == SolarCondition.POLAR_NIGHT) {
            return TimeOfDay.NIGHT
        }

        // Полярный день.
        if (dayInfo.solarCondition == SolarCondition.POLAR_DAY) {
            return TimeOfDay.DAY
        }

        val sunrise = dayInfo.sunrise ?: return TimeOfDay.NIGHT
        val sunset = dayInfo.sunset ?: return TimeOfDay.NIGHT

        val current = currentTime.toInstant()

        val solarNoon = dayInfo.solarNoon

        // Защита от некорректных данных.
        if (!sunset.isAfter(sunrise)) {
            return TimeOfDay.NIGHT
        }

        // Конец рассвета.
        val dawnEnd = minOf(sunrise.plusHours(2), sunset)

        // Конец утра.
        val morningEnd = maxOf(
            dawnEnd,
            solarNoon.minusHours(2)
        ).let { minOf(it, sunset) }

        // Конец дневного периода.
        val dayEnd = maxOf(
            morningEnd,
            solarNoon.plusHours(2)
        ).let { minOf(it, sunset) }

        // Начало вечера.
        val eveningStart = maxOf(
            dayEnd,
            sunset.minusHours(2)
        ).let { minOf(it, sunset) }

        // Конец сумерек.
        val duskEnd = sunset.plusHours(2)

        return when {

            current.isBefore(sunrise.toInstant()) ->
                TimeOfDay.NIGHT

            current.isBefore(dawnEnd.toInstant()) ->
                TimeOfDay.DAWN

            current.isBefore(morningEnd.toInstant()) ->
                TimeOfDay.MORNING

            current.isBefore(dayEnd.toInstant()) ->
                TimeOfDay.DAY

            current.isBefore(eveningStart.toInstant()) ->
                TimeOfDay.AFTERNOON

            current.isBefore(sunset.toInstant()) ->
                TimeOfDay.EVENING

            current.isBefore(duskEnd.toInstant()) ->
                TimeOfDay.DUSK

            else ->
                TimeOfDay.NIGHT
        }
    }


    /**
     * ============================================================
     * SEASON Определение времени года
     * ============================================================
     */
    fun getSeason(date: LocalDate): Season {

        return when (date.month) {

            Month.MARCH,
            Month.APRIL,
            Month.MAY -> {
                Season.SPRING
            }

            Month.JUNE,
            Month.JULY,
            Month.AUGUST -> {
                Season.SUMMER
            }

            Month.SEPTEMBER,
            Month.OCTOBER,
            Month.NOVEMBER -> {
                Season.AUTUMN
            }

            else -> {
                Season.WINTER
            }
        }
    }
}

/**
 * Класс для хранения информации о световом дне
 */
data class DayInfo(
    val date: LocalDate,
    val sunrise: ZonedDateTime?,
    val sunset: ZonedDateTime?,
    val solarNoon: ZonedDateTime,
    val currentLocalTime: LocalTime,
    val dayLength: Duration,
    val season: Season,
    val solarCondition: SolarCondition
) {

    fun getDayLengthFormatted(): String {

        val hours = dayLength.toHours()

        val minutes = dayLength.toMinutes() % 60

        return "$hours часов $minutes минут"
    }
}

