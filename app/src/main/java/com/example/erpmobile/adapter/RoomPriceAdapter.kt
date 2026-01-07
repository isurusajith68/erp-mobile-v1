package com.example.erpmobile.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.erpmobile.R
import com.example.erpmobile.data.model.RoomPrice

class RoomPriceAdapter(private var prices: List<RoomPrice>) :
    RecyclerView.Adapter<RoomPriceAdapter.RoomPriceViewHolder>() {

    inner class RoomPriceViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvRoomType: TextView = view.findViewById(R.id.tvRoomType)
        val tvRoomView: TextView = view.findViewById(R.id.tvRoomView)
        val tvRoPrice: TextView = view.findViewById(R.id.tvRoPrice)
        val tvBbPrice: TextView = view.findViewById(R.id.tvBbPrice)
        val tvHbPrice: TextView = view.findViewById(R.id.tvHbPrice)
        val tvFbPrice: TextView = view.findViewById(R.id.tvFbPrice)
        val tvNonrefundRoPrice: TextView = view.findViewById(R.id.tvNonrefundRoPrice)
        val tvNonrefundBbPrice: TextView = view.findViewById(R.id.tvNonrefundBbPrice)
        val tvNonrefundHbPrice: TextView = view.findViewById(R.id.tvNonrefundHbPrice)
        val tvNonrefundFbPrice: TextView = view.findViewById(R.id.tvNonrefundFbPrice)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RoomPriceViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_room_price, parent, false)
        return RoomPriceViewHolder(view)
    }

    override fun onBindViewHolder(holder: RoomPriceViewHolder, position: Int) {
        val item = prices[position]
        holder.tvRoomType.text = item.custom_name ?: "Room"
        holder.tvRoomView.text = item.roomview ?: "-"
        holder.tvRoPrice.text = formatPrice(item.roprice)
        holder.tvBbPrice.text = formatPrice(item.bbprice)
        holder.tvHbPrice.text = formatPrice(item.hbprice)
        holder.tvFbPrice.text = formatPrice(item.fbprice)
        holder.tvNonrefundRoPrice.text = formatPrice(item.nonrefund_roprice)
        holder.tvNonrefundBbPrice.text = formatPrice(item.nonrefund_bbprice)
        holder.tvNonrefundHbPrice.text = formatPrice(item.nonrefund_hbprice)
        holder.tvNonrefundFbPrice.text = formatPrice(item.nonrefund_fbprice)
    }

    override fun getItemCount(): Int = prices.size

    fun updatePrices(newPrices: List<RoomPrice>) {
        prices = newPrices
        notifyDataSetChanged()
    }

    private fun formatPrice(value: Double?): String {
        return value?.let { "Rs ${it.toInt()}" } ?: "N/A"
    }
}
