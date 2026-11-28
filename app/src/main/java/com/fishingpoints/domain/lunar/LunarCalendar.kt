package com.fishingpoints.domain.lunar

import com.fishingpoints.presentation.screens.main.solunar.SolunarEventType
import com.fishingpoints.presentation.screens.main.solunar.SolunarPeriod
import com.fishingpoints.presentation.screens.main.solunar.calculateSolunarForecast
import org.shredzone.commons.suncalc.MoonPosition
import org.shredzone.commons.suncalc.MoonTimes
import java.time.Duration
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.PI
import kotlin.math.cos

@Singleton
class LunarCalendar @Inject constructor() {

    private data class MoonEvent(
        val time: ZonedDateTime,
        val isRise: Boolean
    )

    fun getLunarInfo(
        date: LocalDate,
        now: ZonedDateTime,
        latitude: Double,
        longitude: Double,
        zoneId: ZoneId
    ): LunarInfo {

        val (phase, illumination) = calculateMoonPhase(date)

        val moonTimes = calculateMoonTimes(
            date = date,
            now = now,
            latitude = latitude,
            longitude = longitude,
            zoneId = zoneId
        )

        val (majorPeriods, minorPeriods) = calculateSolunarPeriods(
            date = date,
            latitude = latitude,
            longitude = longitude,
            zoneId = zoneId
        )
        val fishingForecast = calculateSolunarForecast(
            majorPeriods = majorPeriods,
            minorPeriods = minorPeriods,
            now = now
        )


        return LunarInfo(
            phase = phase,
            phaseName = getPhaseName(phase),
            illumination = illumination,
            recommendation = getMoonRecommendation(phase),
            moonrise = moonTimes.moonrise,
            moonset = moonTimes.moonset,
            isAboveHorizon = moonTimes.isAboveHorizon,
            moonAltitude = moonTimes.moonAltitude,
            nextEventName = moonTimes.nextEventName,
            nextEventTime = moonTimes.nextEventTime,
            majorPeriods = majorPeriods,
            minorPeriods = minorPeriods,
            fishingForecast = fishingForecast
        )


    }


    private fun refineCulmination(
        start: ZonedDateTime,
        end: ZonedDateTime,
        latitude: Double,
        longitude: Double,
        isMaximum: Boolean
    ): ZonedDateTime {

        val goldenRatio = 0.6180339887498949

        var left = start
        var right = end

        fun altitudeAt(time: ZonedDateTime): Double {
            return MoonPosition.compute()
                .on(time)
                .at(latitude, longitude)
                .execute()
                .altitude
        }

        fun interpolate(
            from: ZonedDateTime,
            to: ZonedDateTime,
            fraction: Double
        ): ZonedDateTime {

            val duration = Duration.between(from, to)

            return from.plusNanos(
                (duration.toNanos() * fraction).toLong()
            )
        }

        var x1 = interpolate(left, right, 1.0 - goldenRatio)
        var x2 = interpolate(left, right, goldenRatio)

        var y1 = altitudeAt(x1)
        var y2 = altitudeAt(x2)

        while (
            Duration.between(left, right).toMillis() > 1000
        ) {

            val moveLeft = if (isMaximum) {
                y1 < y2
            } else {
                y1 > y2
            }

            if (moveLeft) {

                left = x1

                x1 = x2
                y1 = y2

                x2 = interpolate(
                    left,
                    right,
                    goldenRatio
                )

                y2 = altitudeAt(x2)

            } else {

                right = x2

                x2 = x1
                y2 = y1

                x1 = interpolate(
                    left,
                    right,
                    1.0 - goldenRatio
                )

                y1 = altitudeAt(x1)
            }
        }

        return left.plus(
            Duration.between(left, right).dividedBy(2)
        )


    }

    private fun calculateSolunarPeriods(
        date: LocalDate,
        latitude: Double,
        longitude: Double,
        zoneId: ZoneId
    ): Pair<List<SolunarPeriod>, List<SolunarPeriod>> {

        val majorPeriods = calculateMajorPeriods(
            date = date,
            latitude = latitude,
            longitude = longitude,
            zoneId = zoneId
        )

        val minorPeriods = calculateMinorPeriods(
            date = date,
            latitude = latitude,
            longitude = longitude,
            zoneId = zoneId
        )

        return majorPeriods to minorPeriods


    }

    private fun calculateMajorPeriods(
        date: LocalDate,
        latitude: Double,
        longitude: Double,
        zoneId: ZoneId
    ): List<SolunarPeriod> {

        val upperCulminations = findCulminations(
            date = date,
            latitude = latitude,
            longitude = longitude,
            zoneId = zoneId,
            isMaximum = true
        )

        val lowerCulminations = findCulminations(
            date = date,
            latitude = latitude,
            longitude = longitude,
            zoneId = zoneId,
            isMaximum = false
        )

        val dayStart = date.atStartOfDay(zoneId)
        val dayEnd = date.plusDays(1).atStartOfDay(zoneId)

        fun createPeriods(
            events: List<ZonedDateTime>,
            eventType: SolunarEventType
        ): List<SolunarPeriod> {

            return events.mapNotNull { event ->

                val period = SolunarPeriod(
                    eventTime = event,
                    start = event.minusMinutes(60),
                    end = event.plusMinutes(60),
                    eventType = eventType
                )

                if (
                    period.end.isAfter(dayStart) &&
                    period.start.isBefore(dayEnd)
                ) {
                    period
                } else {
                    null
                }
            }
        }

        return (
                createPeriods(
                    upperCulminations,
                    SolunarEventType.UPPER_CULMINATION
                ) +
                        createPeriods(
                            lowerCulminations,
                            SolunarEventType.LOWER_CULMINATION
                        )
                ).distinctBy { it.eventTime.toInstant() }
            .sortedBy { it.start }

    }


    private fun calculateMinorPeriods(
        date: LocalDate,
        latitude: Double,
        longitude: Double,
        zoneId: ZoneId
    ): List<SolunarPeriod> {
        val dayStart = date.atStartOfDay(zoneId)
        val dayEnd = date.plusDays(1).atStartOfDay(zoneId)
        val searchStart = dayStart.minusHours(18)
        val searchEnd = dayEnd.plusHours(18)
        val events = mutableListOf<Pair<ZonedDateTime, Boolean>>()
        var cursor = searchStart

        while (cursor.isBefore(searchEnd)) {

            val duration = Duration.between(
                cursor,
                searchEnd
            )

            val times = MoonTimes.compute()
                .on(cursor)
                .at(latitude, longitude)
                .limit(duration)
                .execute()

            times.rise?.let {
                if (
                    it.isAfter(searchStart) &&
                    it.isBefore(searchEnd)
                ) {
                    events.add(
                        it.withZoneSameInstant(zoneId) to true
                    )
                }
            }

            times.set?.let {
                if (
                    it.isAfter(searchStart) &&
                    it.isBefore(searchEnd)
                ) {
                    events.add(
                        it.withZoneSameInstant(zoneId) to false
                    )
                }
            }


            // Следующий поиск начинаем через сутки.
            cursor = cursor.plusDays(1)
        }


        return events
            .distinctBy { it.first.toInstant() }
            .mapNotNull { (event, isRise) ->

                val period = SolunarPeriod(
                    eventTime = event,
                    start = event.minusMinutes(30),
                    end = event.plusMinutes(30),
                    eventType = if (isRise) {
                        SolunarEventType.MOONRISE
                    } else {
                        SolunarEventType.MOONSET
                    }
                )

                if (
                    period.end.isAfter(dayStart) &&
                    period.start.isBefore(dayEnd)
                ) {
                    period
                } else {
                    null
                }
            }
            .sortedBy { it.start }

    }


