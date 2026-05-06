package com.example.erpmobile.adapter

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.widget.ImageViewCompat
import androidx.recyclerview.widget.RecyclerView
import com.example.erpmobile.R
import com.example.erpmobile.data.model.DashboardCard

class DashboardAdapter(
    private var cards: List<DashboardCard>,
    private val onCardClick: ((DashboardCard) -> Unit)? = null
) : RecyclerView.Adapter<DashboardAdapter.CardViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CardViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_dashboard_card, parent, false)
        return CardViewHolder(view)
    }

    override fun onBindViewHolder(holder: CardViewHolder, position: Int) {
        val card = cards[position]
        val context = holder.itemView.context

        holder.tvTitle.text = card.title
        holder.ivIcon.setImageResource(card.iconRes ?: R.drawable.ic_dashboard)

        val tintRes = card.iconTintRes ?: R.color.icon_tint
        val tintColor = ContextCompat.getColor(context, tintRes)

        ImageViewCompat.setImageTintList(holder.ivIcon, ColorStateList.valueOf(android.graphics.Color.WHITE))
        ViewCompat.setBackgroundTintList(holder.iconCircle, ColorStateList.valueOf(tintColor))

        holder.itemView.setOnClickListener {
            onCardClick?.invoke(card)
        }
    }

    override fun getItemCount(): Int = cards.size

    fun updateCards(newCards: List<DashboardCard>) {
        cards = newCards
        notifyDataSetChanged()
    }

    class CardViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvTitle: TextView = itemView.findViewById(R.id.tvCardTitle)
        val ivIcon: ImageView = itemView.findViewById(R.id.ivCardIcon)
        val iconCircle: FrameLayout = itemView.findViewById(R.id.iconCircle)
    }
}
