package com.example.erpmobile.data.model

import com.google.gson.annotations.SerializedName

data class PriceScheduleResponse(
    @SerializedName("data") val data: List<PriceSchedule> = emptyList(),
    val success: Boolean = false,
    val totalRecords: Int? = null,
    val totalPages: Int? = null,
    val currentPage: Int? = null
)

data class PriceSchedule(
    val id: Int,
    val startdate: String?,
    val enddate: String?,
    val remarks: String?,
    val property_id: Int?,
    val created_by: Int?,
    val updated_by: Int?,
    val name: String?,
    val formatted_startdate: String?,
    val formatted_enddate: String?,
    val is_booking_available: Boolean?,
    val roompricedata: List<RoomPrice> = emptyList()
)

data class RoomPrice(
    val id: Int,
    val roomclass_id: Int?,
    val roprice: Double?,
    val bbprice: Double?,
    val hbprice: Double?,
    val fbprice: Double?,
    val nonrefund_roprice: Double?,
    val nonrefund_bbprice: Double?,
    val nonrefund_hbprice: Double?,
    val nonrefund_fbprice: Double?,
    val shedule_id: Int?,
    val created_by: Int?,
    val updated_by: Int?,
    val view_id: Int?,
    val createdate: String?,
    val roomview: String?,
    val custom_name: String?
)
