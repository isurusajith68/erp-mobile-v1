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
    private val isoDateTimeFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.ENGLISH).apply {
        timeZone = TimeZone.getTimeZone("UTC")
    }
    private val timeFormat = SimpleDateFormat("HH:mm", Locale.ENGLISH)

    fun parseApiDate(dateString: String): Date? {
        val cleanDateString = dateString.trim()
        val formatToUse = when {
            cleanDateString.length == 10 && cleanDateString[4] == '-' && cleanDateString[7] == '-' ->
                apiDateFormatAlt3 // yyyy-MM-dd
            cleanDateString.length == 19 && cleanDateString[4] == '-' && cleanDateString[7] == '-' &&
                cleanDateString[10] == ' ' && cleanDateString[13] == ':' && cleanDateString[16] == ':' ->
                apiDateFormatAlt2 // yyyy-MM-dd HH:mm:ss
            cleanDateString.contains(",") ->
                apiDateFormat // dd-MMM-yyyy, HH:mm
            cleanDateString.length == 16 && cleanDateString[2] == '-' && cleanDateString[6] == '-' &&
                cleanDateString[11] == ':' ->
                apiDateFormatAlt // dd-MMM-yyyy HH:mm
            else -> null
        }

        if (formatToUse != null) {
            return try {
                formatToUse.parse(cleanDateString)
            } catch (e: Exception) {
                Log.e("DateUtils", "Failed to parse date: $cleanDateString", e)
                null
            }
        }

        Log.e("DateUtils", "Failed to parse date with any format: $cleanDateString")
        return null
    }

    fun formatTimeFromIso(dateString: String?): String {
        if (dateString.isNullOrBlank()) return "N/A"
        return try {
            isoDateTimeFormat.parse(dateString)?.let { timeFormat.format(it) } ?: "N/A"
        } catch (e: Exception) {
            "N/A"
        }
    }
}
