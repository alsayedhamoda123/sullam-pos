package com.sullam.sullumpos.data

import androidx.room.withTransaction
import com.sullam.sullumpos.core.AiItemPreviewRow
import com.sullam.sullumpos.core.AiPersonPreviewRow
import com.sullam.sullumpos.core.MoneyUtils
import com.sullam.sullumpos.core.SecurityUtils
import com.sullam.sullumpos.domain.CartItem
import com.sullam.sullumpos.domain.DataIntegrityReport
import com.sullam.sullumpos.domain.InvoiceStatus
import com.sullam.sullumpos.domain.InvoiceType
import com.sullam.sullumpos.domain.PaymentMethod
import com.sullam.sullumpos.domain.PersonType
import com.sullam.sullumpos.domain.StockAdjustReason
import kotlinx.coroutines.flow.Flow
import org.json.JSONArray
import org.json.JSONObject

class SullamRepository(val db: SullamDatabase) {

    val shopConfig: Flow<ShopConfig?> = db.shopConfigDao().observeConfig()
    val users: Flow<List<UserAccount>> = db.userDao().observeAll()
    val categories: Flow<List<CategoryEntity>> = db.categoryDao().observeAll()
    val activeItems: Flow<List<ItemEntity>> = db.itemDao().observeActive()
    val archivedItems: Flow<List<ItemEntity>> = db.itemDao().observeArchived()
    val trashedItems: Flow<List<ItemEntity>> = db.itemDao().observeTrashed()
    val activePeople: Flow<List<PersonEntity>> = db.personDao().observeActive()
    val archivedPeople: Flow<List<PersonEntity>> = db.personDao().observeArchived()
    val trashedPeople: Flow<List<PersonEntity>> = db.personDao().observeTrashed()
    val invoices: Flow<List<InvoiceEntity>> = db.invoiceDao().observeAll()
    val heldInvoices: Flow<List<InvoiceEntity>> = db.invoiceDao().observeHeld()
    val allInvoiceLines: Flow<List<InvoiceLineEntity>> = db.invoiceLineDao().observeAll()
    val payments: Flow<List<PaymentEntity>> = db.paymentDao().observeAll()
    val allLedgerEntries: Flow<List<LedgerEntryEntity>> = db.ledgerEntryDao().observeAll()
    val expenseCategories: Flow<List<ExpenseCategoryEntity>> = db.expenseCategoryDao().observeAll()
    val expenses: Flow<List<ExpenseEntity>> = db.expenseDao().observeAll()
    val trashedExpenses: Flow<List<ExpenseEntity>> = db.expenseDao().observeTrashed()
    val dayCloses: Flow<List<DayCloseEntity>> = db.dayCloseDao().observeAll()
    val auditLogs: Flow<List<AuditLogEntity>> = db.auditLogDao().observeRecent()
    val backups: Flow<List<BackupMetaEntity>> = db.backupMetaDao().observeAll()
    val dismissedAlertIds: Flow<List<String>> = db.dismissedAlertDao().observeIds()

    fun observeItem(id: String): Flow<ItemEntity?> = db.itemDao().observeById(id)
    fun observeItemUnits(itemId: String): Flow<List<ItemUnitEntity>> = db.itemUnitDao().observeForItem(itemId)
    fun observeItemMovements(itemId: String): Flow<List<StockMovementEntity>> = db.stockMovementDao().observeForItem(itemId)
    fun observePriceLogs(itemId: String): Flow<List<PriceChangeLog>> = db.priceChangeLogDao().observeForItem(itemId)
    fun observePerson(id: String): Flow<PersonEntity?> = db.personDao().observeById(id)
    fun observePersonLedger(id: String): Flow<List<LedgerEntryEntity>> = db.ledgerEntryDao().observeForPerson(id)
    fun observePersonInvoices(id: String): Flow<List<InvoiceEntity>> = db.invoiceDao().observeForPerson(id)
    fun observeInvoice(id: String): Flow<InvoiceEntity?> = db.invoiceDao().observeById(id)
    fun observeInvoiceLines(id: String): Flow<List<InvoiceLineEntity>> = db.invoiceLineDao().observeForInvoice(id)

    /**
     * Ensures base configuration and default expense categories exist on first run.
     * Deliberately inserts ZERO items, ZERO customers, ZERO suppliers, and ZERO invoices.
     */
    suspend fun ensureInitialized() {
        val existingConfig = db.shopConfigDao().getConfig()
        if (existingConfig == null) {
            db.shopConfigDao().upsert(ShopConfig())
        }
        val existingUsers = db.userDao().getAll()
        if (existingUsers.isEmpty()) {
            db.userDao().upsert(
                UserAccount(
                    id = "owner_default",
                    name = "المالك",
                    role = "OWNER"
                )
            )
        }
        val expCats = db.expenseCategoryDao().getAllRaw()
        if (expCats.isEmpty()) {
            db.expenseCategoryDao().insertAll(
                listOf(
                    ExpenseCategoryEntity(id = "exp_rent", name = "إيجار", iconKey = "home", colorHex = "#1B5E3B"),
                    ExpenseCategoryEntity(id = "exp_elec", name = "كهرباء", iconKey = "bolt", colorHex = "#B8860B"),
                    ExpenseCategoryEntity(id = "exp_water", name = "مياه", iconKey = "water", colorHex = "#1D6FA5"),
                    ExpenseCategoryEntity(id = "exp_salary", name = "مرتبات", iconKey = "people", colorHex = "#5E35B1"),
                    ExpenseCategoryEntity(id = "exp_trans", name = "مواصلات", iconKey = "local_shipping", colorHex = "#2E7D32"),
                    ExpenseCategoryEntity(id = "exp_maint", name = "صيانة", iconKey = "build", colorHex = "#BF360C"),
                    ExpenseCategoryEntity(id = "exp_other", name = "أخرى", iconKey = "receipt", colorHex = "#546E7A")
                )
            )
        }
        // Auto-purge trash older than 30 days
        val cutoff = System.currentTimeMillis() - 30L * 86_400_000L
        db.itemDao().purgeOldTrash(cutoff)
    }

    suspend fun getConfig(): ShopConfig = db.shopConfigDao().getConfig() ?: ShopConfig()

    suspend fun updateConfig(transform: (ShopConfig) -> ShopConfig) {
        val current = getConfig()
        db.shopConfigDao().upsert(transform(current).copy(updatedAt = System.currentTimeMillis()))
    }

    suspend fun logAudit(userName: String, action: String, entityType: String, entityId: String, summary: String) {
        db.auditLogDao().insert(
            AuditLogEntity(
                userName = userName,
                action = action,
                entityType = entityType,
                entityId = entityId,
                summary = summary
            )
        )
    }

    // --- Categories ---
    suspend fun saveCategory(category: CategoryEntity, actor: String) {
        db.categoryDao().upsert(category)
        logAudit(actor, "SAVE_CATEGORY", "CATEGORY", category.id, "حفظ التصنيف: ${category.name}")
    }

    suspend fun deleteCategory(categoryId: String, actor: String) {
        db.withTransaction {
            db.itemDao().clearCategory(categoryId)
            db.categoryDao().softDelete(categoryId, System.currentTimeMillis())
            logAudit(actor, "DELETE_CATEGORY", "CATEGORY", categoryId, "حذف تصنيف")
        }
    }

    // --- Items ---
    suspend fun findItemByBarcode(barcode: String): ItemEntity? {
        val trimmed = barcode.trim()
        if (trimmed.isEmpty()) return null
        db.itemDao().findByBarcode(trimmed)?.let { return it }
        val unitMatch = db.itemUnitDao().findByBarcode(trimmed)
        return unitMatch?.let { db.itemDao().getById(it.itemId) }
    }

    suspend fun findItemByName(name: String): ItemEntity? {
        return db.itemDao().findByNormalizedName(MoneyUtils.normalizeArabic(name))
    }

