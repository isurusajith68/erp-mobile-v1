package com.example.erpmobile.activity

import android.os.Bundle
import android.util.Log
import android.widget.Button
import android.widget.CalendarView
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
    private lateinit var bookingsAdapter: BookingsAdapter

    private var bookingsList: List<Booking> = emptyList()

    // Calendar fields
    private val calendar = Calendar.getInstance()
    private var selectedDate: Calendar? = null

    private fun updateCalendarDisplay() {
        tvMonthYear.text = DateUtils.monthYearFormat.format(calendar.time)

        val calendarWeeks = generateCalendarWeeks()
        val adapter = CalendarAdapter(calendarWeeks).apply {
            this.selectedDate = this@BookingsActivity.selectedDate
            this.hasBookingsOnDate = { date -> hasBookingsOnDate(date) }
            this.onDateClickListener = { calendarDate ->
                onDateSelected(calendarDate.date)
            }
        }
        rvCalendarGrid.adapter = adapter
    }

    private fun generateCalendarWeeks(): List<CalendarWeek> {
        val weeks = mutableListOf<CalendarWeek>()
        val cal = calendar.clone() as Calendar

        // Set to first day of month
        cal.set(Calendar.DAY_OF_MONTH, 1)

        // Find the first day of the week for the first week
        val firstDayOfWeek = cal.get(Calendar.DAY_OF_WEEK)
        cal.add(Calendar.DAY_OF_MONTH, -(firstDayOfWeek - Calendar.SUNDAY))

        // Generate 6 weeks (to cover all possible month layouts)
        for (week in 0..5) {
            val weekDates = mutableListOf<CalendarWeek.CalendarDate>()
            for (day in 0..6) {
                val date = cal.clone() as Calendar
                val isCurrentMonth = date.get(Calendar.MONTH) == calendar.get(Calendar.MONTH)
                val hasBookings = hasBookingsOnDate(date.time)

                weekDates.add(CalendarWeek.CalendarDate(
                    date.get(Calendar.DAY_OF_MONTH),
                    isCurrentMonth,
                    hasBookings,
                    date.time
                ))

                cal.add(Calendar.DAY_OF_MONTH, 1)
            }
            weeks.add(CalendarWeek(weekDates))
        }

        return weeks
    }

    private fun hasBookingsOnDate(date: Date): Boolean {
        val dateStr = DateUtils.dateFormat.format(date)
        return getBookingDates().contains(dateStr)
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

        tvBookingsCount.text = "Loading bookings..."

        // Setup RecyclerViews
        rvCalendarGrid.layoutManager = LinearLayoutManager(this)
        rvBookingsList.layoutManager = LinearLayoutManager(this)
        bookingsAdapter = BookingsAdapter(emptyList())
        rvBookingsList.adapter = bookingsAdapter

        // Initialize calendar display
        updateCalendarDisplay()
        
        // Auto-select today's date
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
        }

        btnNextMonth.setOnClickListener {
            calendar.add(Calendar.MONTH, 1)
            updateCalendarDisplay()
        }
    }

    private fun loadBookings() {
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val response: RetrofitResponse<BookingsResponse> = RetrofitClient.apiService.getAllBookings()
                Log.d("BookingsActivity", "API Response: $response")
                withContext(Dispatchers.Main) {
                    if (response.isSuccessful) {
                        response.body()?.let { bookingsResponse ->
                            bookingsList = bookingsResponse.data ?: emptyList()
                            highlightBookingDates()
                            selectTodayDate() // Auto-select today after loading bookings
                            Log.d("BookingsActivity", "Loaded ${bookingsList.size} bookings")
                            // Debug: Log first few booking dates to see format
                            bookingsList.take(3).forEach { booking ->
                                Log.d("BookingsActivity", "Sample booking date: '${booking.checkindate}' for booking ${booking.booking_id}")
                            }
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
                    tvBookingsCount.text = "Failed to load bookings: ${e.message}"
                    Log.e("BookingsActivity", "Exception loading bookings", e)
                }
            }
        }
    }

    private fun highlightBookingDates() {
        // Update calendar display to show booking highlights
        updateCalendarDisplay()
    }

    private fun getBookingDates(): Set<String> {
        return bookingsList.mapNotNull { booking ->
            try {
                // Use checkindate as the booking date - parse from API format and convert to standard format
                booking.checkindate?.let { apiDateString ->
                    DateUtils.parseApiDate(apiDateString)?.let { parsedDate ->
                        DateUtils.dateFormat.format(parsedDate)
                    }
                }
            } catch (e: Exception) {
                Log.e("BookingsActivity", "Error parsing date for booking ${booking.booking_id}: ${booking.checkindate}", e)
                null
            }
        }.toSet()
    }

    private fun onDateSelected(date: Date) {
        val selectedDateStr = DateUtils.dateFormat.format(date)
        val displayDateStr = DateUtils.displayDateFormat.format(date)
        
        // Update selected date in calendar
        selectedDate = Calendar.getInstance().apply { time = date }
        updateCalendarDisplay()

        tvSelectedDate.text = "Selected Date: $displayDateStr"

        val bookingsForDate = bookingsList.filter { booking ->
            try {
                booking.checkindate?.let { bookingDate ->
                    DateUtils.parseApiDate(bookingDate)?.let { parsedBookingDate ->
                        DateUtils.dateFormat.format(parsedBookingDate) == selectedDateStr
                    }
                } ?: false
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