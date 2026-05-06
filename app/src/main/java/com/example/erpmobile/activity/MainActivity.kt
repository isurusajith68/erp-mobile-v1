package com.example.erpmobile.activity

import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.FrameLayout
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.example.erpmobile.R
import com.example.erpmobile.data.model.Property
import com.example.erpmobile.data.network.AppVersionService
import com.example.erpmobile.data.network.RetrofitClient
import com.example.erpmobile.data.network.UpdateInfo
import com.example.erpmobile.fragment.BookingsFragment
import com.example.erpmobile.fragment.FinanceFragment
import com.example.erpmobile.fragment.HomeFragment
import com.example.erpmobile.fragment.ProfileFragment
import com.example.erpmobile.service.FCMTokenManager
import com.example.erpmobile.utils.SharedPrefHelper
import com.google.android.material.bottomnavigation.BottomNavigationView
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private lateinit var bottomNav: BottomNavigationView
    private lateinit var loadingOverlay: FrameLayout
    private lateinit var tokenManager: FCMTokenManager

    private var organizationName: String? = null
    private var properties: List<Property> = emptyList()
    private var authBootstrapComplete: Boolean = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        try {
            bottomNav = findViewById(R.id.bottomNav)
            loadingOverlay = findViewById(R.id.loadingOverlay)

            bottomNav.setOnItemSelectedListener { item ->
                showFragmentForTab(item.itemId)
                true
            }

            if (savedInstanceState == null) {
                showFragmentForTab(R.id.nav_home)
                bottomNav.selectedItemId = R.id.nav_home
            }

            initializeFCM()
            handleNotificationIntent(intent)
            bootstrapAuthAndProperties()
            checkForAppUpdate()
        } catch (e: Exception) {
            Log.e("MainActivity", "Error in onCreate", e)
            redirectToLogin()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleNotificationIntent(intent)
    }

    private fun bootstrapAuthAndProperties() {
        val token = SharedPrefHelper.getToken(this)
        if (!token.isNullOrEmpty()) {
            RetrofitClient.setAuthToken(token)
        }

        showLoading(true)
        lifecycleScope.launch {
            try {
                val verify = RetrofitClient.apiService.verifyToken()
                if (!verify.isSuccessful || verify.body()?.success != true) {
                    redirectToLogin()
                    return@launch
                }
                organizationName = verify.body()!!.organization_name

                val props = RetrofitClient.apiService.getProperties()
                if (props.isSuccessful && props.body()?.success == true) {
                    properties = props.body()!!.data
                } else {
                    Log.w("MainActivity", "Properties returned non-success response")
                }

                authBootstrapComplete = true
                notifyHomeFragmentDataReady()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("MainActivity", "Auth bootstrap failed", e)
                showNetworkErrorToast(e)
                redirectToLogin()
            } finally {
                showLoading(false)
            }
        }
    }

    private fun notifyHomeFragmentDataReady() {
        val current = supportFragmentManager.findFragmentById(R.id.fragmentContainer)
        if (current is HomeFragment) {
            current.onAuthBootstrapComplete()
        }
    }

    private fun showNetworkErrorToast(e: Exception) {
        val msg = when {
            e is java.net.SocketException || e.message?.contains("Connection reset") == true ->
                "Cannot connect to server. Please check if the server is running."
            e.message?.contains("timeout") == true -> "Connection timeout. Please try again."
            else -> "Network error: ${e.message}"
        }
        Toast.makeText(this, msg, Toast.LENGTH_LONG).show()
    }

    private fun showFragmentForTab(itemId: Int) {
        val fragment: Fragment = when (itemId) {
            R.id.nav_home -> HomeFragment()
            R.id.nav_bookings -> BookingsFragment()
            R.id.nav_finance -> FinanceFragment()
            R.id.nav_profile -> ProfileFragment()
            else -> HomeFragment()
        }
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, fragment)
            .commit()
    }

    fun selectTab(itemId: Int) {
        bottomNav.selectedItemId = itemId
    }

    fun showLoading(show: Boolean) {
        loadingOverlay.visibility = if (show) View.VISIBLE else View.GONE
    }

    fun isAuthBootstrapComplete(): Boolean = authBootstrapComplete
    fun getOrganizationName(): String? = organizationName
    fun getProperties(): List<Property> = properties

    fun logout() {
        SharedPrefHelper.clear(this)
        startActivity(Intent(this, LoginActivity::class.java))
        finish()
    }

    fun redirectToLogin() {
        SharedPrefHelper.clear(this)
        startActivity(Intent(this, LoginActivity::class.java))
        finish()
    }

    private fun initializeFCM() {
        tokenManager = FCMTokenManager(this)
        tokenManager.initialize()
        requestNotificationPermission()
        tokenManager.subscribeToTopic("general")
    }

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, android.Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(
                    this,
                    arrayOf(android.Manifest.permission.POST_NOTIFICATIONS),
                    NOTIFICATION_PERMISSION_CODE
                )
            }
        }
    }

    private fun checkForAppUpdate() {
        val current = try {
            packageManager.getPackageInfo(packageName, 0).versionName ?: return
        } catch (e: Exception) {
            return
        }
        lifecycleScope.launch {
            val info = try {
                AppVersionService.checkForUpdate(current)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("MainActivity", "Update check failed", e)
                null
            }
            info?.let { showUpdateDialog(it) }
        }
    }

    /** Manual update check triggered from the UI (e.g. Profile button). Always shows feedback. */
    fun checkForAppUpdateManual() {
        val current = try {
            packageManager.getPackageInfo(packageName, 0).versionName
        } catch (e: Exception) {
            null
        }
        if (current == null) {
            Toast.makeText(this, "Could not determine current version", Toast.LENGTH_SHORT).show()
            return
        }
        showLoading(true)
        lifecycleScope.launch {
            val info = try {
                AppVersionService.checkForUpdate(current)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("MainActivity", "Manual update check failed", e)
                null
            }
            showLoading(false)
            if (info != null) {
                showUpdateDialog(info)
            } else {
                Toast.makeText(this@MainActivity, "You're on the latest version", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun showUpdateDialog(info: UpdateInfo) {
        if (isFinishing || isDestroyed) return
        val notes = info.notes?.trim()?.takeIf { it.isNotEmpty() }
        val message = buildString {
            append("Version ${info.latestVersion} is available.")
            if (notes != null) {
                append("\n\n")
                append(notes)
            }
        }
        AlertDialog.Builder(this)
            .setTitle("Update available")
            .setMessage(message)
            .setPositiveButton("Update") { _, _ ->
                try {
                    startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(info.apkUrl)))
                } catch (e: Exception) {
                    Toast.makeText(this, "Could not open update link", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Later", null)
            .show()
    }

    private fun handleNotificationIntent(intent: Intent) {
        intent.getStringExtra("action")?.let { action ->
            when (action) {
                "booking_details" -> selectTab(R.id.nav_bookings)
                "announcement" -> Toast.makeText(this, "Navigating to announcements", Toast.LENGTH_SHORT).show()
                "finance_alert" -> selectTab(R.id.nav_finance)
                "inventory_alert" -> startActivity(Intent(this, InventoryActivity::class.java))
            }
        }
    }

    companion object {
        private const val NOTIFICATION_PERMISSION_CODE = 1001
    }
}
