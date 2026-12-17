package com.id8devhub.fieldora.data

import android.content.Context
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.flow.Flow
import java.util.Calendar
import java.util.UUID

interface VisitSyncService {
    suspend fun submit(visit: VisitEntity)
}

/** Local deterministic endpoint stub. Replace this implementation with Retrofit when an API exists. */
class FakeVisitSyncService : VisitSyncService {
    override suspend fun submit(visit: VisitEntity) {
        // The local stub accepts the stable visit ID as its idempotency key.
        kotlinx.coroutines.delay(350)
    }
}

class VisitRepository private constructor(
    private val dao: VisitDao,
    private val syncService: VisitSyncService
) {
    private val syncMutex = Mutex()

    fun observeToday(): Flow<List<VisitEntity>> {
        val start = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val end = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
            add(Calendar.DAY_OF_YEAR, 1)
        }.timeInMillis
        return dao.observeVisitsBetween(start, end)
    }

    suspend fun save(shopName: String, outcome: String, note: String?) {
        dao.insert(VisitEntity(UUID.randomUUID().toString(), shopName.trim(), outcome, note?.trim()?.takeIf { it.isNotEmpty() }, System.currentTimeMillis()))
    }

    suspend fun update(id: String, shopName: String, outcome: String, note: String?) {
        dao.updateVisit(id, shopName.trim(), outcome, note?.trim()?.takeIf { it.isNotEmpty() })
    }

    suspend fun delete(id: String) = dao.deleteVisit(id)

    suspend fun syncPending() = syncMutex.withLock {
        dao.getPending().forEach { visit ->
            val attemptedAt = System.currentTimeMillis()
            try {
                syncService.submit(visit)
                dao.updateSync(visit.id, VisitEntity.STATUS_SYNCED, attemptedAt, null)
            } catch (error: Exception) {
                dao.updateSync(visit.id, VisitEntity.STATUS_FAILED, attemptedAt, error.message ?: "Sync failed; tap Sync now to retry")
            }
        }
    }

    companion object {
        @Volatile private var instance: VisitRepository? = null
        fun get(context: Context): VisitRepository = instance ?: synchronized(this) {
            instance ?: VisitRepository(VisitDatabase.get(context).visitDao(), FakeVisitSyncService()).also { instance = it }
        }
    }
}
