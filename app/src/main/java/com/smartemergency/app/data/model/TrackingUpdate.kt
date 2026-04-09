package com.smartemergency.app.data.model

import com.google.firebase.firestore.ServerTimestamp
import java.util.Date

data class TrackingUpdate(
    val updateId: String = "",
    val locationLat: Double = 0.0,
    val locationLng: Double = 0.0,
    @ServerTimestamp val timestamp: Date? = null
)
