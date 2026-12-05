package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.model.SavedLocation
import com.example.model.ThemeMode
import com.example.model.UserProfile
import com.example.model.WorldCity
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class UserWeatherRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user changed; refusing cross-user read." }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else {
                        null
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureUserProfile(
        displayName: String,
        email: String?,
        defaultUseCelsius: Boolean = true,
        defaultThemeMode: ThemeMode = ThemeMode.SYSTEM
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val snapshot = docRef.get().await()
            if (!snapshot.exists()) {
                val safeName = displayName.trim().take(100).ifBlank { "WeatherTrack User" }
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "email" to email?.trim()?.take(150)?.takeIf { it.isNotBlank() },
                    "useCelsius" to defaultUseCelsius,
                    "themeMode" to defaultThemeMode.name,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updatePreferences(
        useCelsius: Boolean,
        themeMode: ThemeMode
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val snapshot = docRef.get().await()
            if (snapshot.exists()) {
                docRef.update(
                    mapOf(
                        "useCelsius" to useCelsius,
                        "themeMode" to themeMode.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val user = auth.currentUser
                val safeName = user?.displayName?.trim()?.take(100).orEmpty().ifBlank { "WeatherTrack User" }
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "email" to user?.email?.trim()?.take(150)?.takeIf { it.isNotBlank() },
                    "useCelsius" to useCelsius,
                    "themeMode" to themeMode.name,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    fun observeSavedLocations(userId: String): Flow<List<SavedLocation>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user changed; refusing cross-user list." }
        val path = "users/$uid/locations"
        emitAll(
            db.collection("users").document(uid).collection("locations")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SavedLocation::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(
                        compareByDescending<SavedLocation> { it.pinned }
                            .thenBy { it.sortOrder }
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveLocation(city: WorldCity, sortOrder: Long = 0L, pinned: Boolean = false): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/locations/${city.stableId}"
        return try {
            val uid = requireUserId()
            val safeName = city.name.trim().take(100)
            val safeCountry = city.country.trim().take(100)
            require(safeName.isNotEmpty()) { "Location name cannot be empty" }
            require(safeCountry.isNotEmpty()) { "Country name cannot be empty" }
            require(city.latitude in -90.0..90.0) { "Latitude out of bounds" }
            require(city.longitude in -180.0..180.0) { "Longitude out of bounds" }

            val docId = city.stableId
            val docRef = db.collection("users").document(uid).collection("locations").document(docId)
            docPath = docRef.path
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "name" to safeName,
                        "country" to safeCountry,
                        "countryCode" to city.countryCode.trim().take(8),
                        "region" to (city.region.ifBlank { city.continent }).trim().take(100),
                        "latitude" to city.latitude,
                        "longitude" to city.longitude,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val safeOrder = sortOrder.coerceIn(0L, 10000L)
                val payload = mapOf(
                    "userId" to uid,
                    "name" to safeName,
                    "country" to safeCountry,
                    "countryCode" to city.countryCode.trim().take(8).takeIf { it.isNotEmpty() },
                    "region" to (city.region.ifBlank { city.continent }).trim().take(100).takeIf { it.isNotEmpty() },
                    "latitude" to city.latitude,
                    "longitude" to city.longitude,
                    "pinned" to pinned,
                    "sortOrder" to safeOrder,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun togglePinned(locationId: String, currentPinned: Boolean): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/locations/$locationId"
        return try {
            val uid = requireUserId()
            require(locationId.isNotBlank()) { "Location ID must not be blank" }
            val docRef = db.collection("users").document(uid).collection("locations").document(locationId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "pinned" to !currentPinned,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteSavedLocation(locationId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/locations/$locationId"
        return try {
            val uid = requireUserId()
            require(locationId.isNotBlank()) { "Location ID must not be blank" }
            val docRef = db.collection("users").document(uid).collection("locations").document(locationId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