    suspend fun saveItem(item: ItemEntity, actor: String): ItemEntity {
        return db.withTransaction {
            val normalized = item.copy(
                normalizedName = MoneyUtils.normalizeArabic(item.name),
                barcode = item.barcode?.trim()?.takeIf { it.isNotEmpty() },
                updatedAt = System.currentTimeMillis()
            )
            val existing = db.itemDao().getById(normalized.id)
            if (existing != null) {
                if (existing.salePriceMinor != normalized.salePriceMinor || existing.avgCostMinor != normalized.avgCostMinor) {
                    db.priceChangeLogDao().insert(
                        PriceChangeLog(
                            itemId = normalized.id,
                            oldSalePriceMinor = existing.salePriceMinor,
                            newSalePriceMinor = normalized.salePriceMinor,
                            oldCostMinor = existing.avgCostMinor,
                            newCostMinor = normalized.avgCostMinor,
                            changedBy = actor
                        )
                    )
                }
            } else if (normalized.qtyMilli != 0L && normalized.itemType == "GOODS") {
                db.stockMovementDao().insert(
                    StockMovementEntity(
                        itemId = normalized.id,
                        type = "OPENING",
                        qtyChangeMilli = normalized.qtyMilli,
                        balanceAfterMilli = normalized.qtyMilli,
                        reason = "رصيد افتتاحي",
                        createdBy = actor
                    )
                )
            }
            db.itemDao().upsert(normalized)
            logAudit(
                actor,
                if (existing == null) "ADD_ITEM" else "EDIT_ITEM",
                "ITEM",
                normalized.id,
                "${if (existing == null) "إضافة" else "تعديل"} صنف: ${normalized.name}"
            )
            normalized
        }
    }

    suspend fun duplicateItem(itemId: String, actor: String): ItemEntity? {
        val original = db.itemDao().getById(itemId) ?: return null
        val copy = original.copy(
            id = MoneyUtils.newId(),
            name = "${original.name} (نسخة)",
            normalizedName = MoneyUtils.normalizeArabic("${original.name} (نسخة)"),
            barcode = null,
            qtyMilli = 0L,
            createdAt = System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis()
        )
        return saveItem(copy, actor)
    }

    suspend fun adjustStock(
        itemId: String,
        newQtyMilli: Long,
        reason: StockAdjustReason,
        note: String,
        actor: String
    ) {
        db.withTransaction {
            val item = db.itemDao().getById(itemId) ?: return@withTransaction
            val diff = newQtyMilli - item.qtyMilli
            if (diff == 0L) return@withTransaction
            db.itemDao().update(item.copy(qtyMilli = newQtyMilli, updatedAt = System.currentTimeMillis()))
            db.stockMovementDao().insert(
                StockMovementEntity(
                    itemId = itemId,
                    type = "ADJUST",
                    qtyChangeMilli = diff,
                    balanceAfterMilli = newQtyMilli,
                    reason = if (note.isNotBlank()) "${reason.label}: $note" else reason.label,
                    createdBy = actor
                )
            )
            logAudit(actor, "STOCK_ADJUST", "ITEM", itemId, "تسوية مخزون ${item.name}: ${reason.label}")
        }
    }

    suspend fun saveItemUnit(unit: ItemUnitEntity) = db.itemUnitDao().upsert(unit)
    suspend fun deleteItemUnit(id: String) = db.itemUnitDao().deleteById(id)

    suspend fun setItemArchived(id: String, archived: Boolean, actor: String) {
        db.itemDao().setArchived(id, archived)
        logAudit(actor, if (archived) "ARCHIVE_ITEM" else "UNARCHIVE_ITEM", "ITEM", id, if (archived) "أرشفة صنف" else "استرجاع صنف من الأرشيف")
    }

    suspend fun trashItem(id: String, actor: String) {
        db.itemDao().setDeletedAt(id, System.currentTimeMillis())
        logAudit(actor, "TRASH_ITEM", "ITEM", id, "نقل صنف لسلة المحذوفات")
    }

    suspend fun restoreItem(id: String, actor: String) {
        db.itemDao().setDeletedAt(id, null)
        db.itemDao().setArchived(id, false)
        logAudit(actor, "RESTORE_ITEM", "ITEM", id, "استرجاع صنف")
    }

    suspend fun purgeItem(id: String) = db.itemDao().deleteHard(id)

    // --- People ---
    suspend fun findPersonByPhone(phone: String): PersonEntity? {
        return db.personDao().findByPhone(MoneyUtils.toWesternDigits(phone).trim())
    }

    suspend fun savePerson(
        person: PersonEntity,
        openingBalanceDelta: Long? = null,
        actor: String
    ): PersonEntity {
        return db.withTransaction {
            val existing = db.personDao().getById(person.id)
            val now = System.currentTimeMillis()
            val clean = person.copy(
                normalizedName = MoneyUtils.normalizeArabic(person.name),
                phone = MoneyUtils.toWesternDigits(person.phone).trim(),
                updatedAt = now
            )
            if (existing == null) {
                val opening = openingBalanceDelta ?: clean.openingBalanceMinor
                val saved = clean.copy(
                    openingBalanceMinor = opening,
                    currentBalanceMinor = opening,
                    lastActivityAt = if (opening != 0L) now else 0L
                )
                db.personDao().upsert(saved)
                if (opening != 0L) {
                    db.ledgerEntryDao().insert(
                        LedgerEntryEntity(
                            personId = saved.id,
                            dateMillis = now,
                            entryType = "OPENING",
                            description = "رصيد افتتاحي",
                            deltaMinor = opening,
                            balanceAfterMinor = opening,
                            createdAt = now
                        )
                    )
                }
                logAudit(actor, "ADD_PERSON", clean.type, saved.id, "إضافة ${if (clean.type == "CUSTOMER") "عميل" else "مورد"}: ${saved.name}")
                saved
            } else {
                val saved = clean.copy(currentBalanceMinor = existing.currentBalanceMinor)
                db.personDao().upsert(saved)
                logAudit(actor, "EDIT_PERSON", clean.type, saved.id, "تعديل بيانات: ${saved.name}")
                saved
            }
        }
    }

    suspend fun setPersonArchived(id: String, archived: Boolean, actor: String) {
        db.personDao().setArchived(id, archived)
        logAudit(actor, "ARCHIVE_PERSON", "PERSON", id, if (archived) "أرشفة شخص" else "إلغاء أرشفة شخص")
    }

    suspend fun trashPerson(id: String, actor: String) {
        db.personDao().setDeletedAt(id, System.currentTimeMillis())
        logAudit(actor, "TRASH_PERSON", "PERSON", id, "نقل شخص لسلة المحذوفات")
    }

    suspend fun restorePerson(id: String, actor: String) {
        db.personDao().setDeletedAt(id, null)
        db.personDao().setArchived(id, false)
        logAudit(actor, "RESTORE_PERSON", "PERSON", id, "استرجاع شخص")
    }

