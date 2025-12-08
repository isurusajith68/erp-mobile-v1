package com.example.erpmobile.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.erpmobile.R
import com.example.erpmobile.data.model.CalendarWeek

class CalendarAdapter(private val weeks: List<CalendarWeek>) :
    RecyclerView.Adapter<CalendarAdapter.WeekViewHolder>() {

    var onDateClickListener: ((CalendarWeek.CalendarDate) -> Unit)? = null
    var selectedDate: java.util.Calendar? = null
    var hasBookingsOnDate: ((java.util.Date) -> Boolean)? = null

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

        val dateAdapter = CalendarDateAdapter(week.dates).apply {
            this.selectedDate = this@CalendarAdapter.selectedDate
            this.hasBookingsOnDate = this@CalendarAdapter.hasBookingsOnDate
            this.onDateClickListener = this@CalendarAdapter.onDateClickListener
        }
        holder.rvDates.layoutManager = GridLayoutManager(holder.itemView.context, 7)
        holder.rvDates.adapter = dateAdapter
    }

    override fun getItemCount() = weeks.size
}
