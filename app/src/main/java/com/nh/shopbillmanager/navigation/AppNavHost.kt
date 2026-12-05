package com.nh.shopbillmanager.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.nh.shopbillmanager.AppContainer
import com.nh.shopbillmanager.ui.billing.BillDetailsScreen
import com.nh.shopbillmanager.ui.billing.BillingViewModel
import com.nh.shopbillmanager.ui.billing.BillsListScreen
import com.nh.shopbillmanager.ui.billing.CreateEditBillScreen
import com.nh.shopbillmanager.ui.billing.InvoicePreviewScreen
import com.nh.shopbillmanager.ui.customers.AddEditCustomerScreen
import com.nh.shopbillmanager.ui.customers.CustomerDetailsScreen
import com.nh.shopbillmanager.ui.customers.CustomerListScreen
import com.nh.shopbillmanager.ui.customers.CustomersViewModel
import com.nh.shopbillmanager.ui.dashboard.DashboardScreen
import com.nh.shopbillmanager.ui.dashboard.DashboardViewModel
import com.nh.shopbillmanager.ui.dashboard.SplashScreen
import com.nh.shopbillmanager.ui.payments.PaymentHistoryScreen
import com.nh.shopbillmanager.ui.payments.PaymentManagementScreen
import com.nh.shopbillmanager.ui.payments.PaymentsViewModel
import com.nh.shopbillmanager.ui.products.AddEditProductScreen
import com.nh.shopbillmanager.ui.products.CategoryManagementScreen
import com.nh.shopbillmanager.ui.products.ProductDetailsScreen
import com.nh.shopbillmanager.ui.products.ProductListScreen
import com.nh.shopbillmanager.ui.products.ProductsViewModel
import com.nh.shopbillmanager.ui.reports.ReportsViewModel
import com.nh.shopbillmanager.ui.reports.SalesReportsScreen
import com.nh.shopbillmanager.ui.settings.AboutScreen
import com.nh.shopbillmanager.ui.settings.AppSettingsScreen
import com.nh.shopbillmanager.ui.settings.BackupRestoreScreen
import com.nh.shopbillmanager.ui.settings.InvoiceSettingsScreen
import com.nh.shopbillmanager.ui.settings.MoreScreen
import com.nh.shopbillmanager.ui.settings.SettingsViewModel
import com.nh.shopbillmanager.ui.settings.ShopSettingsScreen

private data class BottomNavTab(
    val route: String,
    val label: String,
    val icon: ImageVector
)