    // --- Atomic Sale Checkout (FR-SAL-15 / NFR-REL-02) ---
    suspend fun completeSale(
        cartItems: List<CartItem>,
        personId: String?,
        paymentMethod: PaymentMethod,
        invoiceDiscountMinor: Long,
        receivedMinor: Long,
        paidMinorInput: Long,
        note: String,
        dateMillis: Long = System.currentTimeMillis(),
        fromHeldInvoiceId: String? = null,
        actor: String = "المالك"
    ): InvoiceEntity {
        require(cartItems.isNotEmpty()) { "السلة فارغة" }
        if (paymentMethod == PaymentMethod.CREDIT || paymentMethod == PaymentMethod.PARTIAL) {
            require(!personId.isNullOrBlank()) { "اختار العميل الأول علشان نسجل الأجل عليه." }
        }

        return db.withTransaction {
            val cfg = getConfig()
            val seq = cfg.nextSaleSeq
            val invoiceNumber = MoneyUtils.formatInvoiceNumber(cfg.salePrefix, seq)
            val subtotal = cartItems.sumOf { it.lineTotalMinor }
            val safeDiscount = invoiceDiscountMinor.coerceIn(0L, subtotal)
            val afterDiscount = subtotal - safeDiscount
            val taxMinor = if (cfg.taxEnabled) {
                MoneyUtils.calculateTaxMinor(afterDiscount, cfg.taxRateBps, cfg.taxInclusive)
            } else 0L
            val rawTotal = if (cfg.taxEnabled && !cfg.taxInclusive) afterDiscount + taxMinor else afterDiscount
            val totalMinor = MoneyUtils.applyRounding(rawTotal, cfg.roundingMinor)

            val paidMinor: Long
            val dueMinor: Long
            val changeMinor: Long
            when (paymentMethod) {
                PaymentMethod.CASH, PaymentMethod.WALLET, PaymentMethod.TRANSFER -> {
                    paidMinor = totalMinor
                    dueMinor = 0L
                    changeMinor = (receivedMinor - totalMinor).coerceAtLeast(0L)
                }
                PaymentMethod.CREDIT -> {
                    paidMinor = 0L
                    dueMinor = totalMinor
                    changeMinor = 0L
                }
                PaymentMethod.PARTIAL -> {
                    paidMinor = paidMinorInput.coerceIn(0L, totalMinor)
                    dueMinor = (totalMinor - paidMinor).coerceAtLeast(0L)
                    changeMinor = 0L
                }
            }

            val person = personId?.let { db.personDao().getById(it) }
            val invoiceId = MoneyUtils.newId()
            val lines = mutableListOf<InvoiceLineEntity>()
            var missingCostCount = 0
            var grossLineProfitSum = 0L

            for (ci in cartItems) {
                val dbItem = db.itemDao().getById(ci.itemId)
                // Always snapshot cost AT TIME OF SALE so future cost changes never alter old profit!
                val costSnapshot = dbItem?.avgCostMinor ?: ci.unitCostMinor
                if (!ci.isService && costSnapshot <= 0L) missingCostCount++
                val lineTotal = ci.lineTotalMinor
                val lineProfit = MoneyUtils.calculateLineProfit(ci.unitPriceMinor, costSnapshot, ci.qtyMilli, ci.discountMinor)
                grossLineProfitSum += lineProfit

                lines.add(
                    InvoiceLineEntity(
                        invoiceId = invoiceId,
                        itemId = ci.itemId,
                        nameSnapshot = ci.name,
                        unit = ci.unit,
                        qtyMilli = ci.qtyMilli,
                        unitPriceMinor = ci.unitPriceMinor,
                        unitCostSnapshotMinor = costSnapshot,
                        discountMinor = ci.discountMinor,
                        lineTotalMinor = lineTotal,
                        lineProfitMinor = lineProfit,
                        note = ci.note
                    )
                )

                // Deduct stock if physical goods item
                if (dbItem != null && dbItem.itemType == "GOODS") {
                    val newQty = dbItem.qtyMilli - ci.qtyMilli
                    db.itemDao().update(dbItem.copy(qtyMilli = newQty, updatedAt = System.currentTimeMillis()))
                    db.stockMovementDao().insert(
                        StockMovementEntity(
                            itemId = dbItem.id,
                            dateMillis = dateMillis,
                            type = "SALE",
                            qtyChangeMilli = -ci.qtyMilli,
                            balanceAfterMilli = newQty,
                            refId = invoiceId,
                            reason = "فاتورة بيع $invoiceNumber",
                            createdBy = actor
                        )
                    )
                }
            }

            // Net invoice profit = sum(lineProfit) - invoice-level discount
            val invoiceProfit = grossLineProfitSum - safeDiscount

            val invoice = InvoiceEntity(
                id = invoiceId,
                number = invoiceNumber,
                type = InvoiceType.SALE.name,
                dateMillis = dateMillis,
                personId = person?.id,
                personNameSnapshot = person?.name ?: "عميل نقدي",
                subtotalMinor = subtotal,
                discountMinor = safeDiscount,
                taxMinor = taxMinor,
                totalMinor = totalMinor,
                paidMinor = paidMinor,
                dueMinor = dueMinor,
                receivedMinor = if (receivedMinor > 0L) receivedMinor else paidMinor,
                changeMinor = changeMinor,
                profitMinor = invoiceProfit,
                missingCostCount = missingCostCount,
                paymentMethod = paymentMethod.name,
                status = InvoiceStatus.ACTIVE.name,
                note = note,
                createdBy = actor
            )
            db.invoiceDao().upsert(invoice)
            db.invoiceLineDao().insertAll(lines)

            // Update person ledger if linked to a customer and there is credit/due amount
            if (person != null && dueMinor > 0L) {
                val newBalance = person.currentBalanceMinor + dueMinor
                db.ledgerEntryDao().insert(
                    LedgerEntryEntity(
                        personId = person.id,
                        dateMillis = dateMillis,
                        entryType = "INVOICE",
                        refId = invoiceId,
                        description = "فاتورة بيع $invoiceNumber (${lines.size} صنف)",
                        deltaMinor = dueMinor,
                        balanceAfterMinor = newBalance,
                        note = if (paidMinor > 0L) "مدفوع جزئيًا: $paidMinor" else ""
                    )
                )
                db.personDao().upsert(
                    person.copy(
                        currentBalanceMinor = newBalance,
                        lastActivityAt = dateMillis,
                        updatedAt = System.currentTimeMillis()
                    )
                )
            } else if (person != null) {
                db.personDao().upsert(
                    person.copy(
                        lastActivityAt = dateMillis,
                        updatedAt = System.currentTimeMillis()
                    )
                )
            }

            // If resumed from held invoice, delete the held copy
            fromHeldInvoiceId?.let {
                db.invoiceLineDao().deleteForInvoice(it)
                db.invoiceDao().deleteHard(it)
            }

            db.shopConfigDao().upsert(cfg.copy(nextSaleSeq = seq + 1L, updatedAt = System.currentTimeMillis()))
            logAudit(actor, "COMPLETE_SALE", "INVOICE", invoiceId, "فاتورة بيع $invoiceNumber بمبلغ ${MoneyUtils.formatMinor(totalMinor, cfg.currency, cfg.useArabicIndicDigits)}")
            invoice
        }
    }

    // --- Hold Invoice (FR-SAL-14) ---
    suspend fun holdCart(
        cartItems: List<CartItem>,
        personId: String?,
        holdLabel: String,
        discountMinor: Long,
        note: String,
        actor: String
    ): InvoiceEntity {
        require(cartItems.isNotEmpty()) { "السلة فارغة" }
        return db.withTransaction {
            val heldList = db.invoiceDao().getAllRaw().filter { it.status == InvoiceStatus.HELD.name && it.deletedAt == null }
            require(heldList.size < 20) { "الحد الأقصى للفواتير المعلّقة ٢٠ فاتورة." }
            val person = personId?.let { db.personDao().getById(it) }
            val id = MoneyUtils.newId()
            val subtotal = cartItems.sumOf { it.lineTotalMinor }
            val inv = InvoiceEntity(
                id = id,
                number = "معلّقة-${heldList.size + 1}",
                type = InvoiceType.SALE.name,
                personId = person?.id,
                personNameSnapshot = person?.name ?: "عميل نقدي",
                subtotalMinor = subtotal,
                discountMinor = discountMinor,
                totalMinor = (subtotal - discountMinor).coerceAtLeast(0L),
                status = InvoiceStatus.HELD.name,
                holdLabel = holdLabel.ifBlank { "فاتورة معلّقة ${heldList.size + 1}" },
                note = note,
                createdBy = actor
            )
            db.invoiceDao().upsert(inv)
            db.invoiceLineDao().insertAll(
                cartItems.map { ci ->
                    InvoiceLineEntity(
                        invoiceId = id,
                        itemId = ci.itemId,
                        nameSnapshot = ci.name,
                        unit = ci.unit,
                        qtyMilli = ci.qtyMilli,
                        unitPriceMinor = ci.unitPriceMinor,
                        unitCostSnapshotMinor = ci.unitCostMinor,
                        discountMinor = ci.discountMinor,
                        lineTotalMinor = ci.lineTotalMinor,
                        note = ci.note
                    )
                }
            )
            inv
        }
    }

    suspend fun deleteHeldInvoice(id: String) {
        db.withTransaction {
            db.invoiceLineDao().deleteForInvoice(id)
            db.invoiceDao().deleteHard(id)
        }
    }

