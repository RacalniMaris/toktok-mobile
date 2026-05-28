package com.example.toktokfood

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import coil.load
import coil.transform.RoundedCornersTransformation
import java.io.File

class MerchantProductsActivity : MerchantBaseActivity() {

    private lateinit var adapter: ProductsAdapter

    override fun contentLayoutId(): Int = R.layout.activity_merchant_products

    override fun navigationDestination(): MerchantNavDestination = MerchantNavDestination.VIEW_ITEMS

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        findViewById<TextView>(R.id.btnProductsAdd).setOnClickListener {
            startActivity(Intent(this, MerchantProductEditActivity::class.java))
        }

        val rv = findViewById<RecyclerView>(R.id.rvMerchantProducts)
        rv.layoutManager = LinearLayoutManager(this)
        adapter = ProductsAdapter()
        rv.adapter = adapter
    }

    override fun onResume() {
        super.onResume()
        val username = MerchantSession.getMerchantAccountId(this)
        if (!MerchantApprovalRepository.canMerchantSell(this, username)) {
            Toast.makeText(this, R.string.merchant_toast_need_approval, Toast.LENGTH_LONG).show()
            finish()
            return
        }
        val rows = ProductRepository.listForMerchant(this, username)
        adapter.update(rows)
        findViewById<TextView>(R.id.tvProductsEmpty).visibility =
            if (rows.isEmpty()) View.VISIBLE else View.GONE
    }

    private inner class ProductsAdapter : RecyclerView.Adapter<ProductsAdapter.VH>() {
        private var rows: List<Product> = emptyList()
        fun update(list: List<Product>) {
            rows = list
            notifyDataSetChanged()
        }

        inner class VH(view: View) : RecyclerView.ViewHolder(view) {
            val image: ImageView = view.findViewById(R.id.ivProductRowImage)
            val name: TextView = view.findViewById(R.id.tvProductRowName)
            val desc: TextView = view.findViewById(R.id.tvProductRowDesc)
            val price: TextView = view.findViewById(R.id.tvProductRowPrice)
            val edit: TextView = view.findViewById(R.id.btnProductRowEdit)
            val delete: TextView = view.findViewById(R.id.btnProductRowDelete)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            val v = LayoutInflater.from(parent.context)
                .inflate(R.layout.item_merchant_product, parent, false)
            return VH(v)
        }

        override fun onBindViewHolder(holder: VH, position: Int) {
            val p = rows[position]
            val radius = 8f * holder.itemView.resources.displayMetrics.density
            val file = File(p.imageFilePath)
            if (file.isFile) {
                holder.image.load(file) {
                    crossfade(true)
                    placeholder(R.drawable.ic_food)
                    error(R.drawable.ic_food)
                    transformations(RoundedCornersTransformation(radius))
                }
            } else {
                holder.image.setImageResource(R.drawable.ic_food)
            }
            holder.name.text = p.name
            holder.desc.text = p.description.ifBlank { "—" }
            holder.price.text = "PHP ${p.pricePhp}"

            holder.edit.setOnClickListener {
                startActivity(
                    Intent(this@MerchantProductsActivity, MerchantProductEditActivity::class.java)
                        .putExtra(MerchantProductEditActivity.EXTRA_PRODUCT_ID, p.id),
                )
            }
            holder.delete.setOnClickListener {
                AlertDialog.Builder(this@MerchantProductsActivity)
                    .setTitle("Delete ${p.name}?")
                    .setMessage("This removes the product from your menu.")
                    .setNegativeButton("Cancel", null)
                    .setPositiveButton("Delete") { _, _ ->
                        val outcome = ProductRepository.delete(
                            context = this@MerchantProductsActivity,
                            productId = p.id,
                            callerUsername = MerchantSession.getMerchantAccountId(this@MerchantProductsActivity),
                        )
                        when (outcome) {
                            is Outcome.Ok -> {
                                Toast.makeText(this@MerchantProductsActivity, "Deleted.", Toast.LENGTH_SHORT).show()
                                onResume()
                            }
                            is Outcome.Err -> {
                                Toast.makeText(this@MerchantProductsActivity, outcome.message, Toast.LENGTH_LONG).show()
                            }
                        }
                    }
                    .show()
            }
        }

        override fun getItemCount(): Int = rows.size
    }
}
