package com.fishingpoints.domain.utils

import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import kotlin.math.PI
import kotlin.math.acos
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tan

enum class SolarCondition {
    NORMAL,
    POLAR_DAY,
    POLAR_NIGHT,
    UNKNOWN
}

data class SolarTimes(
    val sunrise: Instant?,
    val sunset: Instant?,
    val solarNoon: Instant,
    val dayLength: Duration,
    val condition: SolarCondition
)

object SolarCalculator {

    private const val ZENITH = 90.833

    /**
     * Основной метод расчёта солнечных событий.
     */
    fun calculate(
        latitude: Double,
        longitude: Double,
        date: LocalDate
    ): SolarTimes {

        require(latitude in -90.0..90.0) {
            "Invalid latitude"
        }

        require(longitude in -180.0..180.0) {
            "Invalid longitude"
        }

        val dayOfYear = date.dayOfYear

        // Дробный год.
        val daysInYear = if (date.isLeapYear) 366.0 else 365.0

        val gamma = 2.0 * PI / daysInYear *
                (dayOfYear - 1)

        // Уравнение времени.
        val equationOfTime = 229.18 * (
                0.000075 +
                        0.001868 * cos(gamma) -
                        0.032077 * sin(gamma) -
                        0.014615 * cos(2.0 * gamma) -
                        0.040849 * sin(2.0 * gamma)
                )

        // Склонение Солнца.
        val declination =
            0.006918 -
                    0.399912 * cos(gamma) +
                    0.070257 * sin(gamma) -
                    0.006758 * cos(2.0 * gamma) +
                    0.000907 * sin(2.0 * gamma) -
                    0.002697 * cos(3.0 * gamma) +
                    0.001480 * sin(3.0 * gamma)

        val latitudeRad = Math.toRadians(latitude)
        val zenithRad = Math.toRadians(ZENITH)

        val denominator =
            cos(latitudeRad) * cos(declination)

        val cosHourAngle =
            if (kotlin.math.abs(denominator) < 1e-12) {
                if (latitude > 0) Double.POSITIVE_INFINITY
                else Double.NEGATIVE_INFINITY
            } else {
                cos(zenithRad) / denominator -
                        tan(latitudeRad) * tan(declination)
            }

        // Солнечный полдень в UTC.
        val solarNoonUtcMinutes =
            720.0 - 4.0 * longitude - equationOfTime

        val utcMidnight = date
            .atStartOfDay(ZoneOffset.UTC)
            .toInstant()

        fun toInstant(minutes: Double): Instant {
            return utcMidnight.plusMillis(
                (minutes * 60_000.0).toLong()
            )
        }

        val solarNoon = toInstant(solarNoonUtcMinutes)

        // Полярная ночь.
        if (cosHourAngle >= 1.0) {
            return SolarTimes(
                sunrise = null,
                sunset = null,
                solarNoon = solarNoon,
                dayLength = Duration.ZERO,
                condition = SolarCondition.POLAR_NIGHT
            )
        }

        // Полярный день.
        if (cosHourAngle <= -1.0) {
            return SolarTimes(
                sunrise = null,
                sunset = null,
                solarNoon = solarNoon,
                dayLength = Duration.ofHours(24),
                condition = SolarCondition.POLAR_DAY
            )
        }

        // Ограничиваем значение из-за погрешностей Double.
        val hourAngle = Math.toDegrees(
            acos(cosHourAngle.coerceIn(-1.0, 1.0))
        )


        // Часовой угол переводим в минуты.
        val halfDayMinutes = hourAngle * 4.0

        val sunriseUtcMinutes =
            solarNoonUtcMinutes - halfDayMinutes

        val sunsetUtcMinutes =
            solarNoonUtcMinutes + halfDayMinutes

        val sunrise = toInstant(sunriseUtcMinutes)
        val sunset = toInstant(sunsetUtcMinutes)

        val dayLength = Duration.between(
            sunrise,
            sunset
        )

        return SolarTimes(
            sunrise = sunrise,
            sunset = sunset,
            solarNoon = solarNoon,
            dayLength = dayLength,
            condition = SolarCondition.NORMAL
        )
    }
}
