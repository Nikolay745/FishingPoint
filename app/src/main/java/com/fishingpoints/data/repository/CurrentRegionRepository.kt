package com.fishingpoints.data.repository

import com.fishingpoints.core.location.GeocoderService
import com.fishingpoints.core.location.LocationProvider
import com.fishingpoints.core.location.LocationResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CurrentRegionRepository @Inject constructor(
    private val locationProvider: LocationProvider,
    private val geocoderService: GeocoderService,
    private val regionRepository: RegionRepository
) {

    private val _selectedRegionId = MutableStateFlow<Long?>(null)
    val selectedRegionId = _selectedRegionId.asStateFlow()

    private val _isDetectingRegion = MutableStateFlow(false)
    val isDetectingRegion = _isDetectingRegion.asStateFlow()

    private val detectionMutex = Mutex()

    // Защита от перезаписи региона после ручного выбора.
    private var isManuallySelected = false

    /**
     * Автоматическое определение региона.
     */
    suspend fun detectCurrentRegion() {
        detectionMutex.withLock {

            if (_selectedRegionId.value != null || isManuallySelected) {
                return
            }

            _isDetectingRegion.value = true

            try {
                val locationResult = locationProvider.getCurrentLocation()

                val location = when (locationResult) {
                    is LocationResult.Success -> locationResult
                    else -> return
                }

                val regionName = geocoderService.getRegion(
                    lat = location.latitude,
                    lon = location.longitude
                )

                if (regionName == null) return

                val regions = regionRepository
                    .getRegionsByNameContains(regionName)

                val region = regions.firstOrNull()

                if (region != null && !isManuallySelected) {
                    _selectedRegionId.value = region.id
                }

            } catch (e: Exception) {
                // Ошибка определения региона.
            } finally {
                _isDetectingRegion.value = false
            }
        }
    }

    /**
     * Ручной выбор региона пользователем.
     *
     * null означает, что пользователь выбрал «Все регионы».
     */
    fun selectRegion(regionId: Long?) {
        isManuallySelected = true
        _selectedRegionId.value = regionId
    }
}
