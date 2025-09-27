package com.example.erpmobile.activity

import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.bumptech.glide.Glide
import com.example.erpmobile.R
import com.example.erpmobile.data.network.RetrofitClient
import com.example.erpmobile.data.model.PropertyInfo
import com.example.erpmobile.utils.SharedPrefHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import retrofit2.HttpException
import java.io.IOException

class ConfigurationActivity : AppCompatActivity() {

    private lateinit var progressBar: ProgressBar
    private lateinit var tvPropertyName: TextView
    private lateinit var tvEmail: TextView
    private lateinit var tvAddress1: TextView
    private lateinit var tvAddress2: TextView
    private lateinit var tvMobile: TextView
    private lateinit var tvTelephone: TextView
    private lateinit var tvJoinedDate: TextView
    private lateinit var tvExpiryDate: TextView
    private lateinit var ivPropertyLogo: ImageView
    private lateinit var tvNoLogo: TextView
    private lateinit var tvTags: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_configuration)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.configurationLayout)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        initializeViews()
        loadPropertyInfo()
    }

    private fun initializeViews() {
        progressBar = findViewById(R.id.progressBar)
        tvPropertyName = findViewById(R.id.tvPropertyName)
        tvEmail = findViewById(R.id.tvEmail)
        tvAddress1 = findViewById(R.id.tvAddress1)
        tvAddress2 = findViewById(R.id.tvAddress2)
        tvMobile = findViewById(R.id.tvMobile)
        tvTelephone = findViewById(R.id.tvTelephone)
        tvJoinedDate = findViewById(R.id.tvJoinedDate)
        tvExpiryDate = findViewById(R.id.tvExpiryDate)
        ivPropertyLogo = findViewById(R.id.ivPropertyLogo)
        tvNoLogo = findViewById(R.id.tvNoLogo)
        tvTags = findViewById(R.id.tvTags)
    }

    private fun loadPropertyInfo() {
        progressBar.visibility = View.VISIBLE

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val response = RetrofitClient.apiService.getPropertyInfo()

                withContext(Dispatchers.Main) {
                    progressBar.visibility = View.GONE

                    if (response.isSuccessful && response.body()?.success == true && response.body()?.data != null) {
                        displayPropertyInfo(response.body()!!.data!!, response.body()!!.tags)
                    } else {
                        showError("Failed to load property information")
                    }
                }
            } catch (e: HttpException) {
                withContext(Dispatchers.Main) {
                    progressBar.visibility = View.GONE
                    showError("Network error: ${e.message}")
                }
            } catch (e: IOException) {
                withContext(Dispatchers.Main) {
                    progressBar.visibility = View.GONE
                    showError("Connection error: ${e.message}")
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    progressBar.visibility = View.GONE
                    showError("Error: ${e.message}")
                }
            }
        }
    }

    private fun displayPropertyInfo(property: PropertyInfo, tags: List<String>) {
        tvPropertyName.text = property.name ?: "N/A"
        tvEmail.text = property.email ?: "N/A"
        tvAddress1.text = property.address1 ?: "N/A"
        tvAddress2.text = property.address2 ?: "N/A"
        tvMobile.text = property.mobile ?: "N/A"
        tvTelephone.text = property.telephone ?: "N/A"

        // Format dates
        tvJoinedDate.text = formatDate(property.joined_date)
        tvExpiryDate.text = formatDate(property.expiry_date)

        // Load logo if available
        if (!property.logo.isNullOrEmpty()) {
            ivPropertyLogo.visibility = View.VISIBLE
            tvNoLogo.visibility = View.GONE
            Glide.with(this)
                .load(property.logo)
                .placeholder(R.drawable.ic_app_logo)
                .error(R.drawable.ic_app_logo)
                .into(ivPropertyLogo)
        } else {
            ivPropertyLogo.visibility = View.GONE
            tvNoLogo.visibility = View.VISIBLE
        }

        // Display tags
        if (tags.isNotEmpty()) {
            tvTags.text = tags.joinToString(", ")
        } else {
            tvTags.text = "No tags available"
        }
    }

    private fun formatDate(dateString: String?): String {
        if (dateString.isNullOrEmpty()) return "N/A"

        return try {
            // Parse ISO date and format it nicely
            val inputFormat = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", java.util.Locale.getDefault())
            val outputFormat = java.text.SimpleDateFormat("MMM dd, yyyy", java.util.Locale.getDefault())
            val date = inputFormat.parse(dateString)
            outputFormat.format(date ?: java.util.Date())
        } catch (e: Exception) {
            dateString
        }
    }

    private fun showError(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }
}