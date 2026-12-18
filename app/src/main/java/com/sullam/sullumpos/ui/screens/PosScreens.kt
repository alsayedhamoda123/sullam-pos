package com.sullam.sullumpos.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FlashlightOff
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.PauseCircleOutline
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.sullam.sullumpos.core.MoneyUtils
import com.sullam.sullumpos.core.ShareUtils
import com.sullam.sullumpos.data.ItemEntity
import com.sullam.sullumpos.data.PersonEntity
import com.sullam.sullumpos.domain.CartItem
import com.sullam.sullumpos.domain.PaymentMethod
import com.sullam.sullumpos.domain.PersonType
import com.sullam.sullumpos.ui.components.AccentGoldButton
import com.sullam.sullumpos.ui.components.EmptyStateView
import com.sullam.sullumpos.ui.components.FilterPillChip
import com.sullam.sullumpos.ui.components.OutlineGreenButton
import com.sullam.sullumpos.ui.components.PersonAvatar
import com.sullam.sullumpos.ui.components.PillActionButton
import com.sullam.sullumpos.ui.components.PrimaryGreenButton
import com.sullam.sullumpos.ui.components.SegmentedToggle
import com.sullam.sullumpos.ui.components.SullamCard
import com.sullam.sullumpos.ui.components.SullamTopBar
import com.sullam.sullumpos.ui.theme.SullamThemeTokens
import com.sullam.sullumpos.ui.viewmodel.SullamViewModel
import com.google.zxing.BinaryBitmap
import com.google.zxing.MultiFormatReader
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.common.HybridBinarizer
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.concurrent.Executors

