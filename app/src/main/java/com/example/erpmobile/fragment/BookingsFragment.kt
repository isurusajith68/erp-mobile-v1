package com.example.erpmobile.fragment

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.CalendarView
import android.widget.ImageButton
import android.widget.ProgressBar
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.example.erpmobile.R
import com.example.erpmobile.activity.MainActivity
import com.example.erpmobile.adapter.BookingsAdapter
import com.example.erpmobile.adapter.CalendarAdapter
import com.example.erpmobile.data.model.Booking
import com.example.erpmobile.data.model.BookingsResponse
import com.example.erpmobile.data.model.CalendarWeek
import com.example.erpmobile.data.network.RetrofitClient
import com.example.erpmobile.utils.DateUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import retrofit2.Response as RetrofitResponse
import java.util.Calendar
import java.util.Date

class BookingsFragment : Fragment() {

    private lateinit var calendarView: CalendarView
    private lateinit var tvSelectedDate: TextView
    private lateinit var tvBookingsCount: TextView
    private lateinit var rvBookingsList: RecyclerView
    private lateinit var rvCalendarGrid: RecyclerView
    private lateinit var tvMonthYear: TextView
    private lateinit var btnPrevMonth: ImageButton
    private lateinit var btnNextMonth: ImageButton
    private lateinit var progressBookings: ProgressBar
    private lateinit var swipeRefresh: SwipeRefreshLayout
    private lateinit var bookingsAdapter: BookingsAdapter

    private var bookingsList: List<Booking> = emptyList()
    private var checkinCountByDate: Map<String, Int> = emptyMap()
    private var checkoutCountByDate: Map<String, Int> = emptyMap()

    private val calendar = Calendar.getInstance()
    private var selectedDate: Calendar? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View = inflater.inflate(R.layout.fragment_bookings, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        calendarView = view.findViewById(R.id.calendarView)
        tvSelectedDate = view.findViewById(R.id.tvSelectedDate)
        tvBookingsCount = view.findViewById(R.id.tvBookingsCount)
        rvBookingsList = view.findViewById(R.id.rvBookingsList)
        rvCalendarGrid = view.findViewById(R.id.rvCalendarGrid)
        tvMonthYear = view.findViewById(R.id.tvMonthYear)
        btnPrevMonth = view.findViewById(R.id.btnPrevMonth)
        btnNextMonth = view.findViewById(R.id.btnNextMonth)
        progressBookings = view.findViewById(R.id.progressBookings)
        swipeRefresh = view.findViewById(R.id.swipeRefresh)
        swipeRefresh.setColorSchemeResources(R.color.primary_color)
        swipeRefresh.setOnRefreshListener { loadBookings() }
        view.findViewById<ImageButton>(R.id.btnBack).setOnClickListener {
            (activity as? MainActivity)?.selectTab(R.id.nav_home)
        }

        tvBookingsCount.text = "Loading bookings..."

        rvCalendarGrid.layoutManager = LinearLayoutManager(requireContext())
        rvBookingsList.layoutManager = LinearLayoutManager(requireContext())
        rvCalendarGrid.isNestedScrollingEnabled = false
        rvBookingsList.isNestedScrollingEnabled = false
        bookingsAdapter = BookingsAdapter(emptyList())
        rvBookingsList.adapter = bookingsAdapter

        updateCalendarDisplay()
        selectTodayDate()

        calendarView.setOnDateChangeListener { _, year, month, dayOfMonth ->
            val cal = Calendar.getInstance().apply { set(year, month, dayOfMonth) }
            onDateSelected(cal.time)
        }

        btnPrevMonth.setOnClickListener {
            calendar.add(Calendar.MONTH, -1)
            updateCalendarDisplay()
            loadBookings()
        }
        btnNextMonth.setOnClickListener {
            calendar.add(Calendar.MONTH, 1)
            updateCalendarDisplay()
            loadBookings()
        }

        loadBookings()
    }

    private fun updateCalendarDisplay() {
        tvMonthYear.text = DateUtils.monthYearFormat.format(calendar.time)
        val weeks = generateCalendarWeeks()
        val adapter = CalendarAdapter(weeks).apply {
            this.selectedDate = this@BookingsFragment.selectedDate
            this.onDateClickListener = { calendarDate -> onDateSelected(calendarDate.date) }
        }
        rvCalendarGrid.adapter = adapter
    }

