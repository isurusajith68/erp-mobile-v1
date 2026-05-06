package com.example.erpmobile.fragment

import android.Manifest
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.Base64
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.cardview.widget.CardView
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.example.erpmobile.R
import com.example.erpmobile.activity.MainActivity
import com.example.erpmobile.data.network.RetrofitClient
import com.google.gson.GsonBuilder
import com.google.gson.JsonElement
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.Response as RetrofitResponse
import java.io.File

class FinanceFragment : Fragment() {

    private lateinit var cardCapture: CardView
    private lateinit var cardUpload: CardView
    private lateinit var ivInvoicePreview: ImageView
    private lateinit var previewEmptyState: LinearLayout
    private lateinit var tvStatusPill: TextView
    private lateinit var tvExtractedText: TextView
    private lateinit var cardResult: CardView
    private lateinit var buttonExtractText: Button

    private var capturedImageUri: Uri? = null
    private val prettyGson = GsonBuilder().setPrettyPrinting().create()

    private val requestCameraPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) launchCamera()
            else Toast.makeText(requireContext(), "Camera permission is required", Toast.LENGTH_LONG).show()
        }

    private val takePicture = registerForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        if (success && capturedImageUri != null) {
            displayCapturedImage(capturedImageUri!!)
            buttonExtractText.isEnabled = true
            setStatus(StatusPill.READY)
        } else {
            Toast.makeText(requireContext(), "Failed to capture image", Toast.LENGTH_SHORT).show()
        }
    }

    private val requestStoragePermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) launchGalleryPicker()
            else Toast.makeText(requireContext(), "Storage permission is required", Toast.LENGTH_LONG).show()
        }

    private val pickImage = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            capturedImageUri = uri
            displayCapturedImage(uri)
            buttonExtractText.isEnabled = true
            setStatus(StatusPill.READY)
        } else {
            Toast.makeText(requireContext(), "No image selected", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View = inflater.inflate(R.layout.fragment_finance, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        cardCapture = view.findViewById(R.id.cardCapture)
        cardUpload = view.findViewById(R.id.cardUpload)
        ivInvoicePreview = view.findViewById(R.id.ivInvoicePreview)
        previewEmptyState = view.findViewById(R.id.previewEmptyState)
        tvStatusPill = view.findViewById(R.id.tvStatusPill)
        tvExtractedText = view.findViewById(R.id.tvExtractedText)
        cardResult = view.findViewById(R.id.cardResult)
        buttonExtractText = view.findViewById(R.id.buttonExtractText)

        view.findViewById<ImageButton>(R.id.btnBack).setOnClickListener {
            (activity as? MainActivity)?.selectTab(R.id.nav_home)
        }

        cardCapture.setOnClickListener { checkCameraPermissionAndLaunch() }
        cardUpload.setOnClickListener { checkStoragePermissionAndLaunch() }
        buttonExtractText.setOnClickListener {
            capturedImageUri?.let { uploadImageAndExtractText(it) }
                ?: Toast.makeText(requireContext(), "No image selected yet!", Toast.LENGTH_SHORT).show()
        }

        setStatus(StatusPill.IDLE)
    }

    private enum class StatusPill { IDLE, READY, UPLOADING, EXTRACTING, DONE, FAILED }

    private fun setStatus(s: StatusPill) {
        val (text, colorRes) = when (s) {
            StatusPill.IDLE -> "Idle" to R.color.border_light
            StatusPill.READY -> "Ready" to R.color.primary_color
            StatusPill.UPLOADING -> "Uploading…" to R.color.price_schedule_icon_tint
            StatusPill.EXTRACTING -> "Extracting…" to R.color.accent_color
            StatusPill.DONE -> "Done" to R.color.booking_icon_tint
            StatusPill.FAILED -> "Failed" to R.color.checkout_red
        }
        tvStatusPill.text = text
        tvStatusPill.backgroundTintList = ColorStateList.valueOf(
            ContextCompat.getColor(requireContext(), colorRes)
        )
        tvStatusPill.setTextColor(
            ContextCompat.getColor(
                requireContext(),
                if (s == StatusPill.IDLE) R.color.text_secondary else R.color.text_on_primary
            )
        )
    }

    private fun checkCameraPermissionAndLaunch() {
        when {
            ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED -> launchCamera()
            shouldShowRequestPermissionRationale(Manifest.permission.CAMERA) -> {
                Toast.makeText(requireContext(), "Camera access is needed.", Toast.LENGTH_LONG).show()
                requestCameraPermission.launch(Manifest.permission.CAMERA)
            }
            else -> requestCameraPermission.launch(Manifest.permission.CAMERA)
        }
    }

    private fun launchCamera() {
        val imageFile = File(requireContext().externalCacheDir, "invoice_${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(requireContext(), "${requireContext().packageName}.provider", imageFile)
        capturedImageUri = uri
        takePicture.launch(uri)
    }

    private fun launchGalleryPicker() {
        pickImage.launch("image/*")
    }

    private fun checkStoragePermissionAndLaunch() {
        val permission = getStoragePermission()
        when {
            isStoragePermissionGranted() -> launchGalleryPicker()
            shouldShowRequestPermissionRationale(permission) -> {
                Toast.makeText(requireContext(), "Storage access is needed.", Toast.LENGTH_LONG).show()
                requestStoragePermission.launch(permission)
            }
            else -> requestStoragePermission.launch(permission)
        }
    }

    private fun getStoragePermission(): String =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) Manifest.permission.READ_MEDIA_IMAGES
        else Manifest.permission.READ_EXTERNAL_STORAGE

    private fun isStoragePermissionGranted(): Boolean =
        ContextCompat.checkSelfPermission(requireContext(), getStoragePermission()) == PackageManager.PERMISSION_GRANTED

    private fun displayCapturedImage(uri: Uri?) {
        uri?.let {
            previewEmptyState.visibility = View.GONE
            ivInvoicePreview.visibility = View.VISIBLE
            ivInvoicePreview.scaleType = ImageView.ScaleType.CENTER_CROP
            ivInvoicePreview.setImageURI(it)
            ivInvoicePreview.alpha = 0f
            ivInvoicePreview.animate().alpha(1f).setDuration(300).start()
        }
    }

    private fun uploadImageAndExtractText(uri: Uri) {
        cardResult.visibility = View.GONE
        setStatus(StatusPill.UPLOADING)
        buttonExtractText.isEnabled = false

        viewLifecycleOwner.lifecycleScope.launch(Dispatchers.IO) {
            try {
                val imageBytes = requireContext().contentResolver.openInputStream(uri)?.use { it.readBytes() }
                    ?: throw Exception("Failed to read image from URI")
                val mimeType = requireContext().contentResolver.getType(uri) ?: "image/jpeg"

                val base64Image = Base64.encodeToString(imageBytes, Base64.DEFAULT)
                val dataUrl = "data:$mimeType;base64,$base64Image"

                val uploadResponse: RetrofitResponse<JsonElement> =
                    RetrofitClient.apiService.uploadImage(mapOf("image" to dataUrl))
                if (!uploadResponse.isSuccessful) {
                    val err = uploadResponse.errorBody()?.string() ?: "Unknown error"
                    withContext(Dispatchers.Main) {
                        setStatus(StatusPill.FAILED)
                        showResult("Upload failed (${uploadResponse.code()})\n$err")
                        buttonExtractText.isEnabled = true
                    }
                    return@launch
                }

                withContext(Dispatchers.Main) { setStatus(StatusPill.EXTRACTING) }

                val extractBody = imageBytes.toRequestBody(mimeType.toMediaTypeOrNull())
                val imagePart = MultipartBody.Part.createFormData(
                    "image", "invoice.${mimeType.substringAfter("/")}", extractBody
                )

                val extractResponse: RetrofitResponse<JsonElement> =
                    RetrofitClient.apiService.extractMarketingData(imagePart)

                withContext(Dispatchers.Main) {
                    if (extractResponse.isSuccessful) {
                        val pretty = extractResponse.body()?.let { json ->
                            try { prettyGson.toJson(json) } catch (e: Exception) { json.toString() }
                        } ?: "(empty response)"
                        setStatus(StatusPill.DONE)
                        showResult(pretty)
                    } else {
                        val err = extractResponse.errorBody()?.string() ?: "Unknown error"
                        setStatus(StatusPill.FAILED)
                        showResult("Extraction failed (${extractResponse.code()})\n$err")
                    }
                    buttonExtractText.isEnabled = true
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    setStatus(StatusPill.FAILED)
                    showResult("Failed: ${e.message}")
                    buttonExtractText.isEnabled = true
                    Log.e("FinanceFragment", "Image processing failed", e)
                }
            }
        }
    }

    private fun showResult(text: String) {
        tvExtractedText.text = text
        cardResult.visibility = View.VISIBLE
    }
}
