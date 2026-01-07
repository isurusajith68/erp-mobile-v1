package com.example.erpmobile.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.erpmobile.R
import com.example.erpmobile.data.model.Booking
import com.example.erpmobile.utils.DateUtils

class BookingsAdapter(private var bookings: List<Booking>) :
    RecyclerView.Adapter<BookingsAdapter.BookingViewHolder>() {

    inner class BookingViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvRoomInfo: TextView = view.findViewById(R.id.tvRoomInfo)
        val tvGuestName: TextView = view.findViewById(R.id.tvGuestName)
        val tvGuestEmail: TextView = view.findViewById(R.id.tvGuestEmail)
        val tvCheckinDate: TextView = view.findViewById(R.id.tvCheckinDate)
        val tvCheckinTime: TextView = view.findViewById(R.id.tvCheckinTime)
        val tvCheckoutDate: TextView = view.findViewById(R.id.tvCheckoutDate)
        val tvCheckoutTime: TextView = view.findViewById(R.id.tvCheckoutTime)
        val tvGuestCount: TextView = view.findViewById(R.id.tvGuestCount)
        val tvPrice: TextView = view.findViewById(R.id.tvPrice)
        val tvChannel: TextView = view.findViewById(R.id.tvChannel)
        val tvBookingStatus: TextView = view.findViewById(R.id.tvBookingStatus)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): BookingViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_booking_card, parent, false)
        return BookingViewHolder(view)
    }

    override fun onBindViewHolder(holder: BookingViewHolder, position: Int) {
        val booking = bookings[position]

        // Room information
        holder.tvRoomInfo.text = "Room ${booking.roomno_text} - ${booking.floor_name}, ${booking.building_name}"

        // Guest information
        holder.tvGuestName.text = "${booking.first_name} ${booking.last_name}"
        holder.tvGuestEmail.text = booking.email

        // Check-in information
        holder.tvCheckinDate.text = booking.checkindate ?: "N/A"
        holder.tvCheckinTime.text = DateUtils.formatTimeFromIso(booking.checkintime)

        // Check-out information
        holder.tvCheckoutDate.text = booking.checkoutdate ?: "N/A"
        holder.tvCheckoutTime.text = DateUtils.formatTimeFromIso(booking.checkouttime)

        // Guest count
        holder.tvGuestCount.text = "👥 Adults: ${booking.adultcount}, Children: ${booking.childcount}"

        // Price
        holder.tvPrice.text = "Rs ${booking.price}"

        // Channel
        holder.tvChannel.text = "📺 Channel: ${booking.channel_name}"

        // Status
        if (booking.cancelled) {
            holder.tvBookingStatus.text = "Cancelled"
            holder.tvBookingStatus.setBackgroundResource(R.drawable.status_cancelled_bg)
        } else {
            holder.tvBookingStatus.text = "Active"
            holder.tvBookingStatus.setBackgroundResource(R.drawable.status_active_bg)
        }
    }

    override fun getItemCount() = bookings.size

    fun updateBookings(newBookings: List<Booking>) {
        bookings = newBookings
        notifyDataSetChanged()
    }
}
