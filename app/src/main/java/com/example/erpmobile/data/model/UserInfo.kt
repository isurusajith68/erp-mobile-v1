package com.example.erpmobile.data.model

data class UserDetailsResponse(
    val success: Boolean,
    val data: UserDetails?,
    val message: String? = null
)

data class UserDetails(
    val first_name: String?,
    val last_name: String?,
    val email: String?,
    val mobile: String?,
    val join_date: String?,
    val property_name: String?,
    val property_id: Int?,
    val department_name: String?,
    val role_name: String?
)
