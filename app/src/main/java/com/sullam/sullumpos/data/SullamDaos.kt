package com.sullam.sullumpos.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ShopConfigDao {
    @Query("SELECT * FROM shop_config WHERE id = 'default_shop' LIMIT 1")
    fun observeConfig(): Flow<ShopConfig?>

    @Query("SELECT * FROM shop_config WHERE id = 'default_shop' LIMIT 1")
    suspend fun getConfig(): ShopConfig?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(config: ShopConfig)
}

@Dao
interface UserDao {
    @Query("SELECT * FROM users ORDER BY createdAt ASC")
    fun observeAll(): Flow<List<UserAccount>>

    @Query("SELECT * FROM users ORDER BY createdAt ASC")
    suspend fun getAll(): List<UserAccount>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(user: UserAccount)

    @Query("DELETE FROM users WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface CategoryDao {
    @Query("SELECT * FROM categories WHERE deletedAt IS NULL ORDER BY sortOrder ASC, name ASC")
    fun observeAll(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories WHERE deletedAt IS NULL ORDER BY sortOrder ASC, name ASC")
    suspend fun getAll(): List<CategoryEntity>

    @Query("SELECT * FROM categories ORDER BY sortOrder ASC")
    suspend fun getAllRaw(): List<CategoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(category: CategoryEntity)

    @Query("UPDATE categories SET deletedAt = :deletedAt WHERE id = :id")
    suspend fun softDelete(id: String, deletedAt: Long?)

    @Query("DELETE FROM categories WHERE id = :id")
    suspend fun deleteHard(id: String)
}

@Dao
interface ItemDao {
    @Query("SELECT * FROM items WHERE deletedAt IS NULL AND archived = 0 ORDER BY name ASC")
    fun observeActive(): Flow<List<ItemEntity>>

    @Query("SELECT * FROM items WHERE deletedAt IS NULL AND archived = 1 ORDER BY name ASC")
    fun observeArchived(): Flow<List<ItemEntity>>

    @Query("SELECT * FROM items WHERE deletedAt IS NOT NULL ORDER BY deletedAt DESC")
    fun observeTrashed(): Flow<List<ItemEntity>>

    @Query("SELECT * FROM items ORDER BY name ASC")
    suspend fun getAllRaw(): List<ItemEntity>

    @Query("SELECT * FROM items WHERE id = :id LIMIT 1")
    fun observeById(id: String): Flow<ItemEntity?>

    @Query("SELECT * FROM items WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): ItemEntity?

    @Query("SELECT * FROM items WHERE barcode = :barcode AND deletedAt IS NULL LIMIT 1")
    suspend fun findByBarcode(barcode: String): ItemEntity?

    @Query("SELECT * FROM items WHERE normalizedName = :normName AND deletedAt IS NULL LIMIT 1")
    suspend fun findByNormalizedName(normName: String): ItemEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: ItemEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<ItemEntity>)

    @Update
    suspend fun update(item: ItemEntity)

    @Query("UPDATE items SET archived = :archived, updatedAt = :now WHERE id = :id")
    suspend fun setArchived(id: String, archived: Boolean, now: Long = System.currentTimeMillis())

    @Query("UPDATE items SET deletedAt = :deletedAt, updatedAt = :now WHERE id = :id")
    suspend fun setDeletedAt(id: String, deletedAt: Long?, now: Long = System.currentTimeMillis())

    @Query("UPDATE items SET categoryId = NULL WHERE categoryId = :categoryId")
    suspend fun clearCategory(categoryId: String)

    @Query("DELETE FROM items WHERE id = :id")
    suspend fun deleteHard(id: String)

    @Query("DELETE FROM items WHERE deletedAt IS NOT NULL AND deletedAt < :cutoff")
    suspend fun purgeOldTrash(cutoff: Long)
}

@Dao
interface ItemUnitDao {
    @Query("SELECT * FROM item_units WHERE itemId = :itemId")
    fun observeForItem(itemId: String): Flow<List<ItemUnitEntity>>

    @Query("SELECT * FROM item_units")
    suspend fun getAllRaw(): List<ItemUnitEntity>

    @Query("SELECT * FROM item_units WHERE barcode = :barcode LIMIT 1")
    suspend fun findByBarcode(barcode: String): ItemUnitEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(unit: ItemUnitEntity)

    @Query("DELETE FROM item_units WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface PriceChangeLogDao {
    @Query("SELECT * FROM price_change_logs WHERE itemId = :itemId ORDER BY changedAt DESC")
    fun observeForItem(itemId: String): Flow<List<PriceChangeLog>>

    @Query("SELECT * FROM price_change_logs")
    suspend fun getAllRaw(): List<PriceChangeLog>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(log: PriceChangeLog)
}

@Dao
interface PersonDao {
    @Query("SELECT * FROM people WHERE deletedAt IS NULL AND archived = 0 ORDER BY currentBalanceMinor DESC, name ASC")
    fun observeActive(): Flow<List<PersonEntity>>

    @Query("SELECT * FROM people WHERE deletedAt IS NULL AND archived = 1 ORDER BY name ASC")
    fun observeArchived(): Flow<List<PersonEntity>>

    @Query("SELECT * FROM people WHERE deletedAt IS NOT NULL ORDER BY deletedAt DESC")
    fun observeTrashed(): Flow<List<PersonEntity>>

    @Query("SELECT * FROM people ORDER BY name ASC")
    suspend fun getAllRaw(): List<PersonEntity>

    @Query("SELECT * FROM people WHERE id = :id LIMIT 1")
    fun observeById(id: String): Flow<PersonEntity?>

    @Query("SELECT * FROM people WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): PersonEntity?

    @Query("SELECT * FROM people WHERE phone = :phone AND phone != '' AND deletedAt IS NULL LIMIT 1")
    suspend fun findByPhone(phone: String): PersonEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(person: PersonEntity)

    @Query("UPDATE people SET archived = :archived, updatedAt = :now WHERE id = :id")
    suspend fun setArchived(id: String, archived: Boolean, now: Long = System.currentTimeMillis())

    @Query("UPDATE people SET deletedAt = :deletedAt, updatedAt = :now WHERE id = :id")
    suspend fun setDeletedAt(id: String, deletedAt: Long?, now: Long = System.currentTimeMillis())

    @Query("DELETE FROM people WHERE id = :id")
    suspend fun deleteHard(id: String)
}

@Dao
interface InvoiceDao {
    @Query("SELECT * FROM invoices WHERE deletedAt IS NULL ORDER BY dateMillis DESC, createdAt DESC")
    fun observeAll(): Flow<List<InvoiceEntity>>

    @Query("SELECT * FROM invoices WHERE deletedAt IS NULL AND status = 'HELD' ORDER BY updatedAt DESC")
    fun observeHeld(): Flow<List<InvoiceEntity>>

    @Query("SELECT * FROM invoices WHERE deletedAt IS NULL AND personId = :personId ORDER BY dateMillis DESC")
    fun observeForPerson(personId: String): Flow<List<InvoiceEntity>>

    @Query("SELECT * FROM invoices WHERE id = :id LIMIT 1")
    fun observeById(id: String): Flow<InvoiceEntity?>

    @Query("SELECT * FROM invoices WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): InvoiceEntity?

    @Query("SELECT * FROM invoices ORDER BY dateMillis DESC")
    suspend fun getAllRaw(): List<InvoiceEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(invoice: InvoiceEntity)

    @Query("DELETE FROM invoices WHERE id = :id")
    suspend fun deleteHard(id: String)
}

@Dao
interface InvoiceLineDao {
    @Query("SELECT * FROM invoice_lines WHERE invoiceId = :invoiceId")
    fun observeForInvoice(invoiceId: String): Flow<List<InvoiceLineEntity>>

    @Query("SELECT * FROM invoice_lines WHERE invoiceId = :invoiceId")
    suspend fun getForInvoice(invoiceId: String): List<InvoiceLineEntity>

    @Query("SELECT * FROM invoice_lines")
    fun observeAll(): Flow<List<InvoiceLineEntity>>

    @Query("SELECT * FROM invoice_lines")
    suspend fun getAllRaw(): List<InvoiceLineEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(lines: List<InvoiceLineEntity>)

    @Query("DELETE FROM invoice_lines WHERE invoiceId = :invoiceId")
    suspend fun deleteForInvoice(invoiceId: String)
}

@Dao
interface PaymentDao {
    @Query("SELECT * FROM payments ORDER BY dateMillis DESC, createdAt DESC")
    fun observeAll(): Flow<List<PaymentEntity>>

    @Query("SELECT * FROM payments WHERE personId = :personId ORDER BY dateMillis DESC")
    fun observeForPerson(personId: String): Flow<List<PaymentEntity>>

    @Query("SELECT * FROM payments")
    suspend fun getAllRaw(): List<PaymentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(payment: PaymentEntity)
}

@Dao
interface LedgerEntryDao {
    @Query("SELECT * FROM ledger_entries WHERE personId = :personId ORDER BY dateMillis DESC, createdAt DESC")
    fun observeForPerson(personId: String): Flow<List<LedgerEntryEntity>>

    @Query("SELECT * FROM ledger_entries WHERE personId = :personId ORDER BY dateMillis ASC, createdAt ASC")
    suspend fun getForPersonAsc(personId: String): List<LedgerEntryEntity>

    @Query("SELECT * FROM ledger_entries ORDER BY dateMillis DESC")
    fun observeAll(): Flow<List<LedgerEntryEntity>>

    @Query("SELECT * FROM ledger_entries")
    suspend fun getAllRaw(): List<LedgerEntryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: LedgerEntryEntity)

    @Query("SELECT COALESCE(SUM(deltaMinor), 0) FROM ledger_entries WHERE personId = :personId")
    suspend fun sumBalance(personId: String): Long
}

@Dao
interface StockMovementDao {
    @Query("SELECT * FROM stock_movements WHERE itemId = :itemId ORDER BY dateMillis DESC")
    fun observeForItem(itemId: String): Flow<List<StockMovementEntity>>

    @Query("SELECT * FROM stock_movements")
    suspend fun getAllRaw(): List<StockMovementEntity>

    @Query("SELECT COALESCE(SUM(qtyChangeMilli), 0) FROM stock_movements WHERE itemId = :itemId")
    suspend fun sumQty(itemId: String): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(movement: StockMovementEntity)
}

@Dao
interface ExpenseCategoryDao {
    @Query("SELECT * FROM expense_categories ORDER BY name ASC")
    fun observeAll(): Flow<List<ExpenseCategoryEntity>>

    @Query("SELECT * FROM expense_categories")
    suspend fun getAllRaw(): List<ExpenseCategoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(category: ExpenseCategoryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(categories: List<ExpenseCategoryEntity>)
}

@Dao
interface ExpenseDao {
    @Query("SELECT * FROM expenses WHERE deletedAt IS NULL ORDER BY dateMillis DESC, createdAt DESC")
    fun observeAll(): Flow<List<ExpenseEntity>>

    @Query("SELECT * FROM expenses WHERE deletedAt IS NOT NULL ORDER BY deletedAt DESC")
    fun observeTrashed(): Flow<List<ExpenseEntity>>

    @Query("SELECT * FROM expenses ORDER BY dateMillis DESC")
    suspend fun getAllRaw(): List<ExpenseEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(expense: ExpenseEntity)

    @Query("UPDATE expenses SET deletedAt = :deletedAt WHERE id = :id")
    suspend fun setDeletedAt(id: String, deletedAt: Long?)

    @Query("DELETE FROM expenses WHERE id = :id")
    suspend fun deleteHard(id: String)
}

@Dao
interface DayCloseDao {
    @Query("SELECT * FROM day_closes ORDER BY dateMillis DESC, closedAt DESC")
    fun observeAll(): Flow<List<DayCloseEntity>>

    @Query("SELECT * FROM day_closes ORDER BY dateMillis DESC LIMIT 1")
    suspend fun getLatest(): DayCloseEntity?

    @Query("SELECT * FROM day_closes")
    suspend fun getAllRaw(): List<DayCloseEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(dayClose: DayCloseEntity)
}

@Dao
interface AuditLogDao {
    @Query("SELECT * FROM audit_logs ORDER BY timestamp DESC LIMIT 250")
    fun observeRecent(): Flow<List<AuditLogEntity>>

    @Query("SELECT * FROM audit_logs")
    suspend fun getAllRaw(): List<AuditLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(log: AuditLogEntity)
}

@Dao
interface BackupMetaDao {
    @Query("SELECT * FROM backup_meta ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<BackupMetaEntity>>

    @Query("SELECT * FROM backup_meta ORDER BY createdAt DESC LIMIT 1")
    suspend fun getLatest(): BackupMetaEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(meta: BackupMetaEntity)
}

@Dao
interface DismissedAlertDao {
    @Query("SELECT alertId FROM dismissed_alerts")
    fun observeIds(): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun dismiss(alert: DismissedAlertEntity)

    @Query("DELETE FROM dismissed_alerts")
    suspend fun clearAll()
}
