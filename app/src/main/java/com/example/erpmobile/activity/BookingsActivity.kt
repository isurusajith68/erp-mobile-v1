package com.example.erpmobile.activity

import android.os.Bundle
import android.util.Log
import android.widget.Button
import android.widget.CalendarView
import android.widget.FrameLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.erpmobile.R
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
import java.util.*

class BookingsActivity : AppCompatActivity() {

    private lateinit var calendarView: CalendarView
    private lateinit var tvSelectedDate: TextView
    private lateinit var tvBookingsCount: TextView
    private lateinit var rvBookingsList: RecyclerView
    private lateinit var rvCalendarGrid: RecyclerView
    private lateinit var tvMonthYear: TextView
    private lateinit var btnPrevMonth: Button
    private lateinit var btnNextMonth: Button
    private lateinit var loadingOverlay: FrameLayout
    private lateinit var bookingsAdapter: BookingsAdapter

    private var bookingsList: List<Booking> = emptyList()
    private var checkinCountByDate: Map<String, Int> = emptyMap()
    private var checkoutCountByDate: Map<String, Int> = emptyMap()

    private val calendar = Calendar.getInstance()
    private var selectedDate: Calendar? = null

    private fun updateCalendarDisplay() {
        tvMonthYear.text = DateUtils.monthYearFormat.format(calendar.time)

        val calendarWeeks = generateCalendarWeeks()
        val adapter = CalendarAdapter(calendarWeeks).apply {
            this.selectedDate = this@BookingsActivity.selectedDate
            this.onDateClickListener = { calendarDate ->
                onDateSelected(calendarDate.date)
            }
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

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_bookings)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = "Bookings Calendar"
        initializeViews()
        setupClickListeners()
        loadBookings()
    }



    private fun initializeViews() {
        calendarView = findViewById(R.id.calendarView)
        tvSelectedDate = findViewById(R.id.tvSelectedDate)
        tvBookingsCount = findViewById(R.id.tvBookingsCount)
        rvBookingsList = findViewById(R.id.rvBookingsList)
        rvCalendarGrid = findViewById(R.id.rvCalendarGrid)
        tvMonthYear = findViewById(R.id.tvMonthYear)
        btnPrevMonth = findViewById(R.id.btnPrevMonth)
        btnNextMonth = findViewById(R.id.btnNextMonth)
        loadingOverlay = findViewById(R.id.loadingOverlay)

        tvBookingsCount.text = "Loading bookings..."

        rvCalendarGrid.layoutManager = LinearLayoutManager(this)
        rvBookingsList.layoutManager = LinearLayoutManager(this)
        rvCalendarGrid.isNestedScrollingEnabled = false
        rvBookingsList.isNestedScrollingEnabled = false
        bookingsAdapter = BookingsAdapter(emptyList())
        rvBookingsList.adapter = bookingsAdapter

        updateCalendarDisplay()
        
        selectTodayDate()
    }

    private fun setupClickListeners() {

        calendarView.setOnDateChangeListener { _, year, month, dayOfMonth ->
            val selectedDate = Calendar.getInstance().apply {
                set(year, month, dayOfMonth)
            }
            onDateSelected(selectedDate.time)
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
    }

    private fun loadBookings() {
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                withContext(Dispatchers.Main) {
                    loadingOverlay.visibility = android.view.View.VISIBLE
                }
                val month = calendar.get(Calendar.MONTH) + 1
                val response: RetrofitResponse<BookingsResponse> =
                    RetrofitClient.apiService.getAllBookings(month)
                Log.d("BookingsActivity", "API Response: $response")
                withContext(Dispatchers.Main) {
                    loadingOverlay.visibility = android.view.View.GONE
                    if (response.isSuccessful) {
                        response.body()?.let { bookingsResponse ->
                            bookingsList = bookingsResponse.data ?: emptyList()
                            buildBookingCounts()
                            highlightBookingDates()
                            selectTodayDate()
                        } ?: run {
                            tvBookingsCount.text = "No bookings data received"
                            Log.e("BookingsActivity", "Response body is null")
                        }
                    } else {
                        val errorMessage = response.errorBody()?.string() ?: "Unknown error"
                        tvBookingsCount.text = "Failed to load bookings: ${response.code()}\n$errorMessage"
                        Log.e("BookingsActivity", "API Error: ${response.code()} - $errorMessage")
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    loadingOverlay.visibility = android.view.View.GONE
                    tvBookingsCount.text = "Failed to load bookings: ${e.message}"
                    Log.e("BookingsActivity", "Exception loading bookings", e)
                }
            }
        }
    }

    private fun highlightBookingDates() {
        updateCalendarDisplay()
    }

    private fun buildBookingCounts() {
        val checkinCounts = mutableMapOf<String, Int>()
        val checkoutCounts = mutableMapOf<String, Int>()

        bookingsList.forEach { booking ->
            booking.checkindate?.let { apiDateString ->
                DateUtils.parseApiDate(apiDateString)?.let { parsedDate ->
                    val key = DateUtils.dateFormat.format(parsedDate)
                    checkinCounts[key] = (checkinCounts[key] ?: 0) + 1
                }
            }
            booking.checkoutdate?.let { apiDateString ->
                DateUtils.parseApiDate(apiDateString)?.let { parsedDate ->
                    val key = DateUtils.dateFormat.format(parsedDate)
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

        val bookingsForDate = bookingsList.filter { booking ->
            try {
                val isCheckinMatch = booking.checkindate?.let { bookingDate ->
                    DateUtils.parseApiDate(bookingDate)?.let { parsedBookingDate ->
                        DateUtils.dateFormat.format(parsedBookingDate) == selectedDateStr
                    }
                } ?: false

                val isCheckoutMatch = booking.checkoutdate?.let { bookingDate ->
                    DateUtils.parseApiDate(bookingDate)?.let { parsedBookingDate ->
                        DateUtils.dateFormat.format(parsedBookingDate) == selectedDateStr
                    }
                } ?: false

                isCheckinMatch || isCheckoutMatch
            } catch (e: Exception) {
                Log.e("BookingsActivity", "Error filtering booking ${booking.booking_id}: ${booking.checkindate}", e)
                false
            }
        }

        if (bookingsForDate.isNotEmpty()) {
            tvBookingsCount.text = "${bookingsForDate.size} booking(s) found for $displayDateStr"
            bookingsAdapter.updateBookings(bookingsForDate)
        } else {
            tvBookingsCount.text = "No bookings found for $displayDateStr"
            bookingsAdapter.updateBookings(emptyList())
        }
    }
    
    private fun selectTodayDate() {
        val today = Calendar.getInstance().time
        onDateSelected(today)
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
