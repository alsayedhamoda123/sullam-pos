package com.sullam.sullumpos

import android.net.Uri
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.sullam.sullumpos.core.MoneyUtils
import com.sullam.sullumpos.domain.FontScaleOption
import com.sullam.sullumpos.domain.PersonType
import com.sullam.sullumpos.domain.ThemeMode
import com.sullam.sullumpos.ui.components.SullamBottomBar
import com.sullam.sullumpos.ui.screens.AboutLegalScreen
import com.sullam.sullumpos.ui.screens.AddEditExpenseScreen
import com.sullam.sullumpos.ui.screens.AddEditItemScreen
import com.sullam.sullumpos.ui.screens.AddEditPersonScreen
import com.sullam.sullumpos.ui.screens.AiJsonImportScreen
import com.sullam.sullumpos.ui.screens.AlertsCenterScreen
import com.sullam.sullumpos.ui.screens.AppearanceSettingsScreen
import com.sullam.sullumpos.ui.screens.BackupRestoreScreen
import com.sullam.sullumpos.ui.screens.BarcodeScannerScreen
import com.sullam.sullumpos.ui.screens.CategoriesScreen
import com.sullam.sullumpos.ui.screens.DayCloseScreen
import com.sullam.sullumpos.ui.screens.DayDetailScreen
import com.sullam.sullumpos.ui.screens.ExpensesListScreen
import com.sullam.sullumpos.ui.screens.GlobalSearchScreen
import com.sullam.sullumpos.ui.screens.HeldInvoicesScreen
import com.sullam.sullumpos.ui.screens.HelpSupportScreen
import com.sullam.sullumpos.ui.screens.HomeScreen
import com.sullam.sullumpos.ui.screens.ImportExportItemsScreen
import com.sullam.sullumpos.ui.screens.InvoiceDetailScreen
import com.sullam.sullumpos.ui.screens.InvoicePdfPreviewScreen
import com.sullam.sullumpos.ui.screens.InvoiceSettingsScreen
import com.sullam.sullumpos.ui.screens.InvoicesListScreen
import com.sullam.sullumpos.ui.screens.ItemDetailScreen
import com.sullam.sullumpos.ui.screens.ItemsListScreen
import com.sullam.sullumpos.ui.screens.LockScreen
import com.sullam.sullumpos.ui.screens.ManualBalanceAdjustScreen
import com.sullam.sullumpos.ui.screens.NotificationsSettingsScreen
import com.sullam.sullumpos.ui.screens.OnboardingWelcomeScreen
import com.sullam.sullumpos.ui.screens.PaymentScreen
import com.sullam.sullumpos.ui.screens.PeopleListScreen
import com.sullam.sullumpos.ui.screens.PersonDetailScreen
import com.sullam.sullumpos.ui.screens.PosScreen
import com.sullam.sullumpos.ui.screens.PrinterSettingsScreen
import com.sullam.sullumpos.ui.screens.ProfitBreakdownScreen
import com.sullam.sullumpos.ui.screens.PurchaseInvoiceScreen
import com.sullam.sullumpos.ui.screens.RecordPaymentScreen
import com.sullam.sullumpos.ui.screens.ReportPreviewScreen
import com.sullam.sullumpos.ui.screens.ReportsCatalogScreen
import com.sullam.sullumpos.ui.screens.ReportsHubScreen
import com.sullam.sullumpos.ui.screens.ReturnScreen
import com.sullam.sullumpos.ui.screens.SaleSuccessScreen
import com.sullam.sullumpos.ui.screens.SecuritySettingsScreen
import com.sullam.sullumpos.ui.screens.SettingsHubScreen
import com.sullam.sullumpos.ui.screens.ShopProfileSettingsScreen
import com.sullam.sullumpos.ui.screens.ShopSetupFlowScreen
import com.sullam.sullumpos.ui.screens.SplashScreen
import com.sullam.sullumpos.ui.screens.StatementPdfPreviewScreen
import com.sullam.sullumpos.ui.screens.StockAdjustScreen
import com.sullam.sullumpos.ui.screens.TrashArchiveScreen
import com.sullam.sullumpos.ui.screens.UsersPermissionsScreen
import com.sullam.sullumpos.ui.screens.WeeklyReportScreen
import com.sullam.sullumpos.ui.theme.SullamTheme
import com.sullam.sullumpos.ui.theme.SullamThemeTokens
import com.sullam.sullumpos.ui.viewmodel.SullamViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val vm: SullamViewModel = viewModel()
            val shop by vm.shopConfig.collectAsStateWithLifecycle()

            LaunchedEffect(shop.preventScreenshots) {
                if (shop.preventScreenshots) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
            }

            val darkTheme = when (shop.themeMode) {
                ThemeMode.DARK.name -> true
                ThemeMode.SYSTEM.name -> isSystemInDarkTheme()
                else -> false
            }
            val fontScaleMultiplier = runCatching {
                FontScaleOption.valueOf(shop.fontScale).multiplier
            }.getOrDefault(1.0f)

            SullamTheme(darkTheme = darkTheme, fontScale = fontScaleMultiplier) {
                SullamRootApp(vm)
            }
        }
    }
}

