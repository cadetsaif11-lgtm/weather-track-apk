package com.example.ui

import android.Manifest
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.data.firebase.UserWeatherRepository
import com.example.data.firebase.authStateFlow
import com.example.data.firebase.signOut
import com.example.data.local.LocalAppPreferences
import com.example.data.local.PreferencesStore
import com.example.data.weather.LocationTracker
import com.example.data.weather.WeatherRepository
import com.example.model.ThemeMode
import com.example.model.WeatherCondition
import com.example.ui.animations.InteractiveWeatherBackdrop
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.LocationsScreen
import com.example.ui.screens.ProfileCreditsScreen
import com.example.ui.screens.WeatherHomeScreen
import com.example.ui.theme.LiquidGlassCard
import com.example.ui.theme.LiquidGlassPill
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.WeatherTrackTheme
import com.example.viewmodel.UiState
import com.example.viewmodel.WeatherViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private enum class WeatherTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    FORECAST("Forecast", Icons.Rounded.WbSunny, Icons.Outlined.WbSunny, "nav_forecast_tab"),
    COUNTRIES("Countries", Icons.Rounded.Public, Icons.Outlined.Public, "nav_countries_tab"),
    CREDITS("Credits", Icons.Rounded.Info, Icons.Outlined.Info, "nav_credits_tab")
}

@Composable
fun WeatherTrackApp() {
    val context = LocalContext.current
    val preferencesStore = remember(context) { PreferencesStore(context.applicationContext) }
    val localPrefs by preferencesStore.preferencesFlow.collectAsStateWithLifecycle(
        initialValue = LocalAppPreferences()
    )

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val activeUser = currentUser
    WeatherTrackTheme(themeMode = localPrefs.themeMode) {
        if (activeUser == null) {
            AuthScreen(
                onAuthSuccess = {
                    currentUser = Firebase.auth.currentUser
                }
            )
        } else {
            key(activeUser.uid) {
                WeatherTrackAuthenticatedShell(
                    user = activeUser,
                    localPrefs = localPrefs,
                    preferencesStore = preferencesStore
                )
            }
        }
    }
}

