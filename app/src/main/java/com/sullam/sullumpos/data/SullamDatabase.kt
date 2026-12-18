package com.sullam.sullumpos.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        ShopConfig::class,
        UserAccount::class,
        CategoryEntity::class,
        ItemEntity::class,
        ItemUnitEntity::class,
        PriceChangeLog::class,
        PersonEntity::class,
        InvoiceEntity::class,
        InvoiceLineEntity::class,
        PaymentEntity::class,
        LedgerEntryEntity::class,
        StockMovementEntity::class,
        ExpenseCategoryEntity::class,
        ExpenseEntity::class,
        DayCloseEntity::class,
        AuditLogEntity::class,
        BackupMetaEntity::class,
        DismissedAlertEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class SullamDatabase : RoomDatabase() {
    abstract fun shopConfigDao(): ShopConfigDao
    abstract fun userDao(): UserDao
    abstract fun categoryDao(): CategoryDao
    abstract fun itemDao(): ItemDao
    abstract fun itemUnitDao(): ItemUnitDao
    abstract fun priceChangeLogDao(): PriceChangeLogDao
    abstract fun personDao(): PersonDao
    abstract fun invoiceDao(): InvoiceDao
    abstract fun invoiceLineDao(): InvoiceLineDao
    abstract fun paymentDao(): PaymentDao
    abstract fun ledgerEntryDao(): LedgerEntryDao
    abstract fun stockMovementDao(): StockMovementDao
    abstract fun expenseCategoryDao(): ExpenseCategoryDao
    abstract fun expenseDao(): ExpenseDao
    abstract fun dayCloseDao(): DayCloseDao
    abstract fun auditLogDao(): AuditLogDao
    abstract fun backupMetaDao(): BackupMetaDao
    abstract fun dismissedAlertDao(): DismissedAlertDao

    companion object {
        @Volatile
        private var INSTANCE: SullamDatabase? = null

        fun getInstance(context: Context): SullamDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    SullamDatabase::class.java,
                    "sullam_local.db"
                )
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
