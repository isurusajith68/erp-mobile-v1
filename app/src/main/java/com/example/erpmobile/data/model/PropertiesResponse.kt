package com.example.erpmobile.data.model

data class PropertiesResponse(
    val success: Boolean,
    val data: List<Property>
)

data class Property(
    val id: Int,
    val name: String,
    val city: String?,
    val totalrooms: String,
    val todaycheckins: String,
    val todaycheckouts: String,
    val bookedroom: String
)
