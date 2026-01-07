package com.example.erpmobile.activity

import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.ProgressBar
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.erpmobile.R
import com.example.erpmobile.adapter.BookingsAdapter
import com.example.erpmobile.data.model.Booking
import com.example.erpmobile.data.model.BookingsResponse
import com.example.erpmobile.data.network.RetrofitClient
import com.example.erpmobile.utils.DateUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import retrofit2.Response as RetrofitResponse
import java.util.Date


class DailyBookingActivity : AppCompatActivity() {

   
    private lateinit var tvStatus: TextView
    private lateinit var tvCheckinHeader: TextView
    private lateinit var tvCheckoutHeader: TextView
    private lateinit var tvCheckinCount: TextView
    private lateinit var tvCheckoutCount: TextView
    private lateinit var progressDailyBooking: ProgressBar
    private lateinit var rvDailyCheckins: RecyclerView
    private lateinit var rvDailyCheckouts: RecyclerView
    private lateinit var checkinAdapter: BookingsAdapter
    private lateinit var checkoutAdapter: BookingsAdapter
    private var bookingsList: List<Booking> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_daily_booking)

        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = "Daily Booking"

        initializeViews()
        loadDailyBookings()
    }

    private fun initializeViews() {
       
        tvStatus = findViewById(R.id.tvDailyBookingStatus)
        tvCheckinHeader = findViewById(R.id.tvCheckinHeader)
        tvCheckoutHeader = findViewById(R.id.tvCheckoutHeader)
        tvCheckinCount = findViewById(R.id.tvCheckinCount)
        tvCheckoutCount = findViewById(R.id.tvCheckoutCount)
        progressDailyBooking = findViewById(R.id.progressDailyBooking)
        rvDailyCheckins = findViewById(R.id.rvDailyCheckins)
        rvDailyCheckouts = findViewById(R.id.rvDailyCheckouts)

        rvDailyCheckins.layoutManager = LinearLayoutManager(this)
        rvDailyCheckouts.layoutManager = LinearLayoutManager(this)
        checkinAdapter = BookingsAdapter(emptyList())
        checkoutAdapter = BookingsAdapter(emptyList())
        rvDailyCheckins.adapter = checkinAdapter
        rvDailyCheckouts.adapter = checkoutAdapter
    }

    private fun loadDailyBookings() {
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                withContext(Dispatchers.Main) {
                    progressDailyBooking.visibility = android.view.View.VISIBLE
                    tvStatus.text = "Loading daily bookings..."
                    tvCheckinHeader.visibility = View.GONE
                    tvCheckinCount.visibility = View.GONE
                    rvDailyCheckins.visibility = View.GONE
                    tvCheckoutHeader.visibility = View.GONE
                    tvCheckoutCount.visibility = View.GONE
                    rvDailyCheckouts.visibility = View.GONE
                }

              
                val response: RetrofitResponse<BookingsResponse> =
                    RetrofitClient.apiService.getDailyBookings()

                withContext(Dispatchers.Main) {
                    progressDailyBooking.visibility = android.view.View.GONE
                    if (response.isSuccessful) {
                        response.body()?.let { bookingsResponse ->
                            bookingsList = bookingsResponse.data ?: emptyList()
                            val todayKey = DateUtils.dateFormat.format(Date())
                            val checkins = bookingsList.filter { booking ->
                                booking.checkindate?.let { dateStr ->
                                    DateUtils.parseApiDate(dateStr)?.let { parsed ->
                                        DateUtils.dateFormat.format(parsed) == todayKey
                                    }
                                } ?: false
                            }
                            val checkouts = bookingsList.filter { booking ->
                                booking.checkoutdate?.let { dateStr ->
                                    DateUtils.parseApiDate(dateStr)?.let { parsed ->
                                        DateUtils.dateFormat.format(parsed) == todayKey
                                    }
                                } ?: false
                            }

                            checkinAdapter.updateBookings(checkins)
                            checkoutAdapter.updateBookings(checkouts)
                            tvCheckinCount.text = "${checkins.size} check-in(s)"
                            tvCheckoutCount.text = "${checkouts.size} check-out(s)"
                            tvStatus.text = "Today: ${checkins.size} check-in(s), ${checkouts.size} check-out(s)"

                            val showCheckins = checkins.isNotEmpty()
                            tvCheckinHeader.visibility = if (showCheckins) View.VISIBLE else View.GONE
                            tvCheckinCount.visibility = if (showCheckins) View.VISIBLE else View.GONE
                            rvDailyCheckins.visibility = if (showCheckins) View.VISIBLE else View.GONE

                            val showCheckouts = checkouts.isNotEmpty()
                            tvCheckoutHeader.visibility = if (showCheckouts) View.VISIBLE else View.GONE
                            tvCheckoutCount.visibility = if (showCheckouts) View.VISIBLE else View.GONE
                            rvDailyCheckouts.visibility = if (showCheckouts) View.VISIBLE else View.GONE
                        } ?: run {
                            tvStatus.text = "No daily bookings data received"
                        }
                    } else {
                        val errorMessage = response.errorBody()?.string() ?: "Unknown error"
                        tvStatus.text = "Failed to load daily bookings: ${response.code()}"
                        Log.e("DailyBookingActivity", "API Error: ${response.code()} - $errorMessage")
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    progressDailyBooking.visibility = android.view.View.GONE
                    tvStatus.text = "Failed to load daily bookings: ${e.message}"
                    Log.e("DailyBookingActivity", "Exception loading daily bookings", e)
                }
            }
        }
    }

    override fun onOptionsItemSelected(item: android.view.MenuItem): Boolean {
        return when (item.itemId) {
            android.R.id.home -> {
                finish()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }
}
