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
 * Rider screens that share the left sidebar (drawer) navigation.
 */
abstract class RiderBaseActivity : AppCompatActivity() {

    protected lateinit var drawerLayout: DrawerLayout
    private lateinit var navRows: List<RiderNavRow>
    private var selectableItemBackgroundRes = 0

    protected abstract fun contentLayoutId(): Int

    protected abstract fun navigationDestination(): RiderNavDestination

    override fun onCreate(savedInstanceState: android.os.Bundle?) {
        super.onCreate(savedInstanceState)
        if (!RiderSession.isLoggedIn(this)) {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }

        setContentView(R.layout.activity_rider_drawer_shell)
        layoutInflater.inflate(contentLayoutId(), findViewById(R.id.riderContentFrame), true)

        drawerLayout = findViewById(R.id.riderDrawerLayout)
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

    protected fun navigateToRiderDestination(destination: RiderNavDestination) {
        navigateTo(destination)
    }

    protected fun requireApprovedRider(): Boolean {
        val username = RiderSession.getRiderUsername(this)
        if (!RiderApprovalRepository.isApprovedRider(this, username)) {
            android.widget.Toast.makeText(
                this,
                R.string.rider_toast_need_approval,
                android.widget.Toast.LENGTH_LONG,
            ).show()
            startActivity(Intent(this, RiderApplicationActivity::class.java))
            return false
        }
        return true
    }

    private fun resolveSelectableItemBackground() {
        val outValue = TypedValue()
        theme.resolveAttribute(android.R.attr.selectableItemBackground, outValue, true)
        selectableItemBackgroundRes = outValue.resourceId
    }

    private fun bindMenuButton() {
        findViewById<View?>(R.id.btnRiderMenu)?.setOnClickListener { openDrawer() }
    }

    private fun setupDrawerNavigation() {
        bindMenuButton()

        navRows = listOf(
            RiderNavRow(
                rowView = findViewById(R.id.rowNavRiderDashboard),
                destination = RiderNavDestination.DASHBOARD,
                iconRes = R.drawable.ic_dashboard_more,
                labelRes = R.string.rider_nav_dashboard,
            ),
            RiderNavRow(
                rowView = findViewById(R.id.rowNavRiderNearby),
                destination = RiderNavDestination.AVAILABLE,
                iconRes = R.drawable.ic_dashboard_delivery,
                labelRes = R.string.rider_nav_nearby,
            ),
            RiderNavRow(
                rowView = findViewById(R.id.rowNavRiderActive),
                destination = RiderNavDestination.ASSIGNED,
                iconRes = R.drawable.ic_menu_scooter_grey,
                labelRes = R.string.rider_nav_active,
            ),
            RiderNavRow(
                rowView = findViewById(R.id.rowNavRiderHistory),
                destination = RiderNavDestination.HISTORY,
                iconRes = R.drawable.ic_nav_list,
                labelRes = R.string.rider_nav_history,
            ),
            RiderNavRow(
                rowView = findViewById(R.id.rowNavRiderProfile),
                destination = null,
                iconRes = R.drawable.ic_location,
                labelRes = R.string.rider_nav_profile,
                opensProfile = true,
            ),
            RiderNavRow(
                rowView = findViewById(R.id.rowNavRiderLogout),
                destination = null,
                iconRes = R.drawable.ic_nav_person,
                labelRes = R.string.rider_log_out,
            ),
        )

        navRows.forEach { row ->
            val icon = row.rowView.findViewById<ImageView>(R.id.ivRiderNavIcon)
            val label = row.rowView.findViewById<TextView>(R.id.tvRiderNavLabel)
            icon.setImageResource(row.iconRes)
            label.setText(row.labelRes)
            row.rowView.setOnClickListener {
                when {
                    row.opensProfile -> {
                        drawerLayout.closeDrawer(GravityCompat.START)
                        startActivity(Intent(this, RiderApplicationActivity::class.java))
                    }
                    row.destination == null -> {
                        drawerLayout.closeDrawer(GravityCompat.START)
                        performLogout()
                    }
                    else -> navigateTo(row.destination)
                }
            }
        }
    }

    private fun refreshDrawerHeader() {
        val username = RiderSession.getRiderUsername(this)
        val rider = RiderApprovalRepository.getLatestForRider(this, username)
        val drawerMenu = findViewById<View>(R.id.riderDrawerMenu)

        drawerMenu.findViewById<TextView>(R.id.tvDrawerRiderName).text =
            rider?.name?.takeIf { it.isNotBlank() }
                ?: username.ifBlank { getString(R.string.rider_hero_name) }

        val area = rider?.serviceArea?.trim().orEmpty()
        drawerMenu.findViewById<TextView>(R.id.tvDrawerRiderArea).text =
            if (area.isEmpty()) {
                getString(R.string.rider_drawer_no_service_area)
            } else {
                getString(R.string.rider_drawer_service_area, area)
            }
    }

    private fun refreshNavBadges() {
        val username = RiderSession.getRiderUsername(this)
        val rider = RiderApprovalRepository.getLatestForRider(this, username)
        val serviceArea = rider?.serviceArea?.trim().orEmpty()

        val nearbyCount = if (serviceArea.isEmpty()) {
            0
        } else {
            OrderRepository.listAwaitingRiderInArea(this, serviceArea).size
        }
        val activeCount = OrderRepository.listAssignedToRider(this, username).size

        navRows.find { it.destination == RiderNavDestination.AVAILABLE }?.let { row ->
            row.rowView.findViewById<TextView>(R.id.tvRiderNavLabel).text =
                getString(R.string.rider_nav_nearby) +
                    if (nearbyCount > 0) " ($nearbyCount)" else ""
        }

        navRows.find { it.destination == RiderNavDestination.ASSIGNED }?.let { row ->
            row.rowView.findViewById<TextView>(R.id.tvRiderNavLabel).text =
                getString(R.string.rider_nav_active) +
                    if (activeCount > 0) " ($activeCount)" else ""
        }
    }

    private fun highlightCurrentDestination() {
        val current = navigationDestination()
        val accent = ContextCompat.getColor(this, R.color.dashboard_banner_blue)
        val defaultColor = ContextCompat.getColor(this, R.color.text_primary)

        navRows.forEach { row ->
            val selected = row.destination == current
            row.rowView.setBackgroundResource(
                if (selected) R.drawable.bg_rider_nav_selected else selectableItemBackgroundRes,
            )

            val color = if (selected) accent else defaultColor
            row.rowView.findViewById<ImageView>(R.id.ivRiderNavIcon)
                .setColorFilter(color, PorterDuff.Mode.SRC_IN)
            row.rowView.findViewById<TextView>(R.id.tvRiderNavLabel).setTextColor(color)
        }
    }

    private fun navigateTo(destination: RiderNavDestination) {
        drawerLayout.closeDrawer(GravityCompat.START)
        if (navigationDestination() == destination) return

        if (destination != RiderNavDestination.DASHBOARD && !requireApprovedRider()) return

        val target = destination.activityClass
        val intent = Intent(this, target)
        destination.ordersMode?.let {
            intent.putExtra(RiderOrdersActivity.EXTRA_MODE, it.name)
        }

        when {
            this::class.java == target -> return
            destination == RiderNavDestination.DASHBOARD -> {
                startActivity(
                    intent.apply {
                        flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                    },
                )
                finish()
            }
            this is RiderDashboardActivity -> {
                startActivity(intent)
            }
            else -> {
                startActivity(intent)
                finish()
            }
        }
    }

    private fun performLogout() {
        RiderSession.logOut(this)
        com.google.firebase.auth.FirebaseAuth.getInstance().signOut()
        startActivity(
            Intent(this, LoginActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            },
        )
        finish()
    }

    private data class RiderNavRow(
        val rowView: View,
        val destination: RiderNavDestination?,
        val iconRes: Int,
        val labelRes: Int,
        val opensProfile: Boolean = false,
    )
}
