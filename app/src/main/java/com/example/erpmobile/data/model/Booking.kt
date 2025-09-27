package com.example.erpmobile.data.model

data class Booking(
    val booking_id: Int,
    val booking_details_id: Int,
    val cancelled: Boolean,
    val checkindate: String,
    val checkoutdate: String,
    val flexibledates: Boolean,
    val first_name: String,
    val last_name: String,
    val email: String,
    val person_id: Int,
    val guest_id: Int,
    val checkintime: String?,
    val checkouttime: String?,
    val room_id: Int,
    val roomno_text: String,
    val invoice_id: Int?,
    val basis: String,
    val adultcount: Int,
    val childcount: Int,
    val price: Int,
    val floor_name: String,
    val building_name: String,
    val channel_name: String,
    val checkindate_original: String,
    val checkoutdate_original: String
)

data class BookingsResponse(
    val success: Boolean,
    val msg: String,
    val data: List<Booking>
)