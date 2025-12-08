package com.example.erpmobile.utils

import android.util.Log
import java.text.SimpleDateFormat
import java.util.*

object DateUtils {
    private val apiDateFormat = SimpleDateFormat("dd-MMM-yyyy, HH:mm", Locale.ENGLISH)
    private val apiDateFormatAlt = SimpleDateFormat("dd-MMM-yyyy HH:mm", Locale.ENGLISH)
    private val apiDateFormatAlt2 = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.ENGLISH)
    private val apiDateFormatAlt3 = SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH)
    
    val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH)
    val displayDateFormat = SimpleDateFormat("EEEE, MMMM dd, yyyy", Locale.ENGLISH)
    val monthYearFormat = SimpleDateFormat("MMMM yyyy", Locale.ENGLISH)

    /**
     * Parse date string from API in various formats
     */
    fun parseApiDate(dateString: String): Date? {
        val cleanDateString = dateString.trim()
        Log.d("DateUtils", "Attempting to parse cleaned date: '$cleanDateString'")

        // Try manual parsing for "dd-MMM-yyyy, HH:mm" format
        try {
            if (cleanDateString.contains("-") && cleanDateString.contains(",")) {
                val parts = cleanDateString.split(",")
                if (parts.size == 2) {
                    val datePart = parts[0].trim()
                    val timePart = parts[1].trim()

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
                                Log.d("DateUtils", "Manual parsing successful: ${calendar.time}")
                                return calendar.time
                            }
                        }
                    }
                }
            }
        } catch (e: Exception) {
            Log.e("DateUtils", "Manual parsing failed: ${e.message}", e)
        }

        // Try standard formats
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
                    Log.d("DateUtils", "Successfully parsed '$cleanDateString' with pattern '$pattern'")
                    return result
                }
            } catch (e: Exception) {
                Log.d("DateUtils", "Failed to parse '$cleanDateString' with pattern '$pattern': ${e.message}")
            }
        }

        Log.e("DateUtils", "Failed to parse date with any format: $cleanDateString")
        return null
    }
}
