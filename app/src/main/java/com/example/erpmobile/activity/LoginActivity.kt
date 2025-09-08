package com.example.erpmobile.activity

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ProgressBar
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.erpmobile.activity.MainActivity
import com.example.erpmobile.R
import com.example.erpmobile.viewmodel.LoginViewModel
import com.google.android.material.textfield.TextInputEditText

class LoginActivity : AppCompatActivity() {

    private lateinit var editTextEmail: TextInputEditText
    private lateinit var editTextPassword: TextInputEditText
    private lateinit var buttonLogin: Button
    private lateinit var progressBar: ProgressBar
    private lateinit var mainLayout: ConstraintLayout

    // ViewModel
    private val loginViewModel: LoginViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_login)

        editTextEmail = findViewById(R.id.editTextEmail)
        editTextPassword = findViewById(R.id.editTextPassword)
        buttonLogin = findViewById(R.id.buttonLogin)
        progressBar = findViewById(R.id.progressBar)
        mainLayout = findViewById(R.id.loginMainLayout)

        ViewCompat.setOnApplyWindowInsetsListener(mainLayout) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        // Check saved login
        val sharedPref = getSharedPreferences("ERP_APP", Context.MODE_PRIVATE)
        val savedUser = sharedPref.getString("username", null)
        if (savedUser != null) {
            startActivity(Intent(this, MainActivity::class.java))
            finish()
        }

        // Button click
        buttonLogin.setOnClickListener {
            val email = editTextEmail.text.toString().trim()
            val password = editTextPassword.text.toString().trim()

            if (email.isEmpty()) {
                editTextEmail.error = "Email required"
                editTextEmail.requestFocus()
                return@setOnClickListener
            }

            if (password.isEmpty()) {
                editTextPassword.error = "Password required"
                editTextPassword.requestFocus()
                return@setOnClickListener
            }

            performLogin(email, password)
        }

        // Observe login results
        observeViewModel()
    }

    private fun performLogin(email: String, password: String) {
        progressBar.visibility = View.VISIBLE
        buttonLogin.isEnabled = false
        loginViewModel.login(email, password)
    }

    private fun observeViewModel() {
        loginViewModel.loginResult.observe(this) { result ->
            progressBar.visibility = View.GONE
            buttonLogin.isEnabled = true

            result.onSuccess { loginResponse ->
                if (loginResponse.success) {
                    Toast.makeText(
                        this,
                        "Login Successful: ${loginResponse.message}",
                        Toast.LENGTH_LONG
                    ).show()

                    val sharedPref = getSharedPreferences("ERP_APP", Context.MODE_PRIVATE)
                    with(sharedPref.edit()) {
                        putString("username", loginResponse.user?.username)
                        putInt("user_id", loginResponse.user?.id ?: -1)
                        putString("org_name", loginResponse.organization?.organizationName)
                        putString("schema", loginResponse.organization?.schemaname)
                        apply()
                    }

                    startActivity(Intent(this, MainActivity::class.java))
                    finish()
                } else {
                    Toast.makeText(
                        this,
                        "Login Failed: ${loginResponse.message ?: "Invalid credentials"}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }

            result.onFailure { e ->
                Toast.makeText(
                    this,
                    "Login Error: ${e.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }
}
