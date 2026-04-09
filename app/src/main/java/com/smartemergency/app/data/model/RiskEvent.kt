package com.smartemergency.app.data.model

import com.google.firebase.firestore.ServerTimestamp
import java.util.Date

data class RiskEvent(
    val eventId: String = "",
    val userId: String = "",
    val reason: String = "",
    val riskLevel: String = "low", // "low", "medium", "high"
    @ServerTimestamp val timestamp: Date? = null
)
