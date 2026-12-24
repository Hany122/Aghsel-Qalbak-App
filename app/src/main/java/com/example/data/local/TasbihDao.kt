package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TasbihDao {
    @Query("SELECT * FROM wird_sessions ORDER BY completedAtMillis DESC LIMIT 300")
    fun observeWirdSessions(): Flow<List<WirdSessionEntity>>

    @Query("SELECT * FROM wird_sessions ORDER BY completedAtMillis DESC")
    suspend fun getAllWirdSessionsOnce(): List<WirdSessionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWirdSession(session: WirdSessionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWirdSessions(sessions: List<WirdSessionEntity>)

    @Query("DELETE FROM wird_sessions WHERE id = :id")
    suspend fun deleteWirdSession(id: Long)

    @Query("DELETE FROM wird_sessions")
    suspend fun clearAllWirdSessions()

    @Query("SELECT * FROM custom_dhikr ORDER BY createdAtMillis DESC")
    fun observeCustomAdhkar(): Flow<List<CustomDhikrEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomDhikr(item: CustomDhikrEntity): Long

    @Query("DELETE FROM custom_dhikr WHERE id = :id")
    suspend fun deleteCustomDhikr(id: Long)

    @Query("SELECT * FROM dhikr_configs ORDER BY isCustom DESC, sortOrder ASC, id ASC")
    fun observeDhikrConfigs(): Flow<List<DhikrConfigEntity>>

    @Query("SELECT * FROM dhikr_configs ORDER BY isCustom DESC, sortOrder ASC, id ASC")
    suspend fun getAllDhikrConfigsOnce(): List<DhikrConfigEntity>

    @Query("SELECT COUNT(*) FROM dhikr_configs")
    suspend fun countDhikrConfigs(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDhikrConfig(item: DhikrConfigEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertDhikrConfigs(items: List<DhikrConfigEntity>)

    @Update
    suspend fun updateDhikrConfig(item: DhikrConfigEntity)

    @Query("DELETE FROM dhikr_configs WHERE id = :id AND isCustom = 1")
    suspend fun deleteCustomDhikrConfig(id: Long)

    @Query("UPDATE dhikr_configs SET totalCount = MAX(0, totalCount + :delta), lastUsedAtMillis = :timestamp WHERE text = :text")
    suspend fun addCountToDhikr(text: String, delta: Long, timestamp: Long)

    @Query("UPDATE dhikr_configs SET targetCount = :target WHERE text = :text")
    suspend fun updateDhikrTargetByText(text: String, target: Int)

    @Query("UPDATE dhikr_configs SET targetCount = :target, targetCountText = :targetText WHERE text = :text")
    suspend fun updateDhikrTargetByTextBig(text: String, target: Int, targetText: String)

    @Query("SELECT * FROM daily_logs ORDER BY dateKey DESC")
    fun observeDailyLogs(): Flow<List<DailyLogEntity>>

    @Query("SELECT * FROM daily_logs ORDER BY dateKey DESC")
    suspend fun getAllDailyLogsOnce(): List<DailyLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDailyLog(log: DailyLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDailyLogs(logs: List<DailyLogEntity>)

    @Query("SELECT count FROM daily_logs WHERE dateKey = :dateKey AND dhikrText = :dhikrText LIMIT 1")
    suspend fun getDailyLogCount(dateKey: String, dhikrText: String): Long?

    @Query("DELETE FROM daily_logs")
    suspend fun clearAllDailyLogs()

    @Query("SELECT * FROM external_dhikr_logs ORDER BY createdAtMillis DESC, id DESC")
    fun observeExternalDhikrLogs(): Flow<List<ExternalDhikrLogEntity>>

    @Query("SELECT * FROM external_dhikr_logs ORDER BY createdAtMillis DESC, id DESC")
    suspend fun getAllExternalDhikrLogsOnce(): List<ExternalDhikrLogEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertExternalDhikrLog(entry: ExternalDhikrLogEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertExternalDhikrLogs(entries: List<ExternalDhikrLogEntity>)

    @Query("DELETE FROM external_dhikr_logs WHERE operationId = :operationId")
    suspend fun deleteExternalDhikrLogByOperationId(operationId: String)

    @Query("DELETE FROM wird_sessions WHERE id = :id")
    suspend fun deleteWirdSessionByIdInternal(id: Long)

    @Transaction
    suspend fun recordExternalAdditionTransaction(
        entry: ExternalDhikrLogEntity,
        dateKey: String,
        safeDelta: Long,
        completedWird: WirdSessionEntity?
    ): Long? {
        val insertedLogId = insertExternalDhikrLog(entry)
        if (insertedLogId == -1L) {
            return null
        }
        addCountToDhikr(entry.dhikrText, safeDelta, entry.createdAtMillis)
        val existingDaily = getDailyLogCount(dateKey, entry.dhikrText) ?: 0L
        val updatedDaily = if (Long.MAX_VALUE - existingDaily < safeDelta) {
            Long.MAX_VALUE
        } else {
            (existingDaily + safeDelta).coerceAtLeast(0L)
        }
        upsertDailyLog(DailyLogEntity(dateKey = dateKey, dhikrText = entry.dhikrText, count = updatedDaily))
        val wirdId = completedWird?.let { insertWirdSession(it) } ?: -1L
        return wirdId
    }

    @Transaction
    suspend fun rollbackExternalAdditionTransaction(
        operationId: String,
        dhikrText: String,
        dateKey: String,
        safeDelta: Long,
        timestampMillis: Long,
        insertedWirdId: Long
    ) {
        deleteExternalDhikrLogByOperationId(operationId)
        addCountToDhikr(dhikrText, -safeDelta, timestampMillis)
        val existingDaily = getDailyLogCount(dateKey, dhikrText) ?: 0L
        val revertedDaily = (existingDaily - safeDelta).coerceAtLeast(0L)
        upsertDailyLog(DailyLogEntity(dateKey = dateKey, dhikrText = dhikrText, count = revertedDaily))
        if (insertedWirdId > 0L) {
            deleteWirdSessionByIdInternal(insertedWirdId)
        }
    }

    @Query("SELECT * FROM awrad_goals ORDER BY createdAtMillis ASC, id ASC")
    fun observeGoals(): Flow<List<WirdGoalEntity>>

    @Query("SELECT * FROM awrad_goals ORDER BY createdAtMillis ASC, id ASC")
    suspend fun getAllGoalsOnce(): List<WirdGoalEntity>

    @Query("SELECT * FROM awrad_goals WHERE id = :id LIMIT 1")
    suspend fun getGoalById(id: Long): WirdGoalEntity?

    @Query("SELECT COUNT(*) FROM awrad_goals")
    suspend fun countGoals(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGoal(goal: WirdGoalEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertGoals(goals: List<WirdGoalEntity>)

    @Update
    suspend fun updateGoal(goal: WirdGoalEntity)

    @Query("DELETE FROM awrad_goals WHERE id = :id")
    suspend fun deleteGoalById(id: Long)

    @Query(
        """
        UPDATE awrad_goals
        SET currentCountText = :currentCountText,
            healingSpotsRaw = :healingSpotsRaw,
            currentGoalIstighfarText = :currentGoalIstighfarText,
            currentGoalSinsDecreasedText = :currentGoalSinsDecreasedText,
            status = :status,
            updatedAtMillis = :updatedAtMillis
        WHERE id = :goalId
        """
    )
    suspend fun updateGoalProgress(
        goalId: Long,
        currentCountText: String,
        healingSpotsRaw: String,
        currentGoalIstighfarText: String,
        currentGoalSinsDecreasedText: String,
        status: String,
        updatedAtMillis: Long
    )

    @Query(
        """
        UPDATE awrad_goals
        SET targetCountText = :targetCountText,
            status = :status,
            updatedAtMillis = :updatedAtMillis
        WHERE id = :goalId
        """
    )
    suspend fun updateGoalTarget(
        goalId: Long,
        targetCountText: String,
        status: String,
        updatedAtMillis: Long
    )

    @Query(
        """
        UPDATE awrad_goals
        SET dhikrText = :dhikrText,
            targetCountText = :targetCountText,
            status = :status,
            updatedAtMillis = :updatedAtMillis
        WHERE id = :goalId
        """
    )
    suspend fun updateGoalDhikrAndTarget(
        goalId: Long,
        dhikrText: String,
        targetCountText: String,
        status: String,
        updatedAtMillis: Long
    )

    @Query(
        """
        UPDATE awrad_goals
        SET status = :status,
            updatedAtMillis = :updatedAtMillis
        WHERE id = :goalId
        """
    )
    suspend fun updateGoalStatus(
        goalId: Long,
        status: String,
        updatedAtMillis: Long
    )
}
