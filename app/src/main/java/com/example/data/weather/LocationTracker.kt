package com.example.data.weather

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

sealed interface CoordinatesResult {
    data class Success(val latitude: Double, val longitude: Double) : CoordinatesResult
    data object PermissionDenied : CoordinatesResult
    data object Unavailable : CoordinatesResult
}

class LocationTracker(private val context: Context) {

    private val fusedClient by lazy {
        LocationServices.getFusedLocationProviderClient(context.applicationContext)
    }

    fun hasLocationPermission(): Boolean {
        val coarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val fine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return coarse || fine
    }

    suspend fun getCurrentCoordinates(): CoordinatesResult {
        if (!hasLocationPermission()) {
            return CoordinatesResult.PermissionDenied
        }

        val fresh = withTimeoutOrNull(8000L) {
            fetchCurrentLocation()
        }
        if (fresh != null) {
            return CoordinatesResult.Success(fresh.latitude, fresh.longitude)
        }

        val lastKnown = withTimeoutOrNull(3000L) {
            fetchLastLocation()
        }
        return if (lastKnown != null) {
            CoordinatesResult.Success(lastKnown.latitude, lastKnown.longitude)
        } else {
            CoordinatesResult.Unavailable
        }
    }

    @Suppress("MissingPermission")
    private suspend fun fetchCurrentLocation(): Location? = suspendCancellableCoroutine { cont ->
        val tokenSource = CancellationTokenSource()
        cont.invokeOnCancellation { tokenSource.cancel() }
        try {
            fusedClient.getCurrentLocation(
                Priority.PRIORITY_BALANCED_POWER_ACCURACY,
                tokenSource.token
            ).addOnSuccessListener { location ->
                if (cont.isActive) cont.resume(location)
            }.addOnFailureListener {
                if (cont.isActive) cont.resume(null)
            }
        } catch (_: SecurityException) {
            if (cont.isActive) cont.resume(null)
        }
    }

    @Suppress("MissingPermission")
    private suspend fun fetchLastLocation(): Location? = suspendCancellableCoroutine { cont ->
        try {
            fusedClient.lastLocation
                .addOnSuccessListener { location ->
                    if (cont.isActive) cont.resume(location)
                }
                .addOnFailureListener {
                    if (cont.isActive) cont.resume(null)
                }
        } catch (_: SecurityException) {
            if (cont.isActive) cont.resume(null)
        }
    }
}
