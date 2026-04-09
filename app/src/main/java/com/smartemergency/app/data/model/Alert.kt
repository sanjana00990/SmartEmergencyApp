package com.smartemergency.app.data.model

import com.google.firebase.firestore.ServerTimestamp
import java.util.Date

data class Alert(
    val alertId: String = "",
    val userId: String = "",
    val type: String = "manual", // "manual" or "auto"
    val locationLat: Double = 0.0,
    val locationLng: Double = 0.0,
    @ServerTimestamp val timestamp: Date? = null,
    val status: String = "active" // "active", "resolved"
)
