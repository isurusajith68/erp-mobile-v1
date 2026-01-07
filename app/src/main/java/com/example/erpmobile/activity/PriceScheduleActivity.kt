package com.example.erpmobile.activity

import android.os.Bundle
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.example.erpmobile.R

class PriceScheduleActivity : AppCompatActivity() {

    private lateinit var tvTitle: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_price_schedule)

        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = "Price Schedule"

        initializeViews()
    }

    private fun initializeViews() {
        tvTitle = findViewById(R.id.tvPriceScheduleTitle)
        tvTitle.text = "Price Schedule"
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
