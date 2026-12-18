package com.sullam.sullumpos.ui.viewmodel

import android.app.Application
import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.sullam.sullumpos.SullamApp
import com.sullam.sullumpos.core.AiItemPreviewRow
import com.sullam.sullumpos.core.AiPersonPreviewRow
import com.sullam.sullumpos.core.MoneyUtils
import com.sullam.sullumpos.core.SecurityUtils
import com.sullam.sullumpos.data.AuditLogEntity
import com.sullam.sullumpos.data.BackupMetaEntity
import com.sullam.sullumpos.data.CategoryEntity
import com.sullam.sullumpos.data.DayCloseEntity
import com.sullam.sullumpos.data.ExpenseCategoryEntity
import com.sullam.sullumpos.data.ExpenseEntity
import com.sullam.sullumpos.data.InvoiceEntity
import com.sullam.sullumpos.data.InvoiceLineEntity
import com.sullam.sullumpos.data.ItemEntity
import com.sullam.sullumpos.data.ItemUnitEntity
import com.sullam.sullumpos.data.LedgerEntryEntity
import com.sullam.sullumpos.data.PaymentEntity
import com.sullam.sullumpos.data.PersonEntity
import com.sullam.sullumpos.data.PriceChangeLog
import com.sullam.sullumpos.data.ShopConfig
import com.sullam.sullumpos.data.StockMovementEntity
import com.sullam.sullumpos.data.UserAccount
import com.sullam.sullumpos.domain.AgingBucket
import com.sullam.sullumpos.domain.AlertKind
import com.sullam.sullumpos.domain.CartItem
import com.sullam.sullumpos.domain.DataIntegrityReport
import com.sullam.sullumpos.domain.DayCloseSummary
import com.sullam.sullumpos.domain.InvoiceStatus
import com.sullam.sullumpos.domain.InvoiceType
import com.sullam.sullumpos.domain.MonthlyStat
import com.sullam.sullumpos.domain.PaymentMethod
import com.sullam.sullumpos.domain.PeriodFilter
import com.sullam.sullumpos.domain.PersonType
import com.sullam.sullumpos.domain.ProfitSummary
import com.sullam.sullumpos.domain.SmartAlert
import com.sullam.sullumpos.domain.StockAdjustReason
import com.sullam.sullumpos.domain.TopItemStat
import com.sullam.sullumpos.domain.TopPersonStat
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Calendar

data class UiBannerMessage(
    val text: String,
    val undoLabel: String? = null,
    val onUndo: (() -> Unit)? = null
)

class SullamViewModel(app: Application) : AndroidViewModel(app) {
    val repository = (app as SullamApp).repository
    private val draftPrefs = app.getSharedPreferences("sullam_draft", Context.MODE_PRIVATE)

    val shopConfig: StateFlow<ShopConfig> = repository.shopConfig
        .map { it ?: ShopConfig() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ShopConfig())
    val configLoaded = MutableStateFlow(false)

    val users: StateFlow<List<UserAccount>> = repository.users
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val categories: StateFlow<List<CategoryEntity>> = repository.categories
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val activeItems: StateFlow<List<ItemEntity>> = repository.activeItems
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val archivedItems: StateFlow<List<ItemEntity>> = repository.archivedItems
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val trashedItems: StateFlow<List<ItemEntity>> = repository.trashedItems
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val activePeople: StateFlow<List<PersonEntity>> = repository.activePeople
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val archivedPeople: StateFlow<List<PersonEntity>> = repository.archivedPeople
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val trashedPeople: StateFlow<List<PersonEntity>> = repository.trashedPeople
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val invoices: StateFlow<List<InvoiceEntity>> = repository.invoices
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val heldInvoices: StateFlow<List<InvoiceEntity>> = repository.heldInvoices
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val allInvoiceLines: StateFlow<List<InvoiceLineEntity>> = repository.allInvoiceLines
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val payments: StateFlow<List<PaymentEntity>> = repository.payments
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val allLedgerEntries: StateFlow<List<LedgerEntryEntity>> = repository.allLedgerEntries
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val expenseCategories: StateFlow<List<ExpenseCategoryEntity>> = repository.expenseCategories
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val expenses: StateFlow<List<ExpenseEntity>> = repository.expenses
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val trashedExpenses: StateFlow<List<ExpenseEntity>> = repository.trashedExpenses
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val dayCloses: StateFlow<List<DayCloseEntity>> = repository.dayCloses
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val auditLogs: StateFlow<List<AuditLogEntity>> = repository.auditLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val backups: StateFlow<List<BackupMetaEntity>> = repository.backups
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val dismissedAlertIds: StateFlow<List<String>> = repository.dismissedAlertIds
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Session & Security state
    private val _isUnlocked = MutableStateFlow(false)
    val isUnlocked: StateFlow<Boolean> = _isUnlocked.asStateFlow()

    private val _activeUser = MutableStateFlow<UserAccount?>(null)
    val activeUser: StateFlow<UserAccount?> = _activeUser.asStateFlow()

    private val _hideNumbers = MutableStateFlow(false)
    val hideNumbers: StateFlow<Boolean> = _hideNumbers.asStateFlow()

    // Active POS Cart state (persisted as draft automatically)
    private val _cartItems = MutableStateFlow<List<CartItem>>(emptyList())
    val cartItems: StateFlow<List<CartItem>> = _cartItems.asStateFlow()

    private val _cartCustomerId = MutableStateFlow<String?>(null)
    val cartCustomerId: StateFlow<String?> = _cartCustomerId.asStateFlow()

    private val _cartDiscountMinor = MutableStateFlow(0L)
    val cartDiscountMinor: StateFlow<Long> = _cartDiscountMinor.asStateFlow()

    private val _cartNote = MutableStateFlow("")
    val cartNote: StateFlow<String> = _cartNote.asStateFlow()

    private val _resumedHeldInvoiceId = MutableStateFlow<String?>(null)

    private val _lastCompletedInvoiceId = MutableStateFlow<String?>(null)
    val lastCompletedInvoiceId: StateFlow<String?> = _lastCompletedInvoiceId.asStateFlow()

    private val _pendingBarcode = MutableStateFlow<String?>(null)
    val pendingBarcode: StateFlow<String?> = _pendingBarcode.asStateFlow()

    private val _hasRestorableDraft = MutableStateFlow(false)
    val hasRestorableDraft: StateFlow<Boolean> = _hasRestorableDraft.asStateFlow()

    // One-shot UI banner messages
    private val _messages = MutableSharedFlow<UiBannerMessage>(extraBufferCapacity = 4)
    val messages: SharedFlow<UiBannerMessage> = _messages.asSharedFlow()

    // Integrity check result
    private val _integrityReport = MutableStateFlow<DataIntegrityReport?>(null)
    val integrityReport: StateFlow<DataIntegrityReport?> = _integrityReport.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureInitialized()
            val cfg = repository.getConfig()
            _hideNumbers.value = cfg.hideNumbersOnOpen
            _isUnlocked.value = !cfg.pinEnabled
            configLoaded.value = true
            checkSavedDraft()
        }
        viewModelScope.launch {
            users.collect { list ->
                if (_activeUser.value == null && list.isNotEmpty()) {
                    _activeUser.value = list.firstOrNull { it.role == "OWNER" } ?: list.first()
                }
            }
        }
    }

    val smartAlerts: StateFlow<List<SmartAlert>> = combine(
        shopConfig, activeItems, activePeople, backups, dismissedAlertIds
    ) { cfg, items, people, backupList, dismissed ->
        val alerts = mutableListOf<SmartAlert>()
        val dismissedSet = dismissed.toSet()

        if (cfg.alertLowStockEnabled) {
            val lowItems = items.filter { it.itemType == "GOODS" && it.minQtyMilli > 0L && it.qtyMilli <= it.minQtyMilli }
            if (lowItems.isNotEmpty()) {
                val id = "low_stock_${lowItems.size}"
                if (id !in dismissedSet) {
                    alerts.add(
                        SmartAlert(
                            id = id,
                            kind = AlertKind.LOW_STOCK,
                            title = "${MoneyUtils.formatDigits(lowItems.size.toString(), cfg.useArabicIndicDigits)} أصناف قربت تخلص",
                            subtitle = lowItems.take(3).joinToString(" · ") { it.name },
                            actionLabel = "اعرض الأصناف",
                            targetRoute = "items?filter=low",
                            isUrgent = lowItems.any { it.qtyMilli <= 0L }
                        )
                    )
                }
            }
        }
        if (cfg.alertExpiryEnabled) {
            val expiring = items.filter { item ->
                item.expiryDate != null && MoneyUtils.daysUntil(item.expiryDate) <= cfg.alertExpiryDays
            }
            if (expiring.isNotEmpty()) {
                val expiredCount = expiring.count { MoneyUtils.daysUntil(it.expiryDate!!) < 0 }
                val id = "expiry_${expiring.size}_$expiredCount"
                if (id !in dismissedSet) {
                    alerts.add(
                        SmartAlert(
                            id = id,
                            kind = AlertKind.EXPIRY,
                            title = "${MoneyUtils.formatDigits(expiring.size.toString(), cfg.useArabicIndicDigits)} أصناف صلاحيتها قربت",
                            subtitle = if (expiredCount > 0) "منهم $expiredCount منتهي فعلًا!" else expiring.take(2).joinToString(" · ") { it.name },
                            actionLabel = "راجعها",
                            targetRoute = "items?filter=expiry",
                            isUrgent = expiredCount > 0
                        )
                    )
                }
            }
        }
        if (cfg.alertOverdueDebtEnabled) {
            val overdue = people.filter {
                it.type == PersonType.CUSTOMER.name &&
                    it.currentBalanceMinor > 0L &&
                    it.lastPaymentAt.let { lp ->
                        val ref = if (lp > 0L) lp else it.lastActivityAt
                        ref > 0L && MoneyUtils.daysSince(ref) >= cfg.alertOverdueDays
                    }
            }
            if (overdue.isNotEmpty()) {
                val id = "overdue_${overdue.size}"
                if (id !in dismissedSet) {
                    alerts.add(
                        SmartAlert(
                            id = id,
                            kind = AlertKind.OVERDUE_DEBT,
                            title = "${MoneyUtils.formatDigits(overdue.size.toString(), cfg.useArabicIndicDigits)} عملاء عدّى عليهم أكثر من ${MoneyUtils.formatDigits(cfg.alertOverdueDays.toString(), cfg.useArabicIndicDigits)} يوم من غير سداد",
                            subtitle = overdue.take(2).joinToString(" · ") { it.name },
                            actionLabel = "افتح القائمة",
                            targetRoute = "people?tab=0&filter=overdue",
                            isUrgent = true
                        )
                    )
                }
            }
        }
        if (cfg.alertBackupEnabled && cfg.onboardingCompleted) {
            val latest = backupList.firstOrNull()
            val days = if (latest == null) 999 else MoneyUtils.daysSince(latest.createdAt)
            if (days >= cfg.alertBackupDays) {
                val id = "backup_due_${if (latest == null) "none" else days}"
                if (id !in dismissedSet) {
                    alerts.add(
                        SmartAlert(
                            id = id,
                            kind = AlertKind.BACKUP,
                            title = if (latest == null) "لسه معملتش نسخة احتياطية" else "عدّى ${MoneyUtils.formatDigits(days.toString(), cfg.useArabicIndicDigits)} أيام بدون نسخة",
                            subtitle = "احفظ نسخة علشان حساباتك متضيعش لو الموبايل ضاع",
                            actionLabel = "اعمل نسخة",
                            targetRoute = "settings/backup",
                            isUrgent = days >= 7 || latest == null
                        )
                    )
                }
            }
        }
        alerts
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val actorName: String get() = _activeUser.value?.name ?: "المالك"

    fun canViewProfit(): Boolean = _activeUser.value?.canViewProfit ?: true
    fun canViewCost(): Boolean = _activeUser.value?.canViewCost ?: true
    fun canEditPrices(): Boolean = _activeUser.value?.canEditPrices ?: true
    fun canCancelInvoices(): Boolean = _activeUser.value?.canCancelInvoices ?: true
    fun canGiveDiscount(): Boolean = _activeUser.value?.canGiveDiscount ?: true
    fun canViewReports(): Boolean = _activeUser.value?.canViewReports ?: true
    fun canEditItems(): Boolean = _activeUser.value?.canEditItems ?: true

    fun toggleHideNumbers() {
        _hideNumbers.value = !_hideNumbers.value
    }

    fun showMessage(text: String, undoLabel: String? = null, onUndo: (() -> Unit)? = null) {
        _messages.tryEmit(UiBannerMessage(text, undoLabel, onUndo))
    }

    fun unlockWithPin(pin: String): Boolean {
        val cfg = shopConfig.value
        val matchedUser = users.value.firstOrNull { u ->
            u.active && u.pinHash.isNotEmpty() && SecurityUtils.verifyPin(pin, u.pinSalt, u.pinHash)
        }
        if (matchedUser != null) {
            _activeUser.value = matchedUser
            _isUnlocked.value = true
            return true
        }
        if (SecurityUtils.verifyPin(pin, cfg.pinSalt, cfg.pinHash)) {
            _activeUser.value = users.value.firstOrNull { it.role == "OWNER" } ?: _activeUser.value
            _isUnlocked.value = true
            return true
        }
        return false
    }

    fun unlockWithRecoveryCode(code: String): Boolean {
        val clean = MoneyUtils.toWesternDigits(code).trim()
        val cfg = shopConfig.value
        if (cfg.recoveryCode.isNotEmpty() && clean == cfg.recoveryCode) {
            _isUnlocked.value = true
            return true
        }
        return false
    }

    fun lockApp() {
        if (shopConfig.value.pinEnabled) _isUnlocked.value = false
    }

    fun switchUser(user: UserAccount) {
        _activeUser.value = user
        showMessage("تم التبديل إلى: ${user.name}")
    }

    fun setPendingBarcode(code: String?) {
        _pendingBarcode.value = code
    }

    fun observeItem(id: String): Flow<ItemEntity?> = repository.observeItem(id)
    fun observeItemUnits(id: String): Flow<List<ItemUnitEntity>> = repository.observeItemUnits(id)
    fun observeItemMovements(id: String): Flow<List<StockMovementEntity>> = repository.observeItemMovements(id)
    fun observePriceLogs(id: String): Flow<List<PriceChangeLog>> = repository.observePriceLogs(id)
    fun observePerson(id: String): Flow<PersonEntity?> = repository.observePerson(id)
    fun observePersonLedger(id: String): Flow<List<LedgerEntryEntity>> = repository.observePersonLedger(id)
    fun observePersonInvoices(id: String): Flow<List<InvoiceEntity>> = repository.observePersonInvoices(id)
    fun observeInvoice(id: String): Flow<InvoiceEntity?> = repository.observeInvoice(id)
    fun observeInvoiceLines(id: String): Flow<List<InvoiceLineEntity>> = repository.observeInvoiceLines(id)

    // --- Onboarding ---
    fun completeOnboarding(
        shopName: String,
        phone: String,
        businessType: String,
        currency: String,
        currencyFullName: String,
        useArabicIndic: Boolean,
        loadStarterItems: Boolean,
        pin: String?
    ) {
        viewModelScope.launch {
            val salt = if (!pin.isNullOrBlank()) SecurityUtils.generateSalt() else ""
            val hash = if (!pin.isNullOrBlank()) SecurityUtils.hashPin(pin, salt) else ""
            val recovery = if (!pin.isNullOrBlank()) SecurityUtils.generateRecoveryCode() else ""
            repository.updateConfig {
                it.copy(
                    name = shopName.trim(),
                    phone = MoneyUtils.toWesternDigits(phone).trim(),
                    businessType = businessType,
                    currency = currency,
                    currencyFullName = currencyFullName,
                    useArabicIndicDigits = useArabicIndic,
                    alertExpiryEnabled = businessType == "PHARMACY" || it.alertExpiryEnabled,
                    pinEnabled = !pin.isNullOrBlank(),
                    pinSalt = salt,
                    pinHash = hash,
                    recoveryCode = recovery,
                    onboardingCompleted = true
                )
            }
            if (loadStarterItems) {
                repository.seedOptionalStarterItems(businessType, actorName)
            }
            _isUnlocked.value = true
        }
    }

    fun updateShopConfig(transform: (ShopConfig) -> ShopConfig) {
        viewModelScope.launch {
            repository.updateConfig(transform)
        }
    }

    // --- Feedback sound/vibration on barcode scan ---
    fun playScanFeedback() {
        if (!shopConfig.value.scanSoundEnabled) return
        try {
            val app = getApplication<Application>()
            val toneGen = ToneGenerator(AudioManager.STREAM_MUSIC, 80)
            toneGen.startTone(ToneGenerator.TONE_PROP_BEEP, 80)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = app.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator?.vibrate(VibrationEffect.createOneShot(45, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                val v = app.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    v?.vibrate(VibrationEffect.createOneShot(45, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    @Suppress("DEPRECATION")
                    v?.vibrate(45)
                }
            }
        } catch (_: Exception) {
        }
    }

    // --- Cart Operations ---
    fun addItemToCart(item: ItemEntity, qtyMilli: Long = 1000L, overridePriceMinor: Long? = null) {
        val current = _cartItems.value.toMutableList()
        val idx = current.indexOfFirst { it.itemId == item.id && !item.isOpenPrice }
        val unitPrice = overridePriceMinor ?: item.salePriceMinor
        if (idx >= 0) {
            val existing = current[idx]
            current[idx] = existing.copy(qtyMilli = existing.qtyMilli + qtyMilli)
        } else {
            current.add(
                CartItem(
                    itemId = item.id,
                    name = item.name,
                    unit = item.unit,
                    unitPriceMinor = unitPrice,
                    unitCostMinor = item.avgCostMinor,
                    qtyMilli = qtyMilli,
                    availableQtyMilli = item.qtyMilli,
                    isService = item.itemType == "SERVICE",
                    isOpenPrice = item.isOpenPrice
                )
            )
        }
        _cartItems.value = current
        persistDraft()
    }

    fun addOpenPriceItemToCart(name: String, priceMinor: Long) {
        val current = _cartItems.value.toMutableList()
        current.add(
            CartItem(
                itemId = "open_${MoneyUtils.newId()}",
                name = name.ifBlank { "أصناف متفرقة" },
                unit = "قطعة",
                unitPriceMinor = priceMinor,
                unitCostMinor = 0L,
                qtyMilli = 1000L,
                availableQtyMilli = 0L,
                isService = true,
                isOpenPrice = true
            )
        )
        _cartItems.value = current
        persistDraft()
    }

    fun updateCartItem(index: Int, transform: (CartItem) -> CartItem) {
        val current = _cartItems.value.toMutableList()
        if (index in current.indices) {
            val updated = transform(current[index])
            if (updated.qtyMilli <= 0L) current.removeAt(index) else current[index] = updated
            _cartItems.value = current
            persistDraft()
        }
    }

    fun removeCartItem(index: Int) {
        val current = _cartItems.value.toMutableList()
        if (index in current.indices) {
            val removed = current.removeAt(index)
            _cartItems.value = current
            persistDraft()
            showMessage("تم حذف ${removed.name}", "تراجع") {
                val restored = _cartItems.value.toMutableList()
                restored.add(index.coerceAtMost(restored.size), removed)
                _cartItems.value = restored
                persistDraft()
            }
        }
    }

    fun setCartCustomer(personId: String?) {
        _cartCustomerId.value = personId
        persistDraft()
    }

    fun setCartDiscount(discountMinor: Long) {
        _cartDiscountMinor.value = discountMinor.coerceAtLeast(0L)
        persistDraft()
    }

    fun setCartNote(note: String) {
        _cartNote.value = note
    }

    fun clearCart() {
        _cartItems.value = emptyList()
        _cartCustomerId.value = null
        _cartDiscountMinor.value = 0L
        _cartNote.value = ""
        _resumedHeldInvoiceId.value = null
        draftPrefs.edit().clear().apply()
        _hasRestorableDraft.value = false
    }

    private fun persistDraft() {
        val items = _cartItems.value
        if (items.isEmpty()) {
            draftPrefs.edit().clear().apply()
            return
        }
        val arr = JSONArray()
        items.forEach {
            arr.put(JSONObject().apply {
                put("itemId", it.itemId); put("name", it.name); put("unit", it.unit)
                put("unitPriceMinor", it.unitPriceMinor); put("unitCostMinor", it.unitCostMinor)
                put("qtyMilli", it.qtyMilli); put("availableQtyMilli", it.availableQtyMilli)
                put("isService", it.isService); put("discountMinor", it.discountMinor)
                put("note", it.note)
            })
        }
        draftPrefs.edit()
            .putString("items", arr.toString())
            .putString("customerId", _cartCustomerId.value)
            .putLong("discount", _cartDiscountMinor.value)
            .apply()
    }

    private fun checkSavedDraft() {
        val json = draftPrefs.getString("items", null)
        if (!json.isNullOrBlank()) {
            _hasRestorableDraft.value = true
        }
    }

    fun restoreSavedDraft() {
        val json = draftPrefs.getString("items", null) ?: return
        runCatching {
            val arr = JSONArray(json)
            val list = mutableListOf<CartItem>()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                list.add(
                    CartItem(
                        itemId = o.getString("itemId"),
                        name = o.getString("name"),
                        unit = o.optString("unit", "قطعة"),
                        unitPriceMinor = o.optLong("unitPriceMinor"),
                        unitCostMinor = o.optLong("unitCostMinor"),
                        qtyMilli = o.optLong("qtyMilli", 1000L),
                        availableQtyMilli = o.optLong("availableQtyMilli"),
                        isService = o.optBoolean("isService", false),
                        discountMinor = o.optLong("discountMinor", 0L),
                        note = o.optString("note")
                    )
                )
            }
            _cartItems.value = list
            _cartCustomerId.value = draftPrefs.getString("customerId", null)
            _cartDiscountMinor.value = draftPrefs.getLong("discount", 0L)
        }
        _hasRestorableDraft.value = false
    }

    fun discardSavedDraft() {
        draftPrefs.edit().clear().apply()
        _hasRestorableDraft.value = false
    }

    fun cartSubtotalMinor(): Long = _cartItems.value.sumOf { it.lineTotalMinor }

    fun cartFinalTotalMinor(): Long {
        val cfg = shopConfig.value
        val afterDisc = (cartSubtotalMinor() - _cartDiscountMinor.value).coerceAtLeast(0L)
        val tax = if (cfg.taxEnabled && !cfg.taxInclusive) {
            MoneyUtils.calculateTaxMinor(afterDisc, cfg.taxRateBps, false)
        } else 0L
        return MoneyUtils.applyRounding(afterDisc + tax, cfg.roundingMinor)
    }

    fun cartTaxMinor(): Long {
        val cfg = shopConfig.value
        if (!cfg.taxEnabled) return 0L
        val afterDisc = (cartSubtotalMinor() - _cartDiscountMinor.value).coerceAtLeast(0L)
        return MoneyUtils.calculateTaxMinor(afterDisc, cfg.taxRateBps, cfg.taxInclusive)
    }

    private var checkoutInFlight = false

    fun completeSale(
        paymentMethod: PaymentMethod,
        receivedMinor: Long,
        paidMinorInput: Long,
        onSuccess: (InvoiceEntity) -> Unit,
        onError: (String) -> Unit
    ) {
        if (checkoutInFlight) return
        checkoutInFlight = true
        viewModelScope.launch {
            try {
                val inv = repository.completeSale(
                    cartItems = _cartItems.value,
                    personId = _cartCustomerId.value,
                    paymentMethod = paymentMethod,
                    invoiceDiscountMinor = _cartDiscountMinor.value,
                    receivedMinor = receivedMinor,
                    paidMinorInput = paidMinorInput,
                    note = _cartNote.value,
                    fromHeldInvoiceId = _resumedHeldInvoiceId.value,
                    actor = actorName
                )
                _lastCompletedInvoiceId.value = inv.id
                clearCart()
                onSuccess(inv)
            } catch (e: Exception) {
                onError(e.message ?: "حصل خطأ أثناء حفظ الفاتورة")
            } finally {
                checkoutInFlight = false
            }
        }
    }

    fun holdCurrentCart(label: String, onDone: () -> Unit) {
        viewModelScope.launch {
            runCatching {
                repository.holdCart(_cartItems.value, _cartCustomerId.value, label, _cartDiscountMinor.value, _cartNote.value, actorName)
            }.onSuccess {
                clearCart()
                showMessage("اتعلقت الفاتورة بنجاح")
                onDone()
            }.onFailure {
                showMessage(it.message ?: "تعذّر تعليق الفاتورة")
            }
        }
    }

    fun resumeHeldInvoice(inv: InvoiceEntity, onDone: () -> Unit) {
        viewModelScope.launch {
            val lines = repository.db.invoiceLineDao().getForInvoice(inv.id)
            _cartItems.value = lines.map {
                CartItem(
                    itemId = it.itemId,
                    name = it.nameSnapshot,
                    unit = it.unit,
                    unitPriceMinor = it.unitPriceMinor,
                    unitCostMinor = it.unitCostSnapshotMinor,
                    qtyMilli = it.qtyMilli,
                    availableQtyMilli = 0L,
                    discountMinor = it.discountMinor,
                    note = it.note
                )
            }
            _cartCustomerId.value = inv.personId
            _cartDiscountMinor.value = inv.discountMinor
            _cartNote.value = inv.note
            _resumedHeldInvoiceId.value = inv.id
            onDone()
        }
    }

    fun deleteHeldInvoice(id: String) {
        viewModelScope.launch { repository.deleteHeldInvoice(id) }
    }

    // --- Items & Categories ---
    fun saveItem(item: ItemEntity, onSaved: (ItemEntity) -> Unit) {
        viewModelScope.launch {
            val saved = repository.saveItem(item, actorName)
            showMessage("اتحفظ الصنف: ${saved.name}")
            onSaved(saved)
        }
    }

    fun duplicateItem(itemId: String) {
        viewModelScope.launch {
            repository.duplicateItem(itemId, actorName)
            showMessage("اتنسخ الصنف بنجاح")
        }
    }

    fun adjustStock(itemId: String, newQtyMilli: Long, reason: StockAdjustReason, note: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.adjustStock(itemId, newQtyMilli, reason, note, actorName)
            showMessage("تم تعديل الكمية")
            onDone()
        }
    }

    fun saveCategory(
        name: String,
        colorHex: String = "#1B5E3B",
        existingId: String? = null,
        onSaved: ((CategoryEntity) -> Unit)? = null
    ) {
        viewModelScope.launch {
            val entity = CategoryEntity(
                id = existingId ?: MoneyUtils.newId(),
                name = name.trim(),
                colorHex = colorHex
            )
            repository.saveCategory(entity, actorName)
            onSaved?.invoke(entity)
        }
    }

    fun deleteCategory(id: String) {
        viewModelScope.launch { repository.deleteCategory(id, actorName) }
    }

    fun archiveItem(id: String, archived: Boolean) {
        viewModelScope.launch {
            repository.setItemArchived(id, archived, actorName)
            showMessage(if (archived) "تمت الأرشفة" else "رجع من الأرشيف")
        }
    }

    fun trashItem(id: String) {
        viewModelScope.launch {
            repository.trashItem(id, actorName)
            showMessage("اتمسح الصنف — ممكن ترجعه خلال ٣٠ يوم", "تراجع") {
                viewModelScope.launch { repository.restoreItem(id, actorName) }
            }
        }
    }

    fun restoreItem(id: String) = viewModelScope.launch { repository.restoreItem(id, actorName) }
    fun purgeItem(id: String) = viewModelScope.launch { repository.purgeItem(id) }

    // --- People, Payments, Ledger ---
    fun nextAutoCustomerName(): String {
        val existingCustomers = activePeople.value.filter { it.type == PersonType.CUSTOMER.name }
        val existingNorm = existingCustomers.map { it.normalizedName }.toSet()
        val ordinals = listOf(
            "الأول", "الثاني", "الثالث", "الرابع", "الخامس",
            "السادس", "السابع", "الثامن", "التاسع", "العاشر"
        )
        var n = existingCustomers.size + 1
        while (n < 10_000) {
            val candidate = if (n in 1..10) {
                "العميل ${ordinals[n - 1]}"
            } else {
                "العميل ${MoneyUtils.formatDigits(n.toString(), shopConfig.value.useArabicIndicDigits)}"
            }
            if (MoneyUtils.normalizeArabic(candidate) !in existingNorm) {
                return candidate
            }
            n++
        }
        return "عميل ${existingCustomers.size + 1}"
    }

    fun quickCreateCustomer(
        customName: String? = null,
        phone: String = "",
        attachToCart: Boolean = true,
        onCreated: (PersonEntity) -> Unit = {}
    ) {
        val finalName = customName?.trim().takeIf { !it.isNullOrBlank() } ?: nextAutoCustomerName()
        val person = PersonEntity(
            type = PersonType.CUSTOMER.name,
            name = finalName,
            normalizedName = MoneyUtils.normalizeArabic(finalName),
            phone = MoneyUtils.toWesternDigits(phone).trim()
        )
        savePerson(person, openingDelta = null) { saved ->
            if (attachToCart) setCartCustomer(saved.id)
            onCreated(saved)
        }
    }

    fun importItemsFromAi(rows: List<AiItemPreviewRow>, onDone: (Int) -> Unit) {
        viewModelScope.launch {
            runCatching {
                repository.importItemsFromAi(rows, actorName)
            }.onSuccess { count ->
                showMessage("تم استيراد ${MoneyUtils.formatDigits(count.toString(), shopConfig.value.useArabicIndicDigits)} صنف بنجاح ✓")
                onDone(count)
            }.onFailure {
                showMessage(it.message ?: "تعذّر استيراد الأصناف")
            }
        }
    }

    fun importPeopleFromAi(rows: List<AiPersonPreviewRow>, onDone: (Int) -> Unit) {
        viewModelScope.launch {
            runCatching {
                repository.importPeopleFromAi(rows, actorName)
            }.onSuccess { count ->
                showMessage("تم استيراد ${MoneyUtils.formatDigits(count.toString(), shopConfig.value.useArabicIndicDigits)} عميل/مورد بنجاح ✓")
                onDone(count)
            }.onFailure {
                showMessage(it.message ?: "تعذّر استيراد العملاء")
            }
        }
    }

    fun savePerson(person: PersonEntity, openingDelta: Long? = null, onSaved: (PersonEntity) -> Unit) {
        viewModelScope.launch {
            val saved = repository.savePerson(person, openingDelta, actorName)
            showMessage("اتحفظ: ${saved.name}")
            onSaved(saved)
        }
    }

    fun archivePerson(id: String, archived: Boolean) = viewModelScope.launch { repository.setPersonArchived(id, archived, actorName) }
    fun trashPerson(id: String) {
        viewModelScope.launch {
            repository.trashPerson(id, actorName)
            showMessage("اتمسح الشخص — ممكن ترجعه خلال ٣٠ يوم", "تراجع") {
                viewModelScope.launch { repository.restorePerson(id, actorName) }
            }
        }
    }
    fun restorePerson(id: String) = viewModelScope.launch { repository.restorePerson(id, actorName) }

    fun recordPayment(
        personId: String,
        amountMinor: Long,
        method: PaymentMethod,
        dateMillis: Long,
        note: String,
        onDone: (PaymentEntity) -> Unit
    ) {
        viewModelScope.launch {
            runCatching {
                repository.recordPayment(personId, amountMinor, method, dateMillis, note, actorName)
            }.onSuccess {
                showMessage("تم تسجيل الدفعة ✓")
                onDone(it)
            }.onFailure {
                showMessage(it.message ?: "تعذّر تسجيل الدفعة")
            }
        }
    }

    fun addManualEntry(personId: String, deltaMinor: Long, reason: String, onDone: () -> Unit) {
        viewModelScope.launch {
            runCatching {
                repository.addManualLedgerEntry(personId, deltaMinor, reason, System.currentTimeMillis(), actorName)
            }.onSuccess {
                showMessage("اتعدّل الرصيد واتسجل في سجل التدقيق")
                onDone()
            }.onFailure {
                showMessage(it.message ?: "تعذّر التعديل")
            }
        }
    }

    // --- Purchase / Return / Cancel ---
    fun completePurchase(
        supplierId: String,
        lines: List<CartItem>,
        paidNowMinor: Long,
        supplierRef: String,
        note: String,
        onSuccess: (InvoiceEntity) -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            runCatching {
                repository.completePurchase(supplierId, lines, paidNowMinor, supplierRef, note, System.currentTimeMillis(), actorName)
            }.onSuccess {
                showMessage("اتحفظت فاتورة الشراء وتحدّث المخزون ✓")
                onSuccess(it)
            }.onFailure {
                onError(it.message ?: "حصل خطأ في فاتورة الشراء")
            }
        }
    }

    fun completeReturn(
        isSaleReturn: Boolean,
        originalInvoiceId: String?,
        personId: String?,
        lines: List<CartItem>,
        settleOnBalance: Boolean,
        restockGoods: Boolean,
        reason: String,
        onSuccess: (InvoiceEntity) -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            runCatching {
                repository.completeReturn(isSaleReturn, originalInvoiceId, personId, lines, settleOnBalance, restockGoods, reason, System.currentTimeMillis(), actorName)
            }.onSuccess {
                showMessage("تم تسجيل المرتجع ✓")
                onSuccess(it)
            }.onFailure {
                onError(it.message ?: "تعذّر حفظ المرتجع")
            }
        }
    }

    fun cancelInvoice(invoiceId: String, reason: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.cancelInvoice(invoiceId, reason, actorName)
            showMessage("اتلغت الفاتورة ورجع المخزون وتعدل الرصيد")
            onDone()
        }
    }

    // --- Expenses ---
    fun saveExpense(expense: ExpenseEntity, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.saveExpense(expense.copy(createdBy = actorName), actorName)
            showMessage("اتسجل المصروف ✓")
            onDone()
        }
    }

    fun trashExpense(id: String) {
        viewModelScope.launch {
            repository.trashExpense(id, actorName)
            showMessage("اتمسح المصروف", "تراجع") {
                viewModelScope.launch { repository.restoreExpense(id) }
            }
        }
    }

    fun restoreExpense(id: String) = viewModelScope.launch { repository.restoreExpense(id) }

    // --- Day Close ---
    fun computeDayCloseSummary(openingCashMinor: Long): DayCloseSummary {
        val start = MoneyUtils.startOfDay()
        val end = MoneyUtils.endOfDay()
        val todayInvs = invoices.value.filter { it.status == InvoiceStatus.ACTIVE.name && it.dateMillis in start..end }
        val sales = todayInvs.filter { it.type == InvoiceType.SALE.name }
        val returns = todayInvs.filter { it.type == InvoiceType.SALE_RETURN.name }

        val cashSales = sales.sumOf { it.paidMinor } - returns.sumOf { it.paidMinor }
        val creditSales = sales.sumOf { it.dueMinor }
        val totalSales = sales.sumOf { it.totalMinor } - returns.sumOf { it.totalMinor }
        val totalProfit = sales.sumOf { it.profitMinor } + returns.sumOf { it.profitMinor }

        val todayPayments = payments.value.filter { it.dateMillis in start..end }
        val collections = todayPayments.filter { it.direction == "IN" }.sumOf { it.amountMinor }
        val supplierPaid = todayPayments.filter { it.direction == "OUT" }.sumOf { it.amountMinor }
        val todayExp = expenses.value.filter { !it.isOwnerWithdrawal && it.dateMillis in start..end }.sumOf { it.amountMinor }

        val expected = openingCashMinor + cashSales + collections - todayExp - supplierPaid
        return DayCloseSummary(
            dateMillis = start,
            openingCashMinor = openingCashMinor,
            cashSalesMinor = cashSales,
            customerCollectionsMinor = collections,
            cashExpensesMinor = todayExp,
            supplierPaymentsMinor = supplierPaid,
            expectedCashMinor = expected,
            totalSalesMinor = totalSales,
            creditSalesMinor = creditSales,
            invoiceCount = sales.size,
            netProfitMinor = totalProfit - todayExp
        )
    }

    fun submitDayClose(summary: DayCloseSummary, actualCashMinor: Long, note: String, onDone: () -> Unit) {
        viewModelScope.launch {
            repository.saveDayClose(
                DayCloseEntity(
                    dateMillis = summary.dateMillis,
                    openingCashMinor = summary.openingCashMinor,
                    cashSalesMinor = summary.cashSalesMinor,
                    customerCollectionsMinor = summary.customerCollectionsMinor,
                    cashExpensesMinor = summary.cashExpensesMinor,
                    supplierPaymentsMinor = summary.supplierPaymentsMinor,
                    expectedCashMinor = summary.expectedCashMinor,
                    actualCashMinor = actualCashMinor,
                    differenceMinor = actualCashMinor - summary.expectedCashMinor,
                    totalSalesMinor = summary.totalSalesMinor,
                    creditSalesMinor = summary.creditSalesMinor,
                    invoiceCount = summary.invoiceCount,
                    netProfitMinor = summary.netProfitMinor,
                    note = note,
                    closedBy = actorName
                ),
                actorName
            )
            showMessage("تم قفل اليوم بنجاح ✓")
            onDone()
        }
    }

    // --- Analytics & Profit Calculations ---
    fun periodRange(period: PeriodFilter, customStart: Long? = null, customEnd: Long? = null): Pair<Long, Long> {
        val now = System.currentTimeMillis()
        return when (period) {
            PeriodFilter.TODAY -> MoneyUtils.startOfDay(now) to MoneyUtils.endOfDay(now)
            PeriodFilter.WEEK -> MoneyUtils.startOfWeek(now) to MoneyUtils.endOfDay(now)
            PeriodFilter.MONTH -> MoneyUtils.startOfMonth(now) to MoneyUtils.endOfDay(now)
            PeriodFilter.YEAR -> MoneyUtils.startOfYear(now) to MoneyUtils.endOfDay(now)
            PeriodFilter.CUSTOM -> (customStart ?: MoneyUtils.startOfMonth(now)) to (customEnd ?: MoneyUtils.endOfDay(now))
        }
    }

    fun computeProfitSummary(startMillis: Long, endMillis: Long): ProfitSummary {
        val activeInvs = invoices.value.filter { it.status == InvoiceStatus.ACTIVE.name && it.dateMillis in startMillis..endMillis }
        val sales = activeInvs.filter { it.type == InvoiceType.SALE.name }
        val returns = activeInvs.filter { it.type == InvoiceType.SALE_RETURN.name }

        val totalSales = sales.sumOf { it.totalMinor } - returns.sumOf { it.totalMinor }
        val grossProfit = sales.sumOf { it.profitMinor } + returns.sumOf { it.profitMinor }
        val totalCost = (totalSales - grossProfit).coerceAtLeast(0L)
        val totalExpenses = expenses.value
            .filter { !it.isOwnerWithdrawal && it.dateMillis in startMillis..endMillis }
            .sumOf { it.amountMinor }
        val netProfit = grossProfit - totalExpenses
        val avgInv = if (sales.isNotEmpty()) sales.sumOf { it.totalMinor } / sales.size else 0L

        val cashSales = sales.filter { it.paymentMethod == PaymentMethod.CASH.name }.sumOf { it.totalMinor } +
            sales.filter { it.paymentMethod == PaymentMethod.PARTIAL.name }.sumOf { it.paidMinor }
        val creditSales = sales.sumOf { it.dueMinor }
        val walletSales = sales.filter { it.paymentMethod == PaymentMethod.WALLET.name || it.paymentMethod == PaymentMethod.TRANSFER.name }.sumOf { it.totalMinor }
        val missingCost = sales.sumOf { it.missingCostCount }

        val duration = (endMillis - startMillis).coerceAtLeast(86_400_000L)
        val prevStart = startMillis - duration
        val prevEnd = startMillis - 1L
        val prevSales = invoices.value.filter { it.status == InvoiceStatus.ACTIVE.name && it.dateMillis in prevStart..prevEnd && it.type == InvoiceType.SALE.name }
        val prevGross = prevSales.sumOf { it.profitMinor }
        val prevExp = expenses.value.filter { !it.isOwnerWithdrawal && it.dateMillis in prevStart..prevEnd }.sumOf { it.amountMinor }

        return ProfitSummary(
            totalSalesMinor = totalSales,
            totalCostMinor = totalCost,
            grossProfitMinor = grossProfit,
            totalExpensesMinor = totalExpenses,
            netProfitMinor = netProfit,
            invoiceCount = sales.size,
            averageInvoiceMinor = avgInv,
            cashSalesMinor = cashSales,
            creditSalesMinor = creditSales,
            walletSalesMinor = walletSales,
            missingCostItemsCount = missingCost,
            previousNetProfitMinor = prevGross - prevExp,
            previousSalesMinor = prevSales.sumOf { it.totalMinor }
        )
    }

    fun computeMonthlyStats(year: Int = Calendar.getInstance().get(Calendar.YEAR)): List<MonthlyStat> {
        val cal = Calendar.getInstance()
        return (0..11).map { m ->
            val salesInMonth = invoices.value.filter {
                if (it.status != InvoiceStatus.ACTIVE.name) return@filter false
                cal.timeInMillis = it.dateMillis
                cal.get(Calendar.YEAR) == year && cal.get(Calendar.MONTH) == m && it.type == InvoiceType.SALE.name
            }
            val retInMonth = invoices.value.filter {
                if (it.status != InvoiceStatus.ACTIVE.name) return@filter false
                cal.timeInMillis = it.dateMillis
                cal.get(Calendar.YEAR) == year && cal.get(Calendar.MONTH) == m && it.type == InvoiceType.SALE_RETURN.name
            }
            val salesMinor = salesInMonth.sumOf { it.totalMinor } - retInMonth.sumOf { it.totalMinor }
            val gross = salesInMonth.sumOf { it.profitMinor } + retInMonth.sumOf { it.profitMinor }
            val exp = expenses.value.filter {
                if (it.isOwnerWithdrawal) return@filter false
                cal.timeInMillis = it.dateMillis
                cal.get(Calendar.YEAR) == year && cal.get(Calendar.MONTH) == m
            }.sumOf { it.amountMinor }
            MonthlyStat(
                monthIndex = m,
                label = MoneyUtils.formatMonthName(m),
                salesMinor = salesMinor,
                costMinor = (salesMinor - gross).coerceAtLeast(0L),
                expensesMinor = exp,
                netProfitMinor = gross - exp
            )
        }
    }

    fun computeTopItems(startMillis: Long, endMillis: Long, byProfit: Boolean = false): List<TopItemStat> {
        val activeSaleIds = invoices.value
            .filter { it.status == InvoiceStatus.ACTIVE.name && it.type == InvoiceType.SALE.name && it.dateMillis in startMillis..endMillis }
            .map { it.id }
            .toSet()
        return allInvoiceLines.value
            .filter { it.invoiceId in activeSaleIds }
            .groupBy { it.itemId }
            .map { (itemId, lines) ->
                TopItemStat(
                    itemId = itemId,
                    name = lines.first().nameSnapshot,
                    qtyMilli = lines.sumOf { it.qtyMilli },
                    revenueMinor = lines.sumOf { it.lineTotalMinor },
                    profitMinor = lines.sumOf { it.lineProfitMinor }
                )
            }
            .sortedByDescending { if (byProfit) it.profitMinor else it.revenueMinor }
            .take(10)
    }

    fun computeTopCustomers(startMillis: Long, endMillis: Long): List<TopPersonStat> {
        return invoices.value
            .filter { it.status == InvoiceStatus.ACTIVE.name && it.type == InvoiceType.SALE.name && it.personId != null && it.dateMillis in startMillis..endMillis }
            .groupBy { it.personId!! }
            .map { (pid, invs) ->
                TopPersonStat(
                    personId = pid,
                    name = invs.first().personNameSnapshot,
                    totalMinor = invs.sumOf { it.totalMinor },
                    invoiceCount = invs.size
                )
            }
            .sortedByDescending { it.totalMinor }
            .take(10)
    }

    fun computeAgingBuckets(): List<AgingBucket> {
        val debtors = activePeople.value.filter { it.type == PersonType.CUSTOMER.name && it.currentBalanceMinor > 0L }
        val b0 = debtors.filter { MoneyUtils.daysSince(if (it.lastPaymentAt > 0) it.lastPaymentAt else it.lastActivityAt) in 0..30 }
        val b31 = debtors.filter { MoneyUtils.daysSince(if (it.lastPaymentAt > 0) it.lastPaymentAt else it.lastActivityAt) in 31..60 }
        val b61 = debtors.filter { MoneyUtils.daysSince(if (it.lastPaymentAt > 0) it.lastPaymentAt else it.lastActivityAt) in 61..90 }
        val b90 = debtors.filter { MoneyUtils.daysSince(if (it.lastPaymentAt > 0) it.lastPaymentAt else it.lastActivityAt) > 90 }
        return listOf(
            AgingBucket("٠–٣٠ يوم", b0.sumOf { it.currentBalanceMinor }, b0.size),
            AgingBucket("٣١–٦٠ يوم", b31.sumOf { it.currentBalanceMinor }, b31.size),
            AgingBucket("٦١–٩٠ يوم", b61.sumOf { it.currentBalanceMinor }, b61.size),
            AgingBucket("+٩٠ يوم", b90.sumOf { it.currentBalanceMinor }, b90.size)
        )
    }

    fun computePeakHours(startMillis: Long, endMillis: Long): List<Pair<String, Long>> {
        val cal = Calendar.getInstance()
        val buckets = IntArray(6) // 4-hour blocks
        invoices.value
            .filter { it.status == InvoiceStatus.ACTIVE.name && it.type == InvoiceType.SALE.name && it.dateMillis in startMillis..endMillis }
            .forEach {
                cal.timeInMillis = it.dateMillis
                val idx = (cal.get(Calendar.HOUR_OF_DAY) / 4).coerceIn(0, 5)
                buckets[idx]++
            }
        val labels = listOf("١٢ص", "٤ص", "٨ص", "١٢م", "٤م", "٨م")
        return labels.mapIndexed { idx, lbl -> lbl to buckets[idx].toLong() }
    }

    // --- Alerts, Users, Backup, Integrity ---
    fun dismissAlert(id: String) = viewModelScope.launch { repository.dismissAlert(id) }
    fun clearDismissedAlerts() = viewModelScope.launch { repository.clearDismissedAlerts() }

    fun saveUser(name: String, role: String, pin: String?, perms: UserAccount?) {
        viewModelScope.launch {
            val salt = if (!pin.isNullOrBlank()) SecurityUtils.generateSalt() else perms?.pinSalt.orEmpty()
            val hash = if (!pin.isNullOrBlank()) SecurityUtils.hashPin(pin, salt) else perms?.pinHash.orEmpty()
            val isOwner = role == "OWNER"
            val isCashier = role == "CASHIER"
            repository.saveUser(
                UserAccount(
                    id = perms?.id ?: MoneyUtils.newId(),
                    name = name.trim(),
                    role = role,
                    pinSalt = salt,
                    pinHash = hash,
                    canViewCost = perms?.canViewCost ?: !isCashier,
                    canViewProfit = perms?.canViewProfit ?: isOwner,
                    canEditPrices = perms?.canEditPrices ?: !isCashier,
                    canCancelInvoices = perms?.canCancelInvoices ?: isOwner,
                    canGiveDiscount = perms?.canGiveDiscount ?: true,
                    canViewReports = perms?.canViewReports ?: !isCashier,
                    canEditItems = perms?.canEditItems ?: !isCashier,
                    canManagePeople = perms?.canManagePeople ?: true
                ),
                actorName
            )
            showMessage("اتحفظ المستخدم: $name")
        }
    }

    fun deleteUser(id: String) = viewModelScope.launch { repository.deleteUser(id, actorName) }

    fun createBackupFile(context: Context, password: String?, onDone: (File, String) -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch {
            runCatching {
                val (encrypted, summary) = repository.buildBackupJson(password)
                val dir = File(context.filesDir, "backups").apply { mkdirs() }
                val file = File(dir, "sullam_backup_${System.currentTimeMillis()}.sbk")
                file.writeText(encrypted, Charsets.UTF_8)
                repository.recordBackupMeta(file.length(), file.absolutePath, summary, true)
                file to summary
            }.onSuccess { (file, summary) ->
                showMessage("اتعملت النسخة الاحتياطية ✓")
                onDone(file, summary)
            }.onFailure {
                onError(it.message ?: "تعذّر إنشاء النسخة")
            }
        }
    }

    fun restoreBackupContent(content: String, password: String?, onDone: () -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch {
            runCatching {
                repository.restoreFromBackup(content, password)
            }.onSuccess {
                showMessage("تم استرجاع كل البيانات بنجاح ✓")
                onDone()
            }.onFailure {
                onError(it.message ?: "تعذّر استرجاع النسخة — تأكد من الملف وكلمة المرور")
            }
        }
    }

    fun runIntegrityCheck() {
        viewModelScope.launch {
            _integrityReport.value = repository.checkDataIntegrity()
        }
    }

    fun repairIntegrity() {
        viewModelScope.launch {
            repository.repairBalancesAndStock(actorName)
            _integrityReport.value = repository.checkDataIntegrity()
            showMessage("تم إصلاح وتحديث الأرصدة والمخزون ✓")
        }
    }

    fun factoryReset(onDone: () -> Unit) {
        viewModelScope.launch {
            clearCart()
            repository.factoryResetAllData()
            _isUnlocked.value = true
            onDone()
        }
    }
}
