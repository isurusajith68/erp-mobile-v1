package com.example.erpmobile.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.erpmobile.R
import com.example.erpmobile.data.model.CalendarWeek
import java.text.SimpleDateFormat
import java.util.*

class CalendarDateAdapter(private val dates: List<CalendarWeek.CalendarDate>) :
    RecyclerView.Adapter<CalendarDateAdapter.DateViewHolder>() {

    var onDateClickListener: ((CalendarWeek.CalendarDate) -> Unit)? = null
    var selectedDate: Calendar? = null
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH)

    inner class DateViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvDate: TextView = view.findViewById(R.id.tvDate)
        val tvCheckinBadge: TextView = view.findViewById(R.id.tvCheckinBadge)
        val tvCheckoutBadge: TextView = view.findViewById(R.id.tvCheckoutBadge)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): DateViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_calendar_date, parent, false)
        return DateViewHolder(view)
    }

    override fun onBindViewHolder(holder: DateViewHolder, position: Int) {
        val calendarDate = dates[position]

        holder.tvDate.text = calendarDate.day.toString()
        
        // Check if this date is selected
        val isSelected = selectedDate?.let {
            dateFormat.format(it.time) == dateFormat.format(calendarDate.date)
        } ?: false

        // Set appearance based on date properties
        when {
            !calendarDate.isCurrentMonth -> {
                holder.tvDate.alpha = 0.3f
                holder.tvDate.setBackgroundResource(R.drawable.calendar_date_normal)
                holder.tvDate.setTextColor(holder.itemView.resources.getColor(android.R.color.black, holder.itemView.context.theme))
            }
            isSelected -> {
                holder.tvDate.alpha = 1.0f
                holder.tvDate.setBackgroundResource(R.drawable.calendar_date_selected)
                holder.tvDate.setTextColor(holder.itemView.resources.getColor(android.R.color.white, holder.itemView.context.theme))
            }
            calendarDate.hasBookings -> {
                holder.tvDate.alpha = 1.0f
                holder.tvDate.setBackgroundResource(R.drawable.calendar_date_highlighted)
                holder.tvDate.setTextColor(holder.itemView.resources.getColor(android.R.color.white, holder.itemView.context.theme))
            }
            else -> {
                holder.tvDate.alpha = 1.0f
                holder.tvDate.setBackgroundResource(R.drawable.calendar_date_normal)
                holder.tvDate.setTextColor(holder.itemView.resources.getColor(android.R.color.black, holder.itemView.context.theme))
            }
        }

        if (calendarDate.isCurrentMonth && calendarDate.checkinCount > 0) {
            holder.tvCheckinBadge.text = if (calendarDate.checkinCount > 99) "99+" else calendarDate.checkinCount.toString()
            holder.tvCheckinBadge.visibility = View.VISIBLE
        } else {
            holder.tvCheckinBadge.visibility = View.GONE
        }

        if (calendarDate.isCurrentMonth && calendarDate.checkoutCount > 0) {
            holder.tvCheckoutBadge.text = if (calendarDate.checkoutCount > 99) "99+" else calendarDate.checkoutCount.toString()
            holder.tvCheckoutBadge.visibility = View.VISIBLE
        } else {
            holder.tvCheckoutBadge.visibility = View.GONE
        }

        holder.tvDate.setOnClickListener {
            if (calendarDate.isCurrentMonth) {
                onDateClickListener?.invoke(calendarDate)
            }
        }
    }

    override fun getItemCount() = dates.size
}
