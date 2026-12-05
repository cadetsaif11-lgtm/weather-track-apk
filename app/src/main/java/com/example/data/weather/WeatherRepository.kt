package com.example.data.weather

import android.content.Context
import android.location.Geocoder
import com.example.data.remote.GeocodingApiService
import com.example.data.remote.OpenMeteoForecastResponse
import com.example.data.remote.ReverseGeocodeApiService
import com.example.data.remote.WeatherApiService
import com.example.model.CurrentWeather
import com.example.model.DailyForecastPoint
import com.example.model.GlobalCountriesDirectory
import com.example.model.HourlyForecastPoint
import com.example.model.WeatherBundle
import com.example.model.WeatherCondition
import com.example.model.WorldCity
import com.squareup.moshi.Moshi
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.concurrent.TimeUnit

class WeatherRepository(private val context: Context) {

    private val moshi: Moshi by lazy {
        Moshi.Builder().build()
    }

    private val okHttp: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .addInterceptor(
                HttpLoggingInterceptor().apply {
                    level = HttpLoggingInterceptor.Level.BASIC
                }
            )
            .build()
    }

    private val weatherApi: WeatherApiService by lazy {
        Retrofit.Builder()
            .baseUrl("https://api.open-meteo.com/")
            .client(okHttp)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(WeatherApiService::class.java)
    }

    private val geocodingApi: GeocodingApiService by lazy {
        Retrofit.Builder()
            .baseUrl("https://geocoding-api.open-meteo.com/")
            .client(okHttp)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(GeocodingApiService::class.java)
    }

    private val reverseGeocodeApi: ReverseGeocodeApiService by lazy {
        Retrofit.Builder()
            .baseUrl("https://api.bigdatacloud.net/")
            .client(okHttp)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(ReverseGeocodeApiService::class.java)
    }

    suspend fun fetchWeatherForCity(
        city: WorldCity,
        isCurrentGps: Boolean = false
    ): Result<WeatherBundle> = withContext(Dispatchers.IO) {
        try {
            val response = weatherApi.getForecast(
                latitude = city.latitude,
                longitude = city.longitude
            )
            val bundle = mapResponseToBundle(
                response = response,
                locationId = city.stableId,
                locationName = city.name,
                country = city.country,
                countryCode = city.countryCode,
                region = city.region.ifBlank { city.continent },
                isCurrentGps = isCurrentGps
            )
            Result.success(bundle)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fetchWeatherForCoordinates(
        latitude: Double,
        longitude: Double,
        isCurrentGps: Boolean = true
    ): Result<WeatherBundle> = withContext(Dispatchers.IO) {
        try {
            val response = weatherApi.getForecast(
                latitude = latitude,
                longitude = longitude
            )
            val resolvedPlace = resolvePlaceName(latitude, longitude)
            val bundle = mapResponseToBundle(
                response = response,
                locationId = resolvedPlace.stableId,
                locationName = resolvedPlace.name,
                country = resolvedPlace.country,
                countryCode = resolvedPlace.countryCode,
                region = resolvedPlace.region,
                isCurrentGps = isCurrentGps
            )
            Result.success(bundle)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fetchCurrentTemperatureOnly(latitude: Double, longitude: Double): Double? =
        withContext(Dispatchers.IO) {
            try {
                weatherApi.getForecast(
                    latitude = latitude,
                    longitude = longitude,
                    forecastDays = 1
                ).current?.temperature2m
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }
        }

    suspend fun searchGlobalCities(query: String): Result<List<WorldCity>> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            return@withContext Result.success(emptyList())
        }

        val localMatches = GlobalCountriesDirectory.allCountries.filter { city ->
            city.name.contains(trimmed, ignoreCase = true) ||
                city.country.contains(trimmed, ignoreCase = true) ||
                city.countryCode.equals(trimmed, ignoreCase = true)
        }

        return@withContext try {
            val remoteResults = geocodingApi.searchLocations(query = trimmed).results.orEmpty().map { dto ->
                WorldCity(
                    name = dto.name,
                    country = dto.country ?: "World",
                    countryCode = dto.countryCode.orEmpty(),
                    continent = dto.admin1 ?: "",
                    latitude = dto.latitude,
                    longitude = dto.longitude,
                    region = dto.admin1 ?: ""
                )
            }
            val merged = (remoteResults + localMatches)
                .distinctBy { "${it.name.lowercase(Locale.US)}_${it.country.lowercase(Locale.US)}" }
            Result.success(merged)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (localMatches.isNotEmpty()) {
                Result.success(localMatches)
            } else {
                Result.failure(e)
            }
        }
    }

    private suspend fun resolvePlaceName(latitude: Double, longitude: Double): WorldCity {
        try {
            val remote = reverseGeocodeApi.reverseGeocode(latitude, longitude)
            val city = remote.city?.takeIf { it.isNotBlank() }
                ?: remote.locality?.takeIf { it.isNotBlank() }
                ?: remote.principalSubdivision?.takeIf { it.isNotBlank() }
            val country = remote.countryName?.takeIf { it.isNotBlank() }
            if (city != null && country != null) {
                return WorldCity(
                    name = city,
                    country = country,
                    countryCode = remote.countryCode.orEmpty(),
                    continent = remote.principalSubdivision.orEmpty(),
                    latitude = latitude,
                    longitude = longitude,
                    region = remote.principalSubdivision.orEmpty()
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Fall back to Android Geocoder
        }

        try {
            @Suppress("DEPRECATION")
            val addresses = Geocoder(context, Locale.getDefault()).getFromLocation(latitude, longitude, 1)
            val first = addresses?.firstOrNull()
            if (first != null) {
                val city = first.locality ?: first.subAdminArea ?: first.adminArea ?: "Local Area"
                val country = first.countryName ?: "Local"
                return WorldCity(
                    name = city,
                    country = country,
                    countryCode = first.countryCode.orEmpty(),
                    continent = first.adminArea.orEmpty(),
                    latitude = latitude,
                    longitude = longitude,
                    region = first.adminArea.orEmpty()
                )
            }
        } catch (_: Exception) {
            // Fall back to coordinate label
        }

        return WorldCity(
            name = "Current Location",
            country = "%.2f°, %.2f°".format(Locale.US, latitude, longitude),
            countryCode = "",
            continent = "Local",
            latitude = latitude,
            longitude = longitude
        )
    }

    private fun mapResponseToBundle(
        response: OpenMeteoForecastResponse,
        locationId: String,
        locationName: String,
        country: String,
        countryCode: String,
        region: String,
        isCurrentGps: Boolean
    ): WeatherBundle {
        val currentDto = response.current
        val currentCondition = WeatherCondition.fromWmoCode(currentDto?.weatherCode ?: 0)
        val currentTimeIso = currentDto?.time.orEmpty()

        val dailyDto = response.daily
        val dailyList = mutableListOf<DailyForecastPoint>()
        if (dailyDto != null) {
            val count = minOf(
                dailyDto.time.size,
                dailyDto.weatherCode.size,
                dailyDto.temperature2mMax.size,
                dailyDto.temperature2mMin.size
            )
            for (i in 0 until count) {
                val dateIso = dailyDto.time[i]
                val (dayName, dateLabel) = formatDayLabels(dateIso, isToday = i == 0)
                dailyList.add(
                    DailyForecastPoint(
                        dateIso = dateIso,
                        dayName = dayName,
                        dateLabel = dateLabel,
                        tempMaxC = dailyDto.temperature2mMax[i],
                        tempMinC = dailyDto.temperature2mMin[i],
                        weatherCode = dailyDto.weatherCode[i],
                        condition = WeatherCondition.fromWmoCode(dailyDto.weatherCode[i]),
                        precipitationProbMax = dailyDto.precipitationProbabilityMax.getOrNull(i) ?: 0,
                        uvIndexMax = dailyDto.uvIndexMax.getOrNull(i) ?: 0.0,
                        windSpeedMaxKmh = dailyDto.windSpeed10mMax.getOrNull(i) ?: 0.0,
                        sunriseLabel = formatTimeOnly(dailyDto.sunrise.getOrNull(i).orEmpty()),
                        sunsetLabel = formatTimeOnly(dailyDto.sunset.getOrNull(i).orEmpty())
                    )
                )
            }
        }

        val hourlyDto = response.hourly
        val hourlyList = mutableListOf<HourlyForecastPoint>()
        if (hourlyDto != null) {
            val startIdx = findHourlyStartIndex(hourlyDto.time, currentTimeIso)
            val endIdx = minOf(hourlyDto.time.size, startIdx + 24)
            for (i in startIdx until endIdx) {
                val iso = hourlyDto.time[i]
                hourlyList.add(
                    HourlyForecastPoint(
                        timeIso = iso,
                        hourLabel = if (i == startIdx) "Now" else formatTimeOnly(iso),
                        temperatureC = hourlyDto.temperature2m.getOrNull(i) ?: 0.0,
                        weatherCode = hourlyDto.weatherCode.getOrNull(i) ?: 0,
                        condition = WeatherCondition.fromWmoCode(hourlyDto.weatherCode.getOrNull(i) ?: 0),
                        isDay = (hourlyDto.isDay.getOrNull(i) ?: 1) == 1,
                        precipitationProb = hourlyDto.precipitationProbability.getOrNull(i) ?: 0
                    )
                )
            }
        }

        val currentWeather = CurrentWeather(
            temperatureC = currentDto?.temperature2m ?: 0.0,
            feelsLikeC = currentDto?.apparentTemperature ?: (currentDto?.temperature2m ?: 0.0),
            humidityPercent = currentDto?.relativeHumidity2m ?: 0,
            windSpeedKmh = currentDto?.windSpeed10m ?: 0.0,
            windDirectionDeg = currentDto?.windDirection10m ?: 0,
            pressureHpa = currentDto?.pressureMsl ?: 1013.0,
            cloudCoverPercent = currentDto?.cloudCover ?: 0,
            precipitationMm = currentDto?.precipitation ?: 0.0,
            uvIndex = dailyList.firstOrNull()?.uvIndexMax ?: 0.0,
            isDay = (currentDto?.isDay ?: 1) == 1,
            weatherCode = currentDto?.weatherCode ?: 0,
            condition = currentCondition,
            observationTimeIso = currentTimeIso
        )

        return WeatherBundle(
            locationId = locationId,
            locationName = locationName,
            country = country,
            countryCode = countryCode,
            region = region,
            timezone = response.timezone ?: "UTC",
            latitude = response.latitude,
            longitude = response.longitude,
            isCurrentGpsLocation = isCurrentGps,
            current = currentWeather,
            hourly = hourlyList,
            daily = dailyList
        )
    }

    private fun findHourlyStartIndex(times: List<String>, currentTimeIso: String): Int {
        if (times.isEmpty() || currentTimeIso.length < 13) return 0
        val currentHourPrefix = currentTimeIso.substring(0, 13)
        val idx = times.indexOfFirst { it.startsWith(currentHourPrefix) }
        return if (idx >= 0) idx else 0
    }

    private fun formatTimeOnly(iso: String): String {
        val tIdx = iso.indexOf('T')
        if (tIdx < 0 || iso.length < tIdx + 6) return "--:--"
        return iso.substring(tIdx + 1, tIdx + 6)
    }

    private fun formatDayLabels(dateIso: String, isToday: Boolean): Pair<String, String> {
        return try {
            val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val date = parser.parse(dateIso) ?: return (dateIso to "")
            val dayFmt = SimpleDateFormat("EEE", Locale.US)
            val dateFmt = SimpleDateFormat("MMM d", Locale.US)
            val dayName = if (isToday) "Today" else dayFmt.format(date)
            dayName to dateFmt.format(date)
        } catch (_: Exception) {
            (if (isToday) "Today" else dateIso) to ""
        }
    }
}