    private fun findCulminations(
        date: LocalDate,
        latitude: Double,
        longitude: Double,
        zoneId: ZoneId,
        isMaximum: Boolean
    ): List<ZonedDateTime> {

        val searchStart = date.minusDays(1).atStartOfDay(zoneId)
        val searchEnd = date.plusDays(2).atStartOfDay(zoneId)
        val samples = mutableListOf<Pair<ZonedDateTime, Double>>()
        var time = searchStart

        while (!time.isAfter(searchEnd)) {

            val altitude = MoonPosition.compute()
                .on(time)
                .at(latitude, longitude)
                .execute()
                .altitude

            samples.add(time to altitude)

            time = time.plusMinutes(10)
        }

        val results = mutableListOf<ZonedDateTime>()

        for (i in 1 until samples.lastIndex) {

            val previous = samples[i - 1].second
            val current = samples[i].second
            val next = samples[i + 1].second

            val isExtremum = if (isMaximum) {
                current >= previous && current >= next &&
                        (current > previous || current > next)
            } else {
                current <= previous && current <= next &&
                        (current < previous || current < next)
            }

            if (isExtremum) {

                val culmination = refineCulmination(
                    start = samples[i - 1].first,
                    end = samples[i + 1].first,
                    latitude = latitude,
                    longitude = longitude,
                    isMaximum = isMaximum
                )
                val altitudeAtCulmination = MoonPosition.compute()
                    .on(culmination)
                    .at(latitude, longitude)
                    .execute()
                    .altitude

                results.add(culmination)
            }
        }

        return results
            .sorted()
            .fold(mutableListOf<ZonedDateTime>()) { unique, event ->

                val previous = unique.lastOrNull()

                if (
                    previous == null ||
                    Duration.between(previous, event).abs().toMinutes() > 120
                ) {
                    unique.add(event)
                }

                unique
            }


    }


    private fun calculateMoonPhase(date: LocalDate): Pair<MoonPhase, Double> {
        val epoch = LocalDate.of(2000, 1, 6)
        val diffInDays = ChronoUnit.DAYS.between(epoch, date).toDouble()
        val lunarCycle = 29.53058867
        val phaseIndex = (diffInDays % lunarCycle) / lunarCycle
        val illumination = (1 - cos(phaseIndex * 2 * PI)) / 2

        val phase = when {
            phaseIndex < 0.03 -> MoonPhase.NEW_MOON
            phaseIndex < 0.22 -> MoonPhase.WAXING_CRESCENT
            phaseIndex < 0.28 -> MoonPhase.FIRST_QUARTER
            phaseIndex < 0.47 -> MoonPhase.WAXING_GIBBOUS
            phaseIndex < 0.53 -> MoonPhase.FULL_MOON
            phaseIndex < 0.72 -> MoonPhase.WANING_GIBBOUS
            phaseIndex < 0.78 -> MoonPhase.LAST_QUARTER
            else -> MoonPhase.WANING_CRESCENT
        }

        return Pair(phase, illumination * 100)
    }


    private fun calculateMoonTimes(
        date: LocalDate,
        now: ZonedDateTime,
        latitude: Double,
        longitude: Double,
        zoneId: ZoneId
    ): MoonTimesInfo {

        // =========================================
        // 1. ЛОКАЛЬНОЕ ТЕКУЩЕЕ ВРЕМЯ
        // =========================================

        val localNow = now.withZoneSameInstant(zoneId)

        // =========================================
        // 2. ТЕКУЩЕЕ ПОЛОЖЕНИЕ ЛУНЫ
        // =========================================

        val moonPosition = MoonPosition.compute()
            .on(localNow)
            .at(latitude, longitude)
            .execute()

        val altitude = moonPosition.altitude
        val isAboveHorizon = altitude > 0.0

        // =========================================
        // 3. ВОСХОД И ЗАХОД ЗА ВЫБРАННЫЕ СУТКИ
        // =========================================

        val dayStart = date.atStartOfDay(zoneId)
        val dayEnd = date.plusDays(1).atStartOfDay(zoneId)

        val dayDuration = Duration.between(
            dayStart,
            dayEnd
        )

        val todayTimes = MoonTimes.compute()
            .on(dayStart)
            .at(latitude, longitude)
            .limit(dayDuration)
            .execute()

        val moonrise = todayTimes.rise
            ?.withZoneSameInstant(zoneId)

        val moonset = todayTimes.set
            ?.withZoneSameInstant(zoneId)

        // =========================================
        // 4. БЛИЖАЙШЕЕ БУДУЩЕЕ СОБЫТИЕ
        // =========================================

        val futureTimes = MoonTimes.compute()
            .on(localNow)
            .at(latitude, longitude)
            .forward()
            .fullCycle()
            .execute()

        val nextRise = futureTimes.rise
        val nextSet = futureTimes.set

        val nextEvent = listOfNotNull(
            nextRise?.let { MoonEvent(it, true) },
            nextSet?.let { MoonEvent(it, false) }
        )
            .filter {
                it.time.isAfter(localNow)
            }
            .minByOrNull {
                it.time
            }

        val nextEventName = when {
            nextEvent == null -> "Нет ближайшего события"
            nextEvent.isRise -> "Восход Луны"
            else -> "Заход Луны"
        }

        val nextEventTime = nextEvent
            ?.time
            ?.withZoneSameInstant(zoneId)


        // =========================================
        // 6. РЕЗУЛЬТАТ
        // =========================================

        return MoonTimesInfo(
            moonrise = moonrise,
            moonset = moonset,
            isAboveHorizon = isAboveHorizon,
            moonAltitude = altitude,
            nextEventName = nextEventName,
            nextEventTime = nextEventTime
        )
    }