@Composable
fun AppNavHost(container: AppContainer) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val bottomTabs = listOf(
        BottomNavTab(Routes.DASHBOARD, "Home", Icons.Default.Home),
        BottomNavTab(Routes.BILLS, "Bills", Icons.Default.ReceiptLong),
        BottomNavTab(Routes.CUSTOMERS, "Customers", Icons.Default.People),
        BottomNavTab(Routes.PRODUCTS, "Products", Icons.Default.Inventory2),
        BottomNavTab(Routes.MORE, "More", Icons.Default.MoreHoriz)
    )
    val showBottomBar = currentRoute in bottomTabs.map { it.route }

    val dashboardVm: DashboardViewModel = viewModel(factory = DashboardViewModel.Factory(container))
    val billingVm: BillingViewModel = viewModel(factory = BillingViewModel.Factory(container))
    val customersVm: CustomersViewModel = viewModel(factory = CustomersViewModel.Factory(container))
    val productsVm: ProductsViewModel = viewModel(factory = ProductsViewModel.Factory(container))
    val paymentsVm: PaymentsViewModel = viewModel(factory = PaymentsViewModel.Factory(container))
    val reportsVm: ReportsViewModel = viewModel(factory = ReportsViewModel.Factory(container))
    val settingsVm: SettingsViewModel = viewModel(factory = SettingsViewModel.Factory(container))

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    bottomTabs.forEach { tab ->
                        NavigationBarItem(
                            selected = currentRoute == tab.route,
                            onClick = {
                                navController.navigate(tab.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label) }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding)) {
            NavHost(
                navController = navController,
                startDestination = Routes.SPLASH
            ) {
                composable(Routes.SPLASH) {
                    SplashScreen(
                        onFinished = {
                            navController.navigate(Routes.DASHBOARD) {
                                popUpTo(Routes.SPLASH) { inclusive = true }
                            }
                        }
                    )
                }

                composable(Routes.DASHBOARD) {
                    DashboardScreen(
                        viewModel = dashboardVm,
                        onCreateBill = { navController.navigate(Routes.CREATE_BILL) },
                        onOpenInvoice = { id -> navController.navigate(Routes.billDetails(id)) },
                        onOpenCustomer = { id -> navController.navigate(Routes.customerDetails(id)) },
                        onOpenProduct = { id -> navController.navigate(Routes.productDetails(id)) },
                        onViewAllBills = { navController.navigate(Routes.BILLS) },
                        onViewAllCustomers = { navController.navigate(Routes.CUSTOMERS) }
                    )
                }

                composable(Routes.BILLS) {
                    BillsListScreen(
                        viewModel = billingVm,
                        onCreateBill = { navController.navigate(Routes.CREATE_BILL) },
                        onOpenBill = { id -> navController.navigate(Routes.billDetails(id)) }
                    )
                }

                composable(
                    route = Routes.BILL_DETAILS,
                    arguments = listOf(navArgument("invoiceId") { type = NavType.LongType })
                ) { entry ->
                    val id = entry.arguments?.getLong("invoiceId") ?: 0L
                    BillDetailsScreen(
                        invoiceId = id,
                        viewModel = billingVm,
                        onBack = { navController.popBackStack() },
                        onEditDraft = { draftId -> navController.navigate(Routes.editDraftBill(draftId)) },
                        onPreviewPdf = { invId -> navController.navigate(Routes.invoicePreview(invId)) }
                    )
                }

                composable(Routes.CREATE_BILL) {
                    CreateEditBillScreen(
                        editingInvoiceId = null,
                        viewModel = billingVm,
                        onBack = { navController.popBackStack() },
                        onSaved = { savedId ->
                            navController.navigate(Routes.billDetails(savedId)) {
                                popUpTo(Routes.CREATE_BILL) { inclusive = true }
                            }
                        }
                    )
                }

                composable(
                    route = Routes.EDIT_DRAFT_BILL,
                    arguments = listOf(navArgument("invoiceId") { type = NavType.LongType })
                ) { entry ->
                    val id = entry.arguments?.getLong("invoiceId") ?: 0L
                    CreateEditBillScreen(
                        editingInvoiceId = id,
                        viewModel = billingVm,
                        onBack = { navController.popBackStack() },
                        onSaved = { navController.popBackStack() }
                    )
                }

                composable(
                    route = Routes.INVOICE_PREVIEW,
                    arguments = listOf(navArgument("invoiceId") { type = NavType.LongType })
                ) { entry ->
                    val id = entry.arguments?.getLong("invoiceId") ?: 0L
                    InvoicePreviewScreen(
                        invoiceId = id,
                        viewModel = billingVm,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(Routes.CUSTOMERS) {
                    CustomerListScreen(
                        viewModel = customersVm,
                        onAddCustomer = { navController.navigate(Routes.ADD_CUSTOMER) },
                        onOpenCustomer = { id -> navController.navigate(Routes.customerDetails(id)) }
                    )
                }

                composable(Routes.ADD_CUSTOMER) {
                    AddEditCustomerScreen(
                        customerId = null,
                        viewModel = customersVm,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(
                    route = Routes.CUSTOMER_DETAILS,
                    arguments = listOf(navArgument("customerId") { type = NavType.LongType })
                ) { entry ->
                    val id = entry.arguments?.getLong("customerId") ?: 0L
                    CustomerDetailsScreen(
                        customerId = id,
                        viewModel = customersVm,
                        onBack = { navController.popBackStack() },
                        onEdit = { cid -> navController.navigate(Routes.editCustomer(cid)) },
                        onOpenInvoice = { invId -> navController.navigate(Routes.billDetails(invId)) }
                    )
                }

                composable(
                    route = Routes.EDIT_CUSTOMER,
                    arguments = listOf(navArgument("customerId") { type = NavType.LongType })
                ) { entry ->
                    val id = entry.arguments?.getLong("customerId") ?: 0L
                    AddEditCustomerScreen(
                        customerId = id,
                        viewModel = customersVm,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(Routes.PRODUCTS) {
                    ProductListScreen(
                        viewModel = productsVm,
                        onAddProduct = { navController.navigate(Routes.ADD_PRODUCT) },
                        onOpenProduct = { id -> navController.navigate(Routes.productDetails(id)) },
                        onManageCategories = { navController.navigate(Routes.CATEGORIES) }
                    )
                }

                composable(Routes.ADD_PRODUCT) {
                    AddEditProductScreen(
                        productId = null,
                        viewModel = productsVm,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(
                    route = Routes.PRODUCT_DETAILS,
                    arguments = listOf(navArgument("productId") { type = NavType.LongType })
                ) { entry ->
                    val id = entry.arguments?.getLong("productId") ?: 0L
                    ProductDetailsScreen(
                        productId = id,
                        viewModel = productsVm,
                        onBack = { navController.popBackStack() },
                        onEdit = { pid -> navController.navigate(Routes.editProduct(pid)) }
                    )
                }

                composable(
                    route = Routes.EDIT_PRODUCT,
                    arguments = listOf(navArgument("productId") { type = NavType.LongType })
                ) { entry ->
                    val id = entry.arguments?.getLong("productId") ?: 0L
                    AddEditProductScreen(
                        productId = id,
                        viewModel = productsVm,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(Routes.CATEGORIES) {
                    CategoryManagementScreen(
                        viewModel = productsVm,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(Routes.MORE) {
                    MoreScreen(onNavigate = { route -> navController.navigate(route) })
                }

                composable(Routes.PAYMENTS) {
                    PaymentManagementScreen(
                        viewModel = paymentsVm,
                        onBack = { navController.popBackStack() },
                        onOpenHistory = { navController.navigate(Routes.PAYMENT_HISTORY) },
                        onOpenInvoice = { invId -> navController.navigate(Routes.billDetails(invId)) }
                    )
                }

                composable(Routes.PAYMENT_HISTORY) {
                    PaymentHistoryScreen(
                        viewModel = paymentsVm,
                        onBack = { navController.popBackStack() },
                        onOpenInvoice = { invId -> navController.navigate(Routes.billDetails(invId)) }
                    )
                }

                composable(Routes.REPORTS) {
                    SalesReportsScreen(
                        viewModel = reportsVm,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(Routes.SHOP_SETTINGS) {
                    ShopSettingsScreen(
                        viewModel = settingsVm,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(Routes.INVOICE_SETTINGS) {
                    InvoiceSettingsScreen(
                        viewModel = settingsVm,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(Routes.BACKUP_RESTORE) {
                    BackupRestoreScreen(
                        viewModel = settingsVm,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(Routes.APP_SETTINGS) {
                    AppSettingsScreen(
                        viewModel = settingsVm,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(Routes.ABOUT) {
                    AboutScreen(onBack = { navController.popBackStack() })
                }
            }
        }
    }
}
