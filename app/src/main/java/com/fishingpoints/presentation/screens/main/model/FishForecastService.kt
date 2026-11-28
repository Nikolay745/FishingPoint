package com.fishingpoints.presentation.screens.main.model

import com.fishingpoints.data.local.entity.Fish
import com.fishingpoints.data.local.entity.LocationEntity
import com.fishingpoints.data.local.enums.FeedingActivity
import com.fishingpoints.data.local.enums.RuleConfidence
import com.fishingpoints.data.local.enums.Season
import com.fishingpoints.data.local.enums.TimeOfDay
import com.fishingpoints.data.models.FishingWeather
import com.fishingpoints.domain.service.ActivityEstimateType
import com.fishingpoints.domain.service.BiteRatingCalculator
import com.fishingpoints.domain.service.FishActivityCalculator
import com.fishingpoints.domain.service.FishActivityResult
import com.fishingpoints.domain.utils.FishingCalendar
import com.fishingpoints.presentation.formatting.formatTimeRange
import java.time.ZonedDateTime
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.roundToInt

@Singleton
class FishForecastService @Inject constructor(
    private val biteRatingCalculator: BiteRatingCalculator,
    private val fishingCalendar: FishingCalendar,
    private val fishActivityCalculator: FishActivityCalculator
) {
    suspend fun calculate(
        fish: Fish,
        weather: FishingWeather,
        season: Season,
        timeOfDay: TimeOfDay,
        location: LocationEntity,
        allTimes: List<BestFishingTime>
    ): FishForecastRecommendation {

        // 1. Активность рыбы по правилам (глобально, на текущий момент).
        val activityResult = fishActivityCalculator.calculate(
            fishId = fish.id,
            waterTemperature = weather.waterTemperature,
            season = season,
            timeOfDay = timeOfDay,
            regionId = location.regionId
        )

        // 2. Глобальные эффекты (одинаковы для всех интервалов).
        val globalEffects = calculateGlobalEffects(
            fish = fish,
            weather = weather,
            season = season,
            timeOfDay = timeOfDay,
            activityResult = activityResult
        )

        // 3. Причины верхнего уровня.
        val reasons = buildGlobalReasons(
            fish = fish,
            weather = weather,
            activityResult = activityResult,
            globalEffects = globalEffects
        )

        // 4. Расчёт по каждому интервалу.
        val fishTimes = calculateIntervalForecasts(
            fish = fish,
            weather = weather,
            season = season,
            location = location,
            allTimes = allTimes,
            activityResult = activityResult,
            globalEffects = globalEffects
        )

        // 5. Лучшие интервалы.
        val bestTimes = fishTimes
            .take(ForecastWeights.BEST_TIMES_LIMIT)
            .sortedBy { it.start }

        // 6. Итоговый рейтинг и активность вида.
        val rating = calculateFinalRating(
            fishTimes = fishTimes,
            weather = weather,
            globalEffects = globalEffects
        )
        val activityLevel = toActivityLevel(rating)

        // 7. Дополняем причины итоговыми объяснениями.
        reasons += buildFinalReasons(
            rating = rating,
            bestTimes = bestTimes,
            fish = fish
        )


        return FishForecastRecommendation(
            fishId = fish.id,
            fishName = fish.name,
            rating = rating,
            activityLevel = activityLevel,
            reasons = reasons,
            bestTimeOfDay = fish.bestTimeOfDay.orEmpty(),
            tipsBaits = fish.tipsBaits,
            tackles = fish.tackles,
            baitForFish = fish.baitForFish,
            bestTimes = bestTimes,
            feedingActivity = activityResult.activity ?: FeedingActivity.NONE,
            activityDescription = activityResult.description,
            ruleConfidence = activityResult.confidence
        )
    }

    // ============================================================
    // 1. ГЛОБАЛЬНЫЕ ЭФФЕКТЫ
    // ============================================================

    private fun calculateGlobalEffects(
        fish: Fish,
        weather: FishingWeather,
        season: Season,
        timeOfDay: TimeOfDay,
        activityResult: FishActivityResult
    ): GlobalEffects {

        val temperatureEffect = calculateTemperatureEffect(
            temperature = weather.waterTemperature,
            min = fish.temperatureMin,
            max = fish.temperatureMax
        )

        val temperatureCompatibility =
            calculateEffectiveTemperatureCompatibility(
                temperature = weather.waterTemperature,
                fish = fish,
                activityResult = activityResult
            )

        val seasonEffect = calculateSeasonEffect(
            preferredSeasons = fish.seasons.orEmpty(),
            season = season
        )

        val activityBonus = calculateActivityBonus(activityResult)

        val currentTimeEffect = calculateTimeEffect(
            preferredTimes = fish.bestTimeOfDay.orEmpty(),
            timeOfDay = timeOfDay
        )

        return GlobalEffects(
            temperatureEffect = temperatureEffect,
            temperatureCompatibility = temperatureCompatibility,
            seasonEffect = seasonEffect,
            activityBonus = activityBonus,
            currentTimeEffect = currentTimeEffect
        )
    }

    private fun calculateSeasonEffect(
        preferredSeasons: Collection<Season>,
        season: Season
    ): Double {
        if (preferredSeasons.isEmpty()) return 0.0
        return if (season in preferredSeasons) {
            ForecastWeights.SEASON_MATCH
        } else {
            ForecastWeights.SEASON_MISMATCH
        }
    }

    private fun calculateTimeEffect(
        preferredTimes: Collection<TimeOfDay>,
        timeOfDay: TimeOfDay
    ): Double {
        if (preferredTimes.isEmpty()) return 0.0
        return if (timeOfDay in preferredTimes) {
            ForecastWeights.TIME_MATCH
        } else {
            ForecastWeights.TIME_MISMATCH
        }
    }

    private fun calculateActivityBonus(
        activityResult: FishActivityResult
    ): Double {
        if (activityResult.activity == null) return 0.0
        if (activityResult.estimateType == ActivityEstimateType.NONE) return 0.0
        return getActivityBonus(activityResult.activity)
    }

    // ============================================================
    // 2. ПРИЧИНЫ ВЕРХНЕГО УРОВНЯ
    // ============================================================

    private fun buildGlobalReasons(
        fish: Fish,
        weather: FishingWeather,
        activityResult: FishActivityResult,
        globalEffects: GlobalEffects
    ): MutableList<String> {
        val reasons = mutableListOf<String>()

        // Температура воды.
        reasons += temperatureReason(
            waterTemperature = weather.waterTemperature,
            temperatureEffect = globalEffects.temperatureEffect
        )

        // Сезон.
        val preferredSeasons = fish.seasons.orEmpty()
        if (preferredSeasons.isNotEmpty()) {
            reasons += if (globalEffects.seasonEffect > 0.0) {
                "Текущий сезон подходит для этого вида"
            } else {
                "Текущий сезон не входит в предпочтительные"
            }
        }

        // Активность рыбы на текущий момент.
        activityResult.activity?.let { activity ->
            reasons += "${activity.icon} Текущая активность рыбы: ${activity.displayName}"
        }

        // Описание и достоверность правила активности.
        activityResult.description?.let { reasons += it }
        activityResult.confidence?.let { confidence ->
            reasons += confidenceReason(confidence)
        }

        return reasons
    }

    private fun confidenceReason(confidence: RuleConfidence): String =
        when (confidence) {
            RuleConfidence.HIGH -> "Достоверность правила: высокая"
            RuleConfidence.MEDIUM -> "Достоверность правила: средняя"
            RuleConfidence.LOW -> "Достоверность правила: низкая"
        }

    private fun temperatureReason(
        waterTemperature: Double?,
        temperatureEffect: Double
    ): String = when {
        waterTemperature == null -> "Температура воды неизвестна"
        temperatureEffect > 0.2 -> "Температура воды благоприятна"
        temperatureEffect < -0.2 -> "Температура воды менее благоприятна"
        else -> "Температура воды допустима"
    }

    // ============================================================
    // 3. РАСЧЁТ ПО ИНТЕРВАЛАМ
    // ============================================================

    private suspend fun calculateIntervalForecasts(
        fish: Fish,
        weather: FishingWeather,
        season: Season,
        location: LocationEntity,
        allTimes: List<BestFishingTime>,
        activityResult: FishActivityResult,
        globalEffects: GlobalEffects
    ): List<FishTimeForecast> {

        val preferredTimes = fish.bestTimeOfDay.orEmpty()

        return allTimes.map { interval ->
            calculateSingleInterval(
                fish = fish,
                weather = weather,
                season = season,
                location = location,
                interval = interval,
                preferredTimes = preferredTimes,
                activityResult = activityResult,
                globalEffects = globalEffects
            )
        }.sortedByDescending { it.rating }
    }

    private suspend fun calculateSingleInterval(
        fish: Fish,
        weather: FishingWeather,
        season: Season,
        location: LocationEntity,
        interval: BestFishingTime,
        preferredTimes: Collection<TimeOfDay>,
        activityResult: FishActivityResult,
        globalEffects: GlobalEffects
    ): FishTimeForecast {

        // Локальные дата/время/часовой пояс.
        val intervalDateTime = ZonedDateTime.of(
            interval.date,
            interval.start,
            location.zoneId
        )

        val intervalTimeOfDay = fishingCalendar.getTimeOfDay(
            location = location,
            dateTime = intervalDateTime
        )

        // Индивидуальная активность для интервала.
        val intervalActivity = fishActivityCalculator.calculate(
            fishId = fish.id,
            waterTemperature = weather.waterTemperature,
            season = season,
            timeOfDay = intervalTimeOfDay,
            regionId = location.regionId
        )

        val temperatureCompatibility =
            calculateEffectiveTemperatureCompatibility(
                temperature = weather.waterTemperature,
                fish = fish,
                activityResult = intervalActivity
            )


        // Время суток для интервала.
        val timeEffect = calculateTimeEffect(
            preferredTimes = preferredTimes,
            timeOfDay = intervalTimeOfDay
        )

        // Рейтинг интервала.
        val rating = calculateIntervalRating(
            baseRating = interval.rating,
            timeEffect = timeEffect,
            intervalActivity = intervalActivity,
            temperatureCompatibility = temperatureCompatibility,
            globalEffects = globalEffects
        )


        val activityLevel = toActivityLevel(rating)

        val intervalReasons = buildIntervalReasons(
            interval = interval,
            fish = fish,
            weather = weather,
            seasonEffect = globalEffects.seasonEffect,
            temperatureEffect = globalEffects.temperatureEffect,
            temperatureCompatibility = temperatureCompatibility,
            preferredSeasons = fish.seasons.orEmpty(),
            preferredTimes = preferredTimes,
            timeEffect = timeEffect,
            intervalActivity = intervalActivity
        )


        return FishTimeForecast(
            start = interval.start,
            end = interval.end,
            rating = rating,
            activityLevel = activityLevel,
            description = interval.description,
            reasons = intervalReasons,
            feedingActivity = intervalActivity.activity ?: FeedingActivity.NONE,
            activityDescription = intervalActivity.description,
            ruleConfidence = intervalActivity.confidence
        )
    }

    private fun calculateIntervalRating(
        baseRating: Double,
        timeEffect: Double,
        intervalActivity: FishActivityResult,
        temperatureCompatibility: Double,
        globalEffects: GlobalEffects
    ): Double {
        var rating = baseRating

        // Сезонный эффект.
        rating += globalEffects.seasonEffect

        // Временной эффект.
        rating += timeEffect

        // Активность по выбранному правилу.
        if (
            intervalActivity.activity != null &&
            intervalActivity.estimateType != ActivityEstimateType.NONE
        ) {
            rating += getActivityBonus(intervalActivity.activity)
        }

        // Температурная совместимость конкретного правила.
        rating *= temperatureCompatibility

        // Штраф за несовпадение температурных условий.
        if (intervalActivity.temperatureMismatch) {
            rating += ForecastWeights.TEMPERATURE_RULE_MISS_PENALTY
        }


        return rating.coerceIn(
            ForecastWeights.RATING_MIN,
            ForecastWeights.RATING_MAX
        )
    }


    // ============================================================
    // 4. ПРИЧИНЫ ДЛЯ ИНТЕРВАЛА
    // ============================================================

    private fun buildIntervalReasons(
        interval: BestFishingTime,
        fish: Fish,
        weather: FishingWeather,
        seasonEffect: Double,
        temperatureEffect: Double,
        temperatureCompatibility: Double,
        preferredSeasons: Collection<Season>,
        preferredTimes: Collection<TimeOfDay>,
        timeEffect: Double,
        intervalActivity: FishActivityResult
    ): List<String> = buildList {

        add(interval.description)

        addTemperatureIntervalReason(
            fish = fish,
            weather = weather,
            temperatureEffect = temperatureEffect
        )

        addTemperatureCompatibilityReason(
            temperatureCompatibility = temperatureCompatibility,
            intervalActivity = intervalActivity
        )

        addSeasonIntervalReason(
            preferredSeasons = preferredSeasons,
            seasonEffect = seasonEffect
        )

        addTimeIntervalReason(
            preferredTimes = preferredTimes,
            timeEffect = timeEffect
        )

        addActivityIntervalReason(intervalActivity)
    }

    private fun MutableList<String>.addTemperatureCompatibilityReason(
        temperatureCompatibility: Double,
        intervalActivity: FishActivityResult
    ) {

        if (intervalActivity.matchedRule == null) return

        add(
            when {
                temperatureCompatibility >= 0.8 ->
                    "Температура хорошо соответствует правилу активности"

                temperatureCompatibility >= 0.6 ->
                    "Температура достаточно близка к предпочтительной"

                temperatureCompatibility >= 0.4 ->
                    "Температурные условия ограничивают активность"

                temperatureCompatibility > 0.0 ->
                    "Температура значительно отличается от предпочтительной"

                else ->
                    "Температура не соответствует правилу активности"
            }
        )
    }


    private fun MutableList<String>.addTemperatureIntervalReason(
        fish: Fish,
        weather: FishingWeather,
        temperatureEffect: Double
    ) {
        if (weather.waterTemperature == null) {
            add("Температура воды неизвестна")
            return
        }
        if (fish.temperatureMin == null && fish.temperatureMax == null) return

        when {
            temperatureEffect > 0.2 ->
                add("Температура воды подходит этому виду")

            temperatureEffect < -0.2 ->
                add("Температура воды выходит за предпочтительный диапазон")

            else ->
                add("Температура воды не даёт выраженного преимущества")
        }
    }

    private fun MutableList<String>.addSeasonIntervalReason(
        preferredSeasons: Collection<Season>,
        seasonEffect: Double
    ) {
        if (preferredSeasons.isEmpty()) return

        add(
            if (seasonEffect > 0.0) {
                "Сезон благоприятен для этого вида"
            } else {
                "Сезон не входит в предпочтительные"
            }
        )
    }

    private fun MutableList<String>.addTimeIntervalReason(
        preferredTimes: Collection<TimeOfDay>,
        timeEffect: Double
    ) {
        if (preferredTimes.isEmpty()) return

        add(
            if (timeEffect > 0.0) {
                "Время суток подходит этому виду"
            } else {
                "Это время суток не входит в предпочтительные"
            }
        )
    }

    private fun MutableList<String>.addActivityIntervalReason(
        intervalActivity: FishActivityResult
    ) {
        if (
            intervalActivity.activity != null &&
            intervalActivity.estimateType != ActivityEstimateType.NONE
        ) {
            val activity = intervalActivity.activity

            add(
                "${activity.icon} Активность в этот период: " +
                        activity.displayName
            )
        }

        intervalActivity.description?.let { add(it) }
    }


    // ============================================================
    // 5. ИТОГОВЫЙ РЕЙТИНГ
    // ============================================================

    private fun calculateFinalRating(
        fishTimes: List<FishTimeForecast>,
        weather: FishingWeather,
        globalEffects: GlobalEffects
    ): Double {
        val rating = fishTimes.maxOfOrNull { it.rating }
            ?: calculateFallbackRating(weather, globalEffects)

        return rating.coerceIn(
            ForecastWeights.RATING_MIN,
            ForecastWeights.RATING_MAX
        )
    }


    private fun calculateFallbackRating(
        weather: FishingWeather,
        globalEffects: GlobalEffects
    ): Double {

        val raw = weather.biteRating +
                globalEffects.seasonEffect +
                globalEffects.activityBonus +
                globalEffects.currentTimeEffect

        return (raw * globalEffects.temperatureCompatibility)
            .coerceIn(
                ForecastWeights.RATING_MIN,
                ForecastWeights.RATING_MAX
            )
    }


    private fun toActivityLevel(rating: Double): Int =
        (rating / ForecastWeights.RATING_MAX * ForecastWeights.ACTIVITY_MAX)
            .roundToInt()
            .coerceIn(0, ForecastWeights.ACTIVITY_MAX.toInt())

    // ============================================================
    // 6. ИТОГОВЫЕ ПРИЧИНЫ
    // ============================================================

    private fun ratingReason(rating: Double): String = when {
        rating >= 4.0 -> "Высокая перспективность клёва"
        rating >= 3.0 -> "Умеренно благоприятные условия"
        rating >= 2.0 -> "Перспективность клёва ниже средней"
        else -> "Условия для клёва неблагоприятны"
    }
    private fun buildFinalReasons(
        rating: Double,
        bestTimes: List<FishTimeForecast>,
        fish: Fish
    ): List<String> = buildList {

        add(ratingReason(rating))

        val bestTime = bestTimes.maxByOrNull { it.rating }

        if (bestTime != null) {

            add(
                "Лучший период: ${
                    formatTimeRange(bestTime.start, bestTime.end)
                }"
            )

            // Активность именно в лучшем интервале.
            if (bestTime.feedingActivity != FeedingActivity.NONE) {
                add(
                    "${bestTime.feedingActivity.icon} " +
                            "Активность рыбы в лучший период: " +
                            bestTime.feedingActivity.displayName
                )
            }

        } else {
            add("Нет доступных временных интервалов с прогнозом")
        }

        // Предпочтения вида.
        if (fish.bestTimeOfDay.orEmpty().isNotEmpty()) {
            add("У вида есть предпочтительное время суток")
        }
    }

    // ============================================================
    // 7. ТЕМПЕРАТУРНЫЕ ФУНКЦИИ
    // ============================================================
    private fun calculateTemperatureEffect(
        temperature: Double?,
        min: Int?,
        max: Int?
    ): Double {
        if (temperature == null) return 0.0
        if (min == null && max == null) return 0.0
        if (
            (min == null || temperature >= min) &&
            (max == null || temperature <= max)
        ) {
            return 0.5
        }

        val deviation = when {
            min != null && temperature < min -> min - temperature
            max != null && temperature > max -> temperature - max
            else -> 0.0
        }

        return when {
            deviation <= 2.0 -> -0.2
            deviation <= 5.0 -> -0.4
            deviation <= 8.0 -> -0.6
            deviation <= 12.0 -> -0.8
            deviation <= 15.0 -> -1.0
            else -> -1.2
        }

    }

    private fun calculateTemperatureCompatibility(
        temperature: Double?,
        min: Int?,
        max: Int?
    ): Double {

        // Температурные данные неизвестны.
        // Не штрафуем рыбу за отсутствие информации.
        if (temperature == null) return 1.0

        // Для вида не заданы температурные ограничения.
        if (min == null && max == null) return 1.0

        // Температура находится в предпочтительном диапазоне.
        if (
            (min == null || temperature >= min) &&
            (max == null || temperature <= max)
        ) {
            return 1.0
        }

        val deviation = when {
            min != null && temperature < min -> min - temperature
            max != null && temperature > max -> temperature - max
            else -> 0.0
        }

        return when {
            deviation <= 2.0 -> 0.8
            deviation <= 5.0 -> 0.6
            deviation <= 8.0 -> 0.4
            deviation <= 12.0 -> 0.2
            else -> 0.0
        }
    }

    private fun calculateEffectiveTemperatureCompatibility(
        temperature: Double?,
        fish: Fish,
        activityResult: FishActivityResult
    ): Double {

        val rule = activityResult.matchedRule

        // Если найдено подходящее правило активности
        // с температурными ограничениями, используем его.
        if (
            rule != null &&
            activityResult.estimateType != ActivityEstimateType.NONE &&
            (
                    rule.temperatureMin != null ||
                            rule.temperatureMax != null
                    )
        ) {
            return calculateTemperatureCompatibility(
                temperature = temperature,
                min = rule.temperatureMin?.toInt(),
                max = rule.temperatureMax?.toInt()
            )
        }

        // Иначе используем общие характеристики вида.
        return calculateTemperatureCompatibility(
            temperature = temperature,
            min = fish.temperatureMin,
            max = fish.temperatureMax
        )
    }


    private fun getActivityBonus(
        activity: FeedingActivity
    ): Double {
        return when (activity) {
            FeedingActivity.VERY_HIGH -> 0.8
            FeedingActivity.HIGH -> 0.5
            FeedingActivity.MEDIUM -> 0.2
            FeedingActivity.LOW -> -0.3
            FeedingActivity.NONE -> 0.0
        }
    }
}

private object ForecastWeights {
    // Сезон
    const val SEASON_MATCH = 0.3
    const val SEASON_MISMATCH = -0.3

    // Время суток
    const val TIME_MATCH = 0.3
    const val TIME_MISMATCH = -0.2

    // Штраф, если температурные правила есть, но не подошли
    const val TEMPERATURE_RULE_MISS_PENALTY = -0.3

    // Границы рейтинга
    const val RATING_MIN = 0.0
    const val RATING_MAX = 5.0

    // Шкала активности 0..10
    const val ACTIVITY_MAX = 10.0

    // Порог "перспективная рыба" для UI
    const val PERSPECTIVE_RATING_THRESHOLD = 3.0

    // Количество лучших интервалов
    const val BEST_TIMES_LIMIT = 3
}

/**
 * Глобальные эффекты, которые одинаковы для всех временных интервалов
 * в рамках одного расчёта.
 */
private data class GlobalEffects(
    val temperatureEffect: Double,
    val temperatureCompatibility: Double,
    val seasonEffect: Double,
    val activityBonus: Double,
    val currentTimeEffect: Double
)