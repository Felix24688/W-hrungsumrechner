package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [CurrencyRateEntity::class, HistoricalRateEntity::class],
    version = 2,
    exportSchema = false
)
abstract class CashDatabase : RoomDatabase() {
    abstract fun currencyRateDao(): CurrencyRateDao
    abstract fun historicalRateDao(): HistoricalRateDao

    companion object {
        @Volatile
        private var instance: CashDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `historical_rates` (
                        `cacheKey` TEXT NOT NULL,
                        `targetCode` TEXT NOT NULL,
                        `rangeName` TEXT NOT NULL,
                        `serializedPoints` TEXT NOT NULL,
                        `source` TEXT NOT NULL,
                        `fetchedAtMillis` INTEGER NOT NULL,
                        PRIMARY KEY(`cacheKey`)
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): CashDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    CashDatabase::class.java,
                    "cash_international_db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
