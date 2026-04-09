package com.smartemergency.app.data

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.smartemergency.app.data.model.Alert
import com.smartemergency.app.data.model.RiskEvent
import com.smartemergency.app.data.model.TrackingUpdate
import com.smartemergency.app.data.model.User
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.util.UUID

object FirestoreManager {
    
    private val db = FirebaseFirestore.getInstance()
    private val usersRef = db.collection("users")
    private val alertsRef = db.collection("alerts")
    private val riskEventsRef = db.collection("risk_events")

    /**
     * Create or update a user record.
     */
    suspend fun saveUser(user: User): Result<Unit> {
        return try {
            val userId = user.userId.ifEmpty { UUID.randomUUID().toString() }
            val userToSave = user.copy(userId = userId)
            usersRef.document(userId).set(userToSave).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Fetch user details along with contacts.
     */
    suspend fun getUserWithContacts(userId: String): Result<User?> {
        return try {
            val snapshot = usersRef.document(userId).get().await()
            if (snapshot.exists()) {
                Result.success(snapshot.toObject(User::class.java))
            } else {
                Result.success(null)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Create a new alert and initialize tracking.
     * Returns the created Alert object for tracking.
     */
    suspend fun createAlert(userId: String, type: String, lat: Double, lng: Double): Result<Alert> {
        return try {
            val alertRef = alertsRef.document()
            val alert = Alert(
                alertId = alertRef.id,
                userId = userId,
                type = type,
                locationLat = lat,
                locationLng = lng,
                status = "active"
            )
            alertRef.set(alert).await()
            Result.success(alert)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Update live tracking by adding a document to the 'trackingUpdates' subcollection.
     */
    suspend fun updateLiveTracking(alertId: String, lat: Double, lng: Double): Result<Unit> {
        return try {
            val updateRef = alertsRef.document(alertId).collection("trackingUpdates").document()
            val update = TrackingUpdate(
                updateId = updateRef.id,
                locationLat = lat,
                locationLng = lng
            )
            updateRef.set(update).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Listen to active alerts for a given user in real-time.
     */
    fun listenToActiveAlerts(userId: String): Flow<List<Alert>> = callbackFlow {
        val listener = alertsRef
            .whereEqualTo("userId", userId)
            .whereEqualTo("status", "active")
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    val alerts = snapshot.documents.mapNotNull { it.toObject(Alert::class.java) }
                    trySend(alerts)
                }
            }
        
        awaitClose { listener.remove() }
    }
    
    /**
     * Log a risk event.
     */
    suspend fun logRiskEvent(riskEvent: RiskEvent): Result<Unit> {
        return try {
            val ref = riskEventsRef.document()
            val event = riskEvent.copy(eventId = ref.id)
            ref.set(event).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
