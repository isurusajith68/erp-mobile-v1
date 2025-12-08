package com.example.erpmobile.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import com.bumptech.glide.Glide
import com.example.erpmobile.R
import com.example.erpmobile.activity.MainActivity
import com.example.erpmobile.data.model.RegisterDeviceRequest
import com.example.erpmobile.data.network.RetrofitClient
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.concurrent.ExecutionException

class ErpFCMService : FirebaseMessagingService() {

    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        super.onMessageReceived(remoteMessage)

        // Handle notification payload
        remoteMessage.notification?.let { notification ->
            showNotification(
                title = notification.title ?: "ERP Notification",
                body = notification.body ?: "",
                imageUrl = notification.imageUrl?.toString(),
                data = remoteMessage.data
            )
        }

        // Handle data-only messages
        if (remoteMessage.data.isNotEmpty()) {
            handleDataMessage(remoteMessage.data)
        }
    }

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        Log.d(TAG, "New FCM token: $token")

        // Send token to your backend
        sendTokenToBackend(token)
    }

    private fun showNotification(
        title: String,
        body: String,
        imageUrl: String?,
        data: Map<String, String>
    ) {
        val notificationManager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager

        // Create notification channel (Android 8.0+)
        createNotificationChannel(notificationManager)

        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            // Add data to intent for deep linking
            data.forEach { (key, value) ->
                putExtra(key, value)
            }
        }

        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val notificationBuilder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)

        // Add image if available
        imageUrl?.let { url ->
            loadImageAndSetToNotification(url, notificationBuilder)
        }

        // Add actions based on data
        data["action"]?.let { action ->
            when (action) {
                "booking_details" -> addBookingAction(notificationBuilder, data, pendingIntent)
                "announcement" -> addAnnouncementAction(notificationBuilder, data, pendingIntent)
                "finance_alert" -> addFinanceAction(notificationBuilder, data, pendingIntent)
                "inventory_alert" -> addInventoryAction(notificationBuilder, data, pendingIntent)
            }
        }

        notificationManager.notify(System.currentTimeMillis().toInt(), notificationBuilder.build())
    }

    private fun createNotificationChannel(notificationManager: NotificationManager) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "ERP Notifications",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "ERP booking, finance, inventory and announcement notifications"
                enableLights(true)
                lightColor = Color.BLUE
                enableVibration(true)
            }
            notificationManager.createNotificationChannel(channel)
        }
    }

    private fun loadImageAndSetToNotification(imageUrl: String, builder: NotificationCompat.Builder) {
        try {
            val bitmap: Bitmap = Glide.with(this)
                .asBitmap()
                .load(imageUrl)
                .submit()
                .get()

            builder.setLargeIcon(bitmap)
                .setStyle(NotificationCompat.BigPictureStyle()
                    .bigPicture(bitmap)
                    .bigLargeIcon(null as Bitmap?))
        } catch (e: ExecutionException) {
            Log.e(TAG, "Failed to load notification image", e)
        } catch (e: InterruptedException) {
            Log.e(TAG, "Failed to load notification image", e)
        }
    }

    private fun addBookingAction(builder: NotificationCompat.Builder, data: Map<String, String>, pendingIntent: PendingIntent) {
        val bookingIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("action", "booking_details")
            data["booking_id"]?.let { putExtra("booking_id", it) }
        }

        val bookingPendingIntent = PendingIntent.getActivity(
            this, 1, bookingIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        builder.addAction(
            R.drawable.ic_launcher_foreground,
            "View Booking",
            bookingPendingIntent
        )
    }

    private fun addAnnouncementAction(builder: NotificationCompat.Builder, data: Map<String, String>, pendingIntent: PendingIntent) {
        val announcementIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("action", "announcement")
        }

        val announcementPendingIntent = PendingIntent.getActivity(
            this, 2, announcementIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        builder.addAction(
            R.drawable.ic_launcher_foreground,
            "View Announcement",
            announcementPendingIntent
        )
    }

    private fun addFinanceAction(builder: NotificationCompat.Builder, data: Map<String, String>, pendingIntent: PendingIntent) {
        val financeIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("action", "finance_alert")
        }

        val financePendingIntent = PendingIntent.getActivity(
            this, 3, financeIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        builder.addAction(
            R.drawable.ic_launcher_foreground,
            "View Finance",
            financePendingIntent
        )
    }

    private fun addInventoryAction(builder: NotificationCompat.Builder, data: Map<String, String>, pendingIntent: PendingIntent) {
        val inventoryIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("action", "inventory_alert")
        }

        val inventoryPendingIntent = PendingIntent.getActivity(
            this, 4, inventoryIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        builder.addAction(
            R.drawable.ic_launcher_foreground,
            "View Inventory",
            inventoryPendingIntent
        )
    }

    private fun handleDataMessage(data: Map<String, String>) {
        // Handle silent data updates
        when (data["type"]) {
            "booking_update" -> updateBookingStatus(data)
            "room_status" -> updateRoomStatus(data)
            "finance_update" -> updateFinanceStatus(data)
            "inventory_update" -> updateInventoryStatus(data)
            "sync_data" -> triggerDataSync()
        }
    }

    private fun updateBookingStatus(data: Map<String, String>) {
        // Handle booking status update
        Log.d(TAG, "Booking status update: ${data["booking_id"]}")
        // Update local database or notify UI
    }

    private fun updateRoomStatus(data: Map<String, String>) {
        // Handle room status update
        Log.d(TAG, "Room status update: ${data["room_id"]}")
        // Update local database or notify UI
    }

    private fun updateFinanceStatus(data: Map<String, String>) {
        // Handle finance status update
        Log.d(TAG, "Finance status update: ${data["transaction_id"]}")
        // Update local database or notify UI
    }

    private fun updateInventoryStatus(data: Map<String, String>) {
        // Handle inventory status update
        Log.d(TAG, "Inventory status update: ${data["item_id"]}")
        // Update local database or notify UI
    }

    private fun triggerDataSync() {
        // Trigger data synchronization
        Log.d(TAG, "Data sync triggered")
        // Start sync service or update local data
    }

    private fun sendTokenToBackend(token: String) {
        // Send token to your backend API
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val response = RetrofitClient.apiService.registerDevice(
                    RegisterDeviceRequest(
                        userId = null, // Will be set by FCMTokenManager when user logs in
                        deviceId = getDeviceIdString(),
                        fcmToken = token,
                        platform = "android",
                        deviceModel = getDeviceModel(),
                        osVersion = getOsVersion(),
                        appVersion = getAppVersion()
                    )
                )

                if (response.isSuccessful) {
                    // Token registered successfully
                    saveTokenLocally(token)
                } else {
                    Log.w(TAG, "Failed to register token (backend may not be ready): ${response.errorBody()?.string()}")
                }
            } catch (e: Exception) {
                Log.w(TAG, "Failed to register token (backend may not be ready)", e)
            }
        }
    }

    private fun getDeviceIdString(): String {
        // Generate a unique device ID
        return android.provider.Settings.Secure.getString(
            contentResolver,
            android.provider.Settings.Secure.ANDROID_ID
        ) ?: "unknown_device"
    }

    private fun getDeviceModel(): String {
        return "${Build.MANUFACTURER} ${Build.MODEL}"
    }

    private fun getOsVersion(): String {
        return "Android ${Build.VERSION.RELEASE}"
    }

    private fun getAppVersion(): String {
        return try {
            val packageInfo = packageManager.getPackageInfo(packageName, 0)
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

    private fun saveTokenLocally(token: String) {
        // Save token locally if needed
        getSharedPreferences("fcm_prefs", MODE_PRIVATE)
            .edit()
            .putString("fcm_token", token)
            .apply()
    }

    companion object {
        private const val TAG = "ErpFCMService"
        private const val CHANNEL_ID = "erp_notifications"
    }
}