@Composable
private fun WeatherTrackAuthenticatedShell(
    user: FirebaseUser,
    localPrefs: LocalAppPreferences,
    preferencesStore: PreferencesStore
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: WeatherViewModel = viewModel(
        key = user.uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                WeatherViewModel(
                    userRepo = UserWeatherRepository(db),
                    weatherRepo = WeatherRepository(app),
                    locationTracker = LocationTracker(app),
                    preferencesStore = preferencesStore,
                    currentUserId = user.uid,
                    userDisplayName = user.displayName ?: "WeatherTrack User",
                    userEmail = user.email
                )
            }
        }
    )

    val weatherState by viewModel.weatherState.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()
    val needsLocationPermission by viewModel.needsLocationPermission.collectAsStateWithLifecycle()
    val previewCondition by viewModel.previewCondition.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val searchResults by viewModel.searchResults.collectAsStateWithLifecycle()
    val isSearching by viewModel.isSearching.collectAsStateWithLifecycle()
    val selectedContinent by viewModel.selectedContinent.collectAsStateWithLifecycle()
    val savedLocationsState by viewModel.savedLocationsState.collectAsStateWithLifecycle()
    val savedLocationTemps by viewModel.savedLocationTemps.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(viewModel) {
        viewModel.actionMessages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.onLocationPermissionResult(granted)
    }

    // Request coarse location once on entry if not yet granted, after first frame settles
    var askedOnce by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(needsLocationPermission) {
        if (needsLocationPermission && !askedOnce) {
            askedOnce = true
            kotlinx.coroutines.delay(500L)
            locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
        }
    }

    var activeTab by rememberSaveable { mutableStateOf(WeatherTab.FORECAST) }
    BackHandler(enabled = activeTab != WeatherTab.FORECAST) {
        activeTab = WeatherTab.FORECAST
    }

    val bundle = (weatherState as? UiState.Success)?.data
    val skyCondition = previewCondition ?: bundle?.current?.condition ?: WeatherCondition.CLEAR_SKY
    val isSkyDay = bundle?.current?.isDay ?: !LocalIsDarkTheme.current

    val savedList = (savedLocationsState as? UiState.Success)?.data.orEmpty()
    val isCurrentSaved = bundle != null && savedList.any { it.id == bundle.locationId }

    Box(modifier = Modifier.fillMaxSize()) {
        // Full-bleed interactive animated sky canvas behind all screens
        InteractiveWeatherBackdrop(
            condition = skyCondition,
            isDay = isSkyDay,
            interactive = activeTab == WeatherTab.FORECAST
        )

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 720.dp
            val contentPadding = if (useRail) {
                PaddingValues(bottom = 28.dp)
            } else {
                PaddingValues(bottom = 110.dp)
            }

            Row(modifier = Modifier.fillMaxSize()) {
                if (useRail) {
                    LiquidGlassSideRail(
                        activeTab = activeTab,
                        onSelectTab = { activeTab = it }
                    )
                }

                Box(modifier = Modifier.weight(1f)) {
                    Crossfade(
                        targetState = activeTab,
                        label = "tab_crossfade"
                    ) { tab ->
                        when (tab) {
                            WeatherTab.FORECAST -> WeatherHomeScreen(
                                weatherState = weatherState,
                                useCelsius = localPrefs.useCelsius,
                                isRefreshing = isRefreshing,
                                needsLocationPermission = needsLocationPermission,
                                previewCondition = previewCondition,
                                isCurrentSaved = isCurrentSaved,
                                onRequestLocationPermission = {
                                    locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                                },
                                onRefresh = { viewModel.refreshActiveWeather() },
                                onToggleUnit = {
                                    viewModel.updateUnitPreference(!localPrefs.useCelsius, localPrefs.themeMode)
                                },
                                onOpenLocations = { activeTab = WeatherTab.COUNTRIES },
                                onSaveCurrentCity = { city -> viewModel.saveCurrentOrCityLocation(city) },
                                onSelectPreviewCondition = { viewModel.setPreviewCondition(it) },
                                bottomContentPadding = contentPadding
                            )

                            WeatherTab.COUNTRIES -> LocationsScreen(
                                searchQuery = searchQuery,
                                searchResults = searchResults,
                                isSearching = isSearching,
                                selectedContinent = selectedContinent,
                                savedLocationsState = savedLocationsState,
                                savedLocationTemps = savedLocationTemps,
                                useCelsius = localPrefs.useCelsius,
                                onSearchQueryChange = { viewModel.updateSearchQuery(it) },
                                onSelectContinent = { viewModel.selectContinent(it) },
                                onUseLocalGps = {
                                    if (needsLocationPermission) {
                                        locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                                    } else {
                                        viewModel.loadLocalGpsWeather()
                                    }
                                    activeTab = WeatherTab.FORECAST
                                },
                                onSelectCity = { city ->
                                    viewModel.selectCity(city)
                                    activeTab = WeatherTab.FORECAST
                                },
                                onSaveCity = { city -> viewModel.saveCurrentOrCityLocation(city) },
                                onTogglePin = { loc -> viewModel.toggleLocationPinned(loc) },
                                onDeleteLocation = { loc -> viewModel.deleteSavedLocation(loc) },
                                bottomContentPadding = contentPadding
                            )

                            WeatherTab.CREDITS -> ProfileCreditsScreen(
                                displayName = user.displayName ?: "WeatherTrack User",
                                email = user.email,
                                themeMode = localPrefs.themeMode,
                                useCelsius = localPrefs.useCelsius,
                                onSelectThemeMode = { mode ->
                                    viewModel.updateThemePreference(mode, localPrefs.useCelsius)
                                },
                                onSelectUnit = { useC ->
                                    viewModel.updateUnitPreference(useC, localPrefs.themeMode)
                                },
                                onSignOut = {
                                    signOut(credentialManager = credentialManager, scope = scope)
                                },
                                bottomContentPadding = contentPadding
                            )
                        }
                    }

                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(
                                bottom = if (useRail) 20.dp else 96.dp,
                                start = 16.dp,
                                end = 16.dp
                            )
                    )
                }
            }

            if (!useRail) {
                LiquidGlassBottomBar(
                    activeTab = activeTab,
                    onSelectTab = { activeTab = it },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(horizontal = 24.dp, vertical = 14.dp)
                )
            }
        }
    }
}

@Composable
private fun LiquidGlassBottomBar(
    activeTab: WeatherTab,
    onSelectTab: (WeatherTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    val primaryInk = if (isDark) Color.White else Color(0xFF0F172A)
    val inactiveInk = primaryInk.copy(alpha = 0.62f)

    LiquidGlassCard(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(34.dp),
        contentPadding = 6.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            WeatherTab.entries.forEach { tab ->
                val selected = activeTab == tab
                LiquidGlassPill(
                    selected = selected,
                    onClick = { onSelectTab(tab) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag(tab.testTag)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .padding(horizontal = 10.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                            contentDescription = tab.label,
                            tint = if (selected) primaryInk else inactiveInk,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) primaryInk else inactiveInk,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LiquidGlassSideRail(
    activeTab: WeatherTab,
    onSelectTab: (WeatherTab) -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val primaryInk = if (isDark) Color.White else Color(0xFF0F172A)
    val inactiveInk = primaryInk.copy(alpha = 0.62f)

    LiquidGlassCard(
        modifier = Modifier
            .fillMaxHeight()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(14.dp)
            .width(116.dp),
        shape = RoundedCornerShape(28.dp),
        contentPadding = 10.dp
    ) {
        Column(
            modifier = Modifier.fillMaxHeight(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            WeatherTab.entries.forEach { tab ->
                val selected = activeTab == tab
                LiquidGlassPill(
                    selected = selected,
                    onClick = { onSelectTab(tab) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp)
                        .testTag(tab.testTag)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .padding(vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                            contentDescription = tab.label,
                            tint = if (selected) primaryInk else inactiveInk
                        )
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) primaryInk else inactiveInk
                        )
                    }
                }
            }
        }
    }
}