    // --- Purchase Invoice (FR-PUR-01..07) ---
    suspend fun completePurchase(
        supplierId: String,
        linesInput: List<CartItem>,
        paidNowMinor: Long,
        supplierInvoiceRef: String,
        note: String,
        dateMillis: Long = System.currentTimeMillis(),
        actor: String = "المالك"
    ): InvoiceEntity {
        require(linesInput.isNotEmpty()) { "أضف صنف واحد على الأقل" }
        return db.withTransaction {
            val supplier = db.personDao().getById(supplierId) ?: error("المورد غير موجود")
            val cfg = getConfig()
            val seq = cfg.nextPurchaseSeq
            val number = MoneyUtils.formatInvoiceNumber(cfg.purchasePrefix, seq)
            val totalMinor = linesInput.sumOf { MoneyUtils.calculateLineTotal(it.unitCostMinor, it.qtyMilli, it.discountMinor) }
            val safePaid = paidNowMinor.coerceIn(0L, totalMinor)
            val dueMinor = (totalMinor - safePaid).coerceAtLeast(0L)
            val invoiceId = MoneyUtils.newId()

            val entityLines = mutableListOf<InvoiceLineEntity>()
            for (ci in linesInput) {
                val dbItem = db.itemDao().getById(ci.itemId)
                val lineTotal = MoneyUtils.calculateLineTotal(ci.unitCostMinor, ci.qtyMilli, ci.discountMinor)
                entityLines.add(
                    InvoiceLineEntity(
                        invoiceId = invoiceId,
                        itemId = ci.itemId,
                        nameSnapshot = ci.name,
                        unit = ci.unit,
                        qtyMilli = ci.qtyMilli,
                        unitPriceMinor = ci.unitCostMinor,
                        unitCostSnapshotMinor = ci.unitCostMinor,
                        discountMinor = ci.discountMinor,
                        lineTotalMinor = lineTotal,
                        expiryDate = ci.expiryDate,
                        note = ci.note
                    )
                )
                if (dbItem != null && dbItem.itemType == "GOODS") {
                    val newAvgCost = MoneyUtils.calculateWeightedAverageCost(
                        oldQtyMilli = dbItem.qtyMilli,
                        oldCostMinor = dbItem.avgCostMinor,
                        purchasedQtyMilli = ci.qtyMilli,
                        purchaseUnitCostMinor = ci.unitCostMinor
                    )
                    val newQty = dbItem.qtyMilli + ci.qtyMilli
                    if (newAvgCost != dbItem.avgCostMinor) {
                        db.priceChangeLogDao().insert(
                            PriceChangeLog(
                                itemId = dbItem.id,
                                oldSalePriceMinor = dbItem.salePriceMinor,
                                newSalePriceMinor = dbItem.salePriceMinor,
                                oldCostMinor = dbItem.avgCostMinor,
                                newCostMinor = newAvgCost,
                                changedBy = actor
                            )
                        )
                    }
                    db.itemDao().update(
                        dbItem.copy(
                            qtyMilli = newQty,
                            avgCostMinor = newAvgCost,
                            expiryDate = ci.expiryDate ?: dbItem.expiryDate,
                            updatedAt = System.currentTimeMillis()
                        )
                    )
                    db.stockMovementDao().insert(
                        StockMovementEntity(
                            itemId = dbItem.id,
                            dateMillis = dateMillis,
                            type = "PURCHASE",
                            qtyChangeMilli = ci.qtyMilli,
                            balanceAfterMilli = newQty,
                            refId = invoiceId,
                            reason = "فاتورة شراء $number",
                            createdBy = actor
                        )
                    )
                }
            }

            val invoice = InvoiceEntity(
                id = invoiceId,
                number = number,
                type = InvoiceType.PURCHASE.name,
                dateMillis = dateMillis,
                personId = supplier.id,
                personNameSnapshot = supplier.name,
                subtotalMinor = totalMinor,
                totalMinor = totalMinor,
                paidMinor = safePaid,
                dueMinor = dueMinor,
                paymentMethod = when {
                    dueMinor == 0L -> PaymentMethod.CASH.name
                    safePaid == 0L -> PaymentMethod.CREDIT.name
                    else -> PaymentMethod.PARTIAL.name
                },
                status = InvoiceStatus.ACTIVE.name,
                supplierInvoiceRef = supplierInvoiceRef,
                note = note,
                createdBy = actor
            )
            db.invoiceDao().upsert(invoice)
            db.invoiceLineDao().insertAll(entityLines)

            if (dueMinor > 0L) {
                val newBalance = supplier.currentBalanceMinor + dueMinor
                db.ledgerEntryDao().insert(
                    LedgerEntryEntity(
                        personId = supplier.id,
                        dateMillis = dateMillis,
                        entryType = "INVOICE",
                        refId = invoiceId,
                        description = "فاتورة شراء $number (${entityLines.size} صنف)",
                        deltaMinor = dueMinor,
                        balanceAfterMinor = newBalance
                    )
                )
                db.personDao().upsert(
                    supplier.copy(
                        currentBalanceMinor = newBalance,
                        lastActivityAt = dateMillis,
                        updatedAt = System.currentTimeMillis()
                    )
                )
            } else {
                db.personDao().upsert(supplier.copy(lastActivityAt = dateMillis, updatedAt = System.currentTimeMillis()))
            }

            db.shopConfigDao().upsert(cfg.copy(nextPurchaseSeq = seq + 1L, updatedAt = System.currentTimeMillis()))
            logAudit(actor, "COMPLETE_PURCHASE", "INVOICE", invoiceId, "فاتورة شراء $number من ${supplier.name}")
            invoice
        }
    }

    // --- Return (Sale or Purchase Return) (FR-RET-01..06) ---
    suspend fun completeReturn(
        isSaleReturn: Boolean,
        originalInvoiceId: String?,
        personId: String?,
        linesInput: List<CartItem>,
        settleOnBalance: Boolean,
        restockGoods: Boolean,
        reason: String,
        dateMillis: Long = System.currentTimeMillis(),
        actor: String = "المالك"
    ): InvoiceEntity {
        require(linesInput.isNotEmpty()) { "اختار صنف واحد على الأقل للمرتجع" }
        return db.withTransaction {
            val cfg = getConfig()
            val seq = cfg.nextReturnSeq
            val prefix = if (isSaleReturn) cfg.returnPrefix else "PR"
            val number = MoneyUtils.formatInvoiceNumber(prefix, seq)
            val totalMinor = linesInput.sumOf {
                if (isSaleReturn) it.lineTotalMinor else MoneyUtils.calculateLineTotal(it.unitCostMinor, it.qtyMilli, it.discountMinor)
            }
            val person = personId?.let { db.personDao().getById(it) }
            val returnId = MoneyUtils.newId()
            var profitImpact = 0L

            val entityLines = linesInput.map { ci ->
                val unitPrice = if (isSaleReturn) ci.unitPriceMinor else ci.unitCostMinor
                val lineTotal = MoneyUtils.calculateLineTotal(unitPrice, ci.qtyMilli, ci.discountMinor)
                val lineProfit = if (isSaleReturn) {
                    MoneyUtils.calculateLineProfit(ci.unitPriceMinor, ci.unitCostMinor, ci.qtyMilli, ci.discountMinor)
                } else 0L
                profitImpact += lineProfit

                val dbItem = db.itemDao().getById(ci.itemId)
                if (dbItem != null && dbItem.itemType == "GOODS" && restockGoods) {
                    val qtyDelta = if (isSaleReturn) ci.qtyMilli else -ci.qtyMilli
                    val newQty = dbItem.qtyMilli + qtyDelta
                    db.itemDao().update(dbItem.copy(qtyMilli = newQty, updatedAt = System.currentTimeMillis()))
                    db.stockMovementDao().insert(
                        StockMovementEntity(
                            itemId = dbItem.id,
                            dateMillis = dateMillis,
                            type = if (isSaleReturn) "SALE_RETURN" else "PURCHASE_RETURN",
                            qtyChangeMilli = qtyDelta,
                            balanceAfterMilli = newQty,
                            refId = returnId,
                            reason = "مرتجع $number ${if (reason.isNotBlank()) "- $reason" else ""}",
                            createdBy = actor
                        )
                    )
                }

                InvoiceLineEntity(
                    invoiceId = returnId,
                    itemId = ci.itemId,
                    nameSnapshot = ci.name,
                    unit = ci.unit,
                    qtyMilli = ci.qtyMilli,
                    unitPriceMinor = unitPrice,
                    unitCostSnapshotMinor = ci.unitCostMinor,
                    discountMinor = ci.discountMinor,
                    lineTotalMinor = lineTotal,
                    lineProfitMinor = lineProfit,
                    restockOnReturn = restockGoods,
                    note = reason
                )
            }

            val inv = InvoiceEntity(
                id = returnId,
                number = number,
                type = if (isSaleReturn) InvoiceType.SALE_RETURN.name else InvoiceType.PURCHASE_RETURN.name,
                dateMillis = dateMillis,
                personId = person?.id,
                personNameSnapshot = person?.name ?: "عميل نقدي",
                subtotalMinor = totalMinor,
                totalMinor = totalMinor,
                paidMinor = if (!settleOnBalance) totalMinor else 0L,
                dueMinor = if (settleOnBalance) totalMinor else 0L,
                profitMinor = -profitImpact,
                status = InvoiceStatus.ACTIVE.name,
                refInvoiceId = originalInvoiceId,
                note = reason,
                createdBy = actor
            )
            db.invoiceDao().upsert(inv)
            db.invoiceLineDao().insertAll(entityLines)

            if (person != null && settleOnBalance) {
                val delta = -totalMinor // Reduces debt / creates credit
                val newBalance = person.currentBalanceMinor + delta
                db.ledgerEntryDao().insert(
                    LedgerEntryEntity(
                        personId = person.id,
                        dateMillis = dateMillis,
                        entryType = "RETURN",
                        refId = returnId,
                        description = "مرتجع $number",
                        deltaMinor = delta,
                        balanceAfterMinor = newBalance,
                        note = reason
                    )
                )
                db.personDao().upsert(
                    person.copy(
                        currentBalanceMinor = newBalance,
                        lastActivityAt = dateMillis,
                        updatedAt = System.currentTimeMillis()
                    )
                )
            }

            db.shopConfigDao().upsert(cfg.copy(nextReturnSeq = seq + 1L, updatedAt = System.currentTimeMillis()))
            logAudit(actor, "CREATE_RETURN", "INVOICE", returnId, "تسجيل مرتجع $number")
            inv
        }
    }

