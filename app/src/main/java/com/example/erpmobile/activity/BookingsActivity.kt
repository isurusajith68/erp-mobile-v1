package com.example.erpmobile.activity

import android.graphics.Color
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.CalendarView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.erpmobile.R
import com.example.erpmobile.data.network.RetrofitClient
import com.example.erpmobile.data.model.Booking
import com.example.erpmobile.data.model.BookingsResponse
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import retrofit2.Response as RetrofitResponse
import java.text.SimpleDateFormat
import java.util.*

class BookingsActivity : AppCompatActivity() {

    private lateinit var calendarView: CalendarView
    private lateinit var tvSelectedDate: TextView
    private lateinit var tvBookingsList: TextView
    private lateinit var rvCalendarGrid: RecyclerView
    private lateinit var tvMonthYear: TextView
    private lateinit var btnPrevMonth: Button
    private lateinit var btnNextMonth: Button

    private var bookingsList: List<Booking> = emptyList()
    private val apiDateFormat = SimpleDateFormat("dd-MMM-yyyy, HH:mm", Locale.ENGLISH)
    private val apiDateFormatAlt = SimpleDateFormat("dd-MMM-yyyy HH:mm", Locale.ENGLISH) // Alternative without comma
    private val apiDateFormatAlt2 = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.ENGLISH) // ISO format
    private val apiDateFormatAlt3 = SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH) // Date only
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH)
    private val displayDateFormat = SimpleDateFormat("EEEE, MMMM dd, yyyy", Locale.ENGLISH)

    // Calendar fields
    private val calendar = Calendar.getInstance()
    private val monthYearFormat = SimpleDateFormat("MMMM yyyy", Locale.ENGLISH)
    private var selectedDate: Calendar? = null

    private fun updateCalendarDisplay() {
        tvMonthYear.text = monthYearFormat.format(calendar.time)

        val calendarWeeks = generateCalendarWeeks()
        val adapter = CalendarAdapter(calendarWeeks)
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
            val weekDates = mutableListOf<CalendarDate>()
            for (day in 0..6) {
                val date = cal.clone() as Calendar
                val isCurrentMonth = date.get(Calendar.MONTH) == calendar.get(Calendar.MONTH)
                val hasBookings = hasBookingsOnDate(date.time)

                weekDates.add(CalendarDate(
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
        val dateStr = dateFormat.format(date)
        return getBookingDates().contains(dateStr)
    }

    // Data classes for calendar
    data class CalendarDate(
        val day: Int,
        val isCurrentMonth: Boolean,
        val hasBookings: Boolean,
        val date: Date
    )

    data class CalendarWeek(
        val dates: List<CalendarDate>
    )

    // RecyclerView Adapter for booking dates
    private inner class BookingDatesAdapter(private val dates: List<String>) :
        RecyclerView.Adapter<BookingDatesAdapter.ViewHolder>() {

        inner class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
            val tvDay: TextView = view.findViewById(R.id.tvDay)
            val tvMonth: TextView = view.findViewById(R.id.tvMonth)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val view = LayoutInflater.from(parent.context)
                .inflate(R.layout.item_booking_date, parent, false)
            return ViewHolder(view)
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val dateStr = dates[position]
            try {
                val date = dateFormat.parse(dateStr)
                val calendar = Calendar.getInstance().apply { time = date ?: Date() }

                holder.tvDay.text = calendar.get(Calendar.DAY_OF_MONTH).toString()
                holder.tvMonth.text = SimpleDateFormat("MMM", Locale.ENGLISH).format(date ?: Date())

                holder.itemView.setOnClickListener {
                    onDateSelected(date ?: Date())
                }
            } catch (e: Exception) {
                holder.tvDay.text = "?"
                holder.tvMonth.text = "ERR"
                Log.e("BookingsActivity", "Error binding date: $dateStr", e)
            }
        }

        override fun getItemCount() = dates.size
    }

    private fun parseApiDate(dateString: String): Date? {
        val cleanDateString = dateString.trim()
        Log.d("BookingsActivity", "Attempting to parse cleaned date: '$cleanDateString'")

        // Try manual parsing for the specific format: "26-Sep-2025, 00:00"
        try {
            if (cleanDateString.contains("-") && cleanDateString.contains(",")) {
                val parts = cleanDateString.split(",")
                if (parts.size == 2) {
                    val datePart = parts[0].trim() // "26-Sep-2025"
                    val timePart = parts[1].trim() // "00:00"

                    val dateParts = datePart.split("-")
                    if (dateParts.size == 3) {
                        val day = dateParts[0].toIntOrNull()
                        val monthStr = dateParts[1]
                        val year = dateParts[2].toIntOrNull()

                        val timeParts = timePart.split(":")
                        val hour = if (timeParts.size >= 1) timeParts[0].toIntOrNull() ?: 0 else 0
                        val minute = if (timeParts.size >= 2) timeParts[1].toIntOrNull() ?: 0 else 0

                        if (day != null && year != null) {
                            val month = when (monthStr.lowercase()) {
                                "jan" -> 0
                                "feb" -> 1
                                "mar" -> 2
                                "apr" -> 3
                                "may" -> 4
                                "jun" -> 5
                                "jul" -> 6
                                "aug" -> 7
                                "sep" -> 8
                                "oct" -> 9
                                "nov" -> 10
                                "dec" -> 11
                                else -> null
                            }

                            if (month != null) {
                                val calendar = Calendar.getInstance()
                                calendar.set(year, month, day, hour, minute, 0)
                                calendar.set(Calendar.MILLISECOND, 0)
                                Log.d("BookingsActivity", "Manual parsing successful: ${calendar.time}")
                                return calendar.time
                            }
                        }
                    }
                }
            }
        } catch (e: Exception) {
            Log.e("BookingsActivity", "Manual parsing failed: ${e.message}", e)
        }

        // Fallback to SimpleDateFormat approaches
        val formats = listOf(
            apiDateFormat to "dd-MMM-yyyy, HH:mm",
            apiDateFormatAlt to "dd-MMM-yyyy HH:mm",
            apiDateFormatAlt2 to "yyyy-MM-dd HH:mm:ss",
            apiDateFormatAlt3 to "yyyy-MM-dd"
        )

        for ((format, pattern) in formats) {
            try {
                val result = format.parse(cleanDateString)
                if (result != null) {
                    Log.d("BookingsActivity", "Successfully parsed '$cleanDateString' with pattern '$pattern'")
                    return result
                }
            } catch (e: Exception) {
                Log.d("BookingsActivity", "Failed to parse '$cleanDateString' with pattern '$pattern': ${e.message}")
            }
        }

        Log.e("BookingsActivity", "Failed to parse date with any format: $cleanDateString")
        return null
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_bookings)

        // Enable action bar back button
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = "Bookings Calendar"

        // Test date parsing
        testDateParsing()

        initializeViews()
        setupClickListeners()
        loadBookings()
    }

    private fun testDateParsing() {
        val testDate = "26-Sep-2025, 00:00"
        Log.d("BookingsActivity", "Testing date parsing for: '$testDate'")

        val testFormat = SimpleDateFormat("dd-MMM-yyyy, HH:mm", Locale.ENGLISH)
        try {
            val result = testFormat.parse(testDate)
            Log.d("BookingsActivity", "Test parse successful: $result")
        } catch (e: Exception) {
            Log.e("BookingsActivity", "Test parse failed: ${e.message}", e)
        }
    }

    private fun initializeViews() {
        calendarView = findViewById(R.id.calendarView)
        tvSelectedDate = findViewById(R.id.tvSelectedDate)
        tvBookingsList = findViewById(R.id.tvBookingsList)
        rvCalendarGrid = findViewById(R.id.rvCalendarGrid)
        tvMonthYear = findViewById(R.id.tvMonthYear)
        btnPrevMonth = findViewById(R.id.btnPrevMonth)
        btnNextMonth = findViewById(R.id.btnNextMonth)

        tvBookingsList.text = "Loading bookings..."

        // Setup RecyclerViews
        rvCalendarGrid.layoutManager = LinearLayoutManager(this)

        // Initialize calendar display
        updateCalendarDisplay()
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
                            Log.d("BookingsActivity", "Loaded ${bookingsList.size} bookings")
                            // Debug: Log first few booking dates to see format
                            bookingsList.take(3).forEach { booking ->
                                Log.d("BookingsActivity", "Sample booking date: '${booking.checkindate}' for booking ${booking.booking_id}")
                            }
                        } ?: run {
                            tvBookingsList.text = "No bookings data received"
                            Log.e("BookingsActivity", "Response body is null")
                        }
                    } else {
                        val errorMessage = response.errorBody()?.string() ?: "Unknown error"
                        tvBookingsList.text = "Failed to load bookings: ${response.code()}\n$errorMessage"
                        Log.e("BookingsActivity", "API Error: ${response.code()} - $errorMessage")
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    tvBookingsList.text = "Failed to load bookings: ${e.message}"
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
                    parseApiDate(apiDateString)?.let { parsedDate ->
                        dateFormat.format(parsedDate)
                    }
                }
            } catch (e: Exception) {
                Log.e("BookingsActivity", "Error parsing date for booking ${booking.booking_id}: ${booking.checkindate}", e)
                null
            }
        }.toSet()
    }

    private fun onDateSelected(date: Date) {
        val selectedDateStr = dateFormat.format(date)
        val displayDateStr = displayDateFormat.format(date)

        tvSelectedDate.text = "Selected Date: $displayDateStr"

        val bookingsForDate = bookingsList.filter { booking ->
            try {
                booking.checkindate?.let { bookingDate ->
                    parseApiDate(bookingDate)?.let { parsedBookingDate ->
                        dateFormat.format(parsedBookingDate) == selectedDateStr
                    }
                } ?: false
            } catch (e: Exception) {
                Log.e("BookingsActivity", "Error filtering booking ${booking.booking_id}: ${booking.checkindate}", e)
                false
            }
        }

        if (bookingsForDate.isNotEmpty()) {
            val bookingsText = buildString {
                append("📅 Bookings for $displayDateStr:\n\n")
                bookingsForDate.forEach { booking ->
                    append("🏢 Room: ${booking.roomno_text} (${booking.floor_name}, ${booking.building_name})\n")
                    append("👤 Guest: ${booking.first_name} ${booking.last_name}\n")
                    append("📧 Email: ${booking.email}\n")
                    append("� Check-in: ${booking.checkindate} at ${booking.checkintime ?: "N/A"}\n")
                    append("� Check-out: ${booking.checkoutdate} at ${booking.checkouttime ?: "N/A"}\n")
                    append("� Adults: ${booking.adultcount}, Children: ${booking.childcount}\n")
                    append("� Price: ${booking.price}\n")
                    append("📺 Channel: ${booking.channel_name}\n")
                    append("📊 Status: ${if (booking.cancelled) "Cancelled" else "Active"}\n")
                }
            }
            tvBookingsList.text = bookingsText
        } else {
            tvBookingsList.text = "📅 No bookings found for $displayDateStr"
        }
    }

    private inner class CalendarAdapter(private val weeks: List<CalendarWeek>) :
        RecyclerView.Adapter<CalendarAdapter.WeekViewHolder>() {

        inner class WeekViewHolder(view: View) : RecyclerView.ViewHolder(view) {
            val rvDates: RecyclerView = view.findViewById(R.id.rvCalendarDates)
            val dayLabelsContainer: LinearLayout = view.findViewById(R.id.dayLabelsContainer)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): WeekViewHolder {
            val view = LayoutInflater.from(parent.context)
                .inflate(R.layout.item_calendar_week, parent, false)
            return WeekViewHolder(view)
        }

        override fun onBindViewHolder(holder: WeekViewHolder, position: Int) {
            val week = weeks[position]

            // Show day labels only for the first week
            holder.dayLabelsContainer.visibility = if (position == 0) View.VISIBLE else View.GONE

            val dateAdapter = CalendarDateAdapter(week.dates)
            holder.rvDates.layoutManager = androidx.recyclerview.widget.GridLayoutManager(holder.itemView.context, 7)
            holder.rvDates.adapter = dateAdapter
        }

        override fun getItemCount() = weeks.size
    }

    private inner class CalendarDateAdapter(private val dates: List<CalendarDate>) :
        RecyclerView.Adapter<CalendarDateAdapter.DateViewHolder>() {

        inner class DateViewHolder(view: View) : RecyclerView.ViewHolder(view) {
            val tvDate: TextView = view.findViewById(R.id.tvDate)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): DateViewHolder {
            val view = LayoutInflater.from(parent.context)
                .inflate(R.layout.item_calendar_date, parent, false)
            return DateViewHolder(view)
        }

        override fun onBindViewHolder(holder: DateViewHolder, position: Int) {
            val calendarDate = dates[position]

            holder.tvDate.text = calendarDate.day.toString()

            // Set appearance based on date properties
            when {
                !calendarDate.isCurrentMonth -> {
                    holder.tvDate.alpha = 0.3f
                    holder.tvDate.setBackgroundResource(R.drawable.calendar_date_normal)
                }
                calendarDate.hasBookings -> {
                    holder.tvDate.alpha = 1.0f
                    holder.tvDate.setBackgroundResource(R.drawable.calendar_date_highlighted)
                    holder.tvDate.setTextColor(resources.getColor(android.R.color.white, theme))
                }
                else -> {
                    holder.tvDate.alpha = 1.0f
                    holder.tvDate.setBackgroundResource(R.drawable.calendar_date_normal)
                    holder.tvDate.setTextColor(resources.getColor(android.R.color.black, theme))
                }
            }

            holder.tvDate.setOnClickListener {
                if (calendarDate.isCurrentMonth) {
                    onDateSelected(calendarDate.date)
                }
            }
        }

        override fun getItemCount() = dates.size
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