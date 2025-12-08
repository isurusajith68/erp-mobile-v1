
package com.example.erpmobile.service

import android.content.Context
import android.os.Build
import android.util.Log
import com.example.erpmobile.data.model.SubscribeRequest
import com.example.erpmobile.data.model.RegisterDeviceRequest
import com.example.erpmobile.data.model.UnsubscribeRequest
import com.example.erpmobile.data.network.RetrofitClient
import com.example.erpmobile.utils.SharedPrefHelper
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class FCMTokenManager(private val context: Context) {

    private val prefs = context.getSharedPreferences("fcm_prefs", Context.MODE_PRIVATE)

    fun initialize() {
        FirebaseMessaging.getInstance().token.addOnCompleteListener { task ->
            if (!task.isSuccessful) {
                Log.w(TAG, "Fetching FCM registration token failed", task.exception)
                return@addOnCompleteListener
            }

            val token = task.result
            Log.d(TAG, "FCM Token: $token")

            registerTokenWithBackend(token)
        }
    }

    fun subscribeToTopic(topic: String) {
        FirebaseMessaging.getInstance().subscribeToTopic(topic)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    Log.d(TAG, "Subscribed to topic: $topic")
                    registerTopicSubscription(topic)
                } else {
                    Log.e(TAG, "Failed to subscribe to topic: $topic", task.exception)
                }
            }
    }

    fun unsubscribeFromTopic(topic: String) {
        FirebaseMessaging.getInstance().unsubscribeFromTopic(topic)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    Log.d(TAG, "Unsubscribed from topic: $topic")
                    unregisterTopicSubscription(topic)
                } else {
                    Log.e(TAG, "Failed to unsubscribe from topic: $topic", task.exception)
                }
            }
    }

    private fun registerTokenWithBackend(token: String) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val deviceId = getDeviceId()
                val userId = getCurrentUserId()

                val response = RetrofitClient.apiService.registerDevice(
                    RegisterDeviceRequest(
                        userId = userId,
                        deviceId = deviceId,
                        fcmToken = token,
                        platform = "android",
                        deviceModel = getDeviceModel(),
                        osVersion = getOsVersion(),
                        appVersion = getAppVersion()
                    )
                )

                if (response.isSuccessful) {
                    Log.d(TAG, "Token registered successfully")
                    saveToken(token)
                } else {
                    Log.w(TAG, "Failed to register device token (backend may not be ready): ${response.errorBody()?.string()}")
                }

                // Register device for general notifications
                val subscribeResponse = RetrofitClient.apiService.subscribeToTopic(
                    SubscribeRequest(token = token, topic = "general")
                )

                if (subscribeResponse.isSuccessful) {
                    Log.d(TAG, "Subscribed to general notifications")
                } else {
                    Log.w(TAG, "Failed to subscribe to general notifications (backend may not be ready): ${subscribeResponse.errorBody()?.string()}")
                }

                // Register for user-specific notifications
                if (userId != null) {
                    val userSubscribeResponse = RetrofitClient.apiService.subscribeToTopic(
                        SubscribeRequest(token = token, topic = "user_$userId")
                    )

                    if (userSubscribeResponse.isSuccessful) {
                        Log.d(TAG, "Subscribed to user-specific notifications: $userId")
                    } else {
                        Log.w(TAG, "Failed to subscribe to user-specific notifications (backend may not be ready): ${userSubscribeResponse.errorBody()?.string()}")
                    }
                }

            } catch (e: Exception) {
                Log.w(TAG, "Backend registration failed (backend may not be ready)", e)
            }
        }
    }

    private fun registerTopicSubscription(topic: String) {
        val token = getSavedToken() ?: return

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val response = RetrofitClient.apiService.subscribeToTopic(
                    SubscribeRequest(token = token, topic = topic)
                )

                if (response.isSuccessful) {
                    Log.d(TAG, "Topic subscription registered: $topic")
                } else {
                    Log.w(TAG, "Failed to register topic subscription (backend may not be ready): ${response.errorBody()?.string()}")
                }
            } catch (e: Exception) {
                Log.w(TAG, "Topic subscription failed (backend may not be ready)", e)
            }
        }
    }

    private fun unregisterTopicSubscription(topic: String) {
        val token = getSavedToken() ?: return

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val response = RetrofitClient.apiService.unsubscribeFromTopic(
                    com.example.erpmobile.data.model.UnsubscribeRequest(token = token, topic = topic)
                )

                if (response.isSuccessful) {
                    Log.d(TAG, "Topic unsubscription registered: $topic")
                } else {
                    Log.w(TAG, "Failed to register topic unsubscription (backend may not be ready): ${response.errorBody()?.string()}")
                }
            } catch (e: Exception) {
                Log.w(TAG, "Topic unsubscription failed (backend may not be ready)", e)
            }
        }
    }

    private fun saveToken(token: String) {
        prefs.edit().putString("fcm_token", token).apply()
    }

    fun getSavedToken(): String? {
        return prefs.getString("fcm_token", null)
    }

    private fun getCurrentUserId(): String? {
        val userId = SharedPrefHelper.getUserId(context)
        return if (userId != -1) userId.toString() else null
    }

    private fun getDeviceId(): String {
        // Generate a unique device ID using Android ID
        return android.provider.Settings.Secure.getString(
            context.contentResolver,
            android.provider.Settings.Secure.ANDROID_ID
        ) ?: "unknown_device_${System.currentTimeMillis()}"
    }

    private fun getDeviceModel(): String {
        return "${Build.MANUFACTURER} ${Build.MODEL}"
    }

    private fun getOsVersion(): String {
        return "Android ${Build.VERSION.RELEASE}"
    }

    private fun getAppVersion(): String {
        return try {
            val packageInfo = context.packageManager.getPackageInfo(context.packageName, 0)
            val versionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                packageInfo.longVersionCode.toString()
            } else {
                @Suppress("DEPRECATION")
                packageInfo.versionCode.toString()
            }
            "${packageInfo.versionName} ($versionCode)"
        } catch (e: Exception) {
            "Unknown"
        }
    }

    fun updateUserSubscription(userId: String?) {
        val token = getSavedToken() ?: return

        CoroutineScope(Dispatchers.IO).launch {
            try {
                if (userId != null) {
                    // Subscribe to user-specific topic
                    subscribeToTopic("user_$userId")
                    // Note: For FCM purposes, we store userId in prefs for quick access
                    // The main user data is managed by SharedPrefHelper
                    prefs.edit().putString("user_id", userId).apply()
                } else {
                    // Unsubscribe from previous user-specific topic
                    val previousUserId = prefs.getString("user_id", null)
                    previousUserId?.let { unsubscribeFromTopic("user_$it") }
                    prefs.edit().remove("user_id").apply()
                }
            } catch (e: Exception) {
                Log.e(TAG, "User subscription update failed", e)
            }
        }
    }

    companion object {
        private const val TAG = "FCMTokenManager"
    }
}