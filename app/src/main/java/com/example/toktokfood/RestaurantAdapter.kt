package com.example.toktokfood

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import coil.load
import coil.transform.RoundedCornersTransformation

/**
 * Data class representing a restaurant in the app.
 */
data class Restaurant(
    val name: String,
    val cuisine: String,
    val rating: Double,
    val distance: String,
    val deliveryTime: String,
    val deliveryFee: Int,
    val imageUrl: String,
    val opensAt: String = "Opens at 08:00 AM",
    /** When set, [MenuActivity] loads this partner's approved menu from local approvals. */
    val partnerAccountId: String? = null,
)

/**
 * Adapter for displaying restaurants in a RecyclerView.
 */
class RestaurantAdapter(
    private var restaurants: List<Restaurant>,
    private val onItemClick: (Restaurant) -> Unit
) : RecyclerView.Adapter<RestaurantAdapter.RestaurantViewHolder>() {

    class RestaurantViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val imgRestaurant: ImageView = view.findViewById(R.id.imgRestaurant)
        val tvRestaurantName: TextView = view.findViewById(R.id.tvRestaurantName)
        val tvCuisine: TextView = view.findViewById(R.id.tvCuisine)
        val tvRating: TextView = view.findViewById(R.id.tvRating)
        val tvDistance: TextView = view.findViewById(R.id.tvDistance)
        val tvDeliveryTime: TextView = view.findViewById(R.id.tvDeliveryTime)
        val tvDeliveryFee: TextView = view.findViewById(R.id.tvDeliveryFee)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RestaurantViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_restaurant, parent, false)
        return RestaurantViewHolder(view)
    }

    override fun onBindViewHolder(holder: RestaurantViewHolder, position: Int) {
        val restaurant = restaurants[position]
        val radiusPx = 12f * holder.itemView.resources.displayMetrics.density
        holder.imgRestaurant.load(restaurant.imageUrl) {
            crossfade(true)
            placeholder(R.drawable.ic_food)
            error(R.drawable.ic_food)
            transformations(RoundedCornersTransformation(radiusPx))
        }
        holder.tvRestaurantName.text = restaurant.name
        holder.tvCuisine.text = restaurant.cuisine
        holder.tvRating.text = restaurant.rating.toString()
        holder.tvDistance.text = restaurant.distance
        holder.tvDeliveryTime.text = restaurant.deliveryTime
        holder.tvDeliveryFee.text = if (restaurant.deliveryFee == 0) "Free delivery" else "PHP ${restaurant.deliveryFee}"

        holder.itemView.setOnClickListener { onItemClick(restaurant) }
    }

    override fun getItemCount(): Int = restaurants.size

    fun updateData(newRestaurants: List<Restaurant>) {
        restaurants = newRestaurants
        notifyDataSetChanged()
    }
}
