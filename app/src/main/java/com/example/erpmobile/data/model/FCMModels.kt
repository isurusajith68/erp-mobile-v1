package com.example.erpmobile.data.model

// FCM Notification Data Models

data class SubscribeRequest(
    val token: String,
    val topic: String
)

data class UnsubscribeRequest(
    val token: String,
    val topic: String
)

data class RegisterTokenRequest(
    val token: String,
    val deviceId: String,
    val platform: String = "android"
)

data class RegisterDeviceRequest(
    val userId: String?,
    val deviceId: String,
    val fcmToken: String,
    val platform: String = "android",
    val deviceModel: String,
    val osVersion: String,
    val appVersion: String
)

data class ApiResponse(
    val success: Boolean,
    val message: String
)