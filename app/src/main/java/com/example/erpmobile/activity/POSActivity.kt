package com.example.erpmobile.activity

import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.example.erpmobile.R

class POSActivity : AppCompatActivity() {

    private lateinit var tvTitle: TextView
    private lateinit var buttonBack: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_pos)

        initializeViews()
        setupBackButton()
    }

    private fun initializeViews() {
        tvTitle = findViewById(R.id.tvPOSTitle)
        buttonBack = findViewById(R.id.buttonBack)
        tvTitle.text = "Point of Sale"
    }

    private fun setupBackButton() {
        buttonBack.setOnClickListener {
            finish()
        }
    }
}
