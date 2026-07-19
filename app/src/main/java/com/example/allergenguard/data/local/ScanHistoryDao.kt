package com.example.allergenguard.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ScanHistoryDao {
    @Query(
        """
        SELECT scan_history.*, COALESCE(products.isFavorite, 0) AS isFavorite
        FROM scan_history
        LEFT JOIN products ON products.barcode = scan_history.barcode
        ORDER BY scan_history.scannedAt DESC
        """
    )
    fun observeHistory(): Flow<List<ScanHistoryWithFavorite>>

    @Insert
    suspend fun insert(entry: ScanHistoryEntity)

    @Query("DELETE FROM scan_history WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM scan_history")
    suspend fun clear()
}