    // --- Cancel Invoice (atomic reversal) ---
    suspend fun cancelInvoice(invoiceId: String, reason: String, actor: String) {
        db.withTransaction {
            val inv = db.invoiceDao().getById(invoiceId) ?: return@withTransaction
            if (inv.status == InvoiceStatus.CANCELLED.name) return@withTransaction
            val lines = db.invoiceLineDao().getForInvoice(invoiceId)
            val now = System.currentTimeMillis()

            // Reverse stock movements
            val isSale = inv.type == InvoiceType.SALE.name
            val isPurchase = inv.type == InvoiceType.PURCHASE.name
            for (line in lines) {
                val dbItem = db.itemDao().getById(line.itemId) ?: continue
                if (dbItem.itemType != "GOODS") continue
                val reversalDelta = when {
                    isSale -> line.qtyMilli
                    isPurchase -> -line.qtyMilli
                    inv.type == InvoiceType.SALE_RETURN.name && line.restockOnReturn -> -line.qtyMilli
                    inv.type == InvoiceType.PURCHASE_RETURN.name && line.restockOnReturn -> line.qtyMilli
                    else -> 0L
                }
                if (reversalDelta != 0L) {
                    val newQty = dbItem.qtyMilli + reversalDelta
                    db.itemDao().update(dbItem.copy(qtyMilli = newQty, updatedAt = now))
                    db.stockMovementDao().insert(
                        StockMovementEntity(
                            itemId = dbItem.id,
                            dateMillis = now,
                            type = "CANCEL",
                            qtyChangeMilli = reversalDelta,
                            balanceAfterMilli = newQty,
                            refId = invoiceId,
                            reason = "إلغاء فاتورة ${inv.number}: $reason",
                            createdBy = actor
                        )
                    )
                }
            }

            // Reverse ledger entry if invoice affected balance
            if (inv.personId != null && inv.dueMinor > 0L) {
                val person = db.personDao().getById(inv.personId)
                if (person != null) {
                    val reversalLedger = when (inv.type) {
                        InvoiceType.SALE.name, InvoiceType.PURCHASE.name -> -inv.dueMinor
                        InvoiceType.SALE_RETURN.name, InvoiceType.PURCHASE_RETURN.name -> inv.dueMinor
                        else -> 0L
                    }
                    if (reversalLedger != 0L) {
                        val newBalance = person.currentBalanceMinor + reversalLedger
                        db.ledgerEntryDao().insert(
                            LedgerEntryEntity(
                                personId = person.id,
                                dateMillis = now,
                                entryType = "CANCEL",
                                refId = invoiceId,
                                description = "إلغاء ${inv.number}",
                                deltaMinor = reversalLedger,
                                balanceAfterMinor = newBalance,
                                note = reason
                            )
                        )
                        db.personDao().upsert(
                            person.copy(
                                currentBalanceMinor = newBalance,
                                lastActivityAt = now,
                                updatedAt = now
                            )
                        )
                    }
                }
            }

            db.invoiceDao().upsert(
                inv.copy(
                    status = InvoiceStatus.CANCELLED.name,
                    cancelReason = reason.ifBlank { "إلغاء يدوي" },
                    updatedAt = now
                )
            )
            logAudit(actor, "CANCEL_INVOICE", "INVOICE", invoiceId, "إلغاء فاتورة ${inv.number} — السبب: $reason")
        }
    }

    // --- Payments (S24) ---
    suspend fun recordPayment(
        personId: String,
        amountMinor: Long,
        method: PaymentMethod,
        dateMillis: Long = System.currentTimeMillis(),
        note: String = "",
        actor: String = "المالك"
    ): PaymentEntity {
        require(amountMinor > 0L) { "اكتب مبلغ أكبر من صفر" }
        return db.withTransaction {
            val person = db.personDao().getById(personId) ?: error("الشخص غير موجود")
            val cfg = getConfig()
            val seq = cfg.nextPaymentSeq
            val number = MoneyUtils.formatInvoiceNumber(cfg.paymentPrefix, seq)
            val direction = if (person.type == PersonType.CUSTOMER.name) "IN" else "OUT"

            val payment = PaymentEntity(
                number = number,
                personId = personId,
                personNameSnapshot = person.name,
                direction = direction,
                amountMinor = amountMinor,
                dateMillis = dateMillis,
                method = method.name,
                note = note,
                createdBy = actor
            )
            db.paymentDao().insert(payment)

            val newBalance = person.currentBalanceMinor - amountMinor
            db.ledgerEntryDao().insert(
                LedgerEntryEntity(
                    personId = personId,
                    dateMillis = dateMillis,
                    entryType = "PAYMENT",
                    refId = payment.id,
                    description = if (direction == "IN") "دفعة مستلمة ($number)" else "دفعة مدفوعة ($number)",
                    deltaMinor = -amountMinor,
                    balanceAfterMinor = newBalance,
                    note = note
                )
            )
            db.personDao().upsert(
                person.copy(
                    currentBalanceMinor = newBalance,
                    lastActivityAt = dateMillis,
                    lastPaymentAt = dateMillis,
                    updatedAt = System.currentTimeMillis()
                )
            )
            db.shopConfigDao().upsert(cfg.copy(nextPaymentSeq = seq + 1L, updatedAt = System.currentTimeMillis()))
            logAudit(actor, "RECORD_PAYMENT", "PAYMENT", payment.id, "تسجيل دفعة $number مع ${person.name}")
            payment
        }
    }

    // --- Manual Balance Adjustment (S26) ---
    suspend fun addManualLedgerEntry(
        personId: String,
        deltaMinor: Long, // positive = عليه / علينا له، negative = له
        reason: String,
        dateMillis: Long = System.currentTimeMillis(),
        actor: String
    ) {
        require(deltaMinor != 0L) { "اكتب مبلغ صحيح" }
        db.withTransaction {
            val person = db.personDao().getById(personId) ?: error("الشخص غير موجود")
            val newBalance = person.currentBalanceMinor + deltaMinor
            db.ledgerEntryDao().insert(
                LedgerEntryEntity(
                    personId = personId,
                    dateMillis = dateMillis,
                    entryType = "ADJUST",
                    description = "حركة يدوية: ${reason.ifBlank { "تعديل رصيد" }}",
                    deltaMinor = deltaMinor,
                    balanceAfterMinor = newBalance,
                    note = reason
                )
            )
            db.personDao().upsert(
                person.copy(
                    currentBalanceMinor = newBalance,
                    lastActivityAt = dateMillis,
                    updatedAt = System.currentTimeMillis()
                )
            )
            logAudit(actor, "MANUAL_ADJUST", "PERSON", personId, "تعديل يدوي لرصيد ${person.name}: $reason")
        }
    }

    // --- Expenses ---
    suspend fun saveExpense(expense: ExpenseEntity, actor: String) {
        db.expenseDao().upsert(expense)
        logAudit(actor, "SAVE_EXPENSE", "EXPENSE", expense.id, "تسجيل مصروف: ${expense.categoryNameSnapshot}")
    }

    suspend fun saveExpenseCategory(cat: ExpenseCategoryEntity) = db.expenseCategoryDao().upsert(cat)

    suspend fun trashExpense(id: String, actor: String) {
        db.expenseDao().setDeletedAt(id, System.currentTimeMillis())
        logAudit(actor, "DELETE_EXPENSE", "EXPENSE", id, "حذف مصروف")
    }

