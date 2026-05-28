package com.example.toktokfood

/**
 * A product belongs to a single merchant (its merchantUsername).
 */
data class Product(
    val id: String,
    val merchantUsername: String,
    val name: String,
    val pricePhp: Int,
    val description: String,
    val imageFilePath: String,
    val updatedAtMillis: Long,
)
