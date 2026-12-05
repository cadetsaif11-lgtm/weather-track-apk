package com.example.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.GlobalCountriesDirectory
import com.example.model.SavedLocation
import com.example.model.WorldCity
import com.example.model.countryCodeToFlagEmoji
import com.example.ui.components.formatTemp
import com.example.ui.theme.LiquidGlassCard
import com.example.ui.theme.LiquidGlassPill
import com.example.ui.theme.LocalIsDarkTheme
import com.example.viewmodel.UiState

@Composable
fun LocationsScreen(
    searchQuery: String,
    searchResults: List<WorldCity>,
    isSearching: Boolean,
    selectedContinent: String,
    savedLocationsState: UiState<List<SavedLocation>>,
    savedLocationTemps: Map<String, Double>,
    useCelsius: Boolean,
    onSearchQueryChange: (String) -> Unit,
    onSelectContinent: (String) -> Unit,
    onUseLocalGps: () -> Unit,
    onSelectCity: (WorldCity) -> Unit,
    onSaveCity: (WorldCity) -> Unit,
    onTogglePin: (SavedLocation) -> Unit,
    onDeleteLocation: (SavedLocation) -> Unit,
    bottomContentPadding: PaddingValues = PaddingValues(bottom = 110.dp)
) {
    val isDark = LocalIsDarkTheme.current
    val primaryInk = if (isDark) Color.White else Color(0xFF0F172A)
    val secondaryInk = if (isDark) Color.White.copy(alpha = 0.76f) else Color(0xFF334155)

    val savedList = (savedLocationsState as? UiState.Success)?.data.orEmpty()
    val savedIds = remember(savedList) { savedList.map { it.id }.toSet() }

    val filteredDirectory = remember(selectedContinent) {
        if (selectedContinent == "All") {
            GlobalCountriesDirectory.allCountries
        } else {
            GlobalCountriesDirectory.allCountries.filter { it.continent == selectedContinent }
        }
    }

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
                top = 14.dp,
                bottom = bottomContentPadding.calculateBottomPadding()
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "World Locations",
                        style = MaterialTheme.typography.headlineLarge,
                        color = primaryInk
                    )
                    Text(
                        text = "Search any city or explore weather across ${GlobalCountriesDirectory.allCountries.size} global hubs in all countries.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = secondaryInk
                    )
                }
            }

            // Global Search Bar inside Liquid Glass surface
            item {
                LiquidGlassCard(
                    shape = RoundedCornerShape(22.dp),
                    contentPadding = 4.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = onSearchQueryChange,
                        placeholder = {
                            Text(
                                text = "Search city, region, or country...",
                                color = secondaryInk
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = "Search",
                                tint = primaryInk
                            )
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { onSearchQueryChange("") }) {
                                    Icon(
                                        imageVector = Icons.Rounded.Clear,
                                        contentDescription = "Clear search",
                                        tint = primaryInk
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color.Transparent,
                            unfocusedBorderColor = Color.Transparent,
                            focusedTextColor = primaryInk,
                            unfocusedTextColor = primaryInk,
                            cursorColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("global_search_input")
                    )
                }
            }

            // Use Local GPS Card
            item {
                LiquidGlassCard(
                    onClick = onUseLocalGps,
                    shape = RoundedCornerShape(22.dp),
                    contentPadding = 16.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("use_local_gps_card")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MyLocation,
                            contentDescription = "Local GPS",
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Local GPS Location",
                                style = MaterialTheme.typography.titleMedium,
                                color = primaryInk
                            )
                            Text(
                                text = "Detect weather right where you are",
                                style = MaterialTheme.typography.bodyMedium,
                                color = secondaryInk
                            )
                        }
                    }
                }
            }

            // Live Global Geocoding Search Results
            if (searchQuery.isNotBlank()) {
                item {
                    Text(
                        text = "SEARCH RESULTS",
                        style = MaterialTheme.typography.labelSmall,
                        color = secondaryInk,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }

                if (isSearching) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 20.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = primaryInk)
                        }
                    }
                } else if (searchResults.isEmpty()) {
                    item {
                        LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "No cities or countries matched \"$searchQuery\".",
                                style = MaterialTheme.typography.bodyMedium,
                                color = secondaryInk
                            )
                        }
                    }
                } else {
                    items(searchResults, key = { "search_${it.stableId}_${it.name}" }) { city ->
                        WorldCityRowCard(
                            city = city,
                            isSaved = savedIds.contains(city.stableId),
                            primaryInk = primaryInk,
                            secondaryInk = secondaryInk,
                            onSelect = { onSelectCity(city) },
                            onSave = { onSaveCity(city) }
                        )
                    }
                }
            } else {
                // Saved Cloud Watchlist
                if (savedList.isNotEmpty()) {
                    item {
                        Text(
                            text = "SAVED WATCHLIST (${savedList.size})",
                            style = MaterialTheme.typography.labelSmall,
                            color = secondaryInk,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                    items(savedList, key = { "saved_${it.id}" }) { saved ->
                        SavedLocationCard(
                            location = saved,
                            temperatureC = savedLocationTemps[saved.id],
                            useCelsius = useCelsius,
                            primaryInk = primaryInk,
                            secondaryInk = secondaryInk,
                            onSelect = { onSelectCity(saved.toWorldCity()) },
                            onTogglePin = { onTogglePin(saved) },
                            onDelete = { onDeleteLocation(saved) }
                        )
                    }
                }

                // All Countries Directory with Continent Filter Pills
                item {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(top = 6.dp)
                    ) {
                        Text(
                            text = "ALL COUNTRIES DIRECTORY",
                            style = MaterialTheme.typography.labelSmall,
                            color = secondaryInk
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            GlobalCountriesDirectory.continents.forEach { continent ->
                                LiquidGlassPill(
                                    selected = selectedContinent == continent,
                                    onClick = { onSelectContinent(continent) },
                                    modifier = Modifier.testTag("continent_pill_${continent.lowercase()}")
                                ) {
                                    Text(
                                        text = continent,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = primaryInk,
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                items(
                    filteredDirectory,
                    key = { "dir_${it.stableId}_${it.name}" }
                ) { city ->
                    WorldCityRowCard(
                        city = city,
                        isSaved = savedIds.contains(city.stableId),
                        primaryInk = primaryInk,
                        secondaryInk = secondaryInk,
                        onSelect = { onSelectCity(city) },
                        onSave = { onSaveCity(city) }
                    )
                }
            }
        }
    }
}

@Composable
private fun SavedLocationCard(
    location: SavedLocation,
    temperatureC: Double?,
    useCelsius: Boolean,
    primaryInk: Color,
    secondaryInk: Color,
    onSelect: () -> Unit,
    onTogglePin: () -> Unit,
    onDelete: () -> Unit
) {
    val flag = if (location.countryCode.isNotBlank()) {
        countryCodeToFlagEmoji(location.countryCode)
    } else "🌍"

    LiquidGlassCard(
        onClick = onSelect,
        shape = RoundedCornerShape(22.dp),
        contentPadding = 14.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("saved_location_${location.id}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = flag,
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.padding(end = 12.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = location.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = primaryInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = location.country,
                    style = MaterialTheme.typography.bodyMedium,
                    color = secondaryInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (temperatureC != null) {
                Text(
                    text = formatTemp(temperatureC, useCelsius),
                    style = MaterialTheme.typography.headlineMedium,
                    color = primaryInk,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )
            }
            IconButton(
                onClick = onTogglePin,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(
                    imageVector = if (location.pinned) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                    contentDescription = "Pin location",
                    tint = if (location.pinned) Color(0xFFFBBF24) else secondaryInk
                )
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Remove location",
                    tint = secondaryInk
                )
            }
        }
    }
}

@Composable
private fun WorldCityRowCard(
    city: WorldCity,
    isSaved: Boolean,
    primaryInk: Color,
    secondaryInk: Color,
    onSelect: () -> Unit,
    onSave: () -> Unit
) {
    LiquidGlassCard(
        onClick = onSelect,
        shape = RoundedCornerShape(20.dp),
        contentPadding = 14.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = city.flagEmoji,
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.padding(end = 12.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = city.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = primaryInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val subtitle = buildString {
                    append(city.country)
                    if (city.continent.isNotBlank()) {
                        append(" • ")
                        append(city.continent)
                    }
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = secondaryInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = onSave,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(
                    imageVector = if (isSaved) Icons.Rounded.Check else Icons.Rounded.Add,
                    contentDescription = if (isSaved) "Saved" else "Save city",
                    tint = if (isSaved) MaterialTheme.colorScheme.primary else primaryInk
                )
            }
        }
    }
}
