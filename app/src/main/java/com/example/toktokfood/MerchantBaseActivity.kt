package com.example.toktokfood

import android.content.Intent
import android.graphics.PorterDuff
import android.util.TypedValue
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.GravityCompat
import androidx.drawerlayout.widget.DrawerLayout
import coil.load
import coil.transform.RoundedCornersTransformation
import java.io.File

/**
 * Merchant screens that share the left sidebar (drawer) navigation.
 */
abstract class MerchantBaseActivity : AppCompatActivity() {

    protected lateinit var drawerLayout: DrawerLayout
    private lateinit var navRows: List<MerchantNavRow>
    private var selectableItemBackgroundRes = 0

    /** Layout inflated into [R.id.merchantContentFrame] (toolbar + body). */
    protected abstract fun contentLayoutId(): Int

    /** Highlights the matching row in the drawer. */
    protected abstract fun navigationDestination(): MerchantNavDestination

    override fun onCreate(savedInstanceState: android.os.Bundle?) {
        super.onCreate(savedInstanceState)
        if (!MerchantSession.isLoggedIn(this)) {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }

        setContentView(R.layout.activity_merchant_drawer_shell)
        layoutInflater.inflate(contentLayoutId(), findViewById(R.id.merchantContentFrame), true)

        drawerLayout = findViewById(R.id.merchantDrawerLayout)
        resolveSelectableItemBackground()
        setupDrawerNavigation()
    }

    override fun onResume() {
        super.onResume()
        if (!::navRows.isInitialized) return
        refreshDrawerHeader()
        highlightCurrentDestination()
    }

    protected fun openDrawer() {
        drawerLayout.openDrawer(GravityCompat.START)
    }

    private fun bindMenuButton() {
        findViewById<View?>(R.id.btnMerchantMenu)?.setOnClickListener { openDrawer() }
    }

    private fun resolveSelectableItemBackground() {
        val outValue = TypedValue()
        theme.resolveAttribute(android.R.attr.selectableItemBackground, outValue, true)
        selectableItemBackgroundRes = outValue.resourceId
    }

    private fun setupDrawerNavigation() {
        bindMenuButton()

        navRows = listOf(
            MerchantNavRow(
                rowView = findViewById(R.id.rowNavDashboard),
                destination = MerchantNavDestination.DASHBOARD,
                iconRes = R.drawable.ic_dashboard_more,
                labelRes = R.string.merchant_nav_dashboard,
            ),
            MerchantNavRow(
                rowView = findViewById(R.id.rowNavOrders),
                destination = MerchantNavDestination.ORDERS,
                iconRes = R.drawable.ic_delivery,
                labelRes = R.string.merchant_nav_orders,
            ),
            MerchantNavRow(
                rowView = findViewById(R.id.rowNavAddItem),
                destination = MerchantNavDestination.ADD_ITEM,
                iconRes = R.drawable.ic_food,
                labelRes = R.string.merchant_nav_add_item,
            ),
            MerchantNavRow(
                rowView = findViewById(R.id.rowNavViewItems),
                destination = MerchantNavDestination.VIEW_ITEMS,
                iconRes = R.drawable.ic_nav_list,
                labelRes = R.string.merchant_nav_view_items,
            ),
            MerchantNavRow(
                rowView = findViewById(R.id.rowNavLogout),
                destination = null,
                iconRes = R.drawable.ic_nav_person,
                labelRes = R.string.merchant_log_out,
            ),
        )

        navRows.forEach { row ->
            val icon = row.rowView.findViewById<ImageView>(R.id.ivMerchantNavIcon)
            val label = row.rowView.findViewById<TextView>(R.id.tvMerchantNavLabel)
            icon.setImageResource(row.iconRes)
            label.setText(row.labelRes)
            row.rowView.setOnClickListener {
                if (row.destination == null) {
                    drawerLayout.closeDrawer(GravityCompat.START)
                    performLogout()
                } else {
                    navigateTo(row.destination)
                }
            }
        }
    }

    private fun highlightCurrentDestination() {
        val current = navigationDestination()
        val orange = ContextCompat.getColor(this, R.color.dashboard_orange)
        val defaultColor = ContextCompat.getColor(this, R.color.text_primary)

        navRows.forEach { row ->
            val selected = row.destination == current
            row.rowView.setBackgroundResource(
                if (selected) R.drawable.bg_merchant_nav_selected else selectableItemBackgroundRes,
            )

            val color = if (selected) orange else defaultColor
            row.rowView.findViewById<ImageView>(R.id.ivMerchantNavIcon)
                .setColorFilter(color, PorterDuff.Mode.SRC_IN)
            row.rowView.findViewById<TextView>(R.id.tvMerchantNavLabel).setTextColor(color)
        }
    }

    private fun refreshDrawerHeader() {
        val drawerMenu = findViewById<View>(R.id.merchantDrawerMenu)
        val username = MerchantSession.getMerchantAccountId(this)
        val latest = MerchantApprovalRepository.getLatestForMerchant(this, username)
        drawerMenu.findViewById<TextView>(R.id.tvDrawerMerchantName).text =
            latest?.merchantName?.takeIf { it.isNotBlank() }
                ?: getString(R.string.merchant_hero_store_name)

        val logoView = drawerMenu.findViewById<ImageView>(R.id.ivDrawerMerchantLogo)
        val radius = 10f * resources.displayMetrics.density
        val logoFile = latest?.logoFilePath?.takeIf { it.isNotBlank() }?.let { File(it) }
        if (logoFile != null && logoFile.isFile) {
            logoView.load(logoFile) {
                crossfade(true)
                placeholder(R.drawable.ic_food)
                error(R.drawable.ic_food)
                transformations(RoundedCornersTransformation(radius))
            }
        } else {
            logoView.setImageResource(R.drawable.ic_food)
        }
    }

    private fun navigateTo(destination: MerchantNavDestination) {
        drawerLayout.closeDrawer(GravityCompat.START)
        if (navigationDestination() == destination) return

        if (destination != MerchantNavDestination.DASHBOARD &&
            !MerchantApprovalRepository.canMerchantSell(
                this,
                MerchantSession.getMerchantAccountId(this),
            )
        ) {
            Toast.makeText(this, R.string.merchant_toast_need_approval, Toast.LENGTH_LONG).show()
            startActivity(Intent(this, MerchantSubmitApprovalActivity::class.java))
            return
        }

        val target = destination.activityClass
        when {
            this::class.java == target -> return
            destination == MerchantNavDestination.DASHBOARD -> {
                startActivity(
                    Intent(this, MerchantDashboardActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                    },
                )
                finish()
            }
            this is MerchantDashboardActivity -> {
                startActivity(Intent(this, target))
            }
            else -> {
                startActivity(Intent(this, target))
                finish()
            }
        }
    }

    private fun performLogout() {
        MerchantSession.logOut(this)
        com.google.firebase.auth.FirebaseAuth.getInstance().signOut()
        startActivity(
            Intent(this, LoginActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            },
        )
        finish()
    }

    private data class MerchantNavRow(
        val rowView: View,
        val destination: MerchantNavDestination?,
        val iconRes: Int,
        val labelRes: Int,
    )
}