    private fun generateCalendarWeeks(): List<CalendarWeek> {
        val weeks = mutableListOf<CalendarWeek>()
        val cal = calendar.clone() as Calendar
        cal.set(Calendar.DAY_OF_MONTH, 1)
        val firstDayOfWeek = cal.get(Calendar.DAY_OF_WEEK)
        cal.add(Calendar.DAY_OF_MONTH, -(firstDayOfWeek - Calendar.SUNDAY))

        for (week in 0..5) {
            val weekDates = mutableListOf<CalendarWeek.CalendarDate>()
            for (day in 0..6) {
                val date = cal.clone() as Calendar
                val isCurrentMonth = date.get(Calendar.MONTH) == calendar.get(Calendar.MONTH)
                val dateKey = DateUtils.dateFormat.format(date.time)
                val checkinCount = checkinCountByDate[dateKey] ?: 0
                val checkoutCount = checkoutCountByDate[dateKey] ?: 0
                val hasBookings = checkinCount > 0 || checkoutCount > 0
                weekDates.add(CalendarWeek.CalendarDate(
                    date.get(Calendar.DAY_OF_MONTH),
                    isCurrentMonth,
                    hasBookings,
                    date.time,
                    checkinCount,
                    checkoutCount
                ))
                cal.add(Calendar.DAY_OF_MONTH, 1)
            }
            weeks.add(CalendarWeek(weekDates))
        }
        return weeks
    }

    private fun loadBookings() {
        viewLifecycleOwner.lifecycleScope.launch(Dispatchers.IO) {
            try {
                withContext(Dispatchers.Main) {
                    if (!swipeRefresh.isRefreshing) progressBookings.visibility = View.VISIBLE
                }
                val month = calendar.get(Calendar.MONTH) + 1
                val response: RetrofitResponse<BookingsResponse> =
                    RetrofitClient.apiService.getAllBookings(month)
                withContext(Dispatchers.Main) {
                    progressBookings.visibility = View.GONE
                    swipeRefresh.isRefreshing = false
                    if (response.isSuccessful) {
                        response.body()?.let { body ->
                            bookingsList = body.data ?: emptyList()
                            buildBookingCounts()
                            updateCalendarDisplay()
                            selectTodayDate()
                        } ?: run {
                            tvBookingsCount.text = "No bookings data received"
                        }
                    } else {
                        val err = response.errorBody()?.string() ?: "Unknown error"
                        tvBookingsCount.text = "Failed to load bookings: ${response.code()}\n$err"
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    progressBookings.visibility = View.GONE
                    swipeRefresh.isRefreshing = false
                    tvBookingsCount.text = "Failed to load bookings: ${e.message}"
                    Log.e("BookingsFragment", "Exception loading bookings", e)
                }
            }
        }
    }

    private fun buildBookingCounts() {
        val checkinCounts = mutableMapOf<String, Int>()
        val checkoutCounts = mutableMapOf<String, Int>()
        bookingsList.forEach { booking ->
            booking.checkindate?.let { apiDate ->
                DateUtils.parseApiDate(apiDate)?.let { parsed ->
                    val key = DateUtils.dateFormat.format(parsed)
                    checkinCounts[key] = (checkinCounts[key] ?: 0) + 1
                }
            }
            booking.checkoutdate?.let { apiDate ->
                DateUtils.parseApiDate(apiDate)?.let { parsed ->
                    val key = DateUtils.dateFormat.format(parsed)
                    checkoutCounts[key] = (checkoutCounts[key] ?: 0) + 1
                }
            }
        }
        checkinCountByDate = checkinCounts
        checkoutCountByDate = checkoutCounts
    }

    private fun onDateSelected(date: Date) {
        val selectedDateStr = DateUtils.dateFormat.format(date)
        val displayDateStr = DateUtils.displayDateFormat.format(date)
        selectedDate = Calendar.getInstance().apply { time = date }
        updateCalendarDisplay()
        tvSelectedDate.text = "Selected Date: $displayDateStr"

        val matches = bookingsList.filter { booking ->
            try {
                val isCheckinMatch = booking.checkindate?.let { d ->
                    DateUtils.parseApiDate(d)?.let { p ->
                        DateUtils.dateFormat.format(p) == selectedDateStr
                    }
                } ?: false
                val isCheckoutMatch = booking.checkoutdate?.let { d ->
                    DateUtils.parseApiDate(d)?.let { p ->
                        DateUtils.dateFormat.format(p) == selectedDateStr
                    }
                } ?: false
                isCheckinMatch || isCheckoutMatch
            } catch (e: Exception) {
                Log.e("BookingsFragment", "Error filtering booking ${booking.booking_id}", e)
                false
            }
        }

        if (matches.isNotEmpty()) {
            tvBookingsCount.text = "${matches.size} booking(s) found for $displayDateStr"
            bookingsAdapter.updateBookings(matches)
        } else {
            tvBookingsCount.text = "No bookings found for $displayDateStr"
            bookingsAdapter.updateBookings(emptyList())
        }
    }

    private fun selectTodayDate() {
        onDateSelected(Calendar.getInstance().time)
    }
}
