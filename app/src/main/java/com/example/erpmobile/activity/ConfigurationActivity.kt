package com.example.erpmobile.activity

import android.os.Bundle
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.bumptech.glide.Glide
import com.example.erpmobile.R
import com.example.erpmobile.data.model.PropertyInfo
import com.example.erpmobile.data.model.TagGroup
import com.example.erpmobile.data.network.RetrofitClient
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

class ConfigurationActivity : AppCompatActivity() {

    private lateinit var loadingOverlay: FrameLayout
    private lateinit var swipeRefresh: SwipeRefreshLayout
    private lateinit var btnBack: ImageButton

    private lateinit var ivPropertyLogo: ImageView
    private lateinit var tvLogoFallback: TextView
    private lateinit var tvPropertyName: TextView
    private lateinit var tvStatusPill: TextView

    private lateinit var rowEmail: View
    private lateinit var rowMobile: View
    private lateinit var rowTelephone: View
    private lateinit var rowAddress: View
    private lateinit var rowJoined: View
    private lateinit var rowExpiry: View

    private lateinit var chipGroupTags: ChipGroup
    private lateinit var tvNoTags: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_configuration)

        bindViews()
        wireRows()
        btnBack.setOnClickListener { finish() }
        swipeRefresh.setColorSchemeResources(R.color.primary_color)
        swipeRefresh.setOnRefreshListener { loadPropertyInfo() }

        loadPropertyInfo()
    }

    private fun bindViews() {
        loadingOverlay = findViewById(R.id.loadingOverlay)
        swipeRefresh = findViewById(R.id.swipeRefresh)
        btnBack = findViewById(R.id.btnBack)

        ivPropertyLogo = findViewById(R.id.ivPropertyLogo)
        tvLogoFallback = findViewById(R.id.tvLogoFallback)
        tvPropertyName = findViewById(R.id.tvPropertyName)
        tvStatusPill = findViewById(R.id.tvStatusPill)

        rowEmail = findViewById(R.id.rowEmail)
        rowMobile = findViewById(R.id.rowMobile)
        rowTelephone = findViewById(R.id.rowTelephone)
        rowAddress = findViewById(R.id.rowAddress)
        rowJoined = findViewById(R.id.rowJoined)
        rowExpiry = findViewById(R.id.rowExpiry)

        chipGroupTags = findViewById(R.id.chipGroupTags)
        tvNoTags = findViewById(R.id.tvNoTags)
    }

    private fun wireRows() {
        configureRow(rowEmail, R.drawable.ic_email, "EMAIL", "—")
        configureRow(rowMobile, R.drawable.ic_smartphone, "MOBILE", "—")
        configureRow(rowTelephone, R.drawable.ic_phone, "TELEPHONE", "—")
        configureRow(rowAddress, R.drawable.ic_location, "ADDRESS", "—")
        configureRow(rowJoined, R.drawable.ic_calendar, "JOINED", "—")
        configureRow(rowExpiry, R.drawable.ic_calendar, "EXPIRES", "—")
    }

    private fun configureRow(row: View, iconRes: Int, label: String, value: String) {
        row.findViewById<ImageView>(R.id.ivRowIcon).setImageResource(iconRes)
        row.findViewById<TextView>(R.id.tvRowLabel).text = label
        row.findViewById<TextView>(R.id.tvRowValue).text = value
    }

    private fun setRowValue(row: View, value: String?) {
        row.findViewById<TextView>(R.id.tvRowValue).text =
            if (value.isNullOrBlank()) "—" else value
    }

    private fun loadPropertyInfo() {
        showLoading(true)
        lifecycleScope.launch {
            try {
                val propertyDeferred = async { RetrofitClient.apiService.getPropertyInfo() }
                val tagsDeferred = async { RetrofitClient.apiService.getTags() }
                val propertyResponse = propertyDeferred.await()
                val tagsResponse = tagsDeferred.await()

                val propertyBody = propertyResponse.body()
                if (!propertyResponse.isSuccessful || propertyBody?.success != true || propertyBody.data == null) {
                    showError("Failed to load property information")
                    return@launch
                }

                val tagNames = if (tagsResponse.isSuccessful && tagsResponse.body()?.success == true) {
                    mapTagIdsToNames(propertyBody.tags, tagsResponse.body()!!.data)
                } else {
                    propertyBody.tags.map { "Tag $it" }
                }

                displayPropertyInfo(propertyBody.data, tagNames)
            } catch (e: CancellationException) {
                throw e
            } catch (e: HttpException) {
                showError("Network error: ${e.message}")
            } catch (e: IOException) {
                showError("Connection error: ${e.message}")
            } catch (e: Exception) {
                showError("Error: ${e.message}")
            } finally {
                showLoading(false)
            }
        }
    }

    private fun displayPropertyInfo(property: PropertyInfo, tags: List<String>) {
        tvPropertyName.text = property.name ?: "Property"
        tvLogoFallback.text = (property.name?.firstOrNull()?.uppercaseChar() ?: 'P').toString()

        if (!property.logo.isNullOrEmpty()) {
            ivPropertyLogo.visibility = View.VISIBLE
            tvLogoFallback.visibility = View.GONE
            Glide.with(this)
                .load(property.logo)
                .placeholder(R.drawable.ic_app_logo)
                .error(R.drawable.ic_app_logo)
                .into(ivPropertyLogo)
        } else {
            ivPropertyLogo.visibility = View.GONE
            tvLogoFallback.visibility = View.VISIBLE
        }

        setRowValue(rowEmail, property.email)
        setRowValue(rowMobile, property.mobile)
        setRowValue(rowTelephone, property.telephone)
        setRowValue(rowAddress, joinedAddress(property.address1, property.address2))
        setRowValue(rowJoined, formatDate(property.joined_date))
        setRowValue(rowExpiry, formatDate(property.expiry_date))

        applyStatusPill(property.expiry_date)
        renderTagChips(tags)
    }

    private fun joinedAddress(line1: String?, line2: String?): String {
        return listOf(line1, line2).filter { !it.isNullOrBlank() }.joinToString(", ")
    }

    private fun applyStatusPill(expiryIso: String?) {
        val daysLeft = daysUntil(expiryIso)
        val (text, colorRes) = when {
            daysLeft == null -> "Active" to R.color.booking_icon_tint
            daysLeft < 0 -> "Expired" to R.color.checkout_red
            daysLeft <= 30 -> "Expires in $daysLeft days" to R.color.price_schedule_icon_tint
            else -> "Active" to R.color.booking_icon_tint
        }
        tvStatusPill.text = text
        tvStatusPill.backgroundTintList =
            ContextCompat.getColorStateList(this, colorRes)
    }

    private fun daysUntil(iso: String?): Long? {
        if (iso.isNullOrEmpty()) return null
        return try {
            val parser = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.getDefault())
            parser.timeZone = TimeZone.getTimeZone("UTC")
            val expiry = parser.parse(iso) ?: return null
            val diffMs = expiry.time - Date().time
            TimeUnit.MILLISECONDS.toDays(diffMs)
        } catch (e: Exception) {
            null
        }
    }

    private fun renderTagChips(tags: List<String>) {
        chipGroupTags.removeAllViews()
        if (tags.isEmpty()) {
            chipGroupTags.visibility = View.GONE
            tvNoTags.visibility = View.VISIBLE
            return
        }
        chipGroupTags.visibility = View.VISIBLE
        tvNoTags.visibility = View.GONE
        tags.forEach { name ->
            val chip = Chip(this).apply {
                text = name
                isClickable = false
                isCheckable = false
            }
            chipGroupTags.addView(chip)
        }
    }

    private fun mapTagIdsToNames(tagIds: List<Int>, tagGroups: List<TagGroup>): List<String> {
        val tagMap = mutableMapOf<Int, String>()
        tagGroups.forEach { group -> group.tags.forEach { tag -> tagMap[tag.tag_id] = tag.tag_name } }
        return tagIds.map { tagMap[it] ?: "Tag $it" }
    }

    private fun formatDate(iso: String?): String {
        if (iso.isNullOrEmpty()) return "—"
        return try {
            val parser = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.getDefault())
            parser.timeZone = TimeZone.getTimeZone("UTC")
            val output = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
            val date = parser.parse(iso)
            output.format(date ?: Date())
        } catch (e: Exception) {
            iso
        }
    }

    private fun showLoading(show: Boolean) {
        if (show && swipeRefresh.isRefreshing) return
        loadingOverlay.visibility = if (show) View.VISIBLE else View.GONE
        if (!show) swipeRefresh.isRefreshing = false
    }

    private fun showError(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }
}
