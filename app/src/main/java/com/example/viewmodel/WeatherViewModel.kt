package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.UserWeatherRepository
import com.example.data.local.PreferencesStore
import com.example.data.weather.CoordinatesResult
import com.example.data.weather.LocationTracker
import com.example.data.weather.WeatherRepository
import com.example.model.GlobalCountriesDirectory
import com.example.model.SavedLocation
import com.example.model.ThemeMode
import com.example.model.UserProfile
import com.example.model.WeatherBundle
import com.example.model.WeatherCondition
import com.example.model.WorldCity
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

class WeatherViewModel(
    private val userRepo: UserWeatherRepository,
    private val weatherRepo: WeatherRepository,
    private val locationTracker: LocationTracker,
    private val preferencesStore: PreferencesStore,
    private val currentUserId: String,
    private val userDisplayName: String,
    private val userEmail: String?
) : ViewModel() {

    private val _weatherState = MutableStateFlow<UiState<WeatherBundle>>(UiState.Loading)
    val weatherState: StateFlow<UiState<WeatherBundle>> = _weatherState.asStateFlow()

    private val _needsLocationPermission = MutableStateFlow(!locationTracker.hasLocationPermission())
    val needsLocationPermission: StateFlow<Boolean> = _needsLocationPermission.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private val _previewCondition = MutableStateFlow<WeatherCondition?>(null)
    val previewCondition: StateFlow<WeatherCondition?> = _previewCondition.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _searchResults = MutableStateFlow<List<WorldCity>>(emptyList())
    val searchResults: StateFlow<List<WorldCity>> = _searchResults.asStateFlow()

    private val _isSearching = MutableStateFlow(false)
    val isSearching: StateFlow<Boolean> = _isSearching.asStateFlow()

    private val _selectedContinent = MutableStateFlow("All")
    val selectedContinent: StateFlow<String> = _selectedContinent.asStateFlow()

    private val _savedLocationTemps = MutableStateFlow<Map<String, Double>>(emptyMap())
    val savedLocationTemps: StateFlow<Map<String, Double>> = _savedLocationTemps.asStateFlow()

    private val _actionMessages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val actionMessages: SharedFlow<String> = _actionMessages.asSharedFlow()

    val savedLocationsState: StateFlow<UiState<List<SavedLocation>>> =
        userRepo.observeSavedLocations(currentUserId)
            .map<List<SavedLocation>, UiState<List<SavedLocation>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing saved locations", rootError)
                emit(UiState.Error(rootError.message ?: "Failed to load saved locations"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    val userProfileState: StateFlow<UserProfile?> =
        userRepo.observeUserProfile(currentUserId)
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                Log.w(TAG, "Error observing profile", firestoreError ?: error)
                emit(null)
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = null
            )

    private var activeCity: WorldCity? = null
    private var activeIsGps: Boolean = true
    private var searchJob: Job? = null
    private var savedTempsLoaded = false

    init {
        viewModelScope.launch {
            userRepo.ensureUserProfile(
                displayName = userDisplayName,
                email = userEmail
            )
        }

        // Sync remote Firestore preferences down to DataStore so theme updates immediately
        userProfileState
            .onEach { profile ->
                if (profile != null) {
                    preferencesStore.setUseCelsius(profile.useCelsius)
                    preferencesStore.setThemeMode(ThemeMode.fromRaw(profile.themeMode))
                }
            }
            .launchIn(viewModelScope)

        // Fetch mini temperatures whenever saved locations change
        savedLocationsState
            .onEach { state ->
                if (state is UiState.Success && state.data.isNotEmpty()) {
                    refreshSavedCityTemperatures(state.data)
                }
            }
            .launchIn(viewModelScope)

        loadInitialWeather()
    }

    private fun loadInitialWeather() {
        viewModelScope.launch {
            _weatherState.value = UiState.Loading
            if (locationTracker.hasLocationPermission()) {
                _needsLocationPermission.value = false
                when (val coords = locationTracker.getCurrentCoordinates()) {
                    is CoordinatesResult.Success -> {
                        activeIsGps = true
                        activeCity = null
                        val result = weatherRepo.fetchWeatherForCoordinates(
                            latitude = coords.latitude,
                            longitude = coords.longitude,
                            isCurrentGps = true
                        )
                        handleWeatherResult(result)
                        return@launch
                    }
                    else -> Unit
                }
            }
            // Fallback to a clean global city if GPS is unavailable or not yet granted
            val fallbackCity = GlobalCountriesDirectory.allCountries.firstOrNull { it.name == "London" }
                ?: GlobalCountriesDirectory.allCountries.first()
            activeIsGps = false
            activeCity = fallbackCity
            handleWeatherResult(weatherRepo.fetchWeatherForCity(fallbackCity, isCurrentGps = false))
        }
    }

    fun onLocationPermissionResult(granted: Boolean) {
        _needsLocationPermission.value = !granted
        if (granted) {
            loadLocalGpsWeather()
        }
    }

    fun loadLocalGpsWeather() {
        viewModelScope.launch {
            _isRefreshing.value = true
            if (_weatherState.value !is UiState.Success) {
                _weatherState.value = UiState.Loading
            }
            when (val coords = locationTracker.getCurrentCoordinates()) {
                is CoordinatesResult.Success -> {
                    _needsLocationPermission.value = false
                    activeIsGps = true
                    activeCity = null
                    _previewCondition.value = null
                    val result = weatherRepo.fetchWeatherForCoordinates(
                        latitude = coords.latitude,
                        longitude = coords.longitude,
                        isCurrentGps = true
                    )
                    handleWeatherResult(result)
                }
                is CoordinatesResult.PermissionDenied -> {
                    _needsLocationPermission.value = true
                    _actionMessages.tryEmit("Location permission is needed to detect local weather.")
                }
                is CoordinatesResult.Unavailable -> {
                    _actionMessages.tryEmit("Unable to acquire GPS fix right now. Try selecting a city.")
                }
            }
            _isRefreshing.value = false
        }
    }

    fun selectCity(city: WorldCity) {
        viewModelScope.launch {
            activeIsGps = false
            activeCity = city
            _previewCondition.value = null
            _weatherState.value = UiState.Loading
            val result = weatherRepo.fetchWeatherForCity(city, isCurrentGps = false)
            handleWeatherResult(result)
        }
    }

    fun refreshActiveWeather() {
        viewModelScope.launch {
            _isRefreshing.value = true
            val result = if (activeIsGps && locationTracker.hasLocationPermission()) {
                when (val coords = locationTracker.getCurrentCoordinates()) {
                    is CoordinatesResult.Success -> weatherRepo.fetchWeatherForCoordinates(
                        latitude = coords.latitude,
                        longitude = coords.longitude,
                        isCurrentGps = true
                    )
                    else -> {
                        val city = activeCity ?: GlobalCountriesDirectory.allCountries.first()
                        weatherRepo.fetchWeatherForCity(city, isCurrentGps = false)
                    }
                }
            } else {
                val city = activeCity ?: GlobalCountriesDirectory.allCountries.first()
                weatherRepo.fetchWeatherForCity(city, isCurrentGps = false)
            }
            handleWeatherResult(result)
            _isRefreshing.value = false
        }
    }

    private fun handleWeatherResult(result: Result<WeatherBundle>) {
        result.onSuccess { bundle ->
            _weatherState.value = UiState.Success(bundle)
        }.onFailure { error ->
            _weatherState.value = UiState.Error(
                error.localizedMessage ?: "Could not load weather data. Check your connection."
            )
        }
    }

    fun setPreviewCondition(condition: WeatherCondition?) {
        _previewCondition.value = condition
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
        searchJob?.cancel()
        if (query.isBlank()) {
            _searchResults.value = emptyList()
            _isSearching.value = false
            return
        }
        searchJob = viewModelScope.launch {
            _isSearching.value = true
            delay(280L)
            weatherRepo.searchGlobalCities(query)
                .onSuccess { results -> _searchResults.value = results }
                .onFailure {
                    _searchResults.value = emptyList()
                }
            _isSearching.value = false
        }
    }

    fun selectContinent(continent: String) {
        _selectedContinent.value = continent
    }

    fun saveCurrentOrCityLocation(city: WorldCity) {
        viewModelScope.launch {
            val currentList = (savedLocationsState.value as? UiState.Success)?.data.orEmpty()
            val nextOrder = (currentList.maxOfOrNull { it.sortOrder } ?: -1L) + 1L
            val result = userRepo.saveLocation(city = city, sortOrder = nextOrder, pinned = false)
            result.onSuccess {
                _actionMessages.tryEmit("Saved ${city.name}, ${city.country}")
            }.onFailure { err ->
                _actionMessages.tryEmit(err.localizedMessage ?: "Failed to save location")
            }
        }
    }

    fun toggleLocationPinned(location: SavedLocation) {
        viewModelScope.launch {
            userRepo.togglePinned(location.id, location.pinned)
                .onFailure { err ->
                    _actionMessages.tryEmit(err.localizedMessage ?: "Failed to update favorite")
                }
        }
    }

    fun deleteSavedLocation(location: SavedLocation) {
        viewModelScope.launch {
            userRepo.deleteSavedLocation(location.id)
                .onSuccess {
                    _actionMessages.tryEmit("Removed ${location.name}")
                }
                .onFailure { err ->
                    _actionMessages.tryEmit(err.localizedMessage ?: "Failed to remove location")
                }
        }
    }

    fun updateUnitPreference(useCelsius: Boolean, currentTheme: ThemeMode) {
        viewModelScope.launch {
            preferencesStore.setUseCelsius(useCelsius)
            userRepo.updatePreferences(useCelsius = useCelsius, themeMode = currentTheme)
                .onFailure { err ->
                    _actionMessages.tryEmit(err.localizedMessage ?: "Failed to sync unit preference")
                }
        }
    }

    fun updateThemePreference(themeMode: ThemeMode, currentUseCelsius: Boolean) {
        viewModelScope.launch {
            preferencesStore.setThemeMode(themeMode)
            userRepo.updatePreferences(useCelsius = currentUseCelsius, themeMode = themeMode)
                .onFailure { err ->
                    _actionMessages.tryEmit(err.localizedMessage ?: "Failed to sync theme preference")
                }
        }
    }

    private fun refreshSavedCityTemperatures(locations: List<SavedLocation>) {
        if (savedTempsLoaded && locations.all { _savedLocationTemps.value.containsKey(it.id) }) return
        savedTempsLoaded = true
        viewModelScope.launch {
            val updated = _savedLocationTemps.value.toMutableMap()
            locations.take(15).forEach { loc ->
                if (!updated.containsKey(loc.id)) {
                    val temp = weatherRepo.fetchCurrentTemperatureOnly(loc.latitude, loc.longitude)
                    if (temp != null) {
                        updated[loc.id] = temp
                        _savedLocationTemps.value = updated.toMap()
                    }
                }
            }
        }
    }

    private companion object {
        const val TAG = "WeatherVM"
    }
}
