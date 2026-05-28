package com.example.toktokfood

/**
 * Sidebar destinations for the admin console.
 */
enum class AdminNavDestination(val activityClass: Class<out AdminBaseActivity>) {
    DASHBOARD(AdminDashboardActivity::class.java),
    DISPATCH(AdminDispatchActivity::class.java),
    MERCHANTS(AdminMerchantRequestsActivity::class.java),
    RIDERS(AdminRiderRequestsActivity::class.java),
    ALL_ORDERS(AdminAllOrdersActivity::class.java),
}
