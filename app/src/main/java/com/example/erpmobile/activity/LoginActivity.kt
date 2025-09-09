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
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.erpmobile.R
import com.example.erpmobile.adapter.OrganizationAdapter
import com.example.erpmobile.data.model.LoginResponse
import com.example.erpmobile.data.model.Organization
import com.example.erpmobile.utils.SharedPrefHelper
import com.example.erpmobile.viewmodel.LoginViewModel
import com.google.android.material.textfield.TextInputEditText

class LoginActivity : AppCompatActivity() {

    private lateinit var editTextEmail: TextInputEditText
    private lateinit var editTextPassword: TextInputEditText
    private lateinit var buttonLogin: Button
    private lateinit var progressBar: ProgressBar
    private lateinit var mainLayout: ConstraintLayout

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

        val sharedPref = getSharedPreferences("ERP_APP", Context.MODE_PRIVATE)
        val savedUser = sharedPref.getString("username", null)
        if (savedUser != null) {
            startActivity(Intent(this, MainActivity::class.java))
            finish()
        }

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
                    when {
                        loginResponse.organization != null -> {
                            handleLoginSuccess(loginResponse)
                        }
                        !loginResponse.organizations.isNullOrEmpty() -> {
                            showOrgSelectionDialog(
                                email = editTextEmail.text.toString(),
                                password = editTextPassword.text.toString(),
                                orgs = loginResponse.organizations
                            )
                        }
                        else -> {
                            Toast.makeText(this, "No organization found!", Toast.LENGTH_LONG).show()
                        }
                    }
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

    private fun handleLoginSuccess(loginResponse: LoginResponse) {
        SharedPrefHelper.saveUser(
            context = this,
            username = loginResponse.user?.username,
            userId = loginResponse.user?.id ?: -1,
            orgName = loginResponse.organization?.organizationName,
            schema = loginResponse.organization?.schemaname
        )
        
        
        android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
            com.example.erpmobile.data.network.RetrofitClient.getAuthToken()?.let { token ->
                SharedPrefHelper.saveToken(this, token)
                android.util.Log.d("LoginActivity", "Saved token to SharedPreferences as backup")
            }
        }, 500) 
        
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }

    private fun showOrgSelectionDialog(email: String, password: String, orgs: List<Organization>) {
        val dialogView = layoutInflater.inflate(R.layout.dialog_org_selection, null)
        val recyclerView = dialogView.findViewById<RecyclerView>(R.id.recyclerViewOrgs)
        recyclerView.layoutManager = LinearLayoutManager(this)

        lateinit var alertDialog: AlertDialog

        val adapter = OrganizationAdapter(orgs) { selectedOrg ->
            loginViewModel.loginSelectedOrg(email, password, selectedOrg.organizationId, selectedOrg.schemaname)
            alertDialog.dismiss()
        }
        recyclerView.adapter = adapter

        alertDialog = AlertDialog.Builder(this)
            .setTitle("Select Organization")
            .setView(dialogView)
            .setCancelable(true)
            .create()

        alertDialog.show()
    }





}
