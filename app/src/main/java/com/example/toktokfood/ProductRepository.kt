package com.example.toktokfood

import android.content.Context
import com.example.toktokfood.firebase.FirebaseSync
import java.util.UUID

object ProductRepository {

    fun listForMerchant(context: Context, merchantUsername: String): List<Product> {
        val key = merchantUsername.trim()
        if (key.isEmpty()) return emptyList()
        return FirebaseSync.allProducts()
            .filter { it.merchantUsername.equals(key, ignoreCase = true) }
            .sortedBy { it.name.lowercase() }
    }

    fun getById(context: Context, productId: String): Product? =
        FirebaseSync.getProduct(productId)

    fun create(
        context: Context,
        merchantUsername: String,
        name: String,
        pricePhp: Int,
        description: String,
        imageFilePath: String,
    ): Outcome<Product> {
        if (merchantUsername.isBlank()) {
            return err(ErrorCode.BAD_REQUEST, "merchantUsername is required")
        }
        if (name.isBlank()) return err(ErrorCode.BAD_REQUEST, "Product name is required")
        if (pricePhp < 0) return err(ErrorCode.BAD_REQUEST, "Price must be ≥ 0")
        val product = Product(
            id = UUID.randomUUID().toString(),
            merchantUsername = merchantUsername.trim(),
            name = name.trim(),
            pricePhp = pricePhp,
            description = description.trim(),
            imageFilePath = imageFilePath,
            updatedAtMillis = System.currentTimeMillis(),
        )
        FirebaseSync.saveProduct(product)
        return ok(product)
    }

    fun update(
        context: Context,
        productId: String,
        callerUsername: String,
        name: String,
        pricePhp: Int,
        description: String,
        imageFilePath: String,
    ): Outcome<Product> {
        val existing = getById(context, productId)
            ?: return err(ErrorCode.NOT_FOUND, "Product not found")
        if (!existing.merchantUsername.equals(callerUsername, ignoreCase = true)) {
            return err(ErrorCode.FORBIDDEN, "You can only update your own products")
        }
        if (name.isBlank()) return err(ErrorCode.BAD_REQUEST, "Product name is required")
        if (pricePhp < 0) return err(ErrorCode.BAD_REQUEST, "Price must be ≥ 0")
        val updated = existing.copy(
            name = name.trim(),
            pricePhp = pricePhp,
            description = description.trim(),
            imageFilePath = imageFilePath,
            updatedAtMillis = System.currentTimeMillis(),
        )
        FirebaseSync.saveProduct(updated)
        return ok(updated)
    }

    fun delete(
        context: Context,
        productId: String,
        callerUsername: String,
    ): Outcome<Unit> {
        val existing = getById(context, productId)
            ?: return err(ErrorCode.NOT_FOUND, "Product not found")
        if (!existing.merchantUsername.equals(callerUsername, ignoreCase = true)) {
            return err(ErrorCode.FORBIDDEN, "You can only delete your own products")
        }
        FirebaseSync.deleteProduct(productId)
        return ok(Unit)
    }
}
