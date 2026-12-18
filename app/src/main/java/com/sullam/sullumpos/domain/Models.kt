package com.sullam.sullumpos.domain

enum class BusinessType(val label: String, val enableExpiryByDefault: Boolean = false) {
    GROCERY("بقالة"),
    SUPERMARKET("سوبر ماركت"),
    PHARMACY("صيدلية", enableExpiryByDefault = true),
    CLOTHES("ملابس"),
    ELECTRONICS("إلكترونيات"),
    CAFE("مطعم / كافيه"),
    WORKSHOP("ورشة"),
    OTHER("نشاط آخر")
}

enum class PersonType(val label: String, val plural: String) {
    CUSTOMER("عميل", "العملاء"),
    SUPPLIER("مورد", "الموردين")
}

enum class InvoiceType(val label: String, val prefix: String) {
    SALE("بيع", "S"),
    PURCHASE("شراء", "P"),
    SALE_RETURN("مرتجع بيع", "R"),
    PURCHASE_RETURN("مرتجع شراء", "PR")
}

enum class InvoiceStatus(val label: String) {
    ACTIVE("فعّالة"),
    HELD("معلّقة"),
    CANCELLED("ملغاة")
}

enum class PaymentMethod(val label: String) {
    CASH("نقدي"),
    CREDIT("آجل"),
    PARTIAL("جزئي"),
    WALLET("محفظة / بطاقة"),
    TRANSFER("تحويل بنكي")
}

enum class ItemType(val label: String) {
    GOODS("بضاعة"),
    SERVICE("خدمة (بدون مخزون)")
}

enum class StockAdjustReason(val label: String) {
    COUNT("جرد"),
    DAMAGED("تالف"),
    EXPIRED("منتهي الصلاحية"),
    GIFT("هدية / عينة"),
    LOSS("فاقد / سرقة"),
    CORRECTION("تصحيح")
}

enum class UserRole(val label: String) {
    OWNER("مالك"),
    MANAGER("مدير"),
    CASHIER("كاشير")
}

enum class FontScaleOption(val label: String, val multiplier: Float) {
    NORMAL("عادي", 1.0f),
    LARGE("كبير", 1.15f),
    EXTRA_LARGE("كبير جدًا", 1.3f)
}

enum class ThemeMode(val label: String) {
    LIGHT("فاتح"),
    DARK("داكن"),
    SYSTEM("تلقائي")
}

enum class PeriodFilter(val label: String) {
    TODAY("اليوم"),
    WEEK("الأسبوع"),
    MONTH("الشهر"),
    YEAR("السنة"),
    CUSTOM("مخصص")
}

enum class ReceiptSize(val label: String, val widthMm: Int) {
    A4("A4", 210),
    A5("A5", 148),
    THERMAL_80("إيصال ٨٠ مم", 80),
    THERMAL_58("إيصال ٥٨ مم", 58)
}

data class CartItem(
    val itemId: String,
    val name: String,
    val unit: String,
    val unitPriceMinor: Long,
    val unitCostMinor: Long,
    val qtyMilli: Long,
    val availableQtyMilli: Long,
    val isService: Boolean = false,
    val isOpenPrice: Boolean = false,
    val discountMinor: Long = 0L,
    val note: String = "",
    val expiryDate: Long? = null
) {
    val lineTotalMinor: Long
        get() = com.sullam.sullumpos.core.MoneyUtils.calculateLineTotal(unitPriceMinor, qtyMilli, discountMinor)

    val lineCostMinor: Long
        get() = com.sullam.sullumpos.core.MoneyUtils.calculateLineCost(unitCostMinor, qtyMilli)

    val isBelowCost: Boolean
        get() = unitCostMinor > 0L && unitPriceMinor < unitCostMinor
}

data class ProfitSummary(
    val totalSalesMinor: Long = 0L,
    val totalCostMinor: Long = 0L,
    val grossProfitMinor: Long = 0L,
    val totalExpensesMinor: Long = 0L,
    val netProfitMinor: Long = 0L,
    val invoiceCount: Int = 0,
    val averageInvoiceMinor: Long = 0L,
    val cashSalesMinor: Long = 0L,
    val creditSalesMinor: Long = 0L,
    val walletSalesMinor: Long = 0L,
    val missingCostItemsCount: Int = 0,
    val previousNetProfitMinor: Long = 0L,
    val previousSalesMinor: Long = 0L
)

data class MonthlyStat(
    val monthIndex: Int,
    val label: String,
    val salesMinor: Long,
    val costMinor: Long,
    val expensesMinor: Long,
    val netProfitMinor: Long
)

data class TopItemStat(
    val itemId: String,
    val name: String,
    val qtyMilli: Long,
    val revenueMinor: Long,
    val profitMinor: Long
)

data class TopPersonStat(
    val personId: String,
    val name: String,
    val totalMinor: Long,
    val invoiceCount: Int
)

data class AgingBucket(
    val label: String,
    val totalMinor: Long,
    val count: Int
)

enum class AlertKind(val label: String) {
    LOW_STOCK("المخزون"),
    EXPIRY("الصلاحية"),
    OVERDUE_DEBT("الديون"),
    BACKUP("النسخ الاحتياطي")
}

data class SmartAlert(
    val id: String,
    val kind: AlertKind,
    val title: String,
    val subtitle: String,
    val actionLabel: String,
    val targetRoute: String,
    val isUrgent: Boolean = false
)

data class DayCloseSummary(
    val dateMillis: Long,
    val openingCashMinor: Long,
    val cashSalesMinor: Long,
    val customerCollectionsMinor: Long,
    val cashExpensesMinor: Long,
    val supplierPaymentsMinor: Long,
    val expectedCashMinor: Long,
    val totalSalesMinor: Long,
    val creditSalesMinor: Long,
    val invoiceCount: Int,
    val netProfitMinor: Long
)

data class DataIntegrityReport(
    val checkedAt: Long,
    val mismatchedPeopleCount: Int,
    val mismatchedItemsCount: Int,
    val negativeStockCount: Int,
    val missingCostItemsCount: Int,
    val isHealthy: Boolean
)
