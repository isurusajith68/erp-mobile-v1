package com.example.erpmobile.activity

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.provider.Settings
import android.util.Log
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.example.erpmobile.R
import com.example.erpmobile.data.network.RetrofitClient
import com.google.gson.JsonElement
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.Response as RetrofitResponse
import java.io.ByteArrayOutputStream

class FinanceActivity : AppCompatActivity() {

    private lateinit var tvTitle: TextView
    private lateinit var buttonBack: Button
    private lateinit var buttonCaptureInvoice: Button
    private lateinit var buttonUploadInvoice: Button
    private lateinit var buttonExtractText: Button
    private lateinit var ivInvoicePreview: ImageView
    private lateinit var tvExtractedText: TextView

    private var capturedImageBitmap: Bitmap? = null

    private val requestPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted: Boolean ->
            if (isGranted) {
                launchCamera()
            } else {
                Toast.makeText(this, "Camera permission is required to capture invoices", Toast.LENGTH_LONG).show()
            }
        }

    private val takePictureLauncher = registerForActivityResult(ActivityResultContracts.TakePicturePreview()) { bitmap: Bitmap? ->
        if (bitmap != null) {
            capturedImageBitmap = bitmap
            displayCapturedImage(bitmap)
            buttonExtractText.isEnabled = true
        } else {
            Toast.makeText(this, "Failed to capture image", Toast.LENGTH_SHORT).show()
        }
    }

    private val requestStoragePermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted: Boolean ->
            if (isGranted) {
                launchGalleryPicker()
            } else {
                // Permission denied - show options
                Toast.makeText(
                    this,
                    "Storage permission is required to upload images. Please grant permission in app settings.",
                    Toast.LENGTH_LONG
                ).show()

                // Optionally open settings (you can add a button for this in the UI)
                // openAppSettings()
            }
        }

    private val pickImageLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            loadImageFromUri(uri)
        } else {
            Toast.makeText(this, "No image selected", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_finance)

        initializeViews()
        setupClickListeners()
    }

    private fun initializeViews() {
        tvTitle = findViewById(R.id.tvFinanceTitle)
        buttonBack = findViewById(R.id.buttonBack)
        buttonCaptureInvoice = findViewById(R.id.buttonCaptureInvoice)
        buttonUploadInvoice = findViewById(R.id.buttonUploadInvoice)
        ivInvoicePreview = findViewById(R.id.ivInvoicePreview)
        tvExtractedText = findViewById(R.id.tvExtractedText)
        buttonExtractText = findViewById(R.id.buttonExtractText)

        tvTitle.text = "Finance Dashboard"
        buttonExtractText.isEnabled = false
    }

    private fun setupClickListeners() {
        buttonBack.setOnClickListener {
            finish()
        }

        buttonCaptureInvoice.setOnClickListener {
            checkCameraPermissionAndLaunch()
        }

        buttonUploadInvoice.setOnClickListener {
            checkStoragePermissionAndLaunch()
        }

        buttonExtractText.setOnClickListener {
            capturedImageBitmap?.let { bitmap ->
                extractTextFromImage(bitmap)
            } ?: Toast.makeText(this, "No image selected yet!", Toast.LENGTH_SHORT).show()
        }
    }

    private fun checkCameraPermissionAndLaunch() {
        when {
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED -> {
                launchCamera()
            }
            shouldShowRequestPermissionRationale(Manifest.permission.CAMERA) -> {
                Toast.makeText(this, "Camera access is needed to scan invoices.", Toast.LENGTH_LONG).show()
                requestPermissionLauncher.launch(Manifest.permission.CAMERA)
            }
            else -> {
                requestPermissionLauncher.launch(Manifest.permission.CAMERA)
            }
        }
    }

    private fun launchCamera() {
        takePictureLauncher.launch(null)
    }

    private fun launchGalleryPicker() {
        pickImageLauncher.launch("image/*")
    }

    private fun checkStoragePermissionAndLaunch() {
        val permission = getStoragePermission()

        when {
            isStoragePermissionGranted() -> {
                launchGalleryPicker()
            }
            shouldShowRequestPermissionRationale(permission) -> {
                Toast.makeText(this, "Storage access is needed to upload images from gallery.", Toast.LENGTH_LONG).show()
                requestStoragePermissionLauncher.launch(permission)
            }
            else -> {
                requestStoragePermissionLauncher.launch(permission)
            }
        }
    }

    private fun getStoragePermission(): String {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_IMAGES
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
    }

    private fun isStoragePermissionGranted(): Boolean {
        return ContextCompat.checkSelfPermission(this, getStoragePermission()) == PackageManager.PERMISSION_GRANTED
    }

    private fun openAppSettings() {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", packageName, null)
        }
        startActivity(intent)
    }

    private fun loadImageFromUri(uri: Uri) {
        try {
            val bitmap = MediaStore.Images.Media.getBitmap(contentResolver, uri)
            capturedImageBitmap = bitmap
            displayCapturedImage(bitmap)
            buttonExtractText.isEnabled = true
            Toast.makeText(this, "Image loaded successfully!", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Toast.makeText(this, "Failed to load image: ${e.message}", Toast.LENGTH_SHORT).show()
            Log.e("FinanceActivity", "Error loading image from URI", e)
        }
    }

    private fun displayCapturedImage(bitmap: Bitmap) {
        ivInvoicePreview.scaleType = ImageView.ScaleType.CENTER_CROP

        ivInvoicePreview.setImageBitmap(bitmap)

        ivInvoicePreview.alpha = 0f
        ivInvoicePreview.animate()
            .alpha(1f)
            .setDuration(300)
            .start()
    }

    private fun extractTextFromImage(bitmap: Bitmap) {
        tvExtractedText.text = "Extracting marketing data..."

        lifecycleScope.launch(Dispatchers.IO) {
            try {
                // Convert Bitmap to JPEG bytes
                val stream = ByteArrayOutputStream()
                bitmap.compress(Bitmap.CompressFormat.JPEG, 90, stream)
                val imageBytes = stream.toByteArray()

                // Create RequestBody from image bytes
                val requestBody = imageBytes.toRequestBody("image/jpeg".toMediaTypeOrNull())

                // Create MultipartBody.Part for the image
                val imagePart = MultipartBody.Part.createFormData("image", "invoice.jpg", requestBody)

                // Make API call using Retrofit
                val response: RetrofitResponse<JsonElement> = RetrofitClient.apiService.extractMarketingData(imagePart)

                // Handle response
                withContext(Dispatchers.Main) {
                    if (response.isSuccessful) {
                        response.body()?.let { jsonResponse ->
                            displayMarketingData(jsonResponse.toString())
                        } ?: run {
                            tvExtractedText.text = "No data received from server"
                        }
                    } else {
                        val errorMessage = response.errorBody()?.string() ?: "Unknown error"
                        tvExtractedText.text = "API Error: ${response.code()}\n$errorMessage"
                        Log.e("FinanceActivity", "API Error: ${response.code()} - $errorMessage")
                    }
                }

            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    tvExtractedText.text = "Failed to extract data: ${e.message}"
                    Log.e("FinanceActivity", "Data extraction failed", e)
                }
            }
        }
    }

    private fun displayMarketingData(jsonResponse: String) {
        try {
            // Display the raw JSON response
            tvExtractedText.text = "� Raw JSON Response:\n\n$jsonResponse"
        } catch (e: Exception) {
            tvExtractedText.text = "Error displaying data: ${e.message}\n\nRaw response: $jsonResponse"
            Log.e("FinanceActivity", "Display error", e)
        }
    }
}