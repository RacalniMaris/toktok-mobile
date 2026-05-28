package com.example.toktokfood

/**
 * Sidebar destinations for the merchant portal.
 */
enum class MerchantNavDestination(val activityClass: Class<out MerchantBaseActivity>) {
    DASHBOARD(MerchantDashboardActivity::class.java),
    ORDERS(MerchantOrdersActivity::class.java),
    ADD_ITEM(MerchantProductEditActivity::class.java),
    VIEW_ITEMS(MerchantProductsActivity::class.java),
}