/** S09 — Cashier POS Screen */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PosScreen(
    vm: SullamViewModel,
    onBack: () -> Unit,
    onOpenScanner: () -> Unit,
    onOpenPayment: () -> Unit,
    onOpenHeld: () -> Unit,
    onCreateItemWithBarcode: (String) -> Unit
) {
    val c = SullamThemeTokens.colors
    val cfg by vm.shopConfig.collectAsState()
    val items by vm.activeItems.collectAsState()
    val categories by vm.categories.collectAsState()
    val people by vm.activePeople.collectAsState()
    val cart by vm.cartItems.collectAsState()
    val cartCustomerId by vm.cartCustomerId.collectAsState()
    val cartDiscount by vm.cartDiscountMinor.collectAsState()
    val heldInvoices by vm.heldInvoices.collectAsState()
    val ar = cfg.useArabicIndicDigits
    val cur = cfg.currency

    var searchQuery by remember { mutableStateOf("") }
    var selectedCatId by remember { mutableStateOf<String?>(null) }
    var posMode by remember { mutableIntStateOf(0) } // 0=الأصناف, 1=الحاسبة, 2=السلة
    var showCustomerPicker by remember { mutableStateOf(false) }
    var showDiscountDialog by remember { mutableStateOf(false) }
    var showHoldDialog by remember { mutableStateOf(false) }
    var editingCartIndex by remember { mutableStateOf<Int?>(null) }
    var openPriceItem by remember { mutableStateOf<ItemEntity?>(null) }
    var unknownBarcode by remember { mutableStateOf<String?>(null) }
    var quickAddOpenName by remember { mutableStateOf("") }
    var quickAddOpenPrice by remember { mutableStateOf("") }
    var showQuickOpenDialog by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    val selectedCustomer = remember(people, cartCustomerId) { people.firstOrNull { it.id == cartCustomerId } }
    val customers = remember(people) { people.filter { it.type == PersonType.CUSTOMER.name } }

    val quickItems = remember(items, searchQuery, selectedCatId) {
        val norm = MoneyUtils.normalizeArabic(searchQuery)
        items.filter { item ->
            val catOk = selectedCatId == null || item.categoryId == selectedCatId
            val qOk = norm.isEmpty() || item.normalizedName.contains(norm) || (item.barcode?.contains(searchQuery.trim()) == true)
            catOk && qOk
        }.sortedByDescending { it.isFavorite }.take(24)
    }

    val subtotal = cart.sumOf { it.lineTotalMinor }
    val finalTotal = vm.cartFinalTotalMinor()

    fun tryAddByQueryOrBarcode(raw: String) {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return
        scope.launch {
            val found = vm.repository.findItemByBarcode(trimmed)
            if (found != null) {
                if (found.isOpenPrice) {
                    openPriceItem = found
                } else {
                    vm.addItemToCart(found)
                    vm.playScanFeedback()
                }
                searchQuery = ""
            } else {
                val byName = quickItems.firstOrNull()
                if (byName != null && quickItems.size == 1) {
                    if (byName.isOpenPrice) openPriceItem = byName else vm.addItemToCart(byName)
                    searchQuery = ""
                } else {
                    unknownBarcode = trimmed
                }
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(c.bg)) {
        SullamTopBar(
            title = "بيع",
            subtitle = selectedCustomer?.name ?: "عميل نقدي",
            onBack = onBack,
            actions = {
                IconButton(onClick = onOpenHeld, modifier = Modifier.testTag("pos_held_btn")) {
                    BadgedBox(badge = {
                        if (heldInvoices.isNotEmpty()) {
                            Badge(containerColor = c.gold, contentColor = c.onGold) {
                                Text(MoneyUtils.formatDigits(heldInvoices.size.toString(), ar))
                            }
                        }
                    }) {
                        Icon(Icons.Rounded.PauseCircleOutline, contentDescription = "الفواتير المعلّقة", tint = c.ink)
                    }
                }
                Surface(
                    modifier = Modifier.size(48.dp).testTag("pos_scan_btn"),
                    shape = RoundedCornerShape(14.dp),
                    color = c.greenHero,
                    onClick = onOpenScanner
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.QrCodeScanner, contentDescription = "مسح باركود", tint = Color.White, modifier = Modifier.size(24.dp))
                    }
                }
            }
        )

        // Enhanced Customer Selection Bar: Existing / Instant Auto-Numbered New Customer ("العميل الأول")
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("pos_select_customer_btn"),
                shape = RoundedCornerShape(14.dp),
                color = if (selectedCustomer != null) c.greenSoft else c.card,
                border = BorderStroke(1.dp, if (selectedCustomer != null) c.greenText.copy(alpha = 0.4f) else c.borderStrong),
                onClick = { showCustomerPicker = true }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PersonAvatar(selectedCustomer?.name ?: "نقدي", size = 30.dp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = selectedCustomer?.name ?: "عميل نقدي",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = c.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (selectedCustomer != null && selectedCustomer.currentBalanceMinor > 0L) {
                            Text(
                                text = "عليه ${MoneyUtils.formatMinor(selectedCustomer.currentBalanceMinor, cur, ar)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = c.debtRed
                            )
                        }
                    }
                    Text("اختيار", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = c.greenText)
                }
            }
            Surface(
                modifier = Modifier.heightIn(min = 48.dp).testTag("pos_quick_new_customer_btn"),
                shape = RoundedCornerShape(14.dp),
                color = c.goldSoft,
                border = BorderStroke(1.dp, c.gold),
                onClick = {
                    val autoName = vm.nextAutoCustomerName()
                    vm.quickCreateCustomer(customName = autoName, attachToCart = true) { saved ->
                        vm.showMessage("تم إنشاء واختيار: ${saved.name}")
                    }
                }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Rounded.PersonAdd, contentDescription = "عميل جديد سريع", tint = c.goldText, modifier = Modifier.size(18.dp))
                    Text(
                        text = "+ عميل",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = c.goldText,
                        maxLines = 1
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        // Live Calculator Equation Display Strip
        PosEquationDisplay(
            cart = cart,
            discountMinor = cartDiscount,
            finalTotalMinor = finalTotal,
            currency = cur,
            useArabicIndic = ar,
            onClearCart = { vm.clearCart() }
        )

        Spacer(Modifier.height(8.dp))

        // Mode Switch: Items Grid | Fast Calculator Keypad | Cart Review
        Box(modifier = Modifier.padding(horizontal = 14.dp)) {
            SegmentedToggle(
                options = listOf(
                    "الأصناف",
                    "الحاسبة",
                    "السلة (${MoneyUtils.formatDigits(cart.size.toString(), ar)})"
                ),
                selectedIndex = posMode,
                onSelected = { posMode = it }
            )
        }

        Spacer(Modifier.height(6.dp))

        // Main Body according to active POS mode
        Box(modifier = Modifier.weight(1f)) {
            when (posMode) {
                0 -> {
                    // Tap-to-add calculator items grid
                    Column(modifier = Modifier.fillMaxSize()) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("ابحث باسم الصنف أو الباركود") },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = { tryAddByQueryOrBarcode(searchQuery) }),
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(focusedContainerColor = c.card, unfocusedContainerColor = c.card),
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp).testTag("pos_search_input")
                        )
                        Spacer(Modifier.height(6.dp))
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 14.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            item { FilterPillChip("الكل", selectedCatId == null, { selectedCatId = null }) }
                            item {
                                FilterPillChip("+ سعر مفتوح", false, {
                                    quickAddOpenName = ""
                                    quickAddOpenPrice = ""
                                    showQuickOpenDialog = true
                                }, unselectedBg = c.goldSoft, unselectedFg = c.goldText)
                            }
                            items(categories, key = { it.id }) { cat ->
                                FilterPillChip(cat.name, selectedCatId == cat.id, { selectedCatId = cat.id })
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        if (quickItems.isEmpty()) {
                            EmptyStateView(
                                icon = Icons.Rounded.ShoppingCart,
                                title = if (items.isEmpty()) "لسه مفيش أصناف مسجلة" else "مفيش نتائج مطابقة",
                                subtitle = "ممكن تروح لتبويب «الحاسبة» وتجمع أي مبالغ فورًا أو تضيف أصنافك."
                            )
                        } else {
                            val pairs = remember(quickItems) { quickItems.chunked(2) }
                            LazyColumn(
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(pairs) { pair ->
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        pair.forEach { item ->
                                            val cartIdx = cart.indexOfFirst { it.itemId == item.id && !item.isOpenPrice }
                                            val qtyInCart = if (cartIdx >= 0) cart[cartIdx].qtyMilli else 0L
                                            Surface(
                                                modifier = Modifier.weight(1f).heightIn(min = 82.dp),
                                                shape = RoundedCornerShape(16.dp),
                                                color = if (qtyInCart > 0L) c.greenSoft else c.card,
                                                border = BorderStroke(
                                                    if (qtyInCart > 0L) 1.5.dp else 1.dp,
                                                    if (qtyInCart > 0L) c.greenHero else c.cardBorder
                                                ),
                                                onClick = {
                                                    if (item.isOpenPrice) {
                                                        openPriceItem = item
                                                    } else {
                                                        vm.addItemToCart(item)
                                                        vm.playScanFeedback()
                                                    }
                                                }
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(10.dp),
                                                    verticalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.Top
                                                    ) {
                                                        Text(
                                                            item.name,
                                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                            color = c.ink,
                                                            maxLines = 2,
                                                            overflow = TextOverflow.Ellipsis,
                                                            modifier = Modifier.weight(1f)
                                                        )
                                                        if (qtyInCart > 0L) {
                                                            Surface(
                                                                color = c.greenHero,
                                                                shape = RoundedCornerShape(10.dp)
                                                            ) {
                                                                Text(
                                                                    text = "×${MoneyUtils.formatQty(qtyInCart, ar)}",
                                                                    color = Color.White,
                                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                                )
                                                            }
                                                        }
                                                    }
                                                    Spacer(Modifier.height(6.dp))
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Text(
                                                            if (item.isOpenPrice) "سعر مفتوح" else MoneyUtils.formatMinor(item.salePriceMinor, cur, ar),
                                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                                            color = c.greenText
                                                        )
                                                        if (qtyInCart > 0L && cartIdx >= 0) {
                                                            Surface(
                                                                color = c.debtRedSoft,
                                                                shape = RoundedCornerShape(8.dp),
                                                                onClick = { vm.updateCartItem(cartIdx) { it.copy(qtyMilli = it.qtyMilli - 1000L) } }
                                                            ) {
                                                                Icon(Icons.Rounded.Remove, contentDescription = "نقص", tint = c.debtRed, modifier = Modifier.padding(4.dp).size(18.dp))
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }
                1 -> {
                    // Full Interactive Calculator Panel
                    Column(
                        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                    ) {
                        PosCalculatorPanel(
                            items = items,
                            currency = cur,
                            useArabicIndic = ar,
                            onAddItemWithQty = { item, qtyMilli ->
                                vm.addItemToCart(item, qtyMilli = qtyMilli)
                                vm.playScanFeedback()
                                vm.showMessage("اتضاف: ${MoneyUtils.formatQty(qtyMilli, ar)} × ${item.name}")
                            },
                            onAddQuickAmount = { label, amountMinor ->
                                vm.addOpenPriceItemToCart(label, amountMinor)
                                vm.playScanFeedback()
                            }
                        )
                    }
                }
                else -> {
                    // Full Cart Lines Review
                    if (cart.isEmpty()) {
                        EmptyStateView(
                            icon = Icons.Rounded.ShoppingCart,
                            title = "السلة فاضية",
                            subtitle = "اختار أصناف من التبويب الأول أو احسب سريع من الحاسبة."
                        )
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            itemsIndexed(cart, key = { idx, ci -> "${ci.itemId}_$idx" }) { idx, ci ->
                                SullamCard(onClick = { editingCartIndex = idx }) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(ci.name, style = MaterialTheme.typography.titleSmall, color = c.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(
                                                MoneyUtils.formatMinor(ci.unitPriceMinor, cur, ar) + " / " + ci.unit,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = c.inkSecondary
                                            )
                                            if (!ci.isService && ci.qtyMilli > ci.availableQtyMilli) {
                                                Text(
                                                    "تحذير: المتاح ${MoneyUtils.formatQty(ci.availableQtyMilli, ar)} بس",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = c.goldText
                                                )
                                            }
                                            if (ci.isBelowCost) {
                                                Text("أقل من سعر الشراء!", style = MaterialTheme.typography.labelSmall, color = c.debtRed, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            IconButton(
                                                onClick = { vm.updateCartItem(idx) { it.copy(qtyMilli = it.qtyMilli - 1000L) } }
                                            ) {
                                                Icon(Icons.Rounded.Remove, contentDescription = "نقص", tint = c.debtRed)
                                            }
                                            Text(
                                                MoneyUtils.formatQty(ci.qtyMilli, ar),
                                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                                color = c.ink
                                            )
                                            IconButton(
                                                onClick = { vm.updateCartItem(idx) { it.copy(qtyMilli = it.qtyMilli + 1000L) } }
                                            ) {
                                                Icon(Icons.Rounded.Add, contentDescription = "زود", tint = c.greenText)
                                            }
                                        }
                                        Text(
                                            MoneyUtils.formatMinor(ci.lineTotalMinor, cur, ar),
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                            color = c.ink
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Fixed bottom checkout bar (FR-SAL-05)
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = c.card,
            border = BorderStroke(1.dp, c.borderStrong)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (cart.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (vm.canGiveDiscount()) {
                                PillActionButton(
                                    text = if (cartDiscount > 0L) "خصم ${MoneyUtils.formatMinor(cartDiscount, cur, ar)}" else "خصم",
                                    onClick = { showDiscountDialog = true },
                                    textColor = c.goldText
                                )
                            }
                            PillActionButton(
                                text = "تعليق",
                                onClick = { showHoldDialog = true },
                                textColor = c.inkSecondary
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("الإجمالي", style = MaterialTheme.typography.bodyMedium, color = c.inkSecondary)
                            Text(
                                MoneyUtils.formatMinor(finalTotal, cur, ar),
                                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = c.greenHero
                            )
                        }
                    }
                    if (cfg.taxEnabled) {
                        Text(
                            "شامل ضريبة ${MoneyUtils.formatDigits((cfg.taxRateBps / 100).toString(), ar)}%: ${MoneyUtils.formatMinor(vm.cartTaxMinor(), cur, ar)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = c.inkSecondary
                        )
                    }
                    PrimaryGreenButton(
                        text = "ادفع (${MoneyUtils.formatDigits(cart.size.toString(), ar)} صنف)",
                        onClick = onOpenPayment,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "pos_pay_btn"
                    )
                } else {
                    Text(
                        "المجموع: ${MoneyUtils.formatMinor(0L, cur, ar)}",
                        style = MaterialTheme.typography.titleMedium,
                        color = c.inkSecondary,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }

    // Customer picker sheet
    if (showCustomerPicker) {
        ModalBottomSheet(onDismissRequest = { showCustomerPicker = false }, containerColor = c.card) {
            var q by remember { mutableStateOf("") }
            var newName by remember { mutableStateOf("") }
            var newPhone by remember { mutableStateOf("") }
            val filtered = customers.filter {
                val n = MoneyUtils.normalizeArabic(q)
                n.isEmpty() || it.normalizedName.contains(n) || it.phone.contains(q)
            }
            Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("اختار العميل", style = MaterialTheme.typography.titleLarge, color = c.ink)
                OutlinedTextField(
                    value = q, onValueChange = { q = it },
                    placeholder = { Text("دوّر بالاسم أو الرقم") },
                    singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)
                )
                PillActionButton(
                    text = "عميل نقدي (بدون حساب)",
                    onClick = { vm.setCartCustomer(null); showCustomerPicker = false },
                    modifier = Modifier.fillMaxWidth()
                )
                LazyColumn(modifier = Modifier.heightIn(max = 220.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(filtered, key = { it.id }) { person ->
                        SullamCard(onClick = { vm.setCartCustomer(person.id); showCustomerPicker = false }) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                PersonAvatar(person.name, size = 38.dp)
                                Text(person.name, style = MaterialTheme.typography.titleSmall, color = c.ink, modifier = Modifier.weight(1f))
                                if (person.currentBalanceMinor > 0L) {
                                    Text("عليه ${MoneyUtils.formatMinor(person.currentBalanceMinor, cur, ar)}", color = c.debtRed, style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                }
                HorizontalDivider()
                Text("إضافة عميل جديد بسرعة", style = MaterialTheme.typography.titleSmall, color = c.greenText)
                val autoSuggestedName = remember(customers.size) { vm.nextAutoCustomerName() }
                AccentGoldButton(
                    text = "إنشاء تلقائي: $autoSuggestedName",
                    onClick = {
                        vm.quickCreateCustomer(customName = autoSuggestedName, attachToCart = true) { saved ->
                            vm.showMessage("تم إنشاء واختيار: ${saved.name}")
                            showCustomerPicker = false
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = newName, onValueChange = { newName = it }, label = { Text("اسم مخصص (أو اتركه فاضي)") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = newPhone, onValueChange = { newPhone = it }, label = { Text("الرقم") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), modifier = Modifier.weight(1f))
                }
                PrimaryGreenButton(
                    text = "إضافة واختيار",
                    onClick = {
                        vm.quickCreateCustomer(
                            customName = newName.trim().ifBlank { autoSuggestedName },
                            phone = newPhone.trim(),
                            attachToCart = true
                        ) {
                            showCustomerPicker = false
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    // Cart line editor sheet (S11 inline)
    editingCartIndex?.let { idx ->
        val ci = cart.getOrNull(idx)
        if (ci != null) {
            var qtyText by remember(ci) { mutableStateOf(MoneyUtils.formatQty(ci.qtyMilli, false)) }
            var priceText by remember(ci) { mutableStateOf(MoneyUtils.formatMinor(ci.unitPriceMinor, "", false, showCurrency = false)) }
            var discText by remember(ci) { mutableStateOf(MoneyUtils.formatMinor(ci.discountMinor, "", false, showCurrency = false)) }
            var noteText by remember(ci) { mutableStateOf(ci.note) }
            AlertDialog(
                onDismissRequest = { editingCartIndex = null },
                containerColor = c.card,
                title = { Text(ci.name, color = c.ink) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = qtyText, onValueChange = { qtyText = it }, label = { Text("الكمية") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                        if (vm.canEditPrices()) {
                            OutlinedTextField(value = priceText, onValueChange = { priceText = it }, label = { Text("سعر الوحدة") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                        }
                        if (vm.canGiveDiscount()) {
                            OutlinedTextField(value = discText, onValueChange = { discText = it }, label = { Text("خصم على البند") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                        }
                        OutlinedTextField(value = noteText, onValueChange = { noteText = it }, label = { Text("ملاحظة") }, singleLine = true)
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        val q = MoneyUtils.parseQtyToMilli(qtyText) ?: ci.qtyMilli
                        val p = MoneyUtils.parseMoneyToMinor(priceText) ?: ci.unitPriceMinor
                        val d = MoneyUtils.parseMoneyToMinor(discText) ?: 0L
                        vm.updateCartItem(idx) { it.copy(qtyMilli = q, unitPriceMinor = p, discountMinor = d, note = noteText) }
                        editingCartIndex = null
                    }) { Text("حفظ", color = c.greenText, fontWeight = FontWeight.Bold) }
                },
                dismissButton = {
                    TextButton(onClick = { vm.removeCartItem(idx); editingCartIndex = null }) {
                        Text("حذف البند", color = c.debtRed)
                    }
                }
            )
        }
    }

    // Invoice Discount dialog
    if (showDiscountDialog) {
        var discInput by remember { mutableStateOf(if (cartDiscount > 0L) MoneyUtils.formatMinor(cartDiscount, "", false, false) else "") }
        var isPercent by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { showDiscountDialog = false },
            containerColor = c.card,
            title = { Text("خصم على الفاتورة", color = c.ink) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterPillChip("مبلغ ($cur)", !isPercent, { isPercent = false })
                        FilterPillChip("نسبة %", isPercent, { isPercent = true })
                    }
                    OutlinedTextField(
                        value = discInput,
                        onValueChange = { discInput = it },
                        label = { Text(if (isPercent) "النسبة %" else "مبلغ الخصم") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val value = if (isPercent) {
                        val pct = MoneyUtils.toWesternDigits(discInput).toDoubleOrNull() ?: 0.0
                        MoneyUtils.calculatePercentDiscount(subtotal, (pct * 100).toInt())
                    } else {
                        MoneyUtils.parseMoneyToMinor(discInput) ?: 0L
                    }
                    vm.setCartDiscount(value)
                    showDiscountDialog = false
                }) { Text("تطبيق", color = c.greenText, fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { showDiscountDialog = false }) { Text("إلغاء") } }
        )
    }

    // Hold invoice dialog
    if (showHoldDialog) {
        var label by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showHoldDialog = false },
            containerColor = c.card,
            title = { Text("تعليق الفاتورة", color = c.ink) },
            text = {
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text("اسم مؤقت (مثال: زبون الجاكيت)") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    vm.holdCurrentCart(label) { showHoldDialog = false }
                }) { Text("تعليق", color = c.greenText, fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { showHoldDialog = false }) { Text("إلغاء") } }
        )
    }

    // Open price item dialog
    openPriceItem?.let { item ->
        var priceText by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { openPriceItem = null },
            containerColor = c.card,
            title = { Text(item.name, color = c.ink) },
            text = {
                OutlinedTextField(
                    value = priceText,
                    onValueChange = { priceText = it },
                    label = { Text("ادخل سعر البيع ($cur)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val price = MoneyUtils.parseMoneyToMinor(priceText) ?: 0L
                    if (price > 0L) {
                        vm.addItemToCart(item, overridePriceMinor = price)
                        openPriceItem = null
                    }
                }) { Text("إضافة", color = c.greenText, fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { openPriceItem = null }) { Text("إلغاء") } }
        )
    }

    // Quick open-price custom line
    if (showQuickOpenDialog) {
        AlertDialog(
            onDismissRequest = { showQuickOpenDialog = false },
            containerColor = c.card,
            title = { Text("صنف بسعر مفتوح", color = c.ink) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = quickAddOpenName, onValueChange = { quickAddOpenName = it }, label = { Text("البيان (اختياري)") }, singleLine = true)
                    OutlinedTextField(value = quickAddOpenPrice, onValueChange = { quickAddOpenPrice = it }, label = { Text("السعر ($cur)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val p = MoneyUtils.parseMoneyToMinor(quickAddOpenPrice) ?: 0L
                    if (p > 0L) {
                        vm.addOpenPriceItemToCart(quickAddOpenName, p)
                        showQuickOpenDialog = false
                    }
                }) { Text("أضف للسلة", color = c.greenText, fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { showQuickOpenDialog = false }) { Text("إلغاء") } }
        )
    }

    // Unknown barcode prompt
    unknownBarcode?.let { code ->
        AlertDialog(
            onDismissRequest = { unknownBarcode = null },
            containerColor = c.card,
            title = { Text("الباركود ده مش مسجل", color = c.ink) },
            text = { Text("الكود: $code — تحب تسجله كصنف جديد ولا تضيفه بسعر مفتوح؟", color = c.inkSecondary) },
            confirmButton = {
                TextButton(onClick = {
                    unknownBarcode = null
                    onCreateItemWithBarcode(code)
                }) { Text("سجله دلوقتي", color = c.greenText, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = {
                    quickAddOpenName = "صنف باركود $code"
                    quickAddOpenPrice = ""
                    unknownBarcode = null
                    showQuickOpenDialog = true
                }) { Text("سعر مفتوح") }
            }
        )
    }
}

/** S10 — Offline CameraX + ZXing Barcode Scanner */
@Composable
fun BarcodeScannerScreen(
    continuousMode: Boolean,
    onResult: (String) -> Unit,
    onBack: () -> Unit
) {
    val c = SullamThemeTokens.colors
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasCameraPerm by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
    }
    var flashOn by remember { mutableStateOf(false) }
    var manualCode by remember { mutableStateOf("") }
    var lastScanned by remember { mutableStateOf("") }
    var lastScanTime by remember { mutableStateOf(0L) }
    var showManualDialog by remember { mutableStateOf(false) }
    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasCameraPerm = granted
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPerm) permLauncher.launch(Manifest.permission.CAMERA)
    }

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        if (hasCameraPerm) {
            val cameraExecutor = remember { Executors.newSingleThreadExecutor() }
            val reader = remember { MultiFormatReader() }
            var cameraControl by remember { mutableStateOf<androidx.camera.core.CameraControl?>(null) }

            DisposableEffect(Unit) {
                onDispose { cameraExecutor.shutdown() }
            }

            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    val previewView = PreviewView(ctx)
                    val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                    cameraProviderFuture.addListener({
                        runCatching {
                            val cameraProvider = cameraProviderFuture.get()
                            val preview = Preview.Builder().build().also { it.setSurfaceProvider(previewView.surfaceProvider) }
                            val analysis = ImageAnalysis.Builder()
                                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                .build()
                                .also { imgAnalysis ->
                                    imgAnalysis.setAnalyzer(cameraExecutor) { proxy ->
                                        try {
                                            val plane = proxy.planes.firstOrNull()
                                            if (plane != null) {
                                                val bytes = ByteArray(plane.buffer.remaining())
                                                plane.buffer.get(bytes)
                                                val source = PlanarYUVLuminanceSource(
                                                    bytes, proxy.width, proxy.height, 0, 0, proxy.width, proxy.height, false
                                                )
                                                val bitmap = BinaryBitmap(HybridBinarizer(source))
                                                val decoded = reader.decodeWithState(bitmap)
                                                val text = decoded.text
                                                val now = System.currentTimeMillis()
                                                if (text.isNotBlank() && (text != lastScanned || now - lastScanTime > 1500L)) {
                                                    lastScanned = text
                                                    lastScanTime = now
                                                    ContextCompat.getMainExecutor(ctx).execute {
                                                        onResult(text)
                                                    }
                                                }
                                            }
                                        } catch (_: Exception) {
                                        } finally {
                                            reader.reset()
                                            proxy.close()
                                        }
                                    }
                                }
                            cameraProvider.unbindAll()
                            val cam = cameraProvider.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, preview, analysis)
                            cameraControl = cam.cameraControl
                        }
                    }, ContextCompat.getMainExecutor(ctx))
                    previewView
                }
            )

            LaunchedEffect(flashOn) { cameraControl?.enableTorch(flashOn) }

            // Viewfinder box
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(260.dp, 160.dp)
                    .border(3.dp, c.gold, RoundedCornerShape(18.dp))
            )
            // Top bar controls
            Row(
                modifier = Modifier.fillMaxWidth().padding(20.dp).align(Alignment.TopCenter),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                PillActionButton(text = "رجوع", onClick = onBack)
                IconButton(onClick = { flashOn = !flashOn }) {
                    Icon(
                        if (flashOn) Icons.Rounded.FlashlightOff else Icons.Rounded.FlashlightOn,
                        contentDescription = "فلاش",
                        tint = Color.White,
                        modifier = Modifier.size(30.dp)
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier.fillMaxSize().background(c.bg).padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(Icons.Rounded.QrCodeScanner, contentDescription = null, tint = c.greenHero, modifier = Modifier.size(72.dp))
                Spacer(Modifier.height(16.dp))
                Text("محتاجين الكاميرا علشان نقرا الباركود", style = MaterialTheme.typography.titleLarge, color = c.ink, textAlign = TextAlign.Center)
                Spacer(Modifier.height(8.dp))
                Text("تقدر تفتح الإعدادات أو تكتب رقم الباركود بإيدك.", style = MaterialTheme.typography.bodyLarge, color = c.inkSecondary, textAlign = TextAlign.Center)
                Spacer(Modifier.height(20.dp))
                PrimaryGreenButton(
                    text = "فتح الإعدادات",
                    onClick = {
                        context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null)))
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                OutlineGreenButton(text = "رجوع", onClick = onBack, modifier = Modifier.fillMaxWidth())
            }
        }

        // Bottom manual entry trigger
        Column(
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (continuousMode && lastScanned.isNotEmpty()) {
                Surface(color = c.greenHero, shape = RoundedCornerShape(14.dp)) {
                    Text("تم مسح: $lastScanned", color = Color.White, modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp))
                }
            }
            AccentGoldButton(
                text = "اكتب الرقم بإيدك",
                onClick = { showManualDialog = true },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    if (showManualDialog) {
        AlertDialog(
            onDismissRequest = { showManualDialog = false },
            containerColor = c.card,
            title = { Text("إدخال باركود يدويًا", color = c.ink) },
            text = {
                OutlinedTextField(
                    value = manualCode,
                    onValueChange = { manualCode = it },
                    label = { Text("رقم الباركود") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val code = MoneyUtils.toWesternDigits(manualCode).trim()
                    if (code.isNotEmpty()) {
                        showManualDialog = false
                        onResult(code)
                    }
                }) { Text("تم", color = c.greenText, fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { showManualDialog = false }) { Text("إلغاء") } }
        )
    }
}

/** S12 — Payment Screen */
@Composable
fun PaymentScreen(
    vm: SullamViewModel,
    onBack: () -> Unit,
    onCompleted: (invoiceId: String) -> Unit
) {
    val c = SullamThemeTokens.colors
    val cfg by vm.shopConfig.collectAsState()
    val people by vm.activePeople.collectAsState()
    val cartCustomerId by vm.cartCustomerId.collectAsState()
    val ar = cfg.useArabicIndicDigits
    val cur = cfg.currency
    val total = vm.cartFinalTotalMinor()

    var method by remember { mutableStateOf(PaymentMethod.CASH) }
    var receivedText by remember { mutableStateOf(MoneyUtils.formatMinor(total, "", false, false)) }
    var partialPaidText by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var creditWarning by remember { mutableStateOf(false) }

    val customers = remember(people) { people.filter { it.type == PersonType.CUSTOMER.name } }
    val selectedCustomer = remember(customers, cartCustomerId) { customers.firstOrNull { it.id == cartCustomerId } }
    val receivedMinor = MoneyUtils.parseMoneyToMinor(receivedText) ?: 0L
    val partialPaidMinor = MoneyUtils.parseMoneyToMinor(partialPaidText) ?: 0L
    val changeMinor = (receivedMinor - total).coerceAtLeast(0L)

    fun executeCheckout() {
        vm.completeSale(
            paymentMethod = method,
            receivedMinor = receivedMinor,
            paidMinorInput = partialPaidMinor,
            onSuccess = { inv -> onCompleted(inv.id) },
            onError = { errorMsg = it }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.bg)
    ) {
        SullamTopBar(title = "الدفع", onBack = onBack)
        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Grand total card
            SullamCard(containerColor = c.greenHero, borderColor = null) {
                Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("المطلوب دفعه", color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.titleSmall)
                    Text(
                        MoneyUtils.formatMinor(total, cur, ar),
                        style = MaterialTheme.typography.displayLarge,
                        color = c.gold
                    )
                }
            }

            // Payment method selector
            Text("طريقة الدفع", style = MaterialTheme.typography.titleMedium, color = c.ink)
            val methods = listOf(PaymentMethod.CASH, PaymentMethod.CREDIT, PaymentMethod.PARTIAL, PaymentMethod.WALLET)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                methods.chunked(2).forEach { pair ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        pair.forEach { pm ->
                            val sel = method == pm
                            Surface(
                                modifier = Modifier.weight(1f).heightIn(min = 52.dp).testTag("pay_method_${pm.name}"),
                                shape = RoundedCornerShape(14.dp),
                                color = if (sel) c.greenHero else c.card,
                                border = BorderStroke(1.5.dp, if (sel) c.greenHero else c.cardBorder),
                                onClick = { method = pm; errorMsg = null }
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(8.dp)) {
                                    Text(pm.label, color = if (sel) Color.White else c.ink, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            // Method-specific inputs
            when (method) {
                PaymentMethod.CASH -> {
                    OutlinedTextField(
                        value = receivedText,
                        onValueChange = { receivedText = it; errorMsg = null },
                        label = { Text("المبلغ المستلم ($cur)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("pay_received_input"),
                        shape = RoundedCornerShape(14.dp)
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(5000L, 10000L, 20000L, 50000L).forEach { amt ->
                            Surface(
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                shape = RoundedCornerShape(12.dp),
                                color = c.greenSoft,
                                onClick = { receivedText = MoneyUtils.formatMinor(amt, "", false, false) }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(MoneyUtils.formatMinor(amt, "", ar, false), color = c.greenText, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        Surface(
                            modifier = Modifier.weight(1.2f).heightIn(min = 48.dp),
                            shape = RoundedCornerShape(12.dp),
                            color = c.goldSoft,
                            onClick = { receivedText = MoneyUtils.formatMinor(total, "", false, false) }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text("بالظبط", color = c.goldText, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    SullamCard(containerColor = c.greenSoft, borderColor = null) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("الباقي للعميل", style = MaterialTheme.typography.titleMedium, color = c.ink)
                            Text(MoneyUtils.formatMinor(changeMinor, cur, ar), style = MaterialTheme.typography.headlineMedium, color = c.greenText)
                        }
                    }
                }
                PaymentMethod.CREDIT, PaymentMethod.PARTIAL -> {
                    Text("اختار العميل (إجباري)", style = MaterialTheme.typography.titleSmall, color = c.ink)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(customers, key = { it.id }) { p ->
                            FilterPillChip(p.name, selectedCustomer?.id == p.id, { vm.setCartCustomer(p.id); errorMsg = null })
                        }
                    }
                    if (selectedCustomer != null) {
                        val addedDebt = if (method == PaymentMethod.CREDIT) total else (total - partialPaidMinor).coerceAtLeast(0L)
                        SullamCard(containerColor = c.debtRedSoft, borderColor = null) {
                            Text("رصيد ${selectedCustomer.name} الحالي: ${MoneyUtils.formatMinor(selectedCustomer.currentBalanceMinor, cur, ar)}", color = c.ink)
                            Text("بعد الفاتورة: ${MoneyUtils.formatMinor(selectedCustomer.currentBalanceMinor + addedDebt, cur, ar)}", color = c.debtRed, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                    if (method == PaymentMethod.PARTIAL) {
                        OutlinedTextField(
                            value = partialPaidText,
                            onValueChange = { partialPaidText = it; errorMsg = null },
                            label = { Text("المدفوع دلوقتي ($cur)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp)
                        )
                    }
                }
                else -> {
                    SullamCard(containerColor = c.greenSoft, borderColor = null) {
                        Text("هتتسجل كدفعة محفظة/بطاقة كاملة.", color = c.greenText, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            errorMsg?.let {
                SullamCard(containerColor = c.debtRedSoft, borderColor = c.debtRed) {
                    Text(it, color = c.debtRed, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(Modifier.height(12.dp))
        }

        Box(modifier = Modifier.padding(16.dp)) {
            PrimaryGreenButton(
                text = "تأكيد البيع",
                onClick = {
                    if ((method == PaymentMethod.CREDIT || method == PaymentMethod.PARTIAL) && selectedCustomer == null) {
                        errorMsg = "اختار العميل الأول علشان نسجل الأجل عليه."
                        return@PrimaryGreenButton
                    }
                    val limit = selectedCustomer?.creditLimitMinor ?: cfg.defaultCreditLimitMinor
                    val addedDebt = if (method == PaymentMethod.CREDIT) total else if (method == PaymentMethod.PARTIAL) (total - partialPaidMinor).coerceAtLeast(0L) else 0L
                    if (selectedCustomer != null && limit > 0L && (selectedCustomer.currentBalanceMinor + addedDebt) > limit) {
                        creditWarning = true
                        return@PrimaryGreenButton
                    }
                    executeCheckout()
                },
                modifier = Modifier.fillMaxWidth(),
                testTag = "confirm_sale_btn"
            )
        }
    }

    if (creditWarning && selectedCustomer != null) {
        AlertDialog(
            onDismissRequest = { creditWarning = false },
            containerColor = c.card,
            title = { Text("تنبيه حد الائتمان", color = c.debtRed) },
            text = { Text("العميل ${selectedCustomer.name} هيعدّي الحد المسموح. تحب تكمّل البيع؟", color = c.inkSecondary) },
            confirmButton = {
                TextButton(onClick = { creditWarning = false; executeCheckout() }) {
                    Text("كمّل بردو", color = c.greenText, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = { TextButton(onClick = { creditWarning = false }) { Text("إلغاء") } }
        )
    }
}

/** S13 — Sale Success Screen with 10s Undo & Share */
@Composable
fun SaleSuccessScreen(
    vm: SullamViewModel,
    invoiceId: String,
    onNewSale: () -> Unit,
    onViewPdf: (String) -> Unit,
    onViewInvoice: (String) -> Unit
) {
    val c = SullamThemeTokens.colors
    val context = LocalContext.current
    val cfg by vm.shopConfig.collectAsState()
    val inv by vm.observeInvoice(invoiceId).collectAsState(initial = null)
    val ar = cfg.useArabicIndicDigits
    val cur = cfg.currency
    var undoSecondsLeft by remember { mutableIntStateOf(10) }

    LaunchedEffect(Unit) {
        while (undoSecondsLeft > 0) {
            delay(1000)
            undoSecondsLeft--
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().background(c.bg).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier.size(96.dp).clip(CircleShape).background(c.greenSoft),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = c.greenText, modifier = Modifier.size(58.dp))
        }
        Spacer(Modifier.height(16.dp))
        Text("تمت العملية ✓", style = MaterialTheme.typography.headlineLarge, color = c.ink)
        inv?.let { invoice ->
            Spacer(Modifier.height(6.dp))
            Text(invoice.number, style = MaterialTheme.typography.titleMedium, color = c.inkSecondary)
            Spacer(Modifier.height(12.dp))
            SullamCard(modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("الإجمالي", color = c.inkSecondary)
                    Text(MoneyUtils.formatMinor(invoice.totalMinor, cur, ar), fontWeight = FontWeight.ExtraBold, color = c.greenHero)
                }
                if (invoice.changeMinor > 0L) {
                    Spacer(Modifier.height(6.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("الباقي للعميل", color = c.inkSecondary)
                        Text(MoneyUtils.formatMinor(invoice.changeMinor, cur, ar), fontWeight = FontWeight.Bold, color = c.greenText)
                    }
                }
                if (invoice.dueMinor > 0L) {
                    Spacer(Modifier.height(6.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("مسجّل عليه (${invoice.personNameSnapshot})", color = c.inkSecondary)
                        Text(MoneyUtils.formatMinor(invoice.dueMinor, cur, ar), fontWeight = FontWeight.Bold, color = c.debtRed)
                    }
                }
            }
            Spacer(Modifier.height(18.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PillActionButton(
                    text = "واتساب",
                    icon = Icons.Rounded.Share,
                    textColor = c.greenText,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        val msg = "فاتورة ${invoice.number} من ${cfg.name}\nالإجمالي: ${MoneyUtils.formatMinor(invoice.totalMinor, cur, ar)}\nالمدفوع: ${MoneyUtils.formatMinor(invoice.paidMinor, cur, ar)}" +
                            if (invoice.dueMinor > 0L) "\nالمتبقي: ${MoneyUtils.formatMinor(invoice.dueMinor, cur, ar)}" else ""
                        ShareUtils.openWhatsAppMessage(context, null, msg)
                    }
                )
                PillActionButton(
                    text = "PDF / طباعة",
                    icon = Icons.Rounded.PictureAsPdf,
                    textColor = c.ink,
                    modifier = Modifier.weight(1f),
                    onClick = { onViewPdf(invoice.id) }
                )
            }
            Spacer(Modifier.height(8.dp))
            TextButton(onClick = { onViewInvoice(invoice.id) }) {
                Text("عرض تفاصيل الفاتورة", color = c.greenText, fontWeight = FontWeight.Bold)
            }
            AnimatedVisibility(visible = undoSecondsLeft > 0) {
                TextButton(onClick = {
                    vm.cancelInvoice(invoice.id, "تراجع سريع بعد البيع") { onNewSale() }
                }) {
                    Text(
                        "تراجع عن الفاتورة (${MoneyUtils.formatDigits(undoSecondsLeft.toString(), ar)})",
                        color = c.debtRed,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
        Spacer(Modifier.height(22.dp))
        PrimaryGreenButton(
            text = "بيع جديد",
            onClick = onNewSale,
            modifier = Modifier.fillMaxWidth(),
            testTag = "sale_success_new_btn"
        )
    }
}

/** S14 — Held Invoices Screen */
@Composable
fun HeldInvoicesScreen(
    vm: SullamViewModel,
    onBack: () -> Unit,
    onResumed: () -> Unit
) {
    val c = SullamThemeTokens.colors
    val cfg by vm.shopConfig.collectAsState()
    val held by vm.heldInvoices.collectAsState()

    Column(modifier = Modifier.fillMaxSize().background(c.bg)) {
        SullamTopBar(title = "الفواتير المعلّقة", onBack = onBack)
        if (held.isEmpty()) {
            EmptyStateView(
                icon = Icons.Rounded.PauseCircleOutline,
                title = "مفيش فواتير معلّقة",
                subtitle = "تقدر تعلّق فاتورة زبون من شاشة البيع علشان تخدم زبون تاني."
            )
        } else {
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(held, key = { it.id }) { inv ->
                    SullamCard(onClick = { vm.resumeHeldInvoice(inv, onResumed) }) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(Modifier.weight(1f)) {
                                Text(inv.holdLabel.ifBlank { inv.number }, style = MaterialTheme.typography.titleMedium, color = c.ink)
                                Text(
                                    "${inv.personNameSnapshot} · ${MoneyUtils.relativeArabicTime(inv.updatedAt, cfg.useArabicIndicDigits)}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = c.inkSecondary
                                )
                            }
                            Text(MoneyUtils.formatMinor(inv.totalMinor, cfg.currency, cfg.useArabicIndicDigits), fontWeight = FontWeight.ExtraBold, color = c.greenHero)
                            IconButton(onClick = { vm.deleteHeldInvoice(inv.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "حذف", tint = c.debtRed)
                            }
                        }
                    }
                }
            }
        }
    }
}
