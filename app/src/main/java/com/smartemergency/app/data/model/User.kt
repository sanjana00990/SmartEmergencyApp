package com.smartemergency.app.data.model

data class EmergencyContact(
    val name: String = "",
    val phone: String = ""
)

data class User(
    val userId: String = "",
    val name: String = "",
    val phone: String = "",
    val emergencyContacts: List<EmergencyContact> = emptyList(),
    val isActive: Boolean = true
)
