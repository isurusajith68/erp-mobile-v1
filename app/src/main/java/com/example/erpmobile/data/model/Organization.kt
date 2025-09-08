package com.example.erpmobile.data.model

import com.google.gson.annotations.SerializedName

data class Organization(
    @SerializedName("id") val id: Int,
    @SerializedName("organization_id") val organizationId: Int,
    @SerializedName("label") val label: String,
    @SerializedName("email") val email: String,
    @SerializedName("organization_name") val organizationName: String,
    @SerializedName("schemaname") val schemaname: String
)
