package com.example.erpmobile.activity

import android.os.Bundle
import android.util.Log
import android.widget.ProgressBar
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.erpmobile.R
import com.example.erpmobile.adapter.PriceScheduleAdapter
import com.example.erpmobile.data.model.PriceSchedule
import com.example.erpmobile.data.model.PriceScheduleResponse
import com.example.erpmobile.data.network.RetrofitClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import retrofit2.Response as RetrofitResponse

class PriceScheduleActivity : AppCompatActivity() {

    private lateinit var tvTitle: TextView
    private lateinit var tvStatus: TextView
    private lateinit var progressPriceSchedule: ProgressBar
    private lateinit var rvPriceSchedules: RecyclerView
    private lateinit var adapter: PriceScheduleAdapter
    private var schedules: List<PriceSchedule> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_price_schedule)

        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = "Price Schedule"

        initializeViews()
        loadPriceSchedules()
    }

    private fun initializeViews() {
        tvTitle = findViewById(R.id.tvPriceScheduleTitle)
        tvStatus = findViewById(R.id.tvPriceScheduleStatus)
        progressPriceSchedule = findViewById(R.id.progressPriceSchedule)
        rvPriceSchedules = findViewById(R.id.rvPriceSchedules)

        tvTitle.text = "Price Schedule"
        rvPriceSchedules.layoutManager = LinearLayoutManager(this)
        adapter = PriceScheduleAdapter(emptyList())
        rvPriceSchedules.adapter = adapter
    }

    private fun loadPriceSchedules() {
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                withContext(Dispatchers.Main) {
                    progressPriceSchedule.visibility = android.view.View.VISIBLE
                    tvStatus.text = "Loading price schedules..."
                }

                val response: RetrofitResponse<PriceScheduleResponse> =
                    RetrofitClient.apiService.getDailyPrices()

                withContext(Dispatchers.Main) {
                    progressPriceSchedule.visibility = android.view.View.GONE
                    if (response.isSuccessful) {
                        response.body()?.let { body ->
                            schedules = body.data
                            adapter.updateSchedules(schedules)
                            tvStatus.text = "${schedules.size} schedule(s) found"
                        } ?: run {
                            tvStatus.text = "No price schedules data received"
                        }
                    } else {
                        val errorMessage = response.errorBody()?.string() ?: "Unknown error"
                        tvStatus.text = "Failed to load price schedules: ${response.code()}"
                        Log.e("PriceScheduleActivity", "API Error: ${response.code()} - $errorMessage")
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    progressPriceSchedule.visibility = android.view.View.GONE
                    tvStatus.text = "Failed to load price schedules: ${e.message}"
                    Log.e("PriceScheduleActivity", "Exception loading price schedules", e)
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