    suspend fun restoreExpense(id: String) = db.expenseDao().setDeletedAt(id, null)

    // --- Day Close ---
    suspend fun saveDayClose(entity: DayCloseEntity, actor: String) {
        db.dayCloseDao().insert(entity)
        logAudit(actor, "DAY_CLOSE", "DAY_CLOSE", entity.id, "قفل يوم ${MoneyUtils.formatDate(entity.dateMillis, true)}")
    }

    suspend fun getLatestDayClose(): DayCloseEntity? = db.dayCloseDao().getLatest()

    // --- Users ---
    suspend fun saveUser(user: UserAccount, actor: String) {
        db.userDao().upsert(user)
        logAudit(actor, "SAVE_USER", "USER", user.id, "حفظ مستخدم: ${user.name}")
    }

    suspend fun deleteUser(id: String, actor: String) {
        if (id == "owner_default") return
        db.userDao().deleteById(id)
        logAudit(actor, "DELETE_USER", "USER", id, "حذف مستخدم")
    }

    // --- Alerts ---
    suspend fun dismissAlert(alertId: String) = db.dismissedAlertDao().dismiss(DismissedAlertEntity(alertId))
    suspend fun clearDismissedAlerts() = db.dismissedAlertDao().clearAll()

    // --- Data Integrity Verification (NFR-REL-05) ---
    suspend fun checkDataIntegrity(): DataIntegrityReport {
        val people = db.personDao().getAllRaw().filter { it.deletedAt == null }
        val items = db.itemDao().getAllRaw().filter { it.deletedAt == null && it.itemType == "GOODS" }
        var mismatchedPeople = 0
        var mismatchedItems = 0
        var negativeStock = 0
        var missingCost = 0

        for (p in people) {
            val ledgerSum = db.ledgerEntryDao().sumBalance(p.id)
            if (ledgerSum != p.currentBalanceMinor) mismatchedPeople++
        }
        for (i in items) {
            val moveSum = db.stockMovementDao().sumQty(i.id)
            if (moveSum != i.qtyMilli) mismatchedItems++
            if (i.qtyMilli < 0L) negativeStock++
            if (i.avgCostMinor <= 0L) missingCost++
        }
        return DataIntegrityReport(
            checkedAt = System.currentTimeMillis(),
            mismatchedPeopleCount = mismatchedPeople,
            mismatchedItemsCount = mismatchedItems,
            negativeStockCount = negativeStock,
            missingCostItemsCount = missingCost,
            isHealthy = mismatchedPeople == 0 && mismatchedItems == 0
        )
    }

    suspend fun repairBalancesAndStock(actor: String) {
        db.withTransaction {
            val people = db.personDao().getAllRaw()
            for (p in people) {
                val sum = db.ledgerEntryDao().sumBalance(p.id)
                if (sum != p.currentBalanceMinor) {
                    db.personDao().upsert(p.copy(currentBalanceMinor = sum))
                }
            }
            val items = db.itemDao().getAllRaw()
            for (i in items) {
                if (i.itemType == "GOODS") {
                    val sum = db.stockMovementDao().sumQty(i.id)
                    if (sum != i.qtyMilli) {
                        db.itemDao().update(i.copy(qtyMilli = sum))
                    }
                }
            }
            logAudit(actor, "REPAIR_INTEGRITY", "SYSTEM", "", "إصلاح تناسق الأرصدة والمخزون")
        }
    }

    // --- Backup & Restore (FR-BKP-01..08) ---
    suspend fun buildBackupJson(password: String?): Pair<String, String> {
        val root = JSONObject()
        root.put("schemaVersion", 1)
        root.put("createdAt", System.currentTimeMillis())
        val cfg = getConfig()
        root.put("shopName", cfg.name)
        root.put("shop", JSONObject().apply {
            put("name", cfg.name)
            put("phone", cfg.phone)
            put("address", cfg.address)
            put("taxNo", cfg.taxNo)
            put("businessType", cfg.businessType)
            put("currency", cfg.currency)
            put("currencyFullName", cfg.currencyFullName)
            put("useArabicIndicDigits", cfg.useArabicIndicDigits)
            put("invoiceFooterNote", cfg.invoiceFooterNote)
            put("taxEnabled", cfg.taxEnabled)
            put("taxRateBps", cfg.taxRateBps)
            put("nextSaleSeq", cfg.nextSaleSeq)
            put("nextPurchaseSeq", cfg.nextPurchaseSeq)
            put("nextReturnSeq", cfg.nextReturnSeq)
            put("nextPaymentSeq", cfg.nextPaymentSeq)
        })

        val cats = db.categoryDao().getAllRaw()
        root.put("categories", JSONArray().apply {
            cats.forEach {
                put(JSONObject().apply {
                    put("id", it.id); put("name", it.name); put("colorHex", it.colorHex); put("sortOrder", it.sortOrder)
                })
            }
        })

        val items = db.itemDao().getAllRaw()
        root.put("items", JSONArray().apply {
            items.forEach {
                put(JSONObject().apply {
                    put("id", it.id); put("name", it.name); put("barcode", it.barcode ?: "")
                    put("categoryId", it.categoryId ?: ""); put("unit", it.unit)
                    put("allowsFraction", it.allowsFraction)
                    put("salePriceMinor", it.salePriceMinor); put("avgCostMinor", it.avgCostMinor)
                    put("qtyMilli", it.qtyMilli); put("minQtyMilli", it.minQtyMilli)
                    put("expiryDate", it.expiryDate ?: 0L); put("itemType", it.itemType)
                    put("isOpenPrice", it.isOpenPrice); put("isFavorite", it.isFavorite)
                    put("note", it.note); put("archived", it.archived)
                })
            }
        })

        val people = db.personDao().getAllRaw()
        root.put("people", JSONArray().apply {
            people.forEach {
                put(JSONObject().apply {
                    put("id", it.id); put("type", it.type); put("name", it.name)
                    put("phone", it.phone); put("address", it.address)
                    put("creditLimitMinor", it.creditLimitMinor)
                    put("openingBalanceMinor", it.openingBalanceMinor)
                    put("currentBalanceMinor", it.currentBalanceMinor)
                    put("lastActivityAt", it.lastActivityAt)
                    put("lastPaymentAt", it.lastPaymentAt)
                    put("note", it.note); put("archived", it.archived)
                })
            }
        })

        val invoices = db.invoiceDao().getAllRaw()
        root.put("invoices", JSONArray().apply {
            invoices.forEach {
                put(JSONObject().apply {
                    put("id", it.id); put("number", it.number); put("type", it.type)
                    put("dateMillis", it.dateMillis); put("personId", it.personId ?: "")
                    put("personNameSnapshot", it.personNameSnapshot)
                    put("subtotalMinor", it.subtotalMinor); put("discountMinor", it.discountMinor)
                    put("taxMinor", it.taxMinor); put("totalMinor", it.totalMinor)
                    put("paidMinor", it.paidMinor); put("dueMinor", it.dueMinor)
                    put("profitMinor", it.profitMinor); put("paymentMethod", it.paymentMethod)
                    put("status", it.status); put("note", it.note); put("cancelReason", it.cancelReason)
                })
            }
        })

        val lines = db.invoiceLineDao().getAllRaw()
        root.put("invoiceLines", JSONArray().apply {
            lines.forEach {
                put(JSONObject().apply {
                    put("id", it.id); put("invoiceId", it.invoiceId); put("itemId", it.itemId)
                    put("nameSnapshot", it.nameSnapshot); put("unit", it.unit)
                    put("qtyMilli", it.qtyMilli); put("unitPriceMinor", it.unitPriceMinor)
                    put("unitCostSnapshotMinor", it.unitCostSnapshotMinor)
                    put("discountMinor", it.discountMinor); put("lineTotalMinor", it.lineTotalMinor)
                    put("lineProfitMinor", it.lineProfitMinor)
                })
            }
        })

        val ledger = db.ledgerEntryDao().getAllRaw()
        root.put("ledger", JSONArray().apply {
            ledger.forEach {
                put(JSONObject().apply {
                    put("id", it.id); put("personId", it.personId); put("dateMillis", it.dateMillis)
                    put("entryType", it.entryType); put("refId", it.refId ?: "")
                    put("description", it.description); put("deltaMinor", it.deltaMinor)
                    put("balanceAfterMinor", it.balanceAfterMinor); put("note", it.note)
                })
            }
        })

        val moves = db.stockMovementDao().getAllRaw()
        root.put("stockMovements", JSONArray().apply {
            moves.forEach {
                put(JSONObject().apply {
                    put("id", it.id); put("itemId", it.itemId); put("dateMillis", it.dateMillis)
                    put("type", it.type); put("qtyChangeMilli", it.qtyChangeMilli)
                    put("balanceAfterMilli", it.balanceAfterMilli); put("reason", it.reason)
                })
            }
        })

        val expenses = db.expenseDao().getAllRaw()
        root.put("expenses", JSONArray().apply {
            expenses.forEach {
                put(JSONObject().apply {
                    put("id", it.id); put("categoryId", it.categoryId)
                    put("categoryNameSnapshot", it.categoryNameSnapshot)
                    put("amountMinor", it.amountMinor); put("dateMillis", it.dateMillis)
                    put("note", it.note); put("isOwnerWithdrawal", it.isOwnerWithdrawal)
                    put("recurringType", it.recurringType)
                })
            }
        })

        val summary = "أصناف: ${items.size} · أشخاص: ${people.size} · فواتير: ${invoices.size}"
        val raw = root.toString()
        val checksum = SecurityUtils.sha256(raw)
        val envelope = JSONObject().apply {
            put("checksum", checksum)
            put("payload", raw)
        }.toString()
        val finalContent = if (!password.isNullOrBlank()) {
            SecurityUtils.encryptPayload(envelope, password)
        } else {
            SecurityUtils.encryptPayload(envelope, "SULLAM_LOCAL_DEFAULT_KEY_V1")
        }
        return finalContent to summary
    }

