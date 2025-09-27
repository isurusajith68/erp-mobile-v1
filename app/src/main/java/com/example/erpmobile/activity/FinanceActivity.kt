package com.example.erpmobile.activity

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.provider.Settings
import android.util.Base64
import android.util.Log
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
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
import java.io.File

class FinanceActivity : AppCompatActivity() {

    private lateinit var buttonCaptureInvoice: Button
    private lateinit var buttonUploadInvoice: Button
    private lateinit var ivInvoicePreview: ImageView
    private lateinit var tvExtractedText: TextView
    private lateinit var buttonExtractText: Button

    private var capturedImageUri: Uri? = null

    private val requestPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted: Boolean ->
            if (isGranted) {
                launchCamera()
            } else {
                Toast.makeText(this, "Camera permission is required", Toast.LENGTH_LONG).show()
            }
        }

    private val takePictureLauncher = registerForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        if (success && capturedImageUri != null) {
            displayCapturedImage(capturedImageUri!!)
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
                Toast.makeText(this, "Storage permission is required", Toast.LENGTH_LONG).show()
            }
        }

    private val pickImageLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            capturedImageUri = uri
            displayCapturedImage(uri)
            buttonExtractText.isEnabled = true
        } else {
            Toast.makeText(this, "No image selected", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_finance)

        // Enable action bar back button
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = "Finance"

        initializeViews()
        setupClickListeners()
    }

    private fun initializeViews() {
        buttonCaptureInvoice = findViewById(R.id.buttonCaptureInvoice)
        buttonUploadInvoice = findViewById(R.id.buttonUploadInvoice)
        ivInvoicePreview = findViewById(R.id.ivInvoicePreview)
        tvExtractedText = findViewById(R.id.tvExtractedText)
        buttonExtractText = findViewById(R.id.buttonExtractText)

        buttonExtractText.isEnabled = false
    }

    private fun setupClickListeners() {
        buttonCaptureInvoice.setOnClickListener { checkCameraPermissionAndLaunch() }
        buttonUploadInvoice.setOnClickListener { checkStoragePermissionAndLaunch() }
        buttonExtractText.setOnClickListener {
            capturedImageUri?.let { uri ->
                uploadImageAndExtractText(uri)
            } ?: Toast.makeText(this, "No image selected yet!", Toast.LENGTH_SHORT).show()
        }
    }

    private fun checkCameraPermissionAndLaunch() {
        when {
            ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED -> {
                launchCamera()
            }
            shouldShowRequestPermissionRationale(Manifest.permission.CAMERA) -> {
                Toast.makeText(this, "Camera access is needed.", Toast.LENGTH_LONG).show()
                requestPermissionLauncher.launch(Manifest.permission.CAMERA)
            }
            else -> requestPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    private fun launchCamera() {
        val imageFile = File(externalCacheDir, "invoice_${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(this, "${packageName}.provider", imageFile)
        capturedImageUri = uri
        takePictureLauncher.launch(uri)
    }


    private fun launchGalleryPicker() {
        pickImageLauncher.launch("image/*")
    }

    private fun checkStoragePermissionAndLaunch() {
        val permission = getStoragePermission()
        when {
            isStoragePermissionGranted() -> launchGalleryPicker()
            shouldShowRequestPermissionRationale(permission) -> {
                Toast.makeText(this, "Storage access is needed.", Toast.LENGTH_LONG).show()
                requestStoragePermissionLauncher.launch(permission)
            }
            else -> requestStoragePermissionLauncher.launch(permission)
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

    private fun displayCapturedImage(uri: Uri?) {
        uri?.let {
            ivInvoicePreview.scaleType = ImageView.ScaleType.CENTER_CROP
            ivInvoicePreview.setImageURI(it)
            ivInvoicePreview.alpha = 0f
            ivInvoicePreview.animate().alpha(1f).setDuration(300).start()
        }
    }

    private fun uploadImageAndExtractText(uri: Uri) {
        tvExtractedText.text = "Uploading image and extracting marketing data..."

        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val imageBytes = contentResolver.openInputStream(uri)?.use { it.readBytes() }
                    ?: throw Exception("Failed to read image from URI")

                val mimeType = contentResolver.getType(uri) ?: "image/jpeg"

                // Convert image to base64 with data URL format
                val base64Image = Base64.encodeToString(imageBytes, Base64.DEFAULT)
                val dataUrl = "data:$mimeType;base64,$base64Image"

                // Create request body with image field
                val requestBody: Map<String, String> = mapOf("image" to dataUrl)

                // First, upload the image
                withContext(Dispatchers.Main) {
                    tvExtractedText.text = "Step 1: Uploading image..."
                }

                val uploadResponse: RetrofitResponse<JsonElement> =
                    RetrofitClient.apiService.uploadImage(requestBody)

                if (!uploadResponse.isSuccessful) {
                    val errorMessage = uploadResponse.errorBody()?.string() ?: "Unknown error"
                    withContext(Dispatchers.Main) {
                        tvExtractedText.text = "Upload failed: ${uploadResponse.code()}\n$errorMessage"
                        Log.e("FinanceActivity", "Upload Error: ${uploadResponse.code()} - $errorMessage")
                    }
                    return@launch
                }

                // If upload successful, proceed with marketing data extraction
                withContext(Dispatchers.Main) {
                    tvExtractedText.text = "Step 2: Extracting marketing data..."
                }

                // For extraction, we still need multipart since the extract endpoint expects multipart
                val requestBodyForExtract = imageBytes.toRequestBody(mimeType.toMediaTypeOrNull())
                val imagePart = MultipartBody.Part.createFormData(
                    "image",
                    "invoice.${mimeType.substringAfter("/")}",
                    requestBodyForExtract
                )

                val extractResponse: RetrofitResponse<JsonElement> =
                    RetrofitClient.apiService.extractMarketingData(imagePart)

                withContext(Dispatchers.Main) {
                    if (extractResponse.isSuccessful) {
                        extractResponse.body()?.let { jsonResponse ->
                            displayMarketingData(jsonResponse.toString())
                        } ?: run {
                            tvExtractedText.text = "Upload successful but no marketing data received"
                        }
                    } else {
                        val errorMessage = extractResponse.errorBody()?.string() ?: "Unknown error"
                        tvExtractedText.text = "Upload successful but extraction failed: ${extractResponse.code()}\n$errorMessage"
                        Log.e("FinanceActivity", "Extraction Error: ${extractResponse.code()} - $errorMessage")
                    }
                }

            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    tvExtractedText.text = "Failed to process image: ${e.message}"
                    Log.e("FinanceActivity", "Image processing failed", e)
                }
            }
        }
    }

    private fun displayMarketingData(jsonResponse: String) {
        try {
            tvExtractedText.text = "Upload & Extraction Complete!\n\nMarketing Data:\n\n$jsonResponse"
        } catch (e: Exception) {
            tvExtractedText.text = "Error displaying data: ${e.message}\n\nRaw response: $jsonResponse"
            Log.e("FinanceActivity", "Display error", e)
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
