package com.example.toktokfood

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import coil.load
import java.io.File

class MerchantProductEditActivity : MerchantBaseActivity() {

    private var pickedImageUri: Uri? = null
    private var editingProduct: Product? = null

    override fun contentLayoutId(): Int = R.layout.activity_merchant_product_edit

    override fun navigationDestination(): MerchantNavDestination {
        return if (intent.getStringExtra(EXTRA_PRODUCT_ID) != null) {
            MerchantNavDestination.VIEW_ITEMS
        } else {
            MerchantNavDestination.ADD_ITEM
        }
    }

    private val pickImage = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            pickedImageUri = uri
            findViewById<ImageView>(R.id.ivProductEditImage).load(uri) {
                crossfade(true)
                placeholder(R.drawable.ic_food)
                error(R.drawable.ic_food)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        findViewById<TextView>(R.id.btnProductEditBack).setOnClickListener { finish() }

        val productId = intent.getStringExtra(EXTRA_PRODUCT_ID)
        if (productId != null) {
            val existing = ProductRepository.getById(this, productId)
            if (existing == null) {
                Toast.makeText(this, "Product not found.", Toast.LENGTH_SHORT).show()
                finish()
                return
            }
            editingProduct = existing
            findViewById<TextView>(R.id.tvProductEditTitle).text = "Edit product"
            findViewById<EditText>(R.id.etProductEditName).setText(existing.name)
            findViewById<EditText>(R.id.etProductEditPrice).setText(existing.pricePhp.toString())
            findViewById<EditText>(R.id.etProductEditDescription).setText(existing.description)
            val imageView = findViewById<ImageView>(R.id.ivProductEditImage)
            val file = File(existing.imageFilePath)
            if (file.isFile) {
                imageView.load(file) {
                    crossfade(true)
                    placeholder(R.drawable.ic_food)
                    error(R.drawable.ic_food)
                }
            }
        }

        val imageView = findViewById<ImageView>(R.id.ivProductEditImage)
        imageView.setOnClickListener { pickImage.launch("image/*") }

        findViewById<TextView>(R.id.btnProductEditSave).setOnClickListener { save() }
    }

    private fun save() {
        val name = findViewById<EditText>(R.id.etProductEditName).text?.toString().orEmpty().trim()
        val priceRaw = findViewById<EditText>(R.id.etProductEditPrice).text?.toString().orEmpty().trim()
        val price = priceRaw.toIntOrNull()
        val description = findViewById<EditText>(R.id.etProductEditDescription).text?.toString().orEmpty().trim()
        if (name.isEmpty()) {
            Toast.makeText(this, "Enter a product name.", Toast.LENGTH_SHORT).show()
            return
        }
        if (price == null || price < 0) {
            Toast.makeText(this, "Enter a valid PHP price.", Toast.LENGTH_SHORT).show()
            return
        }
        val username = MerchantSession.getMerchantAccountId(this)
        if (!MerchantApprovalRepository.canMerchantSell(this, username)) {
            Toast.makeText(this, R.string.merchant_toast_need_approval, Toast.LENGTH_LONG).show()
            return
        }

        val finalImagePath: String = when {
            pickedImageUri != null -> persistImage(pickedImageUri!!)
            editingProduct != null -> editingProduct!!.imageFilePath
            else -> ""
        }

        val outcome = if (editingProduct == null) {
            ProductRepository.create(
                context = this,
                merchantUsername = username,
                name = name,
                pricePhp = price,
                description = description,
                imageFilePath = finalImagePath,
            )
        } else {
            ProductRepository.update(
                context = this,
                productId = editingProduct!!.id,
                callerUsername = username,
                name = name,
                pricePhp = price,
                description = description,
                imageFilePath = finalImagePath,
            )
        }
        when (outcome) {
            is Outcome.Ok -> {
                Toast.makeText(this, if (editingProduct == null) "Product added." else "Product updated.", Toast.LENGTH_SHORT).show()
                finish()
            }
            is Outcome.Err -> Toast.makeText(this, outcome.message, Toast.LENGTH_LONG).show()
        }
    }

    private fun persistImage(uri: Uri): String {
        val dir = File(filesDir, "merchant_item_images").apply { mkdirs() }
        val out = File(dir, "${System.currentTimeMillis()}.jpg")
        contentResolver.openInputStream(uri)?.use { input ->
            out.outputStream().use { output -> input.copyTo(output) }
        }
        return out.absolutePath
    }

    companion object {
        const val EXTRA_PRODUCT_ID = "extra_product_id"
    }
}
