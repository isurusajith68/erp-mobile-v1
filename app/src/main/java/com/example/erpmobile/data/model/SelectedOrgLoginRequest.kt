package com.example.erpmobile.data.model

import com.google.gson.annotations.SerializedName

data class SelectedOrgLoginRequest(
    @SerializedName("email") val email: String,
    @SerializedName("password") val password: String,
    @SerializedName("organization_id") val organizationId: Int,
    @SerializedName("schemaname") val schemaname: String
)
