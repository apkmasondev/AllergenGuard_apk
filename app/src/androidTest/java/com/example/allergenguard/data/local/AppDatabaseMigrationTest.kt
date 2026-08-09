package com.example.allergenguard.data.local

import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.allergenguard.domain.model.UserProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AppDatabaseMigrationTest {
    @get:Rule
    val migrationHelper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        AppDatabase::class.java
    )

    @Test
    fun migration5To6AddsDefaultDailyCaloriesWithoutLosingProfile() {
        migrationHelper.createDatabase(TEST_DATABASE, 5).apply {
            execSQL(
                """
                INSERT INTO user_profile (id, allergens, diet, onboardingCompleted)
                VALUES (1, 'MILK', 'VEGAN', 1)
                """.trimIndent()
            )
            close()
        }

        val migratedDatabase = migrationHelper.runMigrationsAndValidate(
            TEST_DATABASE,
            6,
            true,
            AppDatabase.MIGRATION_5_6
        )
        try {
            migratedDatabase.query(
                "SELECT allergens, diet, onboardingCompleted, dailyCalories FROM user_profile WHERE id = 1"
            ).use { cursor ->
                cursor.moveToFirst()
                assertEquals("MILK", cursor.getString(0))
                assertEquals("VEGAN", cursor.getString(1))
                assertEquals(1, cursor.getInt(2))
                assertEquals(UserProfile.DEFAULT_DAILY_CALORIES, cursor.getInt(3))
            }
        } finally {
            migratedDatabase.close()
        }
    }

    @Test
    fun migration6To7AddsFavoriteFlagWithoutLosingProduct() {
        migrationHelper.createDatabase(FAVORITES_TEST_DATABASE, 6).apply {
            execSQL(
                """
                INSERT INTO products (
                    barcode, name, ingredients, allergens, traces, imageUrl,
                    isVegan, isVegetarian, veganStatus, vegetarianStatus,
                    glutenFreeStatus, allergenDataAvailable, traceDataAvailable,
                    proteins, carbohydrates, fats, kcal, lastUpdated
                ) VALUES (
                    '123', 'Test product', 'Water', '', '', NULL,
                    0, 0, NULL, NULL, NULL, 1, 1,
                    NULL, NULL, NULL, NULL, 100
                )
                """.trimIndent()
            )
            close()
        }

        val migratedDatabase = migrationHelper.runMigrationsAndValidate(
            FAVORITES_TEST_DATABASE,
            7,
            true,
            AppDatabase.MIGRATION_6_7
        )
        try {
            migratedDatabase.query(
                "SELECT name, isFavorite FROM products WHERE barcode = '123'"
            ).use { cursor ->
                cursor.moveToFirst()
                assertEquals("Test product", cursor.getString(0))
                assertEquals(0, cursor.getInt(1))
            }
        } finally {
            migratedDatabase.close()
        }
    }

    @Test
    fun migration7To8AddsHistoryIndicesWithoutLosingEntries() {
        migrationHelper.createDatabase(HISTORY_INDEX_TEST_DATABASE, 7).apply {
            execSQL(
                """
                INSERT INTO scan_history (barcode, productName, imageUrl, status, scannedAt)
                VALUES ('123', 'Test product', NULL, 'DANGER', 100)
                """.trimIndent()
            )
            close()
        }

        val migratedDatabase = migrationHelper.runMigrationsAndValidate(
            HISTORY_INDEX_TEST_DATABASE,
            8,
            true,
            AppDatabase.MIGRATION_7_8
        )
        try {
            migratedDatabase.query(
                "SELECT productName, status FROM scan_history WHERE barcode = '123'"
            ).use { cursor ->
                cursor.moveToFirst()
                assertEquals("Test product", cursor.getString(0))
                assertEquals("DANGER", cursor.getString(1))
            }

            val indexNames = mutableListOf<String>()
            migratedDatabase.query(
                "SELECT name FROM sqlite_master WHERE type = 'index' AND tbl_name = 'scan_history'"
            ).use { cursor ->
                while (cursor.moveToNext()) {
                    indexNames += cursor.getString(0)
                }
            }
            assertTrue(indexNames.contains("index_scan_history_scannedAt"))
            assertTrue(indexNames.contains("index_scan_history_barcode"))
        } finally {
            migratedDatabase.close()
        }
    }

    private companion object {
        const val TEST_DATABASE = "migration-5-6-test"
        const val FAVORITES_TEST_DATABASE = "migration-6-7-test"
        const val HISTORY_INDEX_TEST_DATABASE = "migration-7-8-test"
    }
}
