package com.example.erpmobile.data.model

data class VerifyTokenResponse(
    val success: Boolean,
    val message: String,
    val user: UserInfo,
    val organization_id: Int,
    val organization_name: String
)

data class UserInfo(
    val user_id: Int,
    val username: String
)
