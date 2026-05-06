package com.example.erpmobile.activity

import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.example.erpmobile.R
import com.example.erpmobile.adapter.BookingsAdapter
import com.example.erpmobile.data.model.Booking
import com.example.erpmobile.data.model.BookingsResponse
import com.example.erpmobile.data.network.RetrofitClient
import com.example.erpmobile.utils.DateUtils
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import retrofit2.Response as RetrofitResponse
import java.util.Date

class DailyBookingActivity : AppCompatActivity() {

    private lateinit var btnBack: ImageButton
    private lateinit var tvStatus: TextView
    private lateinit var tvCheckinHeader: TextView
    private lateinit var tvCheckoutHeader: TextView
    private lateinit var tvCheckinCount: TextView
    private lateinit var tvCheckoutCount: TextView
    private lateinit var loadingOverlay: FrameLayout
    private lateinit var swipeRefresh: SwipeRefreshLayout
    private lateinit var rvDailyCheckins: RecyclerView
    private lateinit var rvDailyCheckouts: RecyclerView
    private lateinit var checkinAdapter: BookingsAdapter
    private lateinit var checkoutAdapter: BookingsAdapter
    private var bookingsList: List<Booking> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_daily_booking)

        initializeViews()
        btnBack.setOnClickListener { finish() }
        loadDailyBookings()
    }

    private fun initializeViews() {
        btnBack = findViewById(R.id.btnBack)
        tvStatus = findViewById(R.id.tvDailyBookingStatus)
        tvCheckinHeader = findViewById(R.id.tvCheckinHeader)
        tvCheckoutHeader = findViewById(R.id.tvCheckoutHeader)
        tvCheckinCount = findViewById(R.id.tvCheckinCount)
        tvCheckoutCount = findViewById(R.id.tvCheckoutCount)
        loadingOverlay = findViewById(R.id.loadingOverlay)
        swipeRefresh = findViewById(R.id.swipeRefresh)
        swipeRefresh.setColorSchemeResources(R.color.primary_color)
        swipeRefresh.setOnRefreshListener { loadDailyBookings() }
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
        lifecycleScope.launch {
            try {
                showLoading(true)
                val response: RetrofitResponse<BookingsResponse> =
                    RetrofitClient.apiService.getDailyBookings()

                if (response.isSuccessful) {
                    response.body()?.let { body ->
                        bookingsList = body.data ?: emptyList()
                        applyResults()
                    } ?: run {
                        tvStatus.text = "No daily bookings data received"
                    }
                } else {
                    val errorMessage = response.errorBody()?.string() ?: "Unknown error"
                    tvStatus.text = "Failed to load: ${response.code()}"
                    Log.e("DailyBookingActivity", "API Error: ${response.code()} - $errorMessage")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                tvStatus.text = "Failed to load: ${e.message}"
                Log.e("DailyBookingActivity", "Exception loading daily bookings", e)
            } finally {
                showLoading(false)
            }
        }
    }

    private fun applyResults() {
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
        tvCheckinCount.text = checkins.size.toString()
        tvCheckoutCount.text = checkouts.size.toString()
        tvStatus.text = "${checkins.size} check-in(s), ${checkouts.size} check-out(s) today"

        tvCheckinHeader.visibility = if (checkins.isNotEmpty()) View.VISIBLE else View.GONE
        rvDailyCheckins.visibility = if (checkins.isNotEmpty()) View.VISIBLE else View.GONE

        tvCheckoutHeader.visibility = if (checkouts.isNotEmpty()) View.VISIBLE else View.GONE
        rvDailyCheckouts.visibility = if (checkouts.isNotEmpty()) View.VISIBLE else View.GONE
    }

    private fun showLoading(show: Boolean) {
        if (show && swipeRefresh.isRefreshing) return
        loadingOverlay.visibility = if (show) View.VISIBLE else View.GONE
        if (!show) swipeRefresh.isRefreshing = false
    }
}
