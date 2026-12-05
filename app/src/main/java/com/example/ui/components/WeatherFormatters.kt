package com.example.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.ElectricBolt
import androidx.compose.material.icons.rounded.Grain
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbCloudy
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.model.WeatherCondition
import kotlin.math.roundToInt

fun convertTemp(tempC: Double, useCelsius: Boolean): Double {
    return if (useCelsius) tempC else (tempC * 9.0 / 5.0) + 32.0
}

fun formatTemp(tempC: Double, useCelsius: Boolean, includeUnit: Boolean = false): String {
    val value = convertTemp(tempC, useCelsius).roundToInt()
    return if (includeUnit) {
        val unit = if (useCelsius) "°C" else "°F"
        "$value$unit"
    } else {
        "$value°"
    }
}

fun windCompassDirection(degrees: Int): String {
    val dirs = listOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")
    val normalized = ((degrees % 360) + 360) % 360
    val idx = ((normalized + 22.5) / 45.0).toInt() % 8
    return dirs[idx]
}

fun uvLevelDescription(uv: Double): String = when {
    uv < 3.0 -> "Low"
    uv < 6.0 -> "Moderate"
    uv < 8.0 -> "High"
    uv < 11.0 -> "Very High"
    else -> "Extreme"
}

fun WeatherCondition.iconVector(isDay: Boolean = true): ImageVector = when (this) {
    WeatherCondition.CLEAR_SKY -> if (isDay) Icons.Rounded.WbSunny else Icons.Rounded.NightsStay
    WeatherCondition.PARTLY_CLOUDY -> Icons.Rounded.WbCloudy
    WeatherCondition.CLOUDY -> Icons.Rounded.Cloud
    WeatherCondition.FOG -> Icons.Rounded.BlurOn
    WeatherCondition.DRIZZLE -> Icons.Rounded.Grain
    WeatherCondition.RAIN -> Icons.Rounded.WaterDrop
    WeatherCondition.SNOW -> Icons.Rounded.AcUnit
    WeatherCondition.THUNDERSTORM -> Icons.Rounded.ElectricBolt
}

fun WeatherCondition.accentColor(isDay: Boolean = true): Color = when (this) {
    WeatherCondition.CLEAR_SKY -> if (isDay) Color(0xFFFBBF24) else Color(0xFF93C5FD)
    WeatherCondition.PARTLY_CLOUDY -> Color(0xFF7DD3FC)
    WeatherCondition.CLOUDY -> Color(0xFF94A3B8)
    WeatherCondition.FOG -> Color(0xFFCBD5E1)
    WeatherCondition.DRIZZLE -> Color(0xFF60A5FA)
    WeatherCondition.RAIN -> Color(0xFF38BDF8)
    WeatherCondition.SNOW -> Color(0xFFE0F2FE)
    WeatherCondition.THUNDERSTORM -> Color(0xFFFDE047)
}

@Composable
fun WeatherConditionIcon(
    condition: WeatherCondition,
    isDay: Boolean = true,
    modifier: Modifier = Modifier,
    tint: Color = condition.accentColor(isDay)
) {
    Icon(
        imageVector = condition.iconVector(isDay),
        contentDescription = condition.label,
        tint = tint,
        modifier = modifier
    )
}
