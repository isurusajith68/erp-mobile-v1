package com.example.erpmobile.data.model

data class PropertyChangeResponse(
    val success: Boolean,
    val data: PropertyChangeData
)

data class PropertyChangeData(
    val id: Int,
    val employee_id: Int
)
