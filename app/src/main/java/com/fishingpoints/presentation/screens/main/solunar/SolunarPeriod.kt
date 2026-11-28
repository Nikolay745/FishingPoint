package com.fishingpoints.presentation.screens.main.solunar

import com.fishingpoints.core.network.CombinedFishingForecast
import com.fishingpoints.core.network.FishingForecast
import com.fishingpoints.core.network.SolunarFishingOverlap
import com.fishingpoints.domain.lunar.LunarFishingForecast
import com.fishingpoints.domain.lunar.SolunarActivityLevel
import com.fishingpoints.domain.lunar.SolunarActivityStatus
import com.fishingpoints.domain.lunar.SolunarInfluence
import com.fishingpoints.presentation.screens.main.model.BestFishingTime
import java.time.Duration
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

data class SolunarPeriod(
    val eventTime: ZonedDateTime,
    val start: ZonedDateTime,
    val end: ZonedDateTime,
    val eventType: SolunarEventType
)


data class SolunarActivity(
    val status: SolunarActivityStatus,
    val periodType: String?,
    val period: SolunarPeriod?,
    val nextPeriod: SolunarPeriod?,
    val activityScore: Int = 0

)


fun calculateSolunarForecast(
    majorPeriods: List<SolunarPeriod>,
    minorPeriods: List<SolunarPeriod>,
    now: ZonedDateTime
): LunarFishingForecast {

    val allPeriods = (
            majorPeriods.map { "Major" to it } +
                    minorPeriods.map { "Minor" to it }
            ).sortedBy { it.second.start }

    val active = allPeriods.firstOrNull { (_, period) ->
        !now.isBefore(period.start) &&
                now.isBefore(period.end)
    }

    val upcoming = allPeriods.firstOrNull { (_, period) ->
        period.start.isAfter(now)
    }

    val dayStart = now.toLocalDate().atStartOfDay(now.zone)
    val dayEnd = now.toLocalDate()
        .plusDays(1)
        .atStartOfDay(now.zone)

    val todayCount = allPeriods.count { (_, period) ->
        period.end.isAfter(dayStart) &&
                period.start.isBefore(dayEnd)
    }

    return when {

        active != null -> {

            val period = active.second

            LunarFishingForecast(
                title = "Сейчас активен ${active.first}",
                description = buildString {
                    append("Активное событие: ")
                    append(period.eventType)
                    append(". Завершится в ")
                    append(
                        period.end.format(
                            DateTimeFormatter.ofPattern("HH:mm")
                        )
                    )
                },
                currentActivity = true,
                nextPeriodName = upcoming?.first,
                nextPeriodStart = upcoming?.second?.start,
                todayPeriodsCount = todayCount
            )
        }

        upcoming != null -> {

            LunarFishingForecast(
                title = "Ожидается ${upcoming.first}",
                description = "Следующий солунарный период",
                currentActivity = false,
                nextPeriodName = upcoming.first,
                nextPeriodStart = upcoming.second.start,
                todayPeriodsCount = todayCount
            )
        }

        else -> {

            LunarFishingForecast(
                title = "Сейчас вне солунарных периодов",
                description = "Ближайший период не определён",
                currentActivity = false,
                nextPeriodName = null,
                nextPeriodStart = null,
                todayPeriodsCount = todayCount
            )
        }
    }

}
fun calculateSolunarInfluence( majorPeriods: List<SolunarPeriod>, minorPeriods: List<SolunarPeriod>, now: ZonedDateTime ): SolunarInfluence {

    val majorActive = majorPeriods.firstOrNull {
        !now.isBefore(it.start) && now.isBefore(it.end)
    }

    val minorActive = minorPeriods.firstOrNull {
        !now.isBefore(it.start) && now.isBefore(it.end)
    }

    val nextMajor = majorPeriods
        .filter { it.start.isAfter(now) }
        .minByOrNull { it.start }

    val nextMinor = minorPeriods
        .filter { it.start.isAfter(now) }
        .minByOrNull { it.start }

    return when {

        majorActive != null -> SolunarInfluence(
            level = SolunarActivityLevel.MAJOR,
            coefficient = 1.0,
            description = "Сейчас активен большой солунарный период. " +
                    "Это дополнительный ориентир для выбора времени рыбалки."
        )

        minorActive != null -> SolunarInfluence(
            level = SolunarActivityLevel.MINOR,
            coefficient = 1.0,
            description = "Сейчас активен малый солунарный период. " +
                    "Это дополнительный ориентир для выбора времени рыбалки."
        )

        nextMajor != null && nextMinor != null -> {

            val next = minOf(
                nextMajor.start,
                nextMinor.start
            )

            val type = if (next == nextMajor.start) {
                "большой"
            } else {
                "малый"
            }

            SolunarInfluence(
                level = SolunarActivityLevel.NONE,
                coefficient = 1.0,
                description = "Сейчас активного периода нет. " +
                        "Ближайший $type солунарный период начнётся в " +
                        next.format(
                            DateTimeFormatter.ofPattern("HH:mm")
                        ) + "."
            )
        }

        nextMajor != null -> SolunarInfluence(
            level = SolunarActivityLevel.NONE,
            coefficient = 1.0,
            description = "Ближайший большой солунарный период начнётся в " +
                    nextMajor.start.format(
                        DateTimeFormatter.ofPattern("HH:mm")
                    ) + "."
        )

        nextMinor != null -> SolunarInfluence(
            level = SolunarActivityLevel.NONE,
            coefficient = 1.0,
            description = "Ближайший малый солунарный период начнётся в " +
                    nextMinor.start.format(
                        DateTimeFormatter.ofPattern("HH:mm")
                    ) + "."
        )

        else -> SolunarInfluence(
            level = SolunarActivityLevel.NONE,
            coefficient = 1.0,
            description = "Сейчас нет активных или предстоящих " +
                    "солунарных периодов."
        )
    }


}

