package com.id8devhub.fieldora.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface VisitDao {
    @Query("SELECT * FROM visits WHERE createdAt >= :start AND createdAt < :end ORDER BY createdAt DESC")
    fun observeVisitsBetween(start: Long, end: Long): Flow<List<VisitEntity>>

    @Query("SELECT * FROM visits WHERE syncStatus != 'Synced' ORDER BY createdAt ASC")
    suspend fun getPending(): List<VisitEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(visit: VisitEntity)

    @Query("UPDATE visits SET shopName = :shopName, outcome = :outcome, note = :note, syncStatus = 'Pending', lastSyncAttemptAt = NULL, syncError = NULL WHERE id = :id")
    suspend fun updateVisit(id: String, shopName: String, outcome: String, note: String?)

    @Query("DELETE FROM visits WHERE id = :id")
    suspend fun deleteVisit(id: String)

    @Query("UPDATE visits SET syncStatus = :status, lastSyncAttemptAt = :attemptedAt, syncError = :error WHERE id = :id")
    suspend fun updateSync(id: String, status: String, attemptedAt: Long, error: String?)
}
