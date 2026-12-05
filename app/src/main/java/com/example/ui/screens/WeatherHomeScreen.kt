package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.DailyForecastPoint
import com.example.model.HourlyForecastPoint
import com.example.model.WeatherBundle
import com.example.model.WeatherCondition
import com.example.model.WorldCity
import com.example.model.countryCodeToFlagEmoji
import com.example.ui.components.WeatherConditionIcon
import com.example.ui.components.convertTemp
import com.example.ui.components.formatTemp
import com.example.ui.components.uvLevelDescription
import com.example.ui.components.windCompassDirection
import com.example.ui.theme.LiquidGlassCard
import com.example.ui.theme.LiquidGlassPill
import com.example.ui.theme.LocalIsDarkTheme
import com.example.viewmodel.UiState
import kotlin.math.roundToInt

@Composable
fun WeatherHomeScreen(
    weatherState: UiState<WeatherBundle>,
    useCelsius: Boolean,
    isRefreshing: Boolean,
    needsLocationPermission: Boolean,
    previewCondition: WeatherCondition?,
    isCurrentSaved: Boolean,
    onRequestLocationPermission: () -> Unit,
    onRefresh: () -> Unit,
    onToggleUnit: () -> Unit,
    onOpenLocations: () -> Unit,
    onSaveCurrentCity: (WorldCity) -> Unit,
    onSelectPreviewCondition: (WeatherCondition?) -> Unit,
    bottomContentPadding: PaddingValues = PaddingValues(bottom = 110.dp)
) {
    val isDark = LocalIsDarkTheme.current
    val primaryInk = if (isDark) Color.White else Color(0xFF0F172A)
    val secondaryInk = if (isDark) Color.White.copy(alpha = 0.78f) else Color(0xFF1E293B).copy(alpha = 0.78f)

    // Hero text sits directly on atmospheric sky: choose luminous white on darker skies
    val activeBundle = (weatherState as? UiState.Success)?.data
    val activeCondition = previewCondition ?: activeBundle?.current?.condition ?: WeatherCondition.CLEAR_SKY
    val isHeroSkyDark = isDark ||
        activeCondition == WeatherCondition.THUNDERSTORM ||
        activeCondition == WeatherCondition.RAIN ||
        activeCondition == WeatherCondition.DRIZZLE ||
        !(activeBundle?.current?.isDay ?: true) ||
        activeCondition == WeatherCondition.CLEAR_SKY
    val heroInk = if (isHeroSkyDark) Color.White else Color(0xFF0F172A)
    val heroSubInk = if (isHeroSkyDark) Color.White.copy(alpha = 0.80f) else Color(0xFF1E293B).copy(alpha = 0.82f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(
                start = 18.dp,
                end = 18.dp,
                top = 12.dp,
                bottom = bottomContentPadding.calculateBottomPadding()
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Minimalist Top Controls Row
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LiquidGlassPill(
                        onClick = onOpenLocations,
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .testTag("location_switcher_pill")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (activeBundle?.isCurrentGpsLocation == true) {
                                    Icons.Rounded.MyLocation
                                } else {
                                    Icons.Rounded.Public
                                },
                                contentDescription = "Select location",
                                tint = primaryInk,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = activeBundle?.let {
                                    val flag = if (it.countryCode.isNotBlank()) {
                                        "${countryCodeToFlagEmoji(it.countryCode)} "
                                    } else ""
                                    "$flag${it.locationName}"
                                } ?: "Detecting Sky...",
                                style = MaterialTheme.typography.titleMedium,
                                color = primaryInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (activeBundle != null) {
                            LiquidGlassPill(
                                onClick = {
                                    onSaveCurrentCity(
                                        WorldCity(
                                            name = activeBundle.locationName,
                                            country = activeBundle.country,
                                            countryCode = activeBundle.countryCode,
                                            continent = activeBundle.region,
                                            latitude = activeBundle.latitude,
                                            longitude = activeBundle.longitude,
                                            region = activeBundle.region
                                        )
                                    )
                                },
                                modifier = Modifier.testTag("save_current_location_button")
                            ) {
                                Box(
                                    modifier = Modifier.minimumInteractiveComponentSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (isCurrentSaved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                        contentDescription = "Save location to watchlist",
                                        tint = primaryInk,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }

                        LiquidGlassPill(
                            onClick = onToggleUnit,
                            modifier = Modifier.testTag("unit_toggle_pill")
                        ) {
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .padding(horizontal = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (useCelsius) "°C" else "°F",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = primaryInk
                                )
                            }
                        }

                        LiquidGlassPill(
                            onClick = onRefresh,
                            modifier = Modifier.testTag("refresh_weather_button")
                        ) {
                            Box(
                                modifier = Modifier.minimumInteractiveComponentSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isRefreshing) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = primaryInk
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = "Refresh weather",
                                        tint = primaryInk,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Local GPS permission banner when not yet granted
            if (needsLocationPermission) {
                item {
                    LiquidGlassCard(
                        onClick = onRequestLocationPermission,
                        contentPadding = 14.dp,
                        shape = RoundedCornerShape(22.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("enable_local_location_card")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MyLocation,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Column {
                                    Text(
                                        text = "Use Your Local Location",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = primaryInk
                                    )
                                    Text(
                                        text = "Tap to allow location access for live local weather.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = secondaryInk
                                    )
                                }
                            }
                            Text(
                                text = "Allow",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(start = 8.dp)
                            )
                        }
                    }
                }
            }

            when (weatherState) {
                is UiState.Loading -> {
                    item {
                        LiquidGlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 36.dp),
                            contentPadding = 32.dp
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                CircularProgressIndicator(color = primaryInk)
                                Text(
                                    text = "Reading atmospheric telemetry...",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = primaryInk
                                )
                            }
                        }
                    }
                }

                is UiState.Error -> {
                    item {
                        LiquidGlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 24.dp),
                            contentPadding = 24.dp
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = "Weather Signal Unavailable",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = primaryInk
                                )
                                Text(
                                    text = weatherState.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = secondaryInk
                                )
                                Button(onClick = onRefresh) {
                                    Text("Retry")
                                }
                            }
                        }
                    }
                }

                is UiState.Success -> {
                    val bundle = weatherState.data
                    val current = bundle.current
                    val today = bundle.daily.firstOrNull()

                    // Hero Temperature & Interactive Sky Hint
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "${bundle.locationName}, ${bundle.country}",
                                style = MaterialTheme.typography.titleLarge,
                                color = heroInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                WeatherConditionIcon(
                                    condition = previewCondition ?: current.condition,
                                    isDay = current.isDay,
                                    modifier = Modifier.size(30.dp)
                                )
                                Text(
                                    text = (previewCondition ?: current.condition).label,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = heroSubInk
                                )
                            }

                            Text(
                                text = formatTemp(current.temperatureC, useCelsius),
                                style = MaterialTheme.typography.displayLarge,
                                color = heroInk
                            )

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (today != null) {
                                    Text(
                                        text = "H: ${formatTemp(today.tempMaxC, useCelsius)}   L: ${formatTemp(today.tempMinC, useCelsius)}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = heroSubInk
                                    )
                                }
                                Text(
                                    text = "Feels like ${formatTemp(current.feelsLikeC, useCelsius)}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = heroSubInk
                                )
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            Text(
                                text = "Tap or drag sky to interact • Tap a mood below to preview",
                                style = MaterialTheme.typography.labelSmall,
                                color = heroSubInk.copy(alpha = 0.72f)
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            // Interactive Weather Animation Preview Strip
                            WeatherAnimationPreviewStrip(
                                activePreview = previewCondition,
                                onSelect = onSelectPreviewCondition,
                                primaryInk = primaryInk
                            )
                        }
                    }

                    // 24-Hour Forecast Strip
                    if (bundle.hourly.isNotEmpty()) {
                        item {
                            LiquidGlassCard(
                                modifier = Modifier.fillMaxWidth(),
                                contentPadding = 16.dp
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Text(
                                        text = "HOURLY OUTLOOK",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = secondaryInk
                                    )
                                    LazyRow(
                                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                                    ) {
                                        items(bundle.hourly, key = { it.timeIso }) { hour ->
                                            HourlyForecastTile(
                                                point = hour,
                                                useCelsius = useCelsius,
                                                primaryInk = primaryInk,
                                                secondaryInk = secondaryInk
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 7-Day Forecast Panel
                    if (bundle.daily.isNotEmpty()) {
                        item {
                            val weekMinC = remember(bundle.daily) {
                                bundle.daily.minOf { it.tempMinC }
                            }
                            val weekMaxC = remember(bundle.daily) {
                                bundle.daily.maxOf { it.tempMaxC }.coerceAtLeast(weekMinC + 1.0)
                            }
                            LiquidGlassCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("seven_day_forecast_card"),
                                contentPadding = 18.dp
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text(
                                        text = "7-DAY FORECAST",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = secondaryInk
                                    )
                                    bundle.daily.forEach { day ->
                                        DailyForecastRow(
                                            day = day,
                                            weekMinC = weekMinC,
                                            weekMaxC = weekMaxC,
                                            useCelsius = useCelsius,
                                            primaryInk = primaryInk,
                                            secondaryInk = secondaryInk
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Minimalist Atmospheric Metrics Grid
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                MetricGlassTile(
                                    modifier = Modifier.weight(1f),
                                    icon = Icons.Rounded.Air,
                                    label = "WIND",
                                    value = "${current.windSpeedKmh.roundToInt()} km/h",
                                    subtitle = "Direction ${windCompassDirection(current.windDirectionDeg)} (${current.windDirectionDeg}°)",
                                    primaryInk = primaryInk,
                                    secondaryInk = secondaryInk
                                )
                                MetricGlassTile(
                                    modifier = Modifier.weight(1f),
                                    icon = Icons.Rounded.WaterDrop,
                                    label = "HUMIDITY",
                                    value = "${current.humidityPercent}%",
                                    subtitle = if (current.humidityPercent > 70) "Moist air mass" else "Balanced comfort",
                                    primaryInk = primaryInk,
                                    secondaryInk = secondaryInk
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                MetricGlassTile(
                                    modifier = Modifier.weight(1f),
                                    icon = Icons.Rounded.WbSunny,
                                    label = "UV INDEX",
                                    value = current.uvIndex.roundToInt().toString(),
                                    subtitle = "${uvLevelDescription(current.uvIndex)} exposure",
                                    primaryInk = primaryInk,
                                    secondaryInk = secondaryInk
                                )
                                MetricGlassTile(
                                    modifier = Modifier.weight(1f),
                                    icon = Icons.Rounded.Compress,
                                    label = "PRESSURE",
                                    value = "${current.pressureHpa.roundToInt()} hPa",
                                    subtitle = if (current.pressureHpa >= 1013) "High pressure system" else "Low pressure trough",
                                    primaryInk = primaryInk,
                                    secondaryInk = secondaryInk
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                MetricGlassTile(
                                    modifier = Modifier.weight(1f),
                                    icon = Icons.Rounded.Cloud,
                                    label = "CLOUD COVER",
                                    value = "${current.cloudCoverPercent}%",
                                    subtitle = "Precipitation ${"%.1f".format(java.util.Locale.US, current.precipitationMm)} mm",
                                    primaryInk = primaryInk,
                                    secondaryInk = secondaryInk
                                )
                                MetricGlassTile(
                                    modifier = Modifier.weight(1f),
                                    icon = Icons.Rounded.WbTwilight,
                                    label = "SUN CYCLE",
                                    value = today?.sunriseLabel ?: "--:--",
                                    subtitle = "Sunset ${today?.sunsetLabel ?: "--:--"}",
                                    primaryInk = primaryInk,
                                    secondaryInk = secondaryInk
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WeatherAnimationPreviewStrip(
    activePreview: WeatherCondition?,
    onSelect: (WeatherCondition?) -> Unit,
    primaryInk: Color
) {
    val options = remember {
        listOf<Pair<String, WeatherCondition?>>(
            "Live" to null,
            "Sun" to WeatherCondition.CLEAR_SKY,
            "Cloud" to WeatherCondition.CLOUDY,
            "Rain" to WeatherCondition.RAIN,
            "Storm" to WeatherCondition.THUNDERSTORM,
            "Snow" to WeatherCondition.SNOW,
            "Fog" to WeatherCondition.FOG
        )
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
    ) {
        options.forEach { (label, condition) ->
            val selected = activePreview == condition
            LiquidGlassPill(
                selected = selected,
                onClick = { onSelect(condition) },
                modifier = Modifier.testTag("preview_sky_${label.lowercase()}")
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = primaryInk,
                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp)
                )
            }
        }
    }
}

@Composable
private fun HourlyForecastTile(
    point: HourlyForecastPoint,
    useCelsius: Boolean,
    primaryInk: Color,
    secondaryInk: Color
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.width(52.dp)
    ) {
        Text(
            text = point.hourLabel,
            style = MaterialTheme.typography.labelMedium,
            color = secondaryInk
        )
        WeatherConditionIcon(
            condition = point.condition,
            isDay = point.isDay,
            modifier = Modifier.size(22.dp)
        )
        if (point.precipitationProb > 15) {
            Text(
                text = "${point.precipitationProb}%",
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFF38BDF8)
            )
        } else {
            Spacer(modifier = Modifier.height(14.dp))
        }
        Text(
            text = formatTemp(point.temperatureC, useCelsius),
            style = MaterialTheme.typography.titleMedium,
            color = primaryInk
        )
    }
}

@Composable
private fun DailyForecastRow(
    day: DailyForecastPoint,
    weekMinC: Double,
    weekMaxC: Double,
    useCelsius: Boolean,
    primaryInk: Color,
    secondaryInk: Color
) {
    var expanded by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable { expanded = !expanded }
            .padding(vertical = 8.dp, horizontal = 4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.width(66.dp)) {
                Text(
                    text = day.dayName,
                    style = MaterialTheme.typography.titleMedium,
                    color = primaryInk
                )
                if (day.dateLabel.isNotBlank()) {
                    Text(
                        text = day.dateLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = secondaryInk
                    )
                }
            }

            Row(
                modifier = Modifier.width(66.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                WeatherConditionIcon(
                    condition = day.condition,
                    isDay = true,
                    modifier = Modifier.size(20.dp)
                )
                if (day.precipitationProbMax >= 15) {
                    Text(
                        text = "${day.precipitationProbMax}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF38BDF8)
                    )
                }
            }

            Text(
                text = formatTemp(day.tempMinC, useCelsius),
                style = MaterialTheme.typography.labelMedium,
                color = secondaryInk,
                modifier = Modifier.width(38.dp)
            )

            // Scaled thermal gradient bar across 7-day range
            val span = (weekMaxC - weekMinC).coerceAtLeast(1.0)
            val startFrac = ((day.tempMinC - weekMinC) / span).toFloat().coerceIn(0f, 0.85f)
            val endFrac = ((day.tempMaxC - weekMinC) / span).toFloat().coerceIn(startFrac + 0.1f, 1f)

            Box(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 8.dp)
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(primaryInk.copy(alpha = 0.12f))
            ) {
                Row(modifier = Modifier.fillMaxSize()) {
                    if (startFrac > 0.01f) {
                        Spacer(modifier = Modifier.weight(startFrac))
                    }
                    Box(
                        modifier = Modifier
                            .weight((endFrac - startFrac).coerceAtLeast(0.1f))
                            .height(6.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(Color(0xFF38BDF8), Color(0xFFFBBF24))
                                )
                            )
                    )
                    if (1f - endFrac > 0.01f) {
                        Spacer(modifier = Modifier.weight(1f - endFrac))
                    }
                }
            }

            Text(
                text = formatTemp(day.tempMaxC, useCelsius),
                style = MaterialTheme.typography.titleMedium,
                color = primaryInk,
                modifier = Modifier.width(38.dp)
            )

            Icon(
                imageVector = if (expanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                contentDescription = "Day details",
                tint = secondaryInk,
                modifier = Modifier.size(18.dp)
            )
        }

        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(),
            exit = shrinkVertically()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, start = 4.dp, end = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${day.condition.label} • UV ${day.uvIndexMax.roundToInt()}",
                    style = MaterialTheme.typography.labelSmall,
                    color = secondaryInk
                )
                Text(
                    text = "Wind ${day.windSpeedMaxKmh.roundToInt()} km/h",
                    style = MaterialTheme.typography.labelSmall,
                    color = secondaryInk
                )
                Text(
                    text = "☀ ${day.sunriseLabel} / ${day.sunsetLabel}",
                    style = MaterialTheme.typography.labelSmall,
                    color = secondaryInk
                )
            }
        }
    }
}

@Composable
private fun MetricGlassTile(
    icon: ImageVector,
    label: String,
    value: String,
    subtitle: String,
    primaryInk: Color,
    secondaryInk: Color,
    modifier: Modifier = Modifier
) {
    LiquidGlassCard(
        modifier = modifier,
        shape = RoundedCornerShape(24.dp),
        contentPadding = 16.dp
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = secondaryInk,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = secondaryInk
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = primaryInk
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = secondaryInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