    suspend fun recordBackupMeta(sizeBytes: Long, location: String, summary: String, encrypted: Boolean) {
        db.backupMetaDao().insert(
            BackupMetaEntity(
                sizeBytes = sizeBytes,
                location = location,
                isEncrypted = encrypted,
                summary = summary
            )
        )
    }

    suspend fun inspectBackupPayload(encoded: String, password: String?): String {
        val decrypted = try {
            SecurityUtils.decryptPayload(
                encoded,
                if (!password.isNullOrBlank()) password else "SULLAM_LOCAL_DEFAULT_KEY_V1"
            )
        } catch (e: Exception) {
            error("تعذّر فك التشفير — تأكد من كلمة المرور الصحيحة.")
        }
        val env = JSONObject(decrypted)
        val payload = env.getString("payload")
        val checksum = env.getString("checksum")
        if (SecurityUtils.sha256(payload) != checksum) error("ملف النسخة الاحتياطية غير سليم أو تالف.")
        val root = JSONObject(payload)
        val schemaVersion = root.optInt("schemaVersion", 1)
        if (schemaVersion > 1) error("النسخة دي من إصدار أحدث من التطبيق. حدّث التطبيق الأول.")
        val itemsCount = root.optJSONArray("items")?.length() ?: 0
        val peopleCount = root.optJSONArray("people")?.length() ?: 0
        val invCount = root.optJSONArray("invoices")?.length() ?: 0
        return "أصناف: $itemsCount · أشخاص: $peopleCount · فواتير: $invCount"
    }

    suspend fun restoreFromBackup(encoded: String, password: String?) {
        val decrypted = SecurityUtils.decryptPayload(
            encoded,
            if (!password.isNullOrBlank()) password else "SULLAM_LOCAL_DEFAULT_KEY_V1"
        )
        val env = JSONObject(decrypted)
        val payload = env.getString("payload")
        val checksum = env.getString("checksum")
        require(SecurityUtils.sha256(payload) == checksum) { "ملف النسخة غير سليم." }
        val root = JSONObject(payload)
        require(root.optInt("schemaVersion", 1) <= 1) { "إصدار النسخة أحدث من التطبيق." }

        db.withTransaction {
            db.clearAllTables()
            ensureInitialized()

            root.optJSONObject("shop")?.let { s ->
                val cfg = getConfig()
                db.shopConfigDao().upsert(
                    cfg.copy(
                        name = s.optString("name"),
                        phone = s.optString("phone"),
                        address = s.optString("address"),
                        taxNo = s.optString("taxNo"),
                        businessType = s.optString("businessType", "SUPERMARKET"),
                        currency = s.optString("currency", "ج"),
                        currencyFullName = s.optString("currencyFullName", "جنيه مصري"),
                        useArabicIndicDigits = s.optBoolean("useArabicIndicDigits", true),
                        invoiceFooterNote = s.optString("invoiceFooterNote", "شكرًا لتعاملكم معنا"),
                        taxEnabled = s.optBoolean("taxEnabled", false),
                        taxRateBps = s.optInt("taxRateBps", 1400),
                        nextSaleSeq = s.optLong("nextSaleSeq", 1L),
                        nextPurchaseSeq = s.optLong("nextPurchaseSeq", 1L),
                        nextReturnSeq = s.optLong("nextReturnSeq", 1L),
                        nextPaymentSeq = s.optLong("nextPaymentSeq", 1L),
                        onboardingCompleted = true
                    )
                )
            }

            root.optJSONArray("categories")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    db.categoryDao().upsert(
                        CategoryEntity(
                            id = o.getString("id"),
                            name = o.getString("name"),
                            colorHex = o.optString("colorHex", "#1B5E3B"),
                            sortOrder = o.optInt("sortOrder", i)
                        )
                    )
                }
            }

