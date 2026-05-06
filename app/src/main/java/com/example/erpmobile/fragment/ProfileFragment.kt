package com.example.erpmobile.fragment

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.example.erpmobile.R
import com.example.erpmobile.activity.MainActivity
import com.example.erpmobile.data.model.UserDetails
import com.example.erpmobile.data.network.RetrofitClient
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

class ProfileFragment : Fragment() {

    private lateinit var tvAvatarInitials: TextView
    private lateinit var tvProfileName: TextView
    private lateinit var tvProfileRole: TextView
    private lateinit var tvProfileOrgName: TextView
    private lateinit var tvAppVersion: TextView
    private lateinit var btnLogout: Button
    private lateinit var btnCheckUpdate: Button
    private lateinit var swipeRefresh: SwipeRefreshLayout

    private lateinit var rowEmail: View
    private lateinit var rowMobile: View
    private lateinit var rowDepartment: View
    private lateinit var rowProperty: View
    private lateinit var rowJoined: View

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View = inflater.inflate(R.layout.fragment_profile, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        tvAvatarInitials = view.findViewById(R.id.tvAvatarInitials)
        tvProfileName = view.findViewById(R.id.tvProfileName)
        tvProfileRole = view.findViewById(R.id.tvProfileRole)
        tvProfileOrgName = view.findViewById(R.id.tvProfileOrgName)
        tvAppVersion = view.findViewById(R.id.tvAppVersion)
        btnLogout = view.findViewById(R.id.btnLogout)
        btnCheckUpdate = view.findViewById(R.id.btnCheckUpdate)
        swipeRefresh = view.findViewById(R.id.swipeRefresh)
        swipeRefresh.setColorSchemeResources(R.color.primary_color)
        swipeRefresh.setOnRefreshListener { loadUserInfo() }
        view.findViewById<ImageButton>(R.id.btnBack).setOnClickListener {
            (activity as? MainActivity)?.selectTab(R.id.nav_home)
        }
        btnCheckUpdate.setOnClickListener {
            (activity as? MainActivity)?.checkForAppUpdateManual()
        }

        rowEmail = view.findViewById(R.id.rowProfileEmail)
        rowMobile = view.findViewById(R.id.rowProfileMobile)
        rowDepartment = view.findViewById(R.id.rowProfileDepartment)
        rowProperty = view.findViewById(R.id.rowProfileProperty)
        rowJoined = view.findViewById(R.id.rowProfileJoined)

        configureRow(rowEmail, R.drawable.ic_email, "EMAIL", "—")
        configureRow(rowMobile, R.drawable.ic_smartphone, "MOBILE", "—")
        configureRow(rowDepartment, R.drawable.ic_users, "DEPARTMENT", "—")
        configureRow(rowProperty, R.drawable.ic_building_2, "PROPERTY", "—")
        configureRow(rowJoined, R.drawable.ic_calendar, "JOINED", "—")

        val host = activity as? MainActivity
        tvProfileOrgName.text = host?.getOrganizationName() ?: ""
        tvAppVersion.text = try {
            requireContext().packageManager.getPackageInfo(requireContext().packageName, 0).versionName
        } catch (e: Exception) {
            "—"
        }

        btnLogout.setOnClickListener { host?.logout() }

        loadUserInfo()
    }

    private fun loadUserInfo() {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val response = RetrofitClient.apiService.getUserInfo()
                val body = response.body()
                if (response.isSuccessful && body?.success == true && body.data != null) {
                    if (view != null) renderUserInfo(body.data)
                } else {
                    Log.w("ProfileFragment", "user-info response not successful: ${response.code()}")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("ProfileFragment", "Failed to load user info", e)
            } finally {
                if (view != null) swipeRefresh.isRefreshing = false
            }
        }
    }

    private fun renderUserInfo(user: UserDetails) {
        val fullName = listOf(user.first_name, user.last_name)
            .filter { !it.isNullOrBlank() }
            .joinToString(" ")
            .ifBlank { "User" }

        tvProfileName.text = fullName
        tvAvatarInitials.text = initialsFor(fullName)
        tvProfileRole.text = user.role_name ?: ""

        setRowValue(rowEmail, user.email)
        setRowValue(rowMobile, user.mobile)
        setRowValue(rowDepartment, user.department_name)
        setRowValue(rowProperty, user.property_name)
        setRowValue(rowJoined, formatDate(user.join_date))
    }

    private fun initialsFor(name: String): String {
        val parts = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        return when {
            parts.isEmpty() -> "U"
            parts.size == 1 -> parts[0].first().uppercaseChar().toString()
            else -> "${parts[0].first().uppercaseChar()}${parts[1].first().uppercaseChar()}"
        }
    }

    private fun configureRow(row: View, iconRes: Int, label: String, value: String) {
        row.findViewById<ImageView>(R.id.ivRowIcon).setImageResource(iconRes)
        row.findViewById<TextView>(R.id.tvRowLabel).text = label
        row.findViewById<TextView>(R.id.tvRowValue).text = value
    }

    private fun setRowValue(row: View, value: String?) {
        row.findViewById<TextView>(R.id.tvRowValue).text =
            if (value.isNullOrBlank()) "—" else value
    }

    private fun formatDate(iso: String?): String {
        if (iso.isNullOrEmpty()) return "—"
        return try {
            val parser = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.getDefault())
            parser.timeZone = TimeZone.getTimeZone("UTC")
            val output = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
            val date = parser.parse(iso)
            output.format(date ?: Date())
        } catch (e: Exception) {
            iso
        }
    }
}
