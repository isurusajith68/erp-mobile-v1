package com.example.erpmobile.activity

import android.os.Bundle
import android.widget.ImageButton
import androidx.appcompat.app.AppCompatActivity
import com.example.erpmobile.R

class POSActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_pos)
        findViewById<ImageButton>(R.id.btnBack).setOnClickListener { finish() }
    }
}
