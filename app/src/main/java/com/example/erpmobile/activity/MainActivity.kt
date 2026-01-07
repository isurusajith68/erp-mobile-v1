package com.example.erpmobile.activity

import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.erpmobile.adapter.DashboardAdapter
import com.example.erpmobile.data.model.DashboardCard
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.erpmobile.R
import com.example.erpmobile.data.model.Property
import com.example.erpmobile.data.model.PropertyChangeResponse
import com.example.erpmobile.data.model.VerifyTokenResponse
import com.example.erpmobile.data.network.RetrofitClient
import com.example.erpmobile.service.FCMTokenManager
import com.example.erpmobile.utils.SharedPrefHelper
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private lateinit var tvWelcome: TextView
    private lateinit var buttonLogout: Button
    private lateinit var propertySpinner: Spinner
    private lateinit var recyclerDashboard: RecyclerView
    private lateinit var loadingOverlay: FrameLayout
    private lateinit var adapter: DashboardAdapter
    private lateinit var tokenManager: FCMTokenManager
    private var properties: List<Property> = emptyList()
    private lateinit var cardDailyBooking: android.view.View
    private lateinit var cardPriceSchedule: android.view.View
    private lateinit var linearLayout: LinearLayout
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        try {
            initializeViews()
            initializeFCM()
            verifyTokenAndLoadData()
            setupLogoutButton()
            handleNotificationIntent(intent)
        } catch (e: Exception) {
            Log.e("MainActivity", "Error in onCreate", e)
            redirectToLogin()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleNotificationIntent(intent)
    }

    private fun initializeViews() {
        tvWelcome = findViewById(R.id.tvWelcome)
        buttonLogout = findViewById(R.id.buttonLogout)
        propertySpinner = findViewById(R.id.spinnerDashboardType)
        recyclerDashboard = findViewById(R.id.recyclerDashboard)
        loadingOverlay = findViewById(R.id.loadingOverlay)
        cardDailyBooking = findViewById(R.id.cardDailyBooking)
        cardPriceSchedule = findViewById(R.id.cardPriceSchedule)
        linearLayout = findViewById(R.id.linearLayout)

        // Initially hide progress bar and show dashboard
        loadingOverlay.visibility = android.view.View.VISIBLE
        linearLayout.visibility = android.view.View.GONE
        setupRecyclerView()
        setupQuickCards()
    }

    private fun setupQuickCards() {
        cardDailyBooking.setOnClickListener {
            startActivity(Intent(this, DailyBookingActivity::class.java))
        }
        cardPriceSchedule.setOnClickListener {
            startActivity(Intent(this, PriceScheduleActivity::class.java))
        }
    }

    private fun setupLogoutButton() {
        buttonLogout.setOnClickListener {
            SharedPrefHelper.clear(this)
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
        }
    }

    private fun setupRecyclerView() {
        recyclerDashboard.layoutManager = GridLayoutManager(this, 2)
        adapter = DashboardAdapter(emptyList()) { card ->
            onCardClicked(card)
        }
        recyclerDashboard.adapter = adapter
        setupDashboard()
    }

    private fun onCardClicked(card: DashboardCard) {
        when (card.title) {
            "Configuration" -> startActivity(Intent(this, ConfigurationActivity::class.java))
            "Inventory" -> startActivity(Intent(this, InventoryActivity::class.java))
            "Finance" -> startActivity(Intent(this, FinanceActivity::class.java))
            "POS" -> startActivity(Intent(this, POSActivity::class.java))
            "Bookings" -> startActivity(Intent(this, BookingsActivity::class.java))
            "HR" -> Toast.makeText(this, "HR module coming soon!", Toast.LENGTH_SHORT).show()
            "User" -> Toast.makeText(this, "User Management module coming soon!", Toast.LENGTH_SHORT).show()
            "Procurement" -> Toast.makeText(this, "Procurement module coming soon!", Toast.LENGTH_SHORT).show()
            else -> Toast.makeText(this, "Navigation for ${card.title} coming soon!", Toast.LENGTH_SHORT).show()
        }
    }

    private fun setupDashboard() {
        val dashboardCards = listOf(
            DashboardCard("Configuration", R.drawable.ic_settings, R.color.configuration_icon_tint),
            DashboardCard("Inventory", R.drawable.ic_store, R.color.inventory_icon_tint),
            DashboardCard("Finance", R.drawable.ic_wallet, R.color.finance_icon_tint),
            DashboardCard("POS", R.drawable.ic_shopping_basket, R.color.pos_icon_tint),
            DashboardCard("Bookings", R.drawable.ic_building_2, R.color.booking_icon_tint),
            DashboardCard("HR", R.drawable.ic_users, R.color.hr_icon_tint),
            DashboardCard("User", R.drawable.ic_circle_user, R.color.user_icon_tint),
            DashboardCard("Procurement", R.drawable.ic_notebook, R.color.procurement_icon_tint),
        )
        adapter.updateCards(dashboardCards)
    }

    private fun verifyTokenAndLoadData() {
        val backupToken = SharedPrefHelper.getToken(this)
        if (!backupToken.isNullOrEmpty()) {
            RetrofitClient.setAuthToken(backupToken)
        }

        lifecycleScope.launch {
            try {
                val response = RetrofitClient.apiService.verifyToken()

                if (response.isSuccessful && response.body()?.success == true) {
                    val verifyResponse = response.body()!!

                    handleTokenVerificationSuccess(verifyResponse)
                    loadProperties()
                } else {
                    redirectToLogin()
                }
            } catch (e: Exception) {
                runOnUiThread {
                    when {
                        e is java.net.SocketException || e.message?.contains("Connection reset") == true -> {
                            Toast.makeText(this@MainActivity, "Cannot connect to server. Please check if the server is running.", Toast.LENGTH_LONG).show()
                        }
                        e.message?.contains("timeout") == true -> {
                            Toast.makeText(this@MainActivity, "Connection timeout. Please try again.", Toast.LENGTH_SHORT).show()
                        }
                        else -> {
                            Toast.makeText(this@MainActivity, "Network error: ${e.message}", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
                redirectToLogin()
            }
        }
    }

    private fun handleTokenVerificationSuccess(verifyResponse: VerifyTokenResponse) {
        runOnUiThread {
            val welcomeText = "Welcome ${verifyResponse.organization_name}!"
            tvWelcome.text = welcomeText
        }
    }

    private fun loadProperties() {
        lifecycleScope.launch {
            try {
                val response = RetrofitClient.apiService.getProperties()
                Log.d("MainActivity", "Properties response: ${response.code()}")

                if (response.isSuccessful && response.body()?.success == true) {
                    val propertiesResponse = response.body()!!
                    Log.d("MainActivity", "Properties loaded successfully: ${propertiesResponse.data}")

                    handlePropertiesSuccess(propertiesResponse.data)
                } else {
                    handlePropertiesError("API returned error response")
                }
            } catch (e: Exception) {
                val errorMessage = when {
                    e is java.net.SocketException || e.message?.contains("Connection reset") == true ->
                        "Cannot connect to server for properties"
                    e.message?.contains("timeout") == true ->
                        "Properties loading timeout"
                    else ->
                        "Network error: ${e.message}"
                }
                handlePropertiesError(errorMessage)
            }
        }
    }

    private fun handlePropertiesSuccess(loadedProperties: List<Property>) {
         properties = loadedProperties
        runOnUiThread {
            Log.d("MainActivity", "Setting up properties with ${properties.size} items")
            val propertyNames = properties.map { it.name }
            val spinnerAdapter = android.widget.ArrayAdapter(
                this@MainActivity,
                android.R.layout.simple_spinner_item,
                propertyNames
            )
            spinnerAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
            propertySpinner.adapter = spinnerAdapter

            propertySpinner.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
                override fun onItemSelected(parent: android.widget.AdapterView<*>, view: android.view.View?, position: Int, id: Long) {
                    val selectedProperty = properties[position]
                    Toast.makeText(this@MainActivity, "Selected: ${selectedProperty.name}", Toast.LENGTH_SHORT).show()
                    changeProperty(selectedProperty.id)
                }
                override fun onNothingSelected(parent: android.widget.AdapterView<*>) {}
            }
        }
    }

    private fun handlePropertiesError(errorMessage: String) {
        runOnUiThread {
            Log.w("MainActivity", "Properties error: $errorMessage")
            Toast.makeText(this@MainActivity, "Could not load properties: $errorMessage", Toast.LENGTH_LONG).show()
        }
    }

    private fun changeProperty(id: Int) {
        lifecycleScope.launch {
            try {
                // Show loading state
                runOnUiThread {
                    loadingOverlay.visibility = android.view.View.VISIBLE
                    linearLayout.visibility = android.view.View.GONE
                }

                val response = RetrofitClient.apiService.changeProperty(id)
                Log.d("MainActivity", "Change property response: ${response.code()}")

                if (response.isSuccessful && response.body()?.success == true) {
                    val changeResponse = response.body()!!
                    Log.d("MainActivity", "Property changed successfully")

                    runOnUiThread {
                        // Hide loading, show dashboard
                        loadingOverlay.visibility = android.view.View.GONE
                        linearLayout.visibility = android.view.View.VISIBLE
                        Toast.makeText(this@MainActivity, "Property changed successfully!", Toast.LENGTH_SHORT).show()
                    }
                } else {
                    runOnUiThread {
                        // Hide loading, keep dashboard hidden, show error
                        loadingOverlay.visibility = android.view.View.GONE
                        linearLayout.visibility = android.view.View.GONE
                        val errorMsg = response.errorBody()?.string() ?: "Unknown error"
                        Toast.makeText(this@MainActivity, "Failed to change property: $errorMsg", Toast.LENGTH_LONG).show()
                    }
                }
            } catch (e: Exception) {
                runOnUiThread {
                    // Hide loading, keep dashboard hidden, show error
                    loadingOverlay.visibility = android.view.View.GONE
                    linearLayout.visibility = android.view.View.GONE

                    val errorMessage = when {
                        e is java.net.SocketException || e.message?.contains("Connection reset") == true ->
                            "Cannot connect to server. Please check your internet connection."
                        e.message?.contains("timeout") == true ->
                            "Request timeout. Please try again."
                        else ->
                            "Network error: ${e.message}"
                    }
                    Toast.makeText(this@MainActivity, "Error changing property: $errorMessage", Toast.LENGTH_LONG).show()
                }
            }
        }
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

    private fun handleNotificationIntent(intent: Intent) {
        intent.getStringExtra("action")?.let { action ->
            when (action) {
                "booking_details" -> {
                    val bookingId = intent.getStringExtra("booking_id")
                    navigateToBookingDetails(bookingId)
                }
                "announcement" -> {
                    navigateToAnnouncements()
                }
                "finance_alert" -> {
                    navigateToFinance()
                }
                "inventory_alert" -> {
                    navigateToInventory()
                }
            }
        }
    }

    private fun navigateToBookingDetails(bookingId: String?) {
        val intent = Intent(this, BookingsActivity::class.java)
        bookingId?.let { intent.putExtra("booking_id", it) }
        startActivity(intent)
    }

    private fun navigateToAnnouncements() {
        Toast.makeText(this, "Navigating to announcements", Toast.LENGTH_SHORT).show()
    }

    private fun navigateToFinance() {
        startActivity(Intent(this, FinanceActivity::class.java))
    }

    private fun navigateToInventory() {
        startActivity(Intent(this, InventoryActivity::class.java))
    }

    private fun redirectToLogin() {
        SharedPrefHelper.clear(this)
        startActivity(Intent(this, LoginActivity::class.java))
        finish()
    }

    companion object {
        private const val NOTIFICATION_PERMISSION_CODE = 1001
    }
}
