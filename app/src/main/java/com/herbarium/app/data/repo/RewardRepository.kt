package com.herbarium.app.data.repo

import com.herbarium.app.data.db.HerbariumDatabase
import com.herbarium.app.data.db.PointEventEntity
import com.herbarium.app.data.db.UnlockEntity
import com.herbarium.app.domain.Collectible
import com.herbarium.app.domain.RewardCatalog
import com.herbarium.app.util.Dates
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.room.withTransaction

class RewardRepository(
    private val db: HerbariumDatabase,
    private val scope: CoroutineScope,
) {
    private val dao = db.rewardDao()
    private var syncedPoints = -1

    val points: Flow<Int> = dao.observePoints().flowOn(Dispatchers.IO)
    val claims: Flow<Set<String>> = dao.observeClaims()
        .map { rows -> rows.mapTo(HashSet(rows.size)) { it.id } }
        .flowOn(Dispatchers.IO)
    val unlocks: Flow<Set<String>> = dao.observeUnlocks()
        .map { rows -> rows.mapTo(HashSet(rows.size)) { it.key } }
        .flowOn(Dispatchers.IO)

    suspend fun awardForLog(epochDay: Long, firstOfDay: Boolean) = withContext(Dispatchers.IO) {
        val delta = RewardCatalog.POINTS_PER_LOG +
            if (firstOfDay) RewardCatalog.POINTS_FIRST_OF_DAY else 0
        dao.addPointEvent(
            PointEventEntity(
                delta = delta,
                reason = if (firstOfDay) "log+daily" else "log",
                epochDay = epochDay,
                createdAt = System.currentTimeMillis(),
            ),
        )
    }

    suspend fun claim(id: String, points: Int, reason: String): Boolean = withContext(Dispatchers.IO) {
        db.withTransaction {
            val inserted = dao.insertClaim(
                com.herbarium.app.data.db.ClaimEntity(id, points, System.currentTimeMillis()),
            )
            if (inserted == -1L) {
                false
            } else {
                dao.addPointEvent(
                    PointEventEntity(
                        delta = points,
                        reason = reason,
                        epochDay = Dates.todayEpochDay(),
                        createdAt = System.currentTimeMillis(),
                    ),
                )
                true
            }
        }
    }

    suspend fun syncUnlocks(totalPoints: Int) = withContext(Dispatchers.IO) {
        if (totalPoints <= syncedPoints) return@withContext
        syncedPoints = totalPoints
        val now = System.currentTimeMillis()
        for (item in RewardCatalog.collectibles) {
            if (totalPoints >= item.threshold) {
                dao.insertUnlock(UnlockEntity(item.id, item.kind.name, now))
            }
        }
    }

    /** Fire-and-forget unlock sync for flows that do not need the result. */
    fun syncUnlocksAsync(totalPoints: Int) {
        scope.launch { syncUnlocks(totalPoints) }
    }

    suspend fun pointsOn(epochDay: Long): Int = withContext(Dispatchers.IO) { dao.pointsOn(epochDay) }

    suspend fun reset() = withContext(Dispatchers.IO) {
        db.withTransaction {
            db.expenseDao().clear()
            db.categoryDao().clear()
            // Leftover journals would let Undo put a wiped entry back.
            db.undoDao().clear()
            db.splitDao().clear()
            dao.clearPoints()
            dao.clearClaims()
            dao.clearUnlocks()
            syncedPoints = -1
            for (category in com.herbarium.app.data.db.DefaultCategories) {
                db.categoryDao().insert(category)
            }
        }
    }

    fun unlockedItems(unlocks: Set<String>): List<Collectible> =
        RewardCatalog.collectibles.filter { it.id in unlocks }
}
