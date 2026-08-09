package com.example.allergenguard.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [ProductEntity::class, UserProfileEntity::class, ScanHistoryEntity::class],
    version = 8,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {
    abstract val productDao: ProductDao
    abstract val userProfileDao: UserProfileDao
    abstract val scanHistoryDao: ScanHistoryDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE products ADD COLUMN proteins REAL")
                db.execSQL("ALTER TABLE products ADD COLUMN carbohydrates REAL")
                db.execSQL("ALTER TABLE products ADD COLUMN fats REAL")
                db.execSQL("ALTER TABLE products ADD COLUMN kcal REAL")
            }
        }
        
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE products ADD COLUMN isVegan INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE products ADD COLUMN isVegetarian INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE products ADD COLUMN veganStatus TEXT")
                db.execSQL("ALTER TABLE products ADD COLUMN vegetarianStatus TEXT")
                db.execSQL("ALTER TABLE products ADD COLUMN glutenFreeStatus TEXT")
                db.execSQL("ALTER TABLE products ADD COLUMN allergenDataAvailable INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE products ADD COLUMN traceDataAvailable INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE user_profile ADD COLUMN onboardingCompleted INTEGER NOT NULL DEFAULT 0"
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS scan_history (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        barcode TEXT NOT NULL,
                        productName TEXT NOT NULL,
                        imageUrl TEXT,
                        status TEXT NOT NULL,
                        scannedAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE user_profile ADD COLUMN dailyCalories INTEGER NOT NULL DEFAULT 2000"
                )
            }
        }

        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE products ADD COLUMN isFavorite INTEGER NOT NULL DEFAULT 0"
                )
            }
        }

        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_scan_history_scannedAt " +
                        "ON scan_history (scannedAt)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_scan_history_barcode " +
                        "ON scan_history (barcode)"
                )
            }
        }
    }
}
