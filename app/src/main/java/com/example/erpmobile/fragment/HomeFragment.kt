package com.example.erpmobile.fragment

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.erpmobile.R
import com.example.erpmobile.activity.ConfigurationActivity
import com.example.erpmobile.activity.DailyBookingActivity
import com.example.erpmobile.activity.InventoryActivity
import com.example.erpmobile.activity.MainActivity
import com.example.erpmobile.activity.POSActivity
import com.example.erpmobile.activity.PriceScheduleActivity
import com.example.erpmobile.adapter.DashboardAdapter
import com.example.erpmobile.data.model.DashboardCard
import com.example.erpmobile.data.model.Property
import com.example.erpmobile.data.network.RetrofitClient
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

class HomeFragment : Fragment() {

    private lateinit var tvWelcome: TextView
    private lateinit var propertySpinner: Spinner
    private lateinit var recyclerDashboard: RecyclerView
    private lateinit var cardDailyBooking: View
    private lateinit var cardPriceSchedule: View
    private lateinit var adapter: DashboardAdapter

    private var spinnerWired: Boolean = false

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View = inflater.inflate(R.layout.fragment_home, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        tvWelcome = view.findViewById(R.id.tvWelcome)
        propertySpinner = view.findViewById(R.id.spinnerDashboardType)
        recyclerDashboard = view.findViewById(R.id.recyclerDashboard)
        cardDailyBooking = view.findViewById(R.id.cardDailyBooking)
        cardPriceSchedule = view.findViewById(R.id.cardPriceSchedule)

        setupRecyclerView()
        setupQuickCards()

        val host = activity as? MainActivity
        if (host?.isAuthBootstrapComplete() == true) {
            applyHostData()
        }
    }

    /** Called by MainActivity when its auth + property bootstrap finishes. */
    fun onAuthBootstrapComplete() {
        if (view == null) return
        applyHostData()
    }

    private fun applyHostData() {
        val host = activity as? MainActivity ?: return
        tvWelcome.text = host.getOrganizationName() ?: "ErpMobile"
        wirePropertySpinner(host.getProperties())
    }

    private fun wirePropertySpinner(properties: List<Property>) {
        if (spinnerWired || properties.isEmpty()) return
        spinnerWired = true

        val names = properties.map { it.name }
        val spinnerAdapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_item, names)
        spinnerAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        propertySpinner.adapter = spinnerAdapter

        propertySpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>, view: View?, position: Int, id: Long) {
                val selected = properties[position]
                Toast.makeText(requireContext(), "Selected: ${selected.name}", Toast.LENGTH_SHORT).show()
                changeProperty(selected.id)
            }
            override fun onNothingSelected(parent: AdapterView<*>) {}
        }
    }

    private fun changeProperty(id: Int) {
        val host = activity as? MainActivity ?: return
        host.lifecycleScope.launch {
            try {
                host.showLoading(true)
                val response = RetrofitClient.apiService.changeProperty(id)
                if (response.isSuccessful && response.body()?.success == true) {
                    Toast.makeText(host, "Property changed", Toast.LENGTH_SHORT).show()
                } else {
                    val err = response.errorBody()?.string() ?: "Unknown error"
                    Toast.makeText(host, "Failed: $err", Toast.LENGTH_LONG).show()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Toast.makeText(host, "Error: ${e.message}", Toast.LENGTH_LONG).show()
            } finally {
                host.showLoading(false)
            }
        }
    }

    private fun setupRecyclerView() {
        recyclerDashboard.layoutManager = GridLayoutManager(requireContext(), 2)
        adapter = DashboardAdapter(emptyList()) { card -> onCardClicked(card) }
        recyclerDashboard.adapter = adapter

        val cards = listOf(
            DashboardCard("Configuration", R.drawable.ic_settings, R.color.configuration_icon_tint),
            DashboardCard("Inventory", R.drawable.ic_store, R.color.inventory_icon_tint),
            DashboardCard("Finance", R.drawable.ic_wallet, R.color.finance_icon_tint),
            DashboardCard("POS", R.drawable.ic_shopping_basket, R.color.pos_icon_tint),
            DashboardCard("Bookings", R.drawable.ic_building_2, R.color.booking_icon_tint),
            DashboardCard("HR", R.drawable.ic_users, R.color.hr_icon_tint),
            DashboardCard("User", R.drawable.ic_circle_user, R.color.user_icon_tint),
            DashboardCard("Procurement", R.drawable.ic_notebook, R.color.procurement_icon_tint),
        )
        adapter.updateCards(cards)
    }

    private fun setupQuickCards() {
        cardDailyBooking.setOnClickListener {
            startActivity(Intent(requireContext(), DailyBookingActivity::class.java))
        }
        cardPriceSchedule.setOnClickListener {
            startActivity(Intent(requireContext(), PriceScheduleActivity::class.java))
        }
    }

    private fun onCardClicked(card: DashboardCard) {
        val host = activity as? MainActivity
        when (card.title) {
            "Configuration" -> startActivity(Intent(requireContext(), ConfigurationActivity::class.java))
            "Inventory" -> startActivity(Intent(requireContext(), InventoryActivity::class.java))
            "Finance" -> host?.selectTab(R.id.nav_finance)
            "POS" -> startActivity(Intent(requireContext(), POSActivity::class.java))
            "Bookings" -> host?.selectTab(R.id.nav_bookings)
            "HR" -> Toast.makeText(requireContext(), "HR module coming soon!", Toast.LENGTH_SHORT).show()
            "User" -> Toast.makeText(requireContext(), "User Management module coming soon!", Toast.LENGTH_SHORT).show()
            "Procurement" -> Toast.makeText(requireContext(), "Procurement module coming soon!", Toast.LENGTH_SHORT).show()
            else -> Toast.makeText(requireContext(), "Navigation for ${card.title} coming soon!", Toast.LENGTH_SHORT).show()
        }
    }
}
