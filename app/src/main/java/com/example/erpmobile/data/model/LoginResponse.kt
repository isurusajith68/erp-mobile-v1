package com.example.erpmobile.data.model

import com.google.gson.annotations.SerializedName

data class LoginResponse(
    @SerializedName("success") val success: Boolean,
    @SerializedName("message") val message: String?,
    @SerializedName("user") val user: User?,
    @SerializedName("organization") val organization: Organization?,
    @SerializedName("organizations") val organizations: List<Organization>?,
    @SerializedName("token") val token: String?
)
