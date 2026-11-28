package com.fishingpoints.domain.service

import com.fishingpoints.core.common.OPTIMAL_WATER_TEMP_MAX
import com.fishingpoints.data.models.DailyFishingForecast
import com.fishingpoints.data.models.FishingWeather
import com.fishingpoints.data.models.ForecastResponse
import com.fishingpoints.data.models.PressureTrend
import com.fishingpoints.data.models.WeatherResponse
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import javax.inject.Inject

class FishingAnalyticsService @Inject constructor(
    private val biteRatingCalculator: BiteRatingCalculator,
    private val pressureAnalyzer: PressureAnalyzer,
    private val waterTemperatureAnalyzer: WaterTemperatureAnalyzer,
    private val windAnalyzer: WindAnalyzer
) {
    fun analyzeFishingWeather(
        currentResponse: WeatherResponse,
        forecastResponse: ForecastResponse,
        useRealWaterTemp: Boolean,
        realWaterTemp: Double?,
        date: LocalDate
    ): FishingWeather {
        val current = currentResponse.current
        val pressureTrend = pressureAnalyzer.analyze(forecastResponse)
        val pressure = pressureAnalyzer.convertToMmHg(current.pressure)
        val hasRealWaterTemperature = useRealWaterTemp && realWaterTemp != null
        val waterTemperature =
            if (hasRealWaterTemperature) {
                realWaterTemp
            } else {
                waterTemperatureAnalyzer.estimate(current.temp)
            }

        val weather = FishingWeather(
            temperature = current.temp,
            waterTemperature = waterTemperature,
            isRealWaterTemperature = hasRealWaterTemperature,
            pressure = pressure,
            pressureTrend = pressureTrend,
            windSpeed = current.windSpeed,
            windDirection = current.windDeg,
            cloudiness = current.clouds,
            precipitation = current.weather
                .firstOrNull()
                ?.description
                ?: "Нет данных",
            recommendation = "",
            biteRating = 0.0,
            weatherId = current.weather.firstOrNull()?.id ?: 0

        )


        val biteRating = biteRatingCalculator.calculate(
            weather = weather
        )

        val recommendation =
            generateRecommendation(
                weather = weather,
                biteRating = biteRating
            )

        return weather.copy(
            biteRating = biteRating,
            recommendation = recommendation
        )
    }


private fun generateRecommendation(
    weather: FishingWeather,
    biteRating: Double
): String {

    val parts = mutableListOf<String>()

    // ==========================================
    // 1. ОБЩАЯ ОЦЕНКА КЛЁВА
    // ==========================================

    when {
        biteRating >= 4.5 ->
            parts.add("🎯 Отличный клёв! Хорошее время для рыбалки")

        biteRating >= 3.5 ->
            parts.add("👍 Прогноз клёва хороший")

        biteRating >= 2.5 ->
            parts.add("👌 Прогноз клёва умеренный")

        biteRating >= 1.5 ->
            parts.add("⚠️ Прогнозируется слабый клёв")

        else ->
            parts.add("❌ Прогноз клёва неблагоприятный")
    }

    // ==========================================
    // 2. ТЕМПЕРАТУРА ВОДЫ
    // ==========================================

    weather.waterTemperature?.let { waterTemp ->

        when {
            waterTemp < 10.0 ->
                parts.add(
                    "❄️ Вода холодная. " +
                            "Попробуйте уменьшить количество прикормки " +
                            "и использовать деликатную наживку"
                )

            waterTemp <= OPTIMAL_WATER_TEMP_MAX ->
                parts.add(
                    "✅ Температура воды находится в подходящем диапазоне"
                )

            else ->
                parts.add(
                    "🔥 Вода сильно прогрета. " +
                            "Обратите внимание на утренние и вечерние часы"
                )
        }
    }

    // ==========================================
    // 3. АТМОСФЕРНОЕ ДАВЛЕНИЕ
    // ==========================================

    when (weather.pressureTrend) {

        PressureTrend.FALLING ->
            parts.add(
                "📉 Давление снижается. " +
                        "Наблюдайте за изменением активности рыбы"
            )

        PressureTrend.RISING ->
            parts.add(
                "📈 Давление повышается. " +
                        "Следите за изменением активности рыбы"
            )

        PressureTrend.STABLE ->
            parts.add(
                "➡️ Атмосферное давление стабильно"
            )

        PressureTrend.NODATA -> Unit
    }

    // ==========================================
    // 4. ВЕТЕР
    // ==========================================

    val windAdvice = windAnalyzer.analyze(
        windSpeed = weather.windSpeed,
        windDirection = weather.windDirection
    )

    parts.add("🌬️ $windAdvice")

    // ==========================================
    // 5. ИТОГОВАЯ РЕКОМЕНДАЦИЯ
    // ==========================================

    return parts.joinToString(". ") { it.trim() }
        .replace(Regex("\\s+"), " ")
        .trim()
        .let {
            if (it.endsWith(".")) it else "$it."
        }
}


    fun analyzeFishingForecast(
        forecastResponse: ForecastResponse
    ): List<DailyFishingForecast> {

        return forecastResponse.list
            .groupBy { item ->
                Instant.ofEpochSecond(item.dt)
                    .atOffset(
                        ZoneOffset.ofTotalSeconds(
                            forecastResponse.city.timezone
                        )
                    )
                    .toLocalDate()
            }

            .map { (date, items) ->

                // Температура
                val temperatureMin = items.minOf {
                    it.main.tempMin
                }

                val temperatureMax = items.maxOf {
                    it.main.tempMax
                }

                // Берём дневной интервал около 12:00

                val forecastZone = ZoneOffset.ofTotalSeconds(
                    forecastResponse.city.timezone
                )

                val representative = items.minByOrNull { item ->
                    kotlin.math.abs(
                        Instant.ofEpochSecond(item.dt)
                            .atZone(forecastZone)
                            .toLocalTime()
                            .toSecondOfDay() - 12 * 3600
                    )
                } ?: items.first()



                val windDirection = representative.wind.deg


                val weatherId =
                    representative.weather.firstOrNull()?.id ?: 0

                val windSpeed = items.map {
                    it.wind.speed
                }.average()

                val pressure = items.map {
                    it.main.pressure
                }.average().toInt()

                val cloudiness = items.map {
                    it.clouds.all
                }.average().toInt()

                val precipitation =
                    representative.weather.firstOrNull()?.description
                        ?: "Нет данных"

                // Расчётная температура воды
                val waterTemperature =
                    waterTemperatureAnalyzer.estimate(
                        representative.main.temp
                    )

                // Формируем погодные условия
                val weather = FishingWeather(
                    temperature = representative.main.temp,
                    waterTemperature = waterTemperature,
                    isRealWaterTemperature = false,
                    pressure = pressure,
                    pressureTrend = PressureTrend.NODATA,
                    windSpeed = windSpeed,
                    windDirection = representative.wind.deg,
                    cloudiness = cloudiness,
                    precipitation = precipitation,
                    recommendation = "",
                    biteRating = 0.0,
                    weatherId = weatherId
                )

                // Рассчитываем активность клёва
                val biteRating = biteRatingCalculator.calculate(
                    weather = weather
                )

                val recommendation = generateRecommendation(
                    weather = weather,
                    biteRating = biteRating
                )

                DailyFishingForecast(
                    date = date,
                    temperatureMin = temperatureMin,
                    temperatureMax = temperatureMax,
                    weatherId = weatherId,
                    windSpeed = windSpeed,
                    windDirection = windDirection,
                    pressure = pressure,
                    cloudiness = cloudiness,
                    precipitation = precipitation,
                    biteRating = biteRating,
                    recommendation = recommendation
                )
            }
            .sortedBy { it.date }
    }

}
