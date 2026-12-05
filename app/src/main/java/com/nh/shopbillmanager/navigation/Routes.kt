package com.nh.shopbillmanager.navigation

object Routes {
    const val SPLASH = "splash"
    const val DASHBOARD = "dashboard"
    const val BILLS = "bills"
    const val BILL_DETAILS = "bill_details/{invoiceId}"
    const val CREATE_BILL = "create_bill"
    const val EDIT_DRAFT_BILL = "edit_draft_bill/{invoiceId}"
    const val INVOICE_PREVIEW = "invoice_preview/{invoiceId}"

    const val CUSTOMERS = "customers"
    const val ADD_CUSTOMER = "add_customer"
    const val CUSTOMER_DETAILS = "customer_details/{customerId}"
    const val EDIT_CUSTOMER = "edit_customer/{customerId}"

    const val PRODUCTS = "products"
    const val ADD_PRODUCT = "add_product"
    const val PRODUCT_DETAILS = "product_details/{productId}"
    const val EDIT_PRODUCT = "edit_product/{productId}"

    const val MORE = "more"
    const val CATEGORIES = "categories"
    const val PAYMENTS = "payments"
    const val PAYMENT_HISTORY = "payment_history"
    const val REPORTS = "reports"
    const val SHOP_SETTINGS = "shop_settings"
    const val INVOICE_SETTINGS = "invoice_settings"
    const val BACKUP_RESTORE = "backup_restore"
    const val APP_SETTINGS = "app_settings"
    const val ABOUT = "about"

    fun billDetails(invoiceId: Long) = "bill_details/$invoiceId"
    fun editDraftBill(invoiceId: Long) = "edit_draft_bill/$invoiceId"
    fun invoicePreview(invoiceId: Long) = "invoice_preview/$invoiceId"
    fun customerDetails(customerId: Long) = "customer_details/$customerId"
    fun editCustomer(customerId: Long) = "edit_customer/$customerId"
    fun productDetails(productId: Long) = "product_details/$productId"
    fun editProduct(productId: Long) = "edit_product/$productId"
}
