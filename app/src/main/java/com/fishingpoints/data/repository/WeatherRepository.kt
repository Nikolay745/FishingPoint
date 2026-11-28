package com.fishingpoints.data.repository

import com.fishingpoints.core.network.WeatherApiService
import com.fishingpoints.data.models.ForecastResponse
import com.fishingpoints.data.models.WeatherResponse
import com.fishingpoints.domain.UserSettingsDataSource
import com.fishingpoints.presentation.screens.settings.MeasurementSystem
import com.fishingpoints.presentation.screens.settings.TemperatureUnit
import com.fishingpoints.presentation.screens.settings.ThemeMode
import javax.inject.Inject
import javax.inject.Singleton


@Singleton
class WeatherRepository @Inject constructor(
    private val api: WeatherApiService,
    private val settings: UserSettingsDataSource
) {

    private data class WeatherCache(
        val currentWeather: WeatherResponse,
        val forecast: ForecastResponse,
        val latitude: Double,
        val longitude: Double
    )

    @Volatile
    private var weatherCache: WeatherCache? = null

    // ============================================================
    // WEATHER
    // ============================================================

    suspend fun getCurrentWeather(
        lat: Double,
        lon: Double
    ): WeatherResponse {

        val response = api.getCurrentWeather(lat, lon)

        if (!response.isSuccessful) {
            throw IllegalStateException(
                "Ошибка погоды: HTTP ${response.code()} ${response.message()}"
            )
        }

        return response.body()
            ?: throw IllegalStateException(
                "Сервис погоды вернул пустой ответ"
            )
    }

    suspend fun getForecast(
        lat: Double,
        lon: Double
    ): ForecastResponse {

        val response = api.getForecast(lat, lon)

        if (!response.isSuccessful) {
            throw IllegalStateException(
                "Ошибка прогноза: HTTP ${response.code()} ${response.message()}"
            )
        }

        return response.body()
            ?: throw IllegalStateException(
                "Сервис прогноза вернул пустой ответ"
            )
    }

    /**
     * Полное обновление погодных данных.
     * Кэш обновляется только после успешного получения обоих ответов.
     */
    suspend fun refreshWeather(
        lat: Double,
        lon: Double
    ): Pair<WeatherResponse, ForecastResponse> {

        val current = getCurrentWeather(lat, lon)
        val forecast = getForecast(lat, lon)

        weatherCache = WeatherCache(
            currentWeather = current,
            forecast = forecast,
            latitude = lat,
            longitude = lon
        )

        return current to forecast
    }

    // ============================================================
    // CACHE
    // ============================================================

    fun getCachedCurrentWeather(): WeatherResponse? =
        weatherCache?.currentWeather

    fun getCachedForecast(): ForecastResponse? =
        weatherCache?.forecast

    fun hasCachedWeather(
        lat: Double,
        lon: Double
    ): Boolean {

        val cache = weatherCache ?: return false

        return cache.latitude == lat &&
                cache.longitude == lon
    }

    fun clearWeatherCache() {
        weatherCache = null
    }

    // ============================================================
    // WATER TEMPERATURE
    // ============================================================

    fun isUsingRealWaterTemperature(): Boolean =
        settings.isUsingRealWaterTemperature()

    fun getRealWaterTemperature(): Double =
        settings.getRealWaterTemperature()

    fun setUseRealWaterTemperature(useReal: Boolean) {
        settings.setUseRealWaterTemperature(useReal)
    }

    fun saveRealWaterTemperature(temperature: Double) {
        settings.saveRealWaterTemperature(temperature)
    }

    // ============================================================
    // TEMPERATURE UNIT
    // ============================================================

    fun getTemperatureUnit(): TemperatureUnit =
        settings.getTemperatureUnit()

    fun setTemperatureUnit(unit: TemperatureUnit) {
        settings.setTemperatureUnit(unit)
    }

    // ============================================================
    // MEASUREMENT SYSTEM
    // ============================================================

    fun getMeasurementSystem(): MeasurementSystem =
        settings.getMeasurementSystem()

    fun setMeasurementSystem(system: MeasurementSystem) {
        settings.setMeasurementSystem(system)
    }

    // ============================================================
    // NOTIFICATIONS
    // ============================================================

    fun areNotificationsEnabled(): Boolean =
        settings.areNotificationsEnabled()

    fun setNotificationsEnabled(enabled: Boolean) {
        settings.setNotificationsEnabled(enabled)
    }

    // ============================================================
    // THEME
    // ============================================================

    fun getThemeMode(): ThemeMode =
        settings.getThemeMode()

    fun setThemeMode(mode: ThemeMode) {
        settings.setThemeMode(mode)
    }
}