fun calculateSolunarOverlaps(
    fishingTimes: List<BestFishingTime>,
    majorPeriods: List<SolunarPeriod>,
    minorPeriods: List<SolunarPeriod>,
    zoneId: ZoneId ): List<SolunarFishingOverlap>
{

    val result = mutableListOf<SolunarFishingOverlap>()

    val periods = listOf(
        SolunarActivityLevel.MAJOR to majorPeriods,
        SolunarActivityLevel.MINOR to minorPeriods
    )

    for (fishingTime in fishingTimes) {

        val fishingStart = fishingTime.date
            .atTime(fishingTime.start)
            .atZone(zoneId)

        var fishingEnd = fishingTime.date
            .atTime(fishingTime.end)
            .atZone(zoneId)

        // Переход через полночь.
        if (!fishingEnd.isAfter(fishingStart)) {
            fishingEnd = fishingEnd.plusDays(1)
        }

        for ((level, lunarPeriods) in periods) {

            for (lunarPeriod in lunarPeriods) {

                val overlapStart = maxOf(
                    fishingStart.toInstant(),
                    lunarPeriod.start.toInstant()
                )

                val overlapEnd = minOf(
                    fishingEnd.toInstant(),
                    lunarPeriod.end.toInstant()
                )

                if (overlapEnd.isAfter(overlapStart)) {

                    val duration = Duration.between(
                        overlapStart,
                        overlapEnd
                    ).toMinutes()

                    if (duration <= 0) continue

                    result.add(
                        SolunarFishingOverlap(
                            timeType = level,
                            start = overlapStart.atZone(zoneId),
                            end = overlapEnd.atZone(zoneId),
                            durationMinutes = duration
                        )
                    )
                }
            }
        }
    }

    return result
        .distinctBy {
            Triple(
                it.timeType,
                it.start.toInstant(),
                it.end.toInstant()
            )
        }
        .sortedBy { it.start }


}

fun calculateCombinedFishingForecast(
    fishingForecast: FishingForecast,
    overlaps: List<SolunarFishingOverlap>,
    influence: SolunarInfluence
): CombinedFishingForecast {

    val hasCoincidence = overlaps.isNotEmpty()

    val recommendation = when {

        overlaps.any {
            it.timeType == SolunarActivityLevel.MAJOR
        } ->
            "Период перспективного клёва совпадает с большим " +
                    "солунарным периодом. Стоит обратить внимание на это время."

        overlaps.any {
            it.timeType == SolunarActivityLevel.MINOR
        } ->
            "Период перспективного клёва совпадает с малым " +
                    "солунарным периодом."

        fishingForecast.bestTimes.isNotEmpty() ->
            "Есть перспективное время для рыбалки по погодным условиям."

        else ->
            "Выраженных перспективных интервалов не обнаружено."
    }


    return CombinedFishingForecast(
        activityLevel = fishingForecast.activityLevel,
        solunarLevel = influence.level,
        hasSolunarCoincidence = hasCoincidence,
        overlaps = overlaps,
        recommendation = recommendation
    )
}

enum class SolunarEventType {
    UPPER_CULMINATION,
    LOWER_CULMINATION,
    MOONRISE,
    MOONSET
}
