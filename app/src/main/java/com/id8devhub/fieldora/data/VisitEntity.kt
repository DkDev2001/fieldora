package com.id8devhub.fieldora.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "visits")
data class VisitEntity(
    @PrimaryKey val id: String,
    val shopName: String,
    val outcome: String,
    val note: String?,
    val createdAt: Long,
    val syncStatus: String = STATUS_PENDING,
    val lastSyncAttemptAt: Long? = null,
    val syncError: String? = null
) {
    companion object {
        const val STATUS_PENDING = "Pending"
        const val STATUS_SYNCED = "Synced"
        const val STATUS_FAILED = "Retrying"
    }
}
