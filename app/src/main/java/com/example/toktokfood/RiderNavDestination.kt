package com.example.toktokfood

/**
 * Sidebar destinations for the rider portal.
 */
enum class RiderNavDestination(
    val activityClass: Class<out RiderBaseActivity>,
    val ordersMode: RiderOrdersActivity.Mode? = null,
) {
    DASHBOARD(RiderDashboardActivity::class.java),
    AVAILABLE(RiderOrdersActivity::class.java, RiderOrdersActivity.Mode.AVAILABLE),
    ASSIGNED(RiderOrdersActivity::class.java, RiderOrdersActivity.Mode.ASSIGNED),
    HISTORY(RiderOrdersActivity::class.java, RiderOrdersActivity.Mode.HISTORY),
}
