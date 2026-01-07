package com.example.erpmobile.data.model

import java.util.Date

/**
 * Represents a week in the calendar view
 */
data class CalendarWeek(
    val dates: List<CalendarDate>
) {
    /**
     * Represents a single date in the calendar
     */
    data class CalendarDate(
        val day: Int,
        val isCurrentMonth: Boolean,
        val hasBookings: Boolean,
        val date: Date,
        val checkinCount: Int,
        val checkoutCount: Int
    )
}
