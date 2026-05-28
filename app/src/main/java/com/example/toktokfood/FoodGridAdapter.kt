package com.example.toktokfood

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import coil.load

class FoodGridAdapter(
    private var restaurants: List<Restaurant>,
    private val onItemClick: (Restaurant) -> Unit
) : RecyclerView.Adapter<FoodGridAdapter.VH>() {

    class VH(view: View) : RecyclerView.ViewHolder(view) {
        val imgFoodGrid: ImageView = view.findViewById(R.id.imgFoodGrid)
        val tvOpensAt: TextView = view.findViewById(R.id.tvOpensAt)
        val tvGridName: TextView = view.findViewById(R.id.tvGridName)
        val tvGridTime: TextView = view.findViewById(R.id.tvGridTime)
        val tvGridDistance: TextView = view.findViewById(R.id.tvGridDistance)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_food_grid, parent, false)
        return VH(view)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val r = restaurants[position]
        holder.imgFoodGrid.load(r.imageUrl) {
            crossfade(true)
            placeholder(R.drawable.ic_food)
            error(R.drawable.ic_food)
        }
        holder.tvOpensAt.text = r.opensAt
        holder.tvGridName.text = r.name
        holder.tvGridTime.text = formatMins(r.deliveryTime)
        holder.tvGridDistance.text = r.distance
        holder.itemView.setOnClickListener { onItemClick(r) }
    }

    override fun getItemCount(): Int = restaurants.size

    fun updateData(newList: List<Restaurant>) {
        restaurants = newList
        notifyDataSetChanged()
    }

    private fun formatMins(deliveryTime: String): String {
        val t = deliveryTime.removePrefix("~").trim()
        return if (t.endsWith(" min") && !t.endsWith(" mins")) {
            t.replace(" min", " mins")
        } else {
            t
        }
    }
}
