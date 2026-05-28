package com.example.toktokfood

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import coil.load
import coil.transform.RoundedCornersTransformation
import java.io.File

data class FoodItem(
    val name: String,
    val price: Int,
    val imageUrl: String,
    var qty: Int = 0,
    val description: String? = null,
    /**
     * Stable product id when the row comes from an approved merchant's menu.
     * Empty for static demo restaurants where products have no backing record.
     */
    val id: String = "",
)

/**
 * Simple informational food adapter for the merchant menu screen.
 *
 * The bottom cart bar and per-row quantity controls have been removed for
 * now — they will be reintroduced when the cart UI is provided. The
 * `onItemClick` callback is kept so a future cart-add flow can hook in
 * without changing this adapter again.
 */
class FoodAdapter(
    private val items: List<FoodItem>,
    private val onItemClick: ((FoodItem) -> Unit)? = null,
) : RecyclerView.Adapter<FoodAdapter.FoodViewHolder>() {

    class FoodViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val ivFoodPhoto: ImageView = view.findViewById(R.id.ivFoodPhoto)
        val tvFoodName: TextView = view.findViewById(R.id.tvFoodName)
        val tvFoodDesc: TextView = view.findViewById(R.id.tvFoodDesc)
        val tvFoodPrice: TextView = view.findViewById(R.id.tvFoodPrice)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): FoodViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_food, parent, false)
        return FoodViewHolder(view)
    }

    override fun onBindViewHolder(holder: FoodViewHolder, position: Int) {
        val item = items[position]
        val radiusPx = 12f * holder.itemView.resources.displayMetrics.density
        val local = File(item.imageUrl)
        if (local.isFile) {
            holder.ivFoodPhoto.load(local) {
                crossfade(true)
                placeholder(R.drawable.ic_food)
                error(R.drawable.ic_food)
                transformations(RoundedCornersTransformation(radiusPx))
            }
        } else {
            holder.ivFoodPhoto.load(item.imageUrl) {
                crossfade(true)
                placeholder(R.drawable.ic_food)
                error(R.drawable.ic_food)
                transformations(RoundedCornersTransformation(radiusPx))
            }
        }
        holder.tvFoodName.text = item.name
        val desc = item.description?.trim().orEmpty()
        if (desc.isNotEmpty()) {
            holder.tvFoodDesc.visibility = View.VISIBLE
            holder.tvFoodDesc.text = desc
        } else {
            holder.tvFoodDesc.visibility = View.GONE
            holder.tvFoodDesc.text = ""
        }
        holder.tvFoodPrice.text = "from ₱${item.price}.00"

        holder.itemView.setOnClickListener { onItemClick?.invoke(item) }
    }

    override fun getItemCount(): Int = items.size
}