@Composable
private fun SullamRootApp(vm: SullamViewModel) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val shop by vm.shopConfig.collectAsStateWithLifecycle()
    val configLoaded by vm.configLoaded.collectAsStateWithLifecycle()
    val isUnlocked by vm.isUnlocked.collectAsStateWithLifecycle()
    val activeItems by vm.activeItems.collectAsStateWithLifecycle()
    val navBackStack by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStack?.destination?.route ?: "splash"

    var splashDone by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        vm.messages.collect { msg ->
            val res = snackbarHostState.showSnackbar(
                message = msg.text,
                actionLabel = msg.undoLabel,
                duration = if (msg.undoLabel != null) SnackbarDuration.Long else SnackbarDuration.Short
            )
            if (res == SnackbarResult.ActionPerformed) {
                msg.onUndo?.invoke()
            }
        }
    }

    // Redirect based on onboarding / lock state after splash finishes
    if (!configLoaded || !splashDone) {
        SplashScreen(onFinished = { splashDone = true })
        return
    }

    if (!shop.onboardingCompleted) {
        var showSetup by remember { mutableStateOf(false) }
        if (!showSetup) {
            OnboardingWelcomeScreen(onContinue = { showSetup = true })
        } else {
            ShopSetupFlowScreen(
                onComplete = { shopName, phone, businessType, currency, currencyFullName, useArabicIndic, loadStarterItems, pin ->
                    vm.completeOnboarding(
                        shopName = shopName,
                        phone = phone,
                        businessType = businessType,
                        currency = currency,
                        currencyFullName = currencyFullName,
                        useArabicIndic = useArabicIndic,
                        loadStarterItems = loadStarterItems,
                        pin = pin
                    )
                }
            )
        }
        return
    }

    if (shop.pinEnabled && !isUnlocked) {
        LockScreen(
            shopName = shop.name.ifBlank { "سُلّم" },
            useArabicIndic = shop.useArabicIndicDigits,
            onVerifyPin = { vm.unlockWithPin(it) },
            onVerifyRecovery = { vm.unlockWithRecoveryCode(it) }
        )
        return
    }

    fun navigateTopLevel(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val topBarTabKey = when {
        currentRoute.startsWith("home") -> "home"
        currentRoute.startsWith("items?") || currentRoute == "items" -> "items"
        currentRoute.startsWith("people?") || currentRoute == "people" -> "people"
        currentRoute == "reports" -> "reports"
        else -> null
    }

    Scaffold(
        containerColor = SullamThemeTokens.colors.bg,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (topBarTabKey != null) {
                SullamBottomBar(
                    currentRoute = topBarTabKey,
                    onNavigate = { target ->
                        if (target == "pos") navController.navigate("pos")
                        else navigateTopLevel(target)
                    }
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            NavHost(navController = navController, startDestination = "home") {

                // ---- Top-Level Tabs ----
                composable("home") {
                    HomeScreen(
                        vm = vm,
                        onNavigate = { route ->
                            when {
                                route == "items" || route == "people" || route == "reports" -> navigateTopLevel(route)
                                else -> navController.navigate(route)
                            }
                        }
                    )
                }

                composable(
                    route = "items?filter={filter}",
                    arguments = listOf(navArgument("filter") { type = NavType.StringType; defaultValue = "all" })
                ) { entry ->
                    val filter = entry.arguments?.getString("filter") ?: "all"
                    ItemsListScreen(
                        vm = vm,
                        initialFilter = filter,
                        onOpenScanner = { navController.navigate("scanner/items") },
                        onAddItem = { navController.navigate("items/edit") },
                        onOpenItem = { id -> navController.navigate("items/$id") },
                        onOpenCategories = { navController.navigate("categories") },
                        onOpenImportExport = { navController.navigate("items/import_export") },
                        onOpenAiImport = { navController.navigate("ai_import/items") }
                    )
                }

                composable(
                    route = "people?tab={tab}&filter={filter}",
                    arguments = listOf(
                        navArgument("tab") { type = NavType.IntType; defaultValue = 0 },
                        navArgument("filter") { type = NavType.StringType; defaultValue = "all" }
                    )
                ) { entry ->
                    val tab = entry.arguments?.getInt("tab") ?: 0
                    val filter = entry.arguments?.getString("filter") ?: "all"
                    PeopleListScreen(
                        vm = vm,
                        initialTab = tab,
                        initialFilter = filter,
                        onAddPerson = { type -> navController.navigate("people/edit?type=${type.name}") },
                        onOpenPerson = { id -> navController.navigate("people/$id") },
                        onOpenAiImport = { navController.navigate("ai_import/people") }
                    )
                }

                composable("reports") {
                    ReportsHubScreen(
                        vm = vm,
                        onOpenProfit = { navController.navigate("reports/profit") },
                        onOpenCatalog = { navController.navigate("reports/catalog") },
                        onOpenInvoices = { navController.navigate("invoices") },
                        onOpenExpenses = { navController.navigate("expenses") },
                        onOpenDayClose = { navController.navigate("dayclose") },
                        onOpenDayDetail = { navController.navigate("day_detail") },
                        onOpenWeekly = { navController.navigate("reports/weekly") },
                        onOpenPreview = { key -> navController.navigate("reports/preview/$key") }
                    )
                }

                // ---- Alerts & Global Search ----
                composable("alerts") {
                    AlertsCenterScreen(
                        vm = vm,
                        onBack = { navController.popBackStack() },
                        onNavigate = { route -> navController.navigate(route) }
                    )
                }

                composable("search") {
                    GlobalSearchScreen(
                        vm = vm,
                        onBack = { navController.popBackStack() },
                        onNavigate = { route -> navController.navigate(route) }
                    )
                }

                // ---- POS & Scanner ----
                composable("pos") {
                    PosScreen(
                        vm = vm,
                        onBack = { navController.popBackStack() },
                        onOpenScanner = { navController.navigate("scanner/pos") },
                        onOpenPayment = { navController.navigate("payment") },
                        onOpenHeld = { navController.navigate("held") },
                        onCreateItemWithBarcode = { code ->
                            navController.navigate("items/edit?barcode=${Uri.encode(code)}")
                        }
                    )
                }

                composable(
                    route = "scanner/{target}",
                    arguments = listOf(navArgument("target") { type = NavType.StringType })
                ) { entry ->
                    val target = entry.arguments?.getString("target") ?: "pos"
                    BarcodeScannerScreen(
                        continuousMode = target == "pos",
                        onBack = { navController.popBackStack() },
                        onResult = { code ->
                            val clean = MoneyUtils.toWesternDigits(code).trim()
                            vm.playScanFeedback()
                            val matched = activeItems.firstOrNull { it.barcode == clean }
                            when (target) {
                                "pos" -> {
                                    if (matched != null) {
                                        vm.addItemToCart(matched)
                                        vm.showMessage("اتضاف: ${matched.name}")
                                    } else {
                                        vm.setPendingBarcode(clean)
                                        vm.showMessage("باركود غير مسجل: $clean")
                                        navController.popBackStack()
                                    }
                                }
                                "items" -> {
                                    navController.popBackStack()
                                    if (matched != null) {
                                        navController.navigate("items/${matched.id}")
                                    } else {
                                        navController.navigate("items/edit?barcode=${Uri.encode(clean)}")
                                    }
                                }
                                else -> {
                                    vm.setPendingBarcode(clean)
                                    navController.popBackStack()
                                }
                            }
                        }
                    )
                }

                composable("payment") {
                    PaymentScreen(
                        vm = vm,
                        onBack = { navController.popBackStack() },
                        onCompleted = { invoiceId ->
                            if (shop.skipSuccessScreen) {
                                vm.showMessage("اتحفظت الفاتورة بنجاح ✓")
                                navController.popBackStack("pos", inclusive = false)
                            } else {
                                navController.navigate("sale_success/$invoiceId") {
                                    popUpTo("payment") { inclusive = true }
                                }
                            }
                        }
                    )
                }

                composable(
                    route = "sale_success/{invoiceId}",
                    arguments = listOf(navArgument("invoiceId") { type = NavType.StringType })
                ) { entry ->
                    val invoiceId = entry.arguments?.getString("invoiceId") ?: ""
                    SaleSuccessScreen(
                        vm = vm,
                        invoiceId = invoiceId,
                        onNewSale = {
                            navController.popBackStack("pos", inclusive = false)
                        },
                        onViewPdf = { id -> navController.navigate("invoices/$id/pdf") },
                        onViewInvoice = { id -> navController.navigate("invoices/$id") }
                    )
                }

                composable("held") {
                    HeldInvoicesScreen(
                        vm = vm,
                        onBack = { navController.popBackStack() },
                        onResumed = { navController.popBackStack("pos", inclusive = false) }
                    )
                }

                // ---- Items ----
                composable(
                    route = "items/edit?id={id}&barcode={barcode}",
                    arguments = listOf(
                        navArgument("id") { type = NavType.StringType; nullable = true; defaultValue = null },
                        navArgument("barcode") { type = NavType.StringType; nullable = true; defaultValue = null }
                    )
                ) { entry ->
                    val id = entry.arguments?.getString("id")
                    val barcode = entry.arguments?.getString("barcode")
                    AddEditItemScreen(
                        vm = vm,
                        itemId = id,
                        prefilledBarcode = barcode,
                        onBack = { navController.popBackStack() },
                        onOpenScanner = { navController.navigate("scanner/item_edit") },
                        onSavedAndNew = {
                            navController.navigate("items/edit") {
                                popUpTo("items/edit?id={id}&barcode={barcode}") { inclusive = true }
                            }
                        }
                    )
                }

                composable("items/import_export") {
                    ImportExportItemsScreen(vm = vm, onBack = { navController.popBackStack() })
                }

                composable(
                    route = "ai_import/{mode}",
                    arguments = listOf(navArgument("mode") { type = NavType.StringType; defaultValue = "items" })
                ) { entry ->
                    val mode = entry.arguments?.getString("mode") ?: "items"
                    AiJsonImportScreen(
                        vm = vm,
                        initialMode = mode,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(
                    route = "items/{id}",
                    arguments = listOf(navArgument("id") { type = NavType.StringType })
                ) { entry ->
                    val id = entry.arguments?.getString("id") ?: return@composable
                    ItemDetailScreen(
                        vm = vm,
                        itemId = id,
                        onBack = { navController.popBackStack() },
                        onEdit = { navController.navigate("items/edit?id=$id") },
                        onAdjustStock = { navController.navigate("items/$id/adjust") }
                    )
                }

                composable(
                    route = "items/{id}/adjust",
                    arguments = listOf(navArgument("id") { type = NavType.StringType })
                ) { entry ->
                    val id = entry.arguments?.getString("id") ?: return@composable
                    StockAdjustScreen(vm = vm, itemId = id, onBack = { navController.popBackStack() })
                }

                composable("categories") {
                    CategoriesScreen(vm = vm, onBack = { navController.popBackStack() })
                }

                // ---- People & Purchases ----
                composable(
                    route = "people/edit?id={id}&type={type}",
                    arguments = listOf(
                        navArgument("id") { type = NavType.StringType; nullable = true; defaultValue = null },
                        navArgument("type") { type = NavType.StringType; defaultValue = PersonType.CUSTOMER.name }
                    )
                ) { entry ->
                    val id = entry.arguments?.getString("id")
                    val typeName = entry.arguments?.getString("type") ?: PersonType.CUSTOMER.name
                    val defaultType = runCatching { PersonType.valueOf(typeName) }.getOrDefault(PersonType.CUSTOMER)
                    AddEditPersonScreen(
                        vm = vm,
                        personId = id,
                        defaultType = defaultType,
                        onBack = { navController.popBackStack() },
                        onSaved = { saved ->
                            navController.navigate("people/${saved.id}") {
                                popUpTo("people/edit?id={id}&type={type}") { inclusive = true }
                            }
                        }
                    )
                }

                composable(
                    route = "people/{id}",
                    arguments = listOf(navArgument("id") { type = NavType.StringType })
                ) { entry ->
                    val id = entry.arguments?.getString("id") ?: return@composable
                    PersonDetailScreen(
                        vm = vm,
                        personId = id,
                        onBack = { navController.popBackStack() },
                        onEdit = { navController.navigate("people/edit?id=$id") },
                        onRecordPayment = { navController.navigate("people/$id/payment") },
                        onManualAdjust = { navController.navigate("people/$id/adjust") },
                        onOpenStatementPdf = { navController.navigate("people/$id/pdf") },
                        onOpenInvoice = { invId -> navController.navigate("invoices/$invId") },
                        onSellToCustomer = { custId ->
                            vm.setCartCustomer(custId)
                            navController.navigate("pos")
                        },
                        onBuyFromSupplier = { supId ->
                            navController.navigate("purchase/new?supplierId=${Uri.encode(supId)}")
                        }
                    )
                }

                composable(
                    route = "people/{id}/payment",
                    arguments = listOf(navArgument("id") { type = NavType.StringType })
                ) { entry ->
                    val id = entry.arguments?.getString("id") ?: return@composable
                    RecordPaymentScreen(vm = vm, personId = id, onBack = { navController.popBackStack() })
                }

                composable(
                    route = "people/{id}/pdf",
                    arguments = listOf(navArgument("id") { type = NavType.StringType })
                ) { entry ->
                    val id = entry.arguments?.getString("id") ?: return@composable
                    StatementPdfPreviewScreen(vm = vm, personId = id, onBack = { navController.popBackStack() })
                }

                composable(
                    route = "people/{id}/adjust",
                    arguments = listOf(navArgument("id") { type = NavType.StringType })
                ) { entry ->
                    val id = entry.arguments?.getString("id") ?: return@composable
                    ManualBalanceAdjustScreen(vm = vm, personId = id, onBack = { navController.popBackStack() })
                }

                composable(
                    route = "purchase/new?supplierId={supplierId}",
                    arguments = listOf(
                        navArgument("supplierId") { type = NavType.StringType; nullable = true; defaultValue = null }
                    )
                ) { entry ->
                    val supplierId = entry.arguments?.getString("supplierId")
                    PurchaseInvoiceScreen(
                        vm = vm,
                        initialSupplierId = supplierId,
                        onBack = { navController.popBackStack() },
                        onDone = { navController.popBackStack() }
                    )
                }

                // ---- Invoices & Returns ----
                composable("invoices") {
                    InvoicesListScreen(
                        vm = vm,
                        onBack = { navController.popBackStack() },
                        onOpenInvoice = { id -> navController.navigate("invoices/$id") },
                        onOpenNewReturn = { navController.navigate("returns") }
                    )
                }

                composable(
                    route = "invoices/{id}",
                    arguments = listOf(navArgument("id") { type = NavType.StringType })
                ) { entry ->
                    val id = entry.arguments?.getString("id") ?: return@composable
                    InvoiceDetailScreen(
                        vm = vm,
                        invoiceId = id,
                        onBack = { navController.popBackStack() },
                        onOpenPdf = { navController.navigate("invoices/$id/pdf") },
                        onOpenReturn = { invId -> navController.navigate("returns?invoiceId=$invId") }
                    )
                }

                composable(
                    route = "invoices/{id}/pdf",
                    arguments = listOf(navArgument("id") { type = NavType.StringType })
                ) { entry ->
                    val id = entry.arguments?.getString("id") ?: return@composable
                    InvoicePdfPreviewScreen(vm = vm, invoiceId = id, onBack = { navController.popBackStack() })
                }

                composable(
                    route = "returns?invoiceId={invoiceId}",
                    arguments = listOf(navArgument("invoiceId") { type = NavType.StringType; nullable = true; defaultValue = null })
                ) { entry ->
                    val invoiceId = entry.arguments?.getString("invoiceId")
                    ReturnScreen(
                        vm = vm,
                        originalInvoiceId = invoiceId,
                        onBack = { navController.popBackStack() },
                        onDone = { navController.popBackStack() }
                    )
                }

                // ---- Expenses, Profit, Reports & Day Close ----
                composable("expenses") {
                    ExpensesListScreen(
                        vm = vm,
                        onBack = { navController.popBackStack() },
                        onAddExpense = { navController.navigate("expenses/edit") }
                    )
                }

                composable("expenses/edit") {
                    AddEditExpenseScreen(vm = vm, onBack = { navController.popBackStack() })
                }

                composable("reports/profit") {
                    ProfitBreakdownScreen(
                        vm = vm,
                        onBack = { navController.popBackStack() },
                        onExportPdf = { navController.navigate("reports/preview/profit_monthly") }
                    )
                }

                composable("reports/catalog") {
                    ReportsCatalogScreen(
                        vm = vm,
                        onBack = { navController.popBackStack() },
                        onSelectReport = { key -> navController.navigate("reports/preview/$key") }
                    )
                }

                composable(
                    route = "reports/preview/{reportKey}",
                    arguments = listOf(navArgument("reportKey") { type = NavType.StringType })
                ) { entry ->
                    val key = entry.arguments?.getString("reportKey") ?: "profit_monthly"
                    ReportPreviewScreen(vm = vm, reportKey = key, onBack = { navController.popBackStack() })
                }

                composable("dayclose") {
                    DayCloseScreen(vm = vm, onBack = { navController.popBackStack() })
                }

                composable(
                    route = "day_detail?dayMillis={dayMillis}",
                    arguments = listOf(
                        navArgument("dayMillis") { type = NavType.LongType; defaultValue = -1L }
                    )
                ) { entry ->
                    val arg = entry.arguments?.getLong("dayMillis") ?: -1L
                    val initMs = if (arg > 0L) arg else System.currentTimeMillis()
                    DayDetailScreen(
                        vm = vm,
                        initialDayMillis = initMs,
                        onBack = { navController.popBackStack() },
                        onOpenInvoice = { invId -> navController.navigate("invoices/$invId") },
                        onOpenPerson = { pid -> navController.navigate("people/$pid") }
                    )
                }

                composable("reports/weekly") {
                    WeeklyReportScreen(
                        vm = vm,
                        onBack = { navController.popBackStack() },
                        onOpenDay = { dayMs -> navController.navigate("day_detail?dayMillis=$dayMs") }
                    )
                }

                // ---- Settings ----
                composable("settings") {
                    SettingsHubScreen(
                        vm = vm,
                        onBack = { navController.popBackStack() },
                        onNavigate = { route -> navController.navigate(route) }
                    )
                }
                composable("settings/shop") { ShopProfileSettingsScreen(vm, { navController.popBackStack() }) }
                composable("settings/invoice") { InvoiceSettingsScreen(vm, { navController.popBackStack() }) }
                composable("settings/printer") { PrinterSettingsScreen(vm, { navController.popBackStack() }) }
                composable("settings/backup") {
                    BackupRestoreScreen(
                        vm = vm,
                        onBack = { navController.popBackStack() },
                        onResetDone = { navController.navigate("home") { popUpTo(0) { inclusive = true } } }
                    )
                }
                composable("settings/security") {
                    SecuritySettingsScreen(
                        vm = vm,
                        onBack = { navController.popBackStack() },
                        onLockNow = { vm.lockApp() }
                    )
                }
                composable("settings/users") { UsersPermissionsScreen(vm, { navController.popBackStack() }) }
                composable("settings/alerts") { NotificationsSettingsScreen(vm, { navController.popBackStack() }) }
                composable("settings/appearance") { AppearanceSettingsScreen(vm, { navController.popBackStack() }) }
                composable("settings/trash") { TrashArchiveScreen(vm, { navController.popBackStack() }) }
                composable("settings/help") { HelpSupportScreen({ navController.popBackStack() }) }
                composable("settings/about") { AboutLegalScreen({ navController.popBackStack() }) }
            }
        }
    }
}
