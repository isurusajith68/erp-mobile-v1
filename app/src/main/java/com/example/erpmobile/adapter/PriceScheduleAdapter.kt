package com.example.erpmobile.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.erpmobile.R
import com.example.erpmobile.data.model.PriceSchedule

class PriceScheduleAdapter(private var schedules: List<PriceSchedule>) :
    RecyclerView.Adapter<PriceScheduleAdapter.PriceScheduleViewHolder>() {

    inner class PriceScheduleViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvScheduleName: TextView = view.findViewById(R.id.tvScheduleName)
        val tvScheduleDates: TextView = view.findViewById(R.id.tvScheduleDates)
        val tvScheduleStatus: TextView = view.findViewById(R.id.tvScheduleStatus)
        val rvRoomPrices: RecyclerView = view.findViewById(R.id.rvRoomPrices)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PriceScheduleViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_price_schedule, parent, false)
        return PriceScheduleViewHolder(view)
    }

    override fun onBindViewHolder(holder: PriceScheduleViewHolder, position: Int) {
        val schedule = schedules[position]
        val start = schedule.formatted_startdate ?: schedule.startdate ?: "-"
        val end = schedule.formatted_enddate ?: schedule.enddate ?: "-"

        holder.tvScheduleName.text = schedule.name ?: "Price Schedule"
        holder.tvScheduleDates.text = "$start to $end"

        if (schedule.is_booking_available == true) {
            holder.tvScheduleStatus.text = "Booking Available"
            holder.tvScheduleStatus.setBackgroundResource(R.drawable.status_active_bg)
        } else {
            holder.tvScheduleStatus.text = "No Booking"
            holder.tvScheduleStatus.setBackgroundResource(R.drawable.status_cancelled_bg)
        }

        holder.rvRoomPrices.layoutManager = LinearLayoutManager(holder.itemView.context)
        holder.rvRoomPrices.adapter = RoomPriceAdapter(schedule.roompricedata)
    }

    override fun getItemCount(): Int = schedules.size

    fun updateSchedules(newSchedules: List<PriceSchedule>) {
        schedules = newSchedules
        notifyDataSetChanged()
    }
}
