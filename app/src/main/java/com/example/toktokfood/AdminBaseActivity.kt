package com.example.toktokfood

import android.content.Intent
import android.graphics.PorterDuff
import android.util.TypedValue
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.GravityCompat
import androidx.drawerlayout.widget.DrawerLayout

/**
 * Admin screens that share the left sidebar (drawer) navigation.
 */
abstract class AdminBaseActivity : AppCompatActivity() {

    protected lateinit var drawerLayout: DrawerLayout
    private lateinit var navRows: List<AdminNavRow>
    private var selectableItemBackgroundRes = 0

    protected abstract fun contentLayoutId(): Int

    protected abstract fun navigationDestination(): AdminNavDestination

    override fun onCreate(savedInstanceState: android.os.Bundle?) {
        super.onCreate(savedInstanceState)
        if (!AdminSession.isLoggedIn(this)) {
            startActivity(Intent(this, AdminLoginActivity::class.java))
            finish()
            return
        }

        setContentView(R.layout.activity_admin_drawer_shell)
        layoutInflater.inflate(contentLayoutId(), findViewById(R.id.adminContentFrame), true)

        drawerLayout = findViewById(R.id.adminDrawerLayout)
        resolveSelectableItemBackground()
        setupDrawerNavigation()
    }

    override fun onResume() {
        super.onResume()
        if (!::navRows.isInitialized) return
        refreshDrawerHeader()
        refreshNavBadges()
        highlightCurrentDestination()
    }

    protected fun openDrawer() {
        drawerLayout.openDrawer(GravityCompat.START)
    }

    private fun resolveSelectableItemBackground() {
        val outValue = TypedValue()
        theme.resolveAttribute(android.R.attr.selectableItemBackground, outValue, true)
        selectableItemBackgroundRes = outValue.resourceId
    }

    private fun bindMenuButton() {
        findViewById<View?>(R.id.btnAdminMenu)?.setOnClickListener { openDrawer() }
    }

    private fun setupDrawerNavigation() {
        bindMenuButton()

        navRows = listOf(
            AdminNavRow(
                rowView = findViewById(R.id.rowNavAdminDashboard),
                destination = AdminNavDestination.DASHBOARD,
                iconRes = R.drawable.ic_dashboard_more,
                labelRes = R.string.admin_nav_dashboard,
            ),
            AdminNavRow(
                rowView = findViewById(R.id.rowNavAdminDispatch),
                destination = AdminNavDestination.DISPATCH,
                iconRes = R.drawable.ic_dashboard_delivery,
                labelRes = R.string.admin_action_orders,
            ),
            AdminNavRow(
                rowView = findViewById(R.id.rowNavAdminMerchants),
                destination = AdminNavDestination.MERCHANTS,
                iconRes = R.drawable.ic_food,
                labelRes = R.string.admin_action_merchants,
            ),
            AdminNavRow(
                rowView = findViewById(R.id.rowNavAdminRiders),
                destination = AdminNavDestination.RIDERS,
                iconRes = R.drawable.ic_menu_scooter_grey,
                labelRes = R.string.admin_action_users,
            ),
            AdminNavRow(
                rowView = findViewById(R.id.rowNavAdminReports),
                destination = AdminNavDestination.ALL_ORDERS,
                iconRes = R.drawable.ic_nav_list,
                labelRes = R.string.admin_action_reports,
            ),
            AdminNavRow(
                rowView = findViewById(R.id.rowNavAdminLogout),
                destination = null,
                iconRes = R.drawable.ic_nav_person,
                labelRes = R.string.admin_log_out,
            ),
        )

        navRows.forEach { row ->
            val icon = row.rowView.findViewById<ImageView>(R.id.ivAdminNavIcon)
            val label = row.rowView.findViewById<TextView>(R.id.tvAdminNavLabel)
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

    private fun refreshDrawerHeader() {
        findViewById<View>(R.id.adminDrawerMenu)
            .findViewById<TextView>(R.id.tvDrawerAdminName)
            .text = getString(R.string.admin_hero_name)
    }

    private fun refreshNavBadges() {
        val merchantPending = MerchantApprovalRepository.pendingCount(this)
        val riderPending = RiderApprovalRepository.pendingCount(this)

        navRows.find { it.destination == AdminNavDestination.MERCHANTS }?.let { row ->
            val label = row.rowView.findViewById<TextView>(R.id.tvAdminNavLabel)
            label.text = getString(R.string.admin_action_merchants) +
                if (merchantPending > 0) " ($merchantPending)" else ""
        }

        navRows.find { it.destination == AdminNavDestination.RIDERS }?.let { row ->
            val label = row.rowView.findViewById<TextView>(R.id.tvAdminNavLabel)
            label.text = getString(R.string.admin_action_users) +
                if (riderPending > 0) " ($riderPending)" else ""
        }
    }

    private fun highlightCurrentDestination() {
        val current = navigationDestination()
        val accent = ContextCompat.getColor(this, R.color.auth_cta_orange)
        val defaultColor = ContextCompat.getColor(this, R.color.text_primary)

        navRows.forEach { row ->
            val selected = row.destination == current
            row.rowView.setBackgroundResource(
                if (selected) R.drawable.bg_admin_nav_selected else selectableItemBackgroundRes,
            )

            val color = if (selected) accent else defaultColor
            row.rowView.findViewById<ImageView>(R.id.ivAdminNavIcon)
                .setColorFilter(color, PorterDuff.Mode.SRC_IN)
            row.rowView.findViewById<TextView>(R.id.tvAdminNavLabel).setTextColor(color)
        }
    }

    protected fun navigateToAdminDestination(destination: AdminNavDestination) {
        navigateTo(destination)
    }

    private fun navigateTo(destination: AdminNavDestination) {
        drawerLayout.closeDrawer(GravityCompat.START)
        if (navigationDestination() == destination) return

        val target = destination.activityClass
        when {
            this::class.java == target -> return
            destination == AdminNavDestination.DASHBOARD -> {
                startActivity(
                    Intent(this, AdminDashboardActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                    },
                )
                finish()
            }
            this is AdminDashboardActivity -> {
                startActivity(Intent(this, target))
            }
            else -> {
                startActivity(Intent(this, target))
                finish()
            }
        }
    }

    private fun performLogout() {
        AdminSession.setLoggedIn(this, false)
        startActivity(
            Intent(this, LoginActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            },
        )
        finish()
    }

    private data class AdminNavRow(
        val rowView: View,
        val destination: AdminNavDestination?,
        val iconRes: Int,
        val labelRes: Int,
    )
}