            root.optJSONArray("items")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val exp = o.optLong("expiryDate", 0L).takeIf { it > 0L }
                    db.itemDao().upsert(
                        ItemEntity(
                            id = o.getString("id"),
                            name = o.getString("name"),
                            barcode = o.optString("barcode").takeIf { it.isNotBlank() },
                            categoryId = o.optString("categoryId").takeIf { it.isNotBlank() },
                            unit = o.optString("unit", "قطعة"),
                            allowsFraction = o.optBoolean("allowsFraction", false),
                            salePriceMinor = o.optLong("salePriceMinor"),
                            avgCostMinor = o.optLong("avgCostMinor"),
                            qtyMilli = o.optLong("qtyMilli"),
                            minQtyMilli = o.optLong("minQtyMilli"),
                            expiryDate = exp,
                            itemType = o.optString("itemType", "GOODS"),
                            isOpenPrice = o.optBoolean("isOpenPrice", false),
                            isFavorite = o.optBoolean("isFavorite", false),
                            note = o.optString("note"),
                            archived = o.optBoolean("archived", false)
                        )
                    )
                }
            }

            root.optJSONArray("people")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    db.personDao().upsert(
                        PersonEntity(
                            id = o.getString("id"),
                            type = o.getString("type"),
                            name = o.getString("name"),
                            phone = o.optString("phone"),
                            address = o.optString("address"),
                            creditLimitMinor = o.optLong("creditLimitMinor"),
                            openingBalanceMinor = o.optLong("openingBalanceMinor"),
                            currentBalanceMinor = o.optLong("currentBalanceMinor"),
                            lastActivityAt = o.optLong("lastActivityAt"),
                            lastPaymentAt = o.optLong("lastPaymentAt"),
                            note = o.optString("note"),
                            archived = o.optBoolean("archived", false)
                        )
                    )
                }
            }

            root.optJSONArray("invoices")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    db.invoiceDao().upsert(
                        InvoiceEntity(
                            id = o.getString("id"),
                            number = o.getString("number"),
                            type = o.getString("type"),
                            dateMillis = o.optLong("dateMillis"),
                            personId = o.optString("personId").takeIf { it.isNotBlank() },
                            personNameSnapshot = o.optString("personNameSnapshot"),
                            subtotalMinor = o.optLong("subtotalMinor"),
                            discountMinor = o.optLong("discountMinor"),
                            taxMinor = o.optLong("taxMinor"),
                            totalMinor = o.optLong("totalMinor"),
                            paidMinor = o.optLong("paidMinor"),
                            dueMinor = o.optLong("dueMinor"),
                            profitMinor = o.optLong("profitMinor"),
                            paymentMethod = o.optString("paymentMethod", "CASH"),
                            status = o.optString("status", "ACTIVE"),
                            note = o.optString("note"),
                            cancelReason = o.optString("cancelReason")
                        )
                    )
                }
            }

            root.optJSONArray("invoiceLines")?.let { arr ->
                val list = mutableListOf<InvoiceLineEntity>()
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    list.add(
                        InvoiceLineEntity(
                            id = o.getString("id"),
                            invoiceId = o.getString("invoiceId"),
                            itemId = o.getString("itemId"),
                            nameSnapshot = o.getString("nameSnapshot"),
                            unit = o.optString("unit", "قطعة"),
                            qtyMilli = o.optLong("qtyMilli"),
                            unitPriceMinor = o.optLong("unitPriceMinor"),
                            unitCostSnapshotMinor = o.optLong("unitCostSnapshotMinor"),
                            discountMinor = o.optLong("discountMinor"),
                            lineTotalMinor = o.optLong("lineTotalMinor"),
                            lineProfitMinor = o.optLong("lineProfitMinor")
                        )
                    )
                }
                db.invoiceLineDao().insertAll(list)
            }

            root.optJSONArray("ledger")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    db.ledgerEntryDao().insert(
                        LedgerEntryEntity(
                            id = o.getString("id"),
                            personId = o.getString("personId"),
                            dateMillis = o.optLong("dateMillis"),
                            entryType = o.getString("entryType"),
                            refId = o.optString("refId").takeIf { it.isNotBlank() },
                            description = o.getString("description"),
                            deltaMinor = o.optLong("deltaMinor"),
                            balanceAfterMinor = o.optLong("balanceAfterMinor"),
                            note = o.optString("note")
                        )
                    )
                }
            }

            root.optJSONArray("stockMovements")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    db.stockMovementDao().insert(
                        StockMovementEntity(
                            id = o.getString("id"),
                            itemId = o.getString("itemId"),
                            dateMillis = o.optLong("dateMillis"),
                            type = o.getString("type"),
                            qtyChangeMilli = o.optLong("qtyChangeMilli"),
                            balanceAfterMilli = o.optLong("balanceAfterMilli"),
                            reason = o.optString("reason")
                        )
                    )
                }
            }

            root.optJSONArray("expenses")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    db.expenseDao().upsert(
                        ExpenseEntity(
                            id = o.getString("id"),
                            categoryId = o.getString("categoryId"),
                            categoryNameSnapshot = o.getString("categoryNameSnapshot"),
                            amountMinor = o.optLong("amountMinor"),
                            dateMillis = o.optLong("dateMillis"),
                            note = o.optString("note"),
                            isOwnerWithdrawal = o.optBoolean("isOwnerWithdrawal", false),
                            recurringType = o.optString("recurringType", "NONE")
                        )
                    )
                }
            }
        }
    }

    /**
     * Opt-in starter catalog ONLY called when user explicitly checks the box during Onboarding (FR-ONB-06).
     */
    suspend fun seedOptionalStarterItems(businessType: String, actor: String) {
        db.withTransaction {
            val catFood = CategoryEntity(id = MoneyUtils.newId(), name = if (businessType == "PHARMACY") "مسكنات وعلاج" else "مواد غذائية", colorHex = "#1B5E3B", sortOrder = 0)
            val catOther = CategoryEntity(id = MoneyUtils.newId(), name = if (businessType == "PHARMACY") "عناية شخصية" else "منظفات ومشروبات", colorHex = "#B8860B", sortOrder = 1)
            db.categoryDao().upsert(catFood)
            db.categoryDao().upsert(catOther)

            val starter = if (businessType == "PHARMACY") {
                listOf(
                    ItemEntity(name = "باراسيتامول ٥٠٠ مجم", categoryId = catFood.id, unit = "علبة", salePriceMinor = 3500L, avgCostMinor = 2600L, qtyMilli = 25000L, minQtyMilli = 5000L, isFavorite = true),
                    ItemEntity(name = "فيتامين سي فوار", categoryId = catFood.id, unit = "علبة", salePriceMinor = 6500L, avgCostMinor = 4800L, qtyMilli = 15000L, minQtyMilli = 4000L, isFavorite = true),
                    ItemEntity(name = "كحول طبي ٧٠٪", categoryId = catOther.id, unit = "عبوة", salePriceMinor = 4000L, avgCostMinor = 2800L, qtyMilli = 20000L, minQtyMilli = 5000L)
                )
            } else {
                listOf(
                    ItemEntity(name = "زيت عباد الشمس ١ لتر", categoryId = catFood.id, unit = "زجاجة", salePriceMinor = 6500L, avgCostMinor = 5400L, qtyMilli = 40000L, minQtyMilli = 10000L, barcode = "6221000000017", isFavorite = true),
                    ItemEntity(name = "سكر ١ كيلو", categoryId = catFood.id, unit = "كيس", salePriceMinor = 3000L, avgCostMinor = 2500L, qtyMilli = 80000L, minQtyMilli = 15000L, barcode = "6221000000024", isFavorite = true),
                    ItemEntity(name = "أرز مصري ١ كيلو", categoryId = catFood.id, unit = "كيس", salePriceMinor = 3500L, avgCostMinor = 2800L, qtyMilli = 20000L, minQtyMilli = 5000L, barcode = "6221000000031", isFavorite = true),
                    ItemEntity(name = "شاي ٢٥٠ جم", categoryId = catOther.id, unit = "علبة", salePriceMinor = 6000L, avgCostMinor = 4800L, qtyMilli = 12000L, minQtyMilli = 4000L, isFavorite = true),
                    ItemEntity(name = "أصناف متفرقة", categoryId = catOther.id, unit = "قطعة", salePriceMinor = 0L, avgCostMinor = 0L, qtyMilli = 0L, itemType = "SERVICE", isOpenPrice = true, isFavorite = true)
                )
            }
            starter.forEach { saveItem(it, actor) }
        }
    }

    /**
     * Bulk imports validated AI JSON items in a single transaction, auto-creating missing categories.
     */
    suspend fun importItemsFromAi(rows: List<AiItemPreviewRow>, actor: String): Int {
        val valid = rows.filter { it.error == null && it.salePriceMinor != null }
        if (valid.isEmpty()) return 0
        return db.withTransaction {
            val existingCats = db.categoryDao().getAllRaw().toMutableList()
            var importedCount = 0
            valid.forEach { row ->
                val catId = if (row.categoryName.isNotBlank()) {
                    val normCat = MoneyUtils.normalizeArabic(row.categoryName)
                    val found = existingCats.firstOrNull { MoneyUtils.normalizeArabic(it.name) == normCat && it.deletedAt == null }
                    if (found != null) {
                        found.id
                    } else {
                        val created = CategoryEntity(
                            id = MoneyUtils.newId(),
                            name = row.categoryName,
                            colorHex = "#1B5E3B",
                            sortOrder = existingCats.size
                        )
                        db.categoryDao().upsert(created)
                        existingCats.add(created)
                        created.id
                    }
                } else null

                val item = ItemEntity(
                    name = row.name,
                    normalizedName = MoneyUtils.normalizeArabic(row.name),
                    barcode = row.barcode,
                    categoryId = catId,
                    unit = row.unit,
                    salePriceMinor = row.salePriceMinor ?: 0L,
                    avgCostMinor = row.costPriceMinor,
                    qtyMilli = row.qtyMilli,
                    minQtyMilli = row.minQtyMilli,
                    itemType = row.itemType,
                    note = row.note
                )
                saveItem(item, actor)
                importedCount++
            }
            logAudit(actor, "AI_IMPORT_ITEMS", "ITEM", "", "استيراد $importedCount صنف عبر JSON الذكاء الاصطناعي")
            importedCount
        }
    }

    /**
     * Bulk imports validated AI JSON customers & suppliers with optional opening ledger balances.
     */
    suspend fun importPeopleFromAi(rows: List<AiPersonPreviewRow>, actor: String): Int {
        val valid = rows.filter { it.error == null }
        if (valid.isEmpty()) return 0
        return db.withTransaction {
            var importedCount = 0
            valid.forEach { row ->
                val person = PersonEntity(
                    type = row.type,
                    name = row.name,
                    normalizedName = MoneyUtils.normalizeArabic(row.name),
                    phone = row.phone,
                    address = row.address,
                    openingBalanceMinor = row.openingBalanceMinor,
                    currentBalanceMinor = 0L,
                    creditLimitMinor = row.creditLimitMinor,
                    note = row.note
                )
                savePerson(person, openingBalanceDelta = row.openingBalanceMinor.takeIf { it != 0L }, actor = actor)
                importedCount++
            }
            logAudit(actor, "AI_IMPORT_PEOPLE", "PERSON", "", "استيراد $importedCount عميل/مورد عبر JSON الذكاء الاصطناعي")
            importedCount
        }
    }

    suspend fun factoryResetAllData() {
        db.withTransaction {
            db.clearAllTables()
            ensureInitialized()
        }
    }
}
