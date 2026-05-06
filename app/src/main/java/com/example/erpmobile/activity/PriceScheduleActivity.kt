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
import com.example.erpmobile.adapter.PriceScheduleAdapter
import com.example.erpmobile.data.model.PriceSchedule
import com.example.erpmobile.data.model.PriceScheduleResponse
import com.example.erpmobile.data.network.RetrofitClient
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import retrofit2.Response as RetrofitResponse

class PriceScheduleActivity : AppCompatActivity() {

    private lateinit var btnBack: ImageButton
    private lateinit var tvStatus: TextView
    private lateinit var loadingOverlay: FrameLayout
    private lateinit var swipeRefresh: SwipeRefreshLayout
    private lateinit var rvPriceSchedules: RecyclerView
    private lateinit var adapter: PriceScheduleAdapter
    private var schedules: List<PriceSchedule> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_price_schedule)

        btnBack = findViewById(R.id.btnBack)
        tvStatus = findViewById(R.id.tvPriceScheduleStatus)
        loadingOverlay = findViewById(R.id.loadingOverlay)
        swipeRefresh = findViewById(R.id.swipeRefresh)
        rvPriceSchedules = findViewById(R.id.rvPriceSchedules)

        rvPriceSchedules.layoutManager = LinearLayoutManager(this)
        adapter = PriceScheduleAdapter(emptyList())
        rvPriceSchedules.adapter = adapter

        swipeRefresh.setColorSchemeResources(R.color.primary_color)
        swipeRefresh.setOnRefreshListener { loadPriceSchedules() }

        btnBack.setOnClickListener { finish() }
        loadPriceSchedules()
    }

    private fun loadPriceSchedules() {
        lifecycleScope.launch {
            try {
                showLoading(true)
                val response: RetrofitResponse<PriceScheduleResponse> =
                    RetrofitClient.apiService.getDailyPrices()
                if (response.isSuccessful) {
                    response.body()?.let { body ->
                        schedules = body.data
                        adapter.updateSchedules(schedules)
                        tvStatus.text = if (schedules.isEmpty()) "No schedules"
                            else "${schedules.size} schedule(s)"
                    } ?: run {
                        tvStatus.text = "No price schedules data received"
                    }
                } else {
                    val errorMessage = response.errorBody()?.string() ?: "Unknown error"
                    tvStatus.text = "Failed to load: ${response.code()}"
                    Log.e("PriceScheduleActivity", "API Error: ${response.code()} - $errorMessage")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                tvStatus.text = "Failed to load: ${e.message}"
                Log.e("PriceScheduleActivity", "Exception loading price schedules", e)
            } finally {
                showLoading(false)
            }
        }
    }

    private fun showLoading(show: Boolean) {
        if (show && swipeRefresh.isRefreshing) return
        loadingOverlay.visibility = if (show) View.VISIBLE else View.GONE
        if (!show) swipeRefresh.isRefreshing = false
    }
}
