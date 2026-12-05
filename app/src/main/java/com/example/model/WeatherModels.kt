package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK;

    companion object {
        fun fromRaw(raw: String?): ThemeMode =
            entries.firstOrNull { it.name == raw } ?: SYSTEM
    }
}

enum class WeatherCondition(val label: String) {
    CLEAR_SKY("Clear Sky"),
    PARTLY_CLOUDY("Partly Cloudy"),
    CLOUDY("Overcast"),
    FOG("Misty Fog"),
    DRIZZLE("Light Drizzle"),
    RAIN("Rain Showers"),
    SNOW("Snowfall"),
    THUNDERSTORM("Thunderstorm");

    companion object {
        fun fromWmoCode(code: Int): WeatherCondition = when (code) {
            0 -> CLEAR_SKY
            1, 2 -> PARTLY_CLOUDY
            3 -> CLOUDY
            45, 48 -> FOG
            51, 53, 55, 56, 57 -> DRIZZLE
            61, 63, 65, 66, 67, 80, 81, 82 -> RAIN
            71, 73, 75, 77, 85, 86 -> SNOW
            95, 96, 99 -> THUNDERSTORM
            else -> PARTLY_CLOUDY
        }
    }
}

data class CurrentWeather(
    val temperatureC: Double,
    val feelsLikeC: Double,
    val humidityPercent: Int,
    val windSpeedKmh: Double,
    val windDirectionDeg: Int,
    val pressureHpa: Double,
    val cloudCoverPercent: Int,
    val precipitationMm: Double,
    val uvIndex: Double,
    val isDay: Boolean,
    val weatherCode: Int,
    val condition: WeatherCondition,
    val observationTimeIso: String
)

data class HourlyForecastPoint(
    val timeIso: String,
    val hourLabel: String,
    val temperatureC: Double,
    val weatherCode: Int,
    val condition: WeatherCondition,
    val isDay: Boolean,
    val precipitationProb: Int
)

data class DailyForecastPoint(
    val dateIso: String,
    val dayName: String,
    val dateLabel: String,
    val tempMaxC: Double,
    val tempMinC: Double,
    val weatherCode: Int,
    val condition: WeatherCondition,
    val precipitationProbMax: Int,
    val uvIndexMax: Double,
    val windSpeedMaxKmh: Double,
    val sunriseLabel: String,
    val sunsetLabel: String
)

data class WeatherBundle(
    val locationId: String,
    val locationName: String,
    val country: String,
    val countryCode: String,
    val region: String,
    val timezone: String,
    val latitude: Double,
    val longitude: Double,
    val isCurrentGpsLocation: Boolean,
    val current: CurrentWeather,
    val hourly: List<HourlyForecastPoint>,
    val daily: List<DailyForecastPoint>,
    val fetchedAtMillis: Long = System.currentTimeMillis()
)

data class WorldCity(
    val name: String,
    val country: String,
    val countryCode: String,
    val continent: String,
    val latitude: Double,
    val longitude: Double,
    val region: String = ""
) {
    val stableId: String
        get() {
            val latStr = "%.3f".format(java.util.Locale.US, latitude).replace(".", "_").replace("-", "m")
            val lonStr = "%.3f".format(java.util.Locale.US, longitude).replace(".", "_").replace("-", "m")
            return "city_${latStr}_${lonStr}"
        }

    val flagEmoji: String
        get() = countryCodeToFlagEmoji(countryCode)
}

fun countryCodeToFlagEmoji(code: String): String {
    if (code.length != 2) return "🌍"
    val upper = code.uppercase(java.util.Locale.US)
    val first = Character.codePointAt(upper, 0) - 0x41 + 0x1F1E6
    val second = Character.codePointAt(upper, 1) - 0x41 + 0x1F1E6
    return String(Character.toChars(first)) + String(Character.toChars(second))
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String? = null,
    val useCelsius: Boolean = true,
    val themeMode: String = ThemeMode.SYSTEM.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SavedLocation(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val country: String = "",
    val countryCode: String = "",
    val region: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val pinned: Boolean = false,
    val sortOrder: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toWorldCity(): WorldCity = WorldCity(
        name = name,
        country = country,
        countryCode = countryCode,
        continent = region,
        latitude = latitude,
        longitude = longitude,
        region = region
    )
}
