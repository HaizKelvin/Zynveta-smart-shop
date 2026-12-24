package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.domain.HashChainEngine
import com.example.domain.PaymentStatus
import com.example.domain.SyncStatus
import com.example.domain.TransactionIntent
import com.example.util.AuthSecurity
import java.util.UUID

@Database(
    entities = [
        ProductEntity::class,
        CustomerEntity::class,
        TransactionEntity::class,
        AuditBatchEntity::class,
        UserAccountEntity::class,
        RegisteredShopEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class ZynvetaDatabase : RoomDatabase() {
    abstract fun productDao(): ProductDao
    abstract fun customerDao(): CustomerDao
    abstract fun transactionDao(): TransactionDao
    abstract fun auditBatchDao(): AuditBatchDao
    abstract fun authDao(): AuthDao

    companion object {
        @Volatile
        private var INSTANCE: ZynvetaDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `user_accounts` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `fullName` TEXT NOT NULL,
                        `phoneOrEmail` TEXT NOT NULL,
                        `passwordSalt` TEXT NOT NULL,
                        `passwordHash` TEXT NOT NULL,
                        `createdAtMillis` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_user_accounts_phoneOrEmail` ON `user_accounts` (`phoneOrEmail`)"
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `registered_shops` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `ownerUserId` INTEGER NOT NULL,
                        `shopCode` TEXT NOT NULL,
                        `businessName` TEXT NOT NULL,
                        `category` TEXT NOT NULL,
                        `county` TEXT NOT NULL,
                        `ownerName` TEXT NOT NULL,
                        `phoneNumber` TEXT NOT NULL,
                        `tillOrPaybill` TEXT NOT NULL,
                        `registrationNumber` TEXT NOT NULL,
                        `createdAtMillis` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_registered_shops_shopCode` ON `registered_shops` (`shopCode`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_registered_shops_ownerUserId` ON `registered_shops` (`ownerUserId`)"
                )
            }
        }

        fun getInstance(context: Context): ZynvetaDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ZynvetaDatabase::class.java,
                    "zynveta_ledger.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

/**
 * Clean-start helper. Removes legacy hardcoded demo records once if they were
 * created by an earlier version, while keeping all real user-created data intact.
 */
object DatabaseSeeder {
    private val LEGACY_SAMPLE_SKUS = listOf(
        "CEM-50KG", "FLR-2KG", "SUG-2KG", "OIL-1L", "PNT-4L", "MAB-3M", "MIL-500"
    )
    private val LEGACY_SAMPLE_PHONES = listOf(
        "+254712345001", "+254722891002", "+254733410003", "+254714552004"
    )

    suspend fun removeLegacySampleDataIfPresent(database: ZynvetaDatabase) {
        val db = database.openHelper.writableDatabase
        val skuArgs = LEGACY_SAMPLE_SKUS.joinToString(",") { "'$it'" }
        val phoneArgs = LEGACY_SAMPLE_PHONES.joinToString(",") { "'$it'" }

        db.beginTransaction()
        try {
            db.execSQL("DELETE FROM products WHERE sku IN ($skuArgs)")
            db.execSQL("DELETE FROM customers WHERE phoneNumber IN ($phoneArgs)")
            db.execSQL(
                "DELETE FROM transactions WHERE rawTranscript IN (" +
                    "'Sold five packets of Kibos sugar cash'," +
                    "'Wanjiku amechukua rangi mbili za Crown, amelipa nusu'," +
                    "'Hassan amelipa deni yake yote elfu mbili na mia tano'," +
                    "'Nimeuzia Kamau mifuko mbili za cement kwa deni, amelipa half'," +
                    "'Achieng amenunua mabati tatu cash'," +
                    "'Nimelipa boda mia nne hamsini kuleta stock'" +
                    ")"
            )
            db.execSQL("DELETE FROM audit_batches WHERE networkName LIKE 'Local Audit Snapshot (Pending Backend Anchor)'")
            db.execSQL("DELETE FROM registered_shops WHERE shopCode = 'ZYN-NRB-0412' AND registrationNumber = 'BN-NRB-2024-881'")
            db.execSQL("DELETE FROM user_accounts WHERE phoneOrEmail = '+254712000111' AND fullName = 'Mama Njeri'")
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }
}