    private fun getMoonRecommendation(phase: MoonPhase): String {
        return when (phase) {

            MoonPhase.NEW_MOON ->
                "🌑 Новолуние. Луна практически не освещает ночное небо. " +
                        "Ночная освещённость водоёма минимальна. " +
                        "Само по себе новолуние не означает ухудшения клёва."

            MoonPhase.WAXING_CRESCENT ->
                "🌒 Молодая Луна. Освещённость постепенно увеличивается. " +
                        "Ночные условия освещения меняются. " +
                        "Влияние этой фазы на активность рыбы индивидуально."

            MoonPhase.FIRST_QUARTER ->
                "🌓 Первая четверть. Луна освещена примерно наполовину. " +
                        "Это обычный период лунного цикла. " +
                        "Достоверных оснований считать эту фазу лучшей для рыбалки нет."

            MoonPhase.WAXING_GIBBOUS ->
                "🌔 Растущая Луна. Освещённость увеличивается. " +
                        "Ночные условия на водоёме становятся светлее. " +
                        "Фаза Луны не позволяет самостоятельно оценить активность хищника."

            MoonPhase.FULL_MOON ->
                "🌕 Полнолуние. Ночное освещение водоёма максимально " +
                        "при ясной погоде. Это может влиять на поведение " +
                        "отдельных видов рыб, но не означает обязательного " +
                        "ухудшения или улучшения клёва."

            MoonPhase.WANING_GIBBOUS ->
                "🌖 Убывающая Луна. Освещённость постепенно уменьшается. " +
                        "Ночные условия освещения меняются. " +
                        "Самостоятельно прогнозировать клёв по этой фазе нельзя."

            MoonPhase.LAST_QUARTER ->
                "🌗 Последняя четверть. Луна освещена примерно наполовину. " +
                        "Это очередной этап лунного цикла. " +
                        "Фаза не определяет интенсивность питания рыбы."

            MoonPhase.WANING_CRESCENT ->
                "🌘 Старая Луна. Освещённость уменьшается перед новолунием. " +
                        "Ночное освещение водоёма постепенно ослабевает. " +
                        "Для оценки перспектив рыбалки важнее учитывать " +
                        "погоду, температуру воды и сезонные особенности."
        }
    }


    private fun getPhaseName(phase: MoonPhase): String {
        return when (phase) {
            MoonPhase.NEW_MOON -> "🌑 Новолуние"
            MoonPhase.WAXING_CRESCENT -> "🌒 Молодая луна"
            MoonPhase.FIRST_QUARTER -> "🌓 Первая четверть"
            MoonPhase.WAXING_GIBBOUS -> "🌔 Растущая луна"
            MoonPhase.FULL_MOON -> "🌕 Полнолуние"
            MoonPhase.WANING_GIBBOUS -> "🌖 Убывающая луна"
            MoonPhase.LAST_QUARTER -> "🌗 Последняя четверть"
            MoonPhase.WANING_CRESCENT -> "🌘 Старая луна"
        }
    }


}


private data class MoonTimesInfo(
    val moonrise: ZonedDateTime?, // Восход и заход за текущие сутки
    val moonset: ZonedDateTime?,
    val isAboveHorizon: Boolean, // Текущее положение Луны
    val moonAltitude: Double,
    val nextEventName: String,   // Ближайшее астрономическое событие
    val nextEventTime: ZonedDateTime?
)