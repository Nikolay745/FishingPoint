package com.fishingpoints.core.location

import android.content.Context
import android.location.Address
import android.location.Geocoder
import android.os.Build
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume


@Singleton
class AndroidGeocoderService @Inject constructor(
    @ApplicationContext context: Context) :
    GeocoderService {

    private val geocoder by lazy {
        Geocoder(context, Locale.getDefault())
    }

    /**
     * Получение адресов с поддержкой Android API 33+.
     */
    private suspend fun getAddresses(
        lat: Double,
        lon: Double
    ): List<Address> {

        // Android 13 и выше: асинхронный API.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {

            return suspendCancellableCoroutine { continuation ->

                geocoder.getFromLocation(
                    lat,
                    lon,
                    1,
                    object : Geocoder.GeocodeListener {

                        override fun onGeocode(
                            addresses: MutableList<Address>
                        ) {
                            if (continuation.isActive) {
                                continuation.resume(addresses)
                            }
                        }

                        override fun onError(errorMessage: String?) {
                            if (continuation.isActive) {
                                continuation.resume(emptyList())
                            }
                        }
                    }
                )
            }
        }

        // Android 12 и ниже: синхронный API.
        return withContext(Dispatchers.IO) {

            @Suppress("DEPRECATION")
            geocoder.getFromLocation(lat, lon, 1)
                ?: emptyList()
        }
    }

    override suspend fun getAddress(
        lat: Double,
        lon: Double
    ): String {

        return runCatching {

            val address = getAddresses(lat, lon).firstOrNull()

            address?.locality
                ?: address?.subAdminArea
                ?: address?.adminArea
                ?: "$lat, $lon"

        }.getOrElse {
            "$lat, $lon"
        }
    }

    override suspend fun getRegion(
        lat: Double,
        lon: Double
    ): String? {

        return runCatching {
            getAddresses(lat, lon)
                .firstOrNull()
                ?.adminArea
        }.getOrNull()
    }


}

interface LocationProvider {
    suspend fun getCurrentLocation(): LocationResult
}

sealed interface LocationResult {
    data class Success(
        val latitude: Double,
        val longitude: Double
    ) : LocationResult

    data object PermissionDenied : LocationResult

    data object Unavailable : LocationResult
}

interface GeocoderService {
    suspend fun getAddress(
        lat: Double,
        lon: Double
    ): String?

    suspend fun getRegion(
        lat: Double,
        lon: Double
    ): String?
}