package com.sullam.sullumpos.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.sullam.sullumpos.core.MoneyUtils

@Entity(tableName = "shop_config")
data class ShopConfig(
    @PrimaryKey val id: String = "default_shop",
    val name: String = "",
    val phone: String = "",
    val address: String = "",
    val taxNo: String = "",
    val businessType: String = "SUPERMARKET",
    val currency: String = "ج",
    val currencyFullName: String = "جنيه مصري",
    val logoUri: String? = null,
    val useArabicIndicDigits: Boolean = true,
    val allowNegativeStock: Boolean = true,
    val allowBelowCostSale: Boolean = true,
    val defaultCreditLimitMinor: Long = 0L,
    val taxEnabled: Boolean = false,
    val taxRateBps: Int = 1400, // 14%
    val taxInclusive: Boolean = false,
    val roundingMinor: Long = 1L, // 1 = no rounding, 50 = nearest 0.5, 100 = nearest 1
    val receiptSize: String = "THERMAL_80",
    val invoiceHeaderNote: String = "",
    val invoiceFooterNote: String = "شكرًا لتعاملكم معنا",
    val invoiceShowBarcode: Boolean = true,
    val invoiceShowPhone: Boolean = true,
    val invoiceShowQr: Boolean = true,
    val invoiceShowLogo: Boolean = true,
    val invoiceShowDiscount: Boolean = true,
    val invoiceShowTax: Boolean = true,
    val invoiceAccentHex: String = "#1B5E3B",
    val salePrefix: String = "S",
    val purchasePrefix: String = "P",
    val returnPrefix: String = "R",
    val paymentPrefix: String = "V",
    val nextSaleSeq: Long = 1L,
    val nextPurchaseSeq: Long = 1L,
    val nextReturnSeq: Long = 1L,
    val nextPaymentSeq: Long = 1L,
    val skipSuccessScreen: Boolean = false,
    val pinEnabled: Boolean = false,
    val pinHash: String = "",
    val pinSalt: String = "",
    val recoveryCode: String = "",
    val biometricEnabled: Boolean = false,
    val autoLockMinutes: Int = 5,
    val hideNumbersOnOpen: Boolean = false,
    val preventScreenshots: Boolean = false,
    val fontScale: String = "NORMAL",
    val themeMode: String = "LIGHT",
    val scanSoundEnabled: Boolean = true,
    val alertLowStockEnabled: Boolean = true,
    val alertExpiryEnabled: Boolean = true,
    val alertExpiryDays: Int = 30,
    val alertOverdueDebtEnabled: Boolean = true,
    val alertOverdueDays: Int = 30,
    val alertBackupEnabled: Boolean = true,
    val alertBackupDays: Int = 3,
    val autoBackupEnabled: Boolean = true,
    val dailySummaryEnabled: Boolean = false,
    val dailySummaryHour: Int = 21,
    val printerMac: String? = null,
    val printerName: String? = null,
    val printerPaperMm: Int = 80,
    val printerCopies: Int = 1,
    val printerAutoPrint: Boolean = false,
    val onboardingCompleted: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "users")
data class UserAccount(
    @PrimaryKey val id: String = MoneyUtils.newId(),
    val name: String,
    val role: String = "OWNER", // OWNER, MANAGER, CASHIER
    val pinHash: String = "",
    val pinSalt: String = "",
    val canViewCost: Boolean = true,
    val canViewProfit: Boolean = true,
    val canEditPrices: Boolean = true,
    val canCancelInvoices: Boolean = true,
    val canGiveDiscount: Boolean = true,
    val canViewReports: Boolean = true,
    val canEditItems: Boolean = true,
    val canManagePeople: Boolean = true,
    val active: Boolean = true,
    val lastLoginAt: Long = 0L,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey val id: String = MoneyUtils.newId(),
    val name: String,
    val colorHex: String = "#1B5E3B",
    val sortOrder: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val deletedAt: Long? = null
)

@Entity(
    tableName = "items",
    indices = [
        Index(value = ["barcode"]),
        Index(value = ["categoryId"]),
        Index(value = ["normalizedName"])
    ]
)
data class ItemEntity(
    @PrimaryKey val id: String = MoneyUtils.newId(),
    val name: String,
    val normalizedName: String = MoneyUtils.normalizeArabic(name),
    val barcode: String? = null,
    val categoryId: String? = null,
    val unit: String = "قطعة",
    val allowsFraction: Boolean = false,
    val salePriceMinor: Long,
    val avgCostMinor: Long = 0L,
    val qtyMilli: Long = 0L,
    val minQtyMilli: Long = 0L,
    val expiryDate: Long? = null,
    val itemType: String = "GOODS", // GOODS, SERVICE
    val isOpenPrice: Boolean = false,
    val isFavorite: Boolean = false,
    val imageUri: String? = null,
    val note: String = "",
    val archived: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val deletedAt: Long? = null
)

@Entity(
    tableName = "item_units",
    indices = [Index(value = ["itemId"]), Index(value = ["barcode"])]
)
data class ItemUnitEntity(
    @PrimaryKey val id: String = MoneyUtils.newId(),
    val itemId: String,
    val name: String,
    val factorMilli: Long = 1000L,
    val salePriceMinor: Long,
    val barcode: String? = null
)

@Entity(
    tableName = "price_change_logs",
    indices = [Index(value = ["itemId"])]
)
data class PriceChangeLog(
    @PrimaryKey val id: String = MoneyUtils.newId(),
    val itemId: String,
    val oldSalePriceMinor: Long,
    val newSalePriceMinor: Long,
    val oldCostMinor: Long,
    val newCostMinor: Long,
    val changedAt: Long = System.currentTimeMillis(),
    val changedBy: String = "المالك"
)

@Entity(
    tableName = "people",
    indices = [
        Index(value = ["type"]),
        Index(value = ["normalizedName"]),
        Index(value = ["phone"])
    ]
)
data class PersonEntity(
    @PrimaryKey val id: String = MoneyUtils.newId(),
    val type: String, // CUSTOMER, SUPPLIER
    val name: String,
    val normalizedName: String = MoneyUtils.normalizeArabic(name),
    val phone: String = "",
    val address: String = "",
    val creditLimitMinor: Long = 0L,
    val openingBalanceMinor: Long = 0L,
    /**
     * Cached running balance in minor units (source of truth is sum of LedgerEntryEntity).
     * CUSTOMER: positive = عليه (owes shop), negative = له (shop owes customer).
     * SUPPLIER: positive = علينا له (shop owes supplier), negative = المورد مدين لنا.
     */
    val currentBalanceMinor: Long = 0L,
    val promiseToPayDate: Long? = null,
    val lastActivityAt: Long = 0L,
    val lastPaymentAt: Long = 0L,
    val tag: String = "", // e.g., VIP
    val note: String = "",
    val archived: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val deletedAt: Long? = null
)

@Entity(
    tableName = "invoices",
    indices = [
        Index(value = ["type"]),
        Index(value = ["status"]),
        Index(value = ["personId"]),
        Index(value = ["dateMillis"])
    ]
)
data class InvoiceEntity(
    @PrimaryKey val id: String = MoneyUtils.newId(),
    val number: String,
    val type: String, // SALE, PURCHASE, SALE_RETURN, PURCHASE_RETURN
    val dateMillis: Long = System.currentTimeMillis(),
    val personId: String? = null,
    val personNameSnapshot: String = "عميل نقدي",
    val subtotalMinor: Long = 0L,
    val discountMinor: Long = 0L,
    val taxMinor: Long = 0L,
    val totalMinor: Long = 0L,
    val paidMinor: Long = 0L,
    val dueMinor: Long = 0L,
    val receivedMinor: Long = 0L,
    val changeMinor: Long = 0L,
    val profitMinor: Long = 0L,
    val missingCostCount: Int = 0,
    val paymentMethod: String = "CASH", // CASH, CREDIT, PARTIAL, WALLET, TRANSFER
    val status: String = "ACTIVE", // ACTIVE, HELD, CANCELLED
    val refInvoiceId: String? = null,
    val supplierInvoiceRef: String = "",
    val attachmentUri: String? = null,
    val holdLabel: String = "",
    val note: String = "",
    val cancelReason: String = "",
    val createdBy: String = "المالك",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val deletedAt: Long? = null
)

@Entity(
    tableName = "invoice_lines",
    indices = [Index(value = ["invoiceId"]), Index(value = ["itemId"])]
)
data class InvoiceLineEntity(
    @PrimaryKey val id: String = MoneyUtils.newId(),
    val invoiceId: String,
    val itemId: String,
    val nameSnapshot: String,
    val unit: String = "قطعة",
    val qtyMilli: Long,
    val unitPriceMinor: Long,
    val unitCostSnapshotMinor: Long,
    val discountMinor: Long = 0L,
    val lineTotalMinor: Long,
    val lineProfitMinor: Long = 0L,
    val restockOnReturn: Boolean = true,
    val expiryDate: Long? = null,
    val note: String = ""
)

@Entity(
    tableName = "payments",
    indices = [Index(value = ["personId"]), Index(value = ["dateMillis"])]
)
data class PaymentEntity(
    @PrimaryKey val id: String = MoneyUtils.newId(),
    val number: String,
    val personId: String,
    val personNameSnapshot: String,
    val direction: String, // IN (from customer), OUT (to supplier)
    val amountMinor: Long,
    val dateMillis: Long = System.currentTimeMillis(),
    val method: String = "CASH",
    val invoiceId: String? = null,
    val note: String = "",
    val createdBy: String = "المالك",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "ledger_entries",
    indices = [Index(value = ["personId"]), Index(value = ["dateMillis"]), Index(value = ["refId"])]
)
data class LedgerEntryEntity(
    @PrimaryKey val id: String = MoneyUtils.newId(),
    val personId: String,
    val dateMillis: Long = System.currentTimeMillis(),
    val entryType: String, // OPENING, INVOICE, PAYMENT, RETURN, ADJUST, CANCEL
    val refId: String? = null,
    val description: String,
    /** Positive increases debt (عليه / علينا له). Negative decreases debt (دفع / له). */
    val deltaMinor: Long,
    val balanceAfterMinor: Long,
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "stock_movements",
    indices = [Index(value = ["itemId"]), Index(value = ["dateMillis"])]
)
data class StockMovementEntity(
    @PrimaryKey val id: String = MoneyUtils.newId(),
    val itemId: String,
    val dateMillis: Long = System.currentTimeMillis(),
    val type: String, // SALE, PURCHASE, SALE_RETURN, PURCHASE_RETURN, ADJUST, CANCEL, OPENING
    val qtyChangeMilli: Long,
    val balanceAfterMilli: Long,
    val refId: String? = null,
    val reason: String = "",
    val createdBy: String = "المالك"
)

@Entity(tableName = "expense_categories")
data class ExpenseCategoryEntity(
    @PrimaryKey val id: String = MoneyUtils.newId(),
    val name: String,
    val iconKey: String = "receipt",
    val colorHex: String = "#1B5E3B"
)

@Entity(
    tableName = "expenses",
    indices = [Index(value = ["categoryId"]), Index(value = ["dateMillis"])]
)
data class ExpenseEntity(
    @PrimaryKey val id: String = MoneyUtils.newId(),
    val categoryId: String,
    val categoryNameSnapshot: String,
    val amountMinor: Long,
    val dateMillis: Long = System.currentTimeMillis(),
    val note: String = "",
    val isOwnerWithdrawal: Boolean = false,
    val recurringType: String = "NONE", // NONE, DAILY, MONTHLY
    val attachmentUri: String? = null,
    val createdBy: String = "المالك",
    val createdAt: Long = System.currentTimeMillis(),
    val deletedAt: Long? = null
)

@Entity(tableName = "day_closes")
data class DayCloseEntity(
    @PrimaryKey val id: String = MoneyUtils.newId(),
    val dateMillis: Long,
    val openingCashMinor: Long,
    val cashSalesMinor: Long,
    val customerCollectionsMinor: Long,
    val cashExpensesMinor: Long,
    val supplierPaymentsMinor: Long,
    val expectedCashMinor: Long,
    val actualCashMinor: Long,
    val differenceMinor: Long,
    val totalSalesMinor: Long,
    val creditSalesMinor: Long,
    val invoiceCount: Int,
    val netProfitMinor: Long,
    val note: String = "",
    val closedBy: String = "المالك",
    val closedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "audit_logs", indices = [Index(value = ["timestamp"])])
data class AuditLogEntity(
    @PrimaryKey val id: String = MoneyUtils.newId(),
    val userName: String = "المالك",
    val action: String,
    val entityType: String,
    val entityId: String = "",
    val summary: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "backup_meta")
data class BackupMetaEntity(
    @PrimaryKey val id: String = MoneyUtils.newId(),
    val createdAt: Long = System.currentTimeMillis(),
    val sizeBytes: Long = 0L,
    val location: String = "",
    val isEncrypted: Boolean = true,
    val summary: String = ""
)

@Entity(tableName = "dismissed_alerts")
data class DismissedAlertEntity(
    @PrimaryKey val alertId: String,
    val dismissedAt: Long = System.currentTimeMillis()
)
