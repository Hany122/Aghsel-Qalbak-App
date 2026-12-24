package com.example.data.repository

import com.example.data.local.CustomDhikrEntity
import com.example.data.local.DailyLogEntity
import com.example.data.local.DhikrConfigEntity
import com.example.data.local.ExternalDhikrLogEntity
import com.example.data.local.StoredTasbihState
import com.example.data.local.TasbihDao
import com.example.data.local.TasbihPreferences
import com.example.data.local.WirdGoalEntity
import com.example.data.local.WirdGoalStatus
import com.example.data.local.WirdSessionEntity
import com.example.data.local.effectiveAddedCountBig
import com.example.data.local.effectiveCountBig
import com.example.data.local.effectiveCurrentCountBig
import com.example.data.local.effectiveNewCountBig
import com.example.data.local.effectivePreviousCountBig
import com.example.data.local.effectiveTargetBig
import com.example.data.local.effectiveTargetCountBig
import com.example.domain.HeartAppearanceDefaults
import com.example.domain.HeartPosition
import com.example.domain.PlaybackSpeed
import com.example.domain.PlaybackSpeedConfig
import com.example.domain.SinsCalculationMode
import com.example.domain.TasbihNumberUtils
import com.example.domain.TasbihPresets
import com.example.domain.TasbihSoundOption
import com.example.domain.TasbihStatisticsCalculator
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject
import java.math.BigInteger

interface TasbihRepository {
    val storedState: Flow<StoredTasbihState>
    val completedWirds: Flow<List<WirdSessionEntity>>
    val customAdhkar: Flow<List<CustomDhikrEntity>>
    val dhikrConfigs: Flow<List<DhikrConfigEntity>>
    val dailyLogs: Flow<List<DailyLogEntity>>
    val externalDhikrLogs: Flow<List<ExternalDhikrLogEntity>>
    val goals: Flow<List<WirdGoalEntity>>
        get() = emptyFlow()

    suspend fun ensureSeedAdhkar()
    suspend fun saveCount(currentCount: BigInteger, totalLifetimeCount: BigInteger)
    suspend fun saveTarget(targetCount: BigInteger, activeDhikrText: String)
    suspend fun saveSelectedDhikr(dhikr: String, id: Long? = null)
    suspend fun savePlaybackSpeed(speed: PlaybackSpeed)
    suspend fun savePlaybackSpeedMultiplier(multiplier: Float)
    suspend fun saveContinueAfterTarget(enabled: Boolean)
    suspend fun saveVibrationEnabled(enabled: Boolean)
    suspend fun saveSoundEnabled(enabled: Boolean)
    suspend fun saveTasbihSoundOption(option: TasbihSoundOption)
    suspend fun saveHeartbeatEnabled(enabled: Boolean)
    suspend fun saveNightModeEnabled(enabled: Boolean)
    suspend fun saveHeartScale(scale: Float)
    suspend fun saveHeartPosition(position: HeartPosition)
    suspend fun saveDhikrVoiceEnabled(enabled: Boolean)
    suspend fun saveIstighfarChantEnabled(enabled: Boolean)
    suspend fun saveVoicePromptEnabled(enabled: Boolean)
    suspend fun saveAudioVolume(volume: Float)
    suspend fun saveCustomAudio(uri: String?, displayName: String?)
    suspend fun saveHealingSpotsRaw(raw: String)
    suspend fun saveGoodDeedsAndSins(goodDeedsCount: BigInteger, sinsCount: BigInteger)
    suspend fun saveSinsCount(sinsCount: BigInteger)
    suspend fun saveSinsCalculationMode(mode: SinsCalculationMode)
    suspend fun saveDefinedSinsBalance(initialBalance: BigInteger, remainingBalance: BigInteger)
    suspend fun saveDeedsStats(
        goodDeedsCount: BigInteger,
        sinsCount: BigInteger,
        openSinsCounter: BigInteger,
        currentGoalIstighfarCount: BigInteger,
        totalIstighfarAllGoals: BigInteger,
        directIstighfarAllGoals: BigInteger,
        externalIstighfarAllGoals: BigInteger,
        currentGoalSinsDecreased: BigInteger,
        totalSinsDecreasedAllGoals: BigInteger
    )
    suspend fun archiveGoalAndResetCurrentCount(goalHistoryRaw: String)
    suspend fun resetCurrentCountOnly()
    suspend fun saveMeaningsProgress(
        lastShownMeaningId: String?,
        lastShownMeaningNumber: Int,
        shownMeaningIdsRaw: String,
        lastShownMeaningMilestone: Long = 0L
    )
    suspend fun recordCompletedWird(dhikrText: String, count: BigInteger, targetCount: BigInteger)
    suspend fun incrementDhikrUsage(dhikrText: String, delta: Long)
    suspend fun addCustomDhikr(text: String, defaultTarget: BigInteger = BigInteger.valueOf(100L)): Long
    suspend fun updateDhikrConfig(item: DhikrConfigEntity)
    suspend fun deleteCustomDhikrConfig(id: Long)
    suspend fun deleteCustomDhikr(id: Long)
    suspend fun deleteWirdSession(id: Long)
    suspend fun clearAllHistory()
    suspend fun recordExternalDhikrAddition(
        operationId: String,
        dhikrText: String,
        addedCount: BigInteger,
        previousCount: BigInteger,
        newCount: BigInteger,
        newLifetimeCount: BigInteger,
        targetCount: BigInteger,
        healingSpotsRaw: String,
        crossedGoal: Boolean,
        createdAtMillis: Long,
        goalId: Long = 0L
    ): Result<Boolean>
    suspend fun saveActiveGoalId(goalId: Long?) = Unit
    suspend fun saveAwradDataRepairVersion(version: Int) = Unit
    suspend fun saveUniversalDhikrTotals(
        totalDhikrAllGoals: BigInteger,
        directDhikrAllGoals: BigInteger,
        externalDhikrAllGoals: BigInteger
    ) = Unit
    suspend fun createLocalSafetyBackupIfNeeded(backupKey: String): Boolean = false
    suspend fun getAllDhikrConfigsOnce(): List<DhikrConfigEntity> = emptyList()
    suspend fun getAllDailyLogsOnce(): List<DailyLogEntity> = emptyList()
    suspend fun getAllExternalDhikrLogsOnce(): List<ExternalDhikrLogEntity> = emptyList()
    suspend fun createGoal(goal: WirdGoalEntity): Long = 0L
    suspend fun getAllGoalsOnce(): List<WirdGoalEntity> = emptyList()
    suspend fun getGoalById(goalId: Long): WirdGoalEntity? = null
    suspend fun updateGoalProgress(
        goalId: Long,
        currentCount: BigInteger,
        healingSpotsRaw: String,
        currentGoalIstighfarCount: BigInteger,
        currentGoalSinsDecreased: BigInteger,
        status: WirdGoalStatus,
        updatedAtMillis: Long
    ) = Unit
    suspend fun updateGoalTarget(
        goalId: Long,
        targetCount: BigInteger,
        status: WirdGoalStatus,
        updatedAtMillis: Long
    ) = Unit
    suspend fun updateGoalDhikrAndTarget(
        goalId: Long,
        dhikrText: String,
        targetCount: BigInteger,
        status: WirdGoalStatus,
        updatedAtMillis: Long
    ) = Unit
    suspend fun updateGoalStatus(
        goalId: Long,
        status: WirdGoalStatus,
        updatedAtMillis: Long
    ) = Unit
    suspend fun deleteGoal(goalId: Long) = Unit
    suspend fun exportBackupJson(): String
    suspend fun importBackupJson(jsonString: String): Result<Int>
}

class DefaultTasbihRepository(
    private val preferences: TasbihPreferences,
    private val dao: TasbihDao,
    private val localBackupWriter: ((backupKey: String, json: String) -> Boolean)? = null
) : TasbihRepository {

    override val storedState: Flow<StoredTasbihState> = preferences.stateFlow
    override val completedWirds: Flow<List<WirdSessionEntity>> = dao.observeWirdSessions()
    override val customAdhkar: Flow<List<CustomDhikrEntity>> = dao.observeCustomAdhkar()
    override val dhikrConfigs: Flow<List<DhikrConfigEntity>> = dao.observeDhikrConfigs()
    override val dailyLogs: Flow<List<DailyLogEntity>> = dao.observeDailyLogs()
    override val externalDhikrLogs: Flow<List<ExternalDhikrLogEntity>> = dao.observeExternalDhikrLogs()
    override val goals: Flow<List<WirdGoalEntity>> = dao.observeGoals()

    override suspend fun ensureSeedAdhkar() {
        if (dao.countDhikrConfigs() == 0) {
            val seedItems = TasbihPresets.builtInSeedAdhkar.mapIndexed { index, (text, target) ->
                DhikrConfigEntity(
                    text = text,
                    targetCount = target,
                    isCustom = false,
                    sortOrder = index,
                    targetCountText = target.toString()
                )
            }
            dao.insertDhikrConfigs(seedItems)
        }
    }

    override suspend fun saveCount(currentCount: BigInteger, totalLifetimeCount: BigInteger) {
        preferences.updateCountAndLifetime(currentCount, totalLifetimeCount)
    }

    override suspend fun saveTarget(targetCount: BigInteger, activeDhikrText: String) {
        val safeTarget = if (targetCount > BigInteger.ZERO) targetCount else BigInteger.ONE
        preferences.saveTargetCount(safeTarget)
        dao.updateDhikrTargetByTextBig(
            text = activeDhikrText,
            target = TasbihNumberUtils.toSafeIntClamped(safeTarget, 1),
            targetText = safeTarget.toString()
        )
    }

    override suspend fun saveSelectedDhikr(dhikr: String, id: Long?) {
        preferences.saveSelectedDhikr(dhikr, id)
    }

    override suspend fun savePlaybackSpeed(speed: PlaybackSpeed) {
        preferences.savePlaybackSpeed(speed)
    }

    override suspend fun savePlaybackSpeedMultiplier(multiplier: Float) {
        preferences.savePlaybackSpeedMultiplier(multiplier)
    }

    override suspend fun saveContinueAfterTarget(enabled: Boolean) {
        preferences.saveContinueAfterTarget(enabled)
    }

    override suspend fun saveVibrationEnabled(enabled: Boolean) {
        preferences.saveVibrationEnabled(enabled)
    }

    override suspend fun saveSoundEnabled(enabled: Boolean) {
        preferences.saveSoundEnabled(enabled)
    }

    override suspend fun saveTasbihSoundOption(option: TasbihSoundOption) {
        preferences.saveTasbihSoundOption(option)
    }

    override suspend fun saveHeartbeatEnabled(enabled: Boolean) {
        preferences.saveHeartbeatEnabled(enabled)
    }

    override suspend fun saveNightModeEnabled(enabled: Boolean) {
        preferences.saveNightModeEnabled(enabled)
    }

    override suspend fun saveHeartScale(scale: Float) {
        preferences.saveHeartScale(scale)
    }

    override suspend fun saveHeartPosition(position: HeartPosition) {
        preferences.saveHeartPosition(position)
    }

    override suspend fun saveDhikrVoiceEnabled(enabled: Boolean) {
        preferences.saveDhikrVoiceEnabled(enabled)
    }

    override suspend fun saveIstighfarChantEnabled(enabled: Boolean) {
        preferences.saveIstighfarChantEnabled(enabled)
    }

    override suspend fun saveVoicePromptEnabled(enabled: Boolean) {
        preferences.saveVoicePromptEnabled(enabled)
    }

    override suspend fun saveAudioVolume(volume: Float) {
        preferences.saveAudioVolume(volume)
    }

    override suspend fun saveCustomAudio(uri: String?, displayName: String?) {
        preferences.saveCustomAudio(uri, displayName)
    }

    override suspend fun saveHealingSpotsRaw(raw: String) {
        preferences.saveHealingSpotsRaw(raw)
    }

    override suspend fun saveGoodDeedsAndSins(goodDeedsCount: BigInteger, sinsCount: BigInteger) {
        preferences.saveGoodDeedsAndSins(goodDeedsCount, sinsCount)
    }

    override suspend fun saveSinsCount(sinsCount: BigInteger) {
        preferences.saveSinsCount(sinsCount)
    }

    override suspend fun saveSinsCalculationMode(mode: SinsCalculationMode) {
        preferences.saveSinsCalculationMode(mode)
    }

    override suspend fun saveDefinedSinsBalance(
        initialBalance: BigInteger,
        remainingBalance: BigInteger
    ) {
        preferences.saveDefinedSinsBalance(initialBalance, remainingBalance)
    }

    override suspend fun saveDeedsStats(
        goodDeedsCount: BigInteger,
        sinsCount: BigInteger,
        openSinsCounter: BigInteger,
        currentGoalIstighfarCount: BigInteger,
        totalIstighfarAllGoals: BigInteger,
        directIstighfarAllGoals: BigInteger,
        externalIstighfarAllGoals: BigInteger,
        currentGoalSinsDecreased: BigInteger,
        totalSinsDecreasedAllGoals: BigInteger
    ) {
        preferences.saveDeedsStats(
            goodDeedsCount = goodDeedsCount,
            sinsCount = sinsCount,
            openSinsCounter = openSinsCounter,
            currentGoalIstighfarCount = currentGoalIstighfarCount,
            totalIstighfarAllGoals = totalIstighfarAllGoals,
            directIstighfarAllGoals = directIstighfarAllGoals,
            externalIstighfarAllGoals = externalIstighfarAllGoals,
            currentGoalSinsDecreased = currentGoalSinsDecreased,
            totalSinsDecreasedAllGoals = totalSinsDecreasedAllGoals
        )
    }

    override suspend fun saveUniversalDhikrTotals(
        totalDhikrAllGoals: BigInteger,
        directDhikrAllGoals: BigInteger,
        externalDhikrAllGoals: BigInteger
    ) {
        preferences.saveUniversalDhikrTotals(
            totalDhikrAllGoals = totalDhikrAllGoals,
            directDhikrAllGoals = directDhikrAllGoals,
            externalDhikrAllGoals = externalDhikrAllGoals
        )
    }

    override suspend fun archiveGoalAndResetCurrentCount(goalHistoryRaw: String) {
        preferences.archiveGoalAndResetCurrentCount(goalHistoryRaw)
    }

    override suspend fun resetCurrentCountOnly() {
        preferences.resetCurrentCountOnly()
    }

    override suspend fun saveMeaningsProgress(
        lastShownMeaningId: String?,
        lastShownMeaningNumber: Int,
        shownMeaningIdsRaw: String,
        lastShownMeaningMilestone: Long
    ) {
        preferences.saveMeaningsProgress(
            lastShownMeaningId = lastShownMeaningId,
            lastShownMeaningNumber = lastShownMeaningNumber,
            shownMeaningIdsRaw = shownMeaningIdsRaw,
            lastShownMeaningMilestone = lastShownMeaningMilestone
        )
    }

    override suspend fun recordCompletedWird(dhikrText: String, count: BigInteger, targetCount: BigInteger) {
        val safeCount = if (count >= BigInteger.ZERO) count else BigInteger.ZERO
        val safeTarget = if (targetCount > BigInteger.ZERO) targetCount else BigInteger.ONE
        dao.insertWirdSession(
            WirdSessionEntity(
                dhikrText = dhikrText,
                count = TasbihNumberUtils.toSafeIntClamped(safeCount, 0),
                targetCount = TasbihNumberUtils.toSafeIntClamped(safeTarget, 1),
                countText = safeCount.toString(),
                targetCountText = safeTarget.toString()
            )
        )
    }

    override suspend fun incrementDhikrUsage(dhikrText: String, delta: Long) {
        val now = System.currentTimeMillis()
        dao.addCountToDhikr(dhikrText, delta, now)

        val dateKey = TasbihStatisticsCalculator.todayKey(now)
        val existing = dao.getDailyLogCount(dateKey, dhikrText) ?: 0L
        val updated = (existing + delta).coerceAtLeast(0L)
        dao.upsertDailyLog(DailyLogEntity(dateKey = dateKey, dhikrText = dhikrText, count = updated))
    }

    override suspend fun addCustomDhikr(text: String, defaultTarget: BigInteger): Long {
        val clean = text.trim()
        val safeTarget = if (defaultTarget > BigInteger.ZERO) defaultTarget else BigInteger.ONE
        return dao.insertDhikrConfig(
            DhikrConfigEntity(
                text = clean,
                targetCount = TasbihNumberUtils.toSafeIntClamped(safeTarget, 1),
                isCustom = true,
                sortOrder = 100,
                targetCountText = safeTarget.toString()
            )
        )
    }

    override suspend fun updateDhikrConfig(item: DhikrConfigEntity) {
        dao.updateDhikrConfig(item)
    }

    override suspend fun deleteCustomDhikrConfig(id: Long) {
        dao.deleteCustomDhikrConfig(id)
    }

    override suspend fun deleteCustomDhikr(id: Long) {
        dao.deleteCustomDhikr(id)
    }

    override suspend fun deleteWirdSession(id: Long) {
        dao.deleteWirdSession(id)
    }

    override suspend fun clearAllHistory() {
        dao.clearAllWirdSessions()
        dao.clearAllDailyLogs()
    }

    override suspend fun recordExternalDhikrAddition(
        operationId: String,
        dhikrText: String,
        addedCount: BigInteger,
        previousCount: BigInteger,
        newCount: BigInteger,
        newLifetimeCount: BigInteger,
        targetCount: BigInteger,
        healingSpotsRaw: String,
        crossedGoal: Boolean,
        createdAtMillis: Long,
        goalId: Long
    ): Result<Boolean> {
        if (operationId.isBlank() || addedCount <= BigInteger.ZERO) {
            return Result.failure(IllegalArgumentException("Invalid external dhikr addition"))
        }
        val safeDelta = TasbihNumberUtils.toSafeLongClamped(addedCount, 0L)
        val dateKey = TasbihStatisticsCalculator.todayKey(createdAtMillis)
        val safeTarget = if (targetCount > BigInteger.ZERO) targetCount else BigInteger.ONE
        val entry = ExternalDhikrLogEntity(
            operationId = operationId,
            dhikrText = dhikrText,
            addedCount = TasbihNumberUtils.toSafeIntClamped(addedCount, 1),
            addedCountText = addedCount.toString(),
            previousCountText = previousCount.coerceAtLeast(BigInteger.ZERO).toString(),
            newCountText = newCount.coerceAtLeast(BigInteger.ZERO).toString(),
            targetCountText = safeTarget.toString(),
            operationType = ExternalDhikrLogEntity.TYPE_EXTERNAL_ADDITION,
            createdAtMillis = createdAtMillis,
            goalId = goalId
        )
        val completedWird = if (crossedGoal) {
            WirdSessionEntity(
                dhikrText = dhikrText,
                count = TasbihNumberUtils.toSafeIntClamped(newCount, 0),
                targetCount = TasbihNumberUtils.toSafeIntClamped(safeTarget, 1),
                completedAtMillis = createdAtMillis,
                countText = newCount.coerceAtLeast(BigInteger.ZERO).toString(),
                targetCountText = safeTarget.toString()
            )
        } else {
            null
        }

        val insertedWirdId = try {
            dao.recordExternalAdditionTransaction(
                entry = entry,
                dateKey = dateKey,
                safeDelta = safeDelta,
                completedWird = completedWird
            )
        } catch (e: Exception) {
            return Result.failure(e)
        }

        // Null means the unique operationId already existed (duplicate submission prevented).
        if (insertedWirdId == null) {
            return Result.success(false)
        }

        return try {
            preferences.saveCountLifetimeAndSpots(
                currentCount = newCount,
                totalLifetimeCount = newLifetimeCount,
                healingSpotsRaw = healingSpotsRaw
            )
            Result.success(true)
        } catch (e: Exception) {
            // Roll back the Room transaction so counter and external log never drift.
            runCatching {
                dao.rollbackExternalAdditionTransaction(
                    operationId = operationId,
                    dhikrText = dhikrText,
                    dateKey = dateKey,
                    safeDelta = safeDelta,
                    timestampMillis = createdAtMillis,
                    insertedWirdId = insertedWirdId
                )
            }
            Result.failure(e)
        }
    }

    override suspend fun saveActiveGoalId(goalId: Long?) {
        preferences.saveActiveGoalId(goalId)
    }

    override suspend fun saveAwradDataRepairVersion(version: Int) {
        preferences.saveAwradDataRepairVersion(version)
    }

    override suspend fun createLocalSafetyBackupIfNeeded(backupKey: String): Boolean {
        val writer = localBackupWriter ?: return false
        return runCatching {
            val snapshotJson = exportBackupJson()
            writer(backupKey, snapshotJson)
        }.getOrDefault(false)
    }

    override suspend fun getAllDhikrConfigsOnce(): List<DhikrConfigEntity> =
        dao.getAllDhikrConfigsOnce()

    override suspend fun getAllDailyLogsOnce(): List<DailyLogEntity> =
        dao.getAllDailyLogsOnce()

    override suspend fun getAllExternalDhikrLogsOnce(): List<ExternalDhikrLogEntity> =
        dao.getAllExternalDhikrLogsOnce()

    override suspend fun createGoal(goal: WirdGoalEntity): Long = dao.insertGoal(goal)

    override suspend fun getAllGoalsOnce(): List<WirdGoalEntity> = dao.getAllGoalsOnce()

    override suspend fun getGoalById(goalId: Long): WirdGoalEntity? = dao.getGoalById(goalId)

    override suspend fun updateGoalProgress(
        goalId: Long,
        currentCount: BigInteger,
        healingSpotsRaw: String,
        currentGoalIstighfarCount: BigInteger,
        currentGoalSinsDecreased: BigInteger,
        status: WirdGoalStatus,
        updatedAtMillis: Long
    ) {
        if (goalId <= 0L) return
        dao.updateGoalProgress(
            goalId = goalId,
            currentCountText = currentCount.max(BigInteger.ZERO).toString(),
            healingSpotsRaw = healingSpotsRaw,
            currentGoalIstighfarText = currentGoalIstighfarCount.max(BigInteger.ZERO).toString(),
            currentGoalSinsDecreasedText = currentGoalSinsDecreased.max(BigInteger.ZERO).toString(),
            status = status.id,
            updatedAtMillis = updatedAtMillis
        )
    }

    override suspend fun updateGoalTarget(
        goalId: Long,
        targetCount: BigInteger,
        status: WirdGoalStatus,
        updatedAtMillis: Long
    ) {
        if (goalId <= 0L) return
        dao.updateGoalTarget(
            goalId = goalId,
            targetCountText = if (targetCount > BigInteger.ZERO) targetCount.toString() else "1",
            status = status.id,
            updatedAtMillis = updatedAtMillis
        )
    }

    override suspend fun updateGoalDhikrAndTarget(
        goalId: Long,
        dhikrText: String,
        targetCount: BigInteger,
        status: WirdGoalStatus,
        updatedAtMillis: Long
    ) {
        if (goalId <= 0L) return
        dao.updateGoalDhikrAndTarget(
            goalId = goalId,
            dhikrText = dhikrText,
            targetCountText = if (targetCount > BigInteger.ZERO) targetCount.toString() else "1",
            status = status.id,
            updatedAtMillis = updatedAtMillis
        )
    }

    override suspend fun updateGoalStatus(
        goalId: Long,
        status: WirdGoalStatus,
        updatedAtMillis: Long
    ) {
        if (goalId <= 0L) return
        dao.updateGoalStatus(
            goalId = goalId,
            status = status.id,
            updatedAtMillis = updatedAtMillis
        )
    }

    override suspend fun deleteGoal(goalId: Long) {
        if (goalId <= 0L) return
        dao.deleteGoalById(goalId)
    }

    override suspend fun exportBackupJson(): String {
        val state = preferences.stateFlow.first()
        val sessions = dao.getAllWirdSessionsOnce()
        val configs = dao.getAllDhikrConfigsOnce()
        val logs = dao.getAllDailyLogsOnce()
        val externalLogs = dao.getAllExternalDhikrLogsOnce()
        val allGoals = dao.getAllGoalsOnce()

        val root = JSONObject().apply {
            put("version", 1)
            put("exportedAtMillis", System.currentTimeMillis())

            put("state", JSONObject().apply {
                put("currentCount", TasbihNumberUtils.toSafeIntClamped(state.currentCount, 0))
                put("currentCountText", state.currentCount.toString())
                put("targetCount", TasbihNumberUtils.toSafeIntClamped(state.targetCount, 1))
                put("targetCountText", state.targetCount.toString())
                put("selectedDhikr", state.selectedDhikr)
                put("playbackSpeed", state.playbackSpeed.multiplier)
                put("playbackSpeedMultiplier", PlaybackSpeedConfig.normalize(state.playbackSpeedMultiplier).toDouble())
                put("continueAfterTarget", state.continueAfterTarget)
                put("isVibrationEnabled", state.isVibrationEnabled)
                put("isSoundEnabled", state.isSoundEnabled)
                put("tasbihSoundOption", state.tasbihSoundOption.id)
                put("isHeartbeatEnabled", state.isHeartbeatEnabled)
                put("isNightModeEnabled", state.isNightModeEnabled)
                put("heartScale", state.heartScale.toDouble())
                put("heartPosition", state.heartPosition.id)
                put("isDhikrVoiceEnabled", state.isDhikrVoiceEnabled)
                put("isIstighfarChantEnabled", state.isIstighfarChantEnabled)
                put("isVoicePromptEnabled", state.isVoicePromptEnabled)
                put("audioVolume", state.audioVolume.toDouble())
                put("healingSpotsRaw", state.healingSpotsRaw)
                put("totalLifetimeCount", TasbihNumberUtils.toSafeLongClamped(state.totalLifetimeCount, 0L))
                put("totalLifetimeCountText", state.totalLifetimeCount.toString())
                put("goodDeedsCountText", state.goodDeedsCount.max(BigInteger.ZERO).toString())
                put("sinsCalculationMode", state.sinsCalculationMode.id)
                put("definedSinsInitialBalanceText", state.definedSinsInitialBalance.max(BigInteger.ZERO).toString())
                put("sinsCountText", state.sinsCount.max(BigInteger.ZERO).toString())
                put("openSinsCounterText", state.openSinsCounter.toString())
                put("currentGoalIstighfarText", state.currentGoalIstighfarCount.max(BigInteger.ZERO).toString())
                put("totalIstighfarAllGoalsText", state.totalIstighfarAllGoals.max(BigInteger.ZERO).toString())
                put("directIstighfarAllGoalsText", state.directIstighfarAllGoals.max(BigInteger.ZERO).toString())
                put("externalIstighfarAllGoalsText", state.externalIstighfarAllGoals.max(BigInteger.ZERO).toString())
                put("totalDhikrAllGoalsText", state.totalDhikrAllGoals.max(BigInteger.ZERO).toString())
                put("directDhikrAllGoalsText", state.directDhikrAllGoals.max(BigInteger.ZERO).toString())
                put("externalDhikrAllGoalsText", state.externalDhikrAllGoals.max(BigInteger.ZERO).toString())
                put("currentGoalSinsDecreasedText", state.currentGoalSinsDecreased.max(BigInteger.ZERO).toString())
                put("totalSinsDecreasedAllGoalsText", state.totalSinsDecreasedAllGoals.max(BigInteger.ZERO).toString())
                put("goalHistoryRaw", state.goalHistoryRaw)
                put("lastShownMeaningId", state.lastShownMeaningId ?: JSONObject.NULL)
                put("lastShownMeaningNumber", state.lastShownMeaningNumber.coerceAtLeast(0))
                put("lastShownMeaningMilestone", state.lastShownMeaningMilestone.coerceAtLeast(0L))
                put("shownMeaningIdsRaw", state.shownMeaningIdsRaw)
                put("activeGoalId", state.activeGoalId ?: JSONObject.NULL)
            })

            put("dhikrConfigs", JSONArray().apply {
                configs.forEach { item ->
                    val targetBig = item.effectiveTargetBig
                    put(JSONObject().apply {
                        put("text", item.text)
                        put("targetCount", TasbihNumberUtils.toSafeIntClamped(targetBig, 1))
                        put("targetCountText", targetBig.toString())
                        put("isCustom", item.isCustom)
                        put("totalCount", item.totalCount)
                        put("lastUsedAtMillis", item.lastUsedAtMillis ?: JSONObject.NULL)
                        put("sortOrder", item.sortOrder)
                        put("createdAtMillis", item.createdAtMillis)
                    })
                }
            })

            put("wirdSessions", JSONArray().apply {
                sessions.forEach { s ->
                    val countBig = s.effectiveCountBig
                    val targetBig = s.effectiveTargetBig
                    put(JSONObject().apply {
                        put("dhikrText", s.dhikrText)
                        put("count", TasbihNumberUtils.toSafeIntClamped(countBig, 0))
                        put("countText", countBig.toString())
                        put("targetCount", TasbihNumberUtils.toSafeIntClamped(targetBig, 1))
                        put("targetCountText", targetBig.toString())
                        put("completedAtMillis", s.completedAtMillis)
                    })
                }
            })

            put("dailyLogs", JSONArray().apply {
                logs.forEach { l ->
                    put(JSONObject().apply {
                        put("dateKey", l.dateKey)
                        put("dhikrText", l.dhikrText)
                        put("count", l.count)
                    })
                }
            })

            put("externalDhikrLogs", JSONArray().apply {
                externalLogs.forEach { e ->
                    val addedBig = e.effectiveAddedCountBig
                    put(JSONObject().apply {
                        put("operationId", e.operationId)
                        put("dhikrText", e.dhikrText)
                        put("addedCount", TasbihNumberUtils.toSafeIntClamped(addedBig, 1))
                        put("addedCountText", addedBig.toString())
                        put("previousCountText", e.effectivePreviousCountBig.toString())
                        put("newCountText", e.effectiveNewCountBig.toString())
                        put("targetCountText", e.effectiveTargetCountBig.toString())
                        put("operationType", e.operationType)
                        put("createdAtMillis", e.createdAtMillis)
                        put("goalId", e.goalId)
                    })
                }
            })

            put("awradGoals", JSONArray().apply {
                allGoals.forEach { g ->
                    put(JSONObject().apply {
                        put("id", g.id)
                        put("dhikrText", g.dhikrText)
                        put("targetCountText", g.effectiveTargetBig.toString())
                        put("currentCountText", g.effectiveCurrentCountBig.toString())
                        put("description", g.description)
                        put("status", g.status)
                        put("healingSpotsRaw", g.healingSpotsRaw)
                        put("currentGoalIstighfarText", g.currentGoalIstighfarText)
                        put("currentGoalSinsDecreasedText", g.currentGoalSinsDecreasedText)
                        put("createdAtMillis", g.createdAtMillis)
                        put("updatedAtMillis", g.updatedAtMillis)
                    })
                }
            })
        }
        return root.toString(2)
    }

    override suspend fun importBackupJson(jsonString: String): Result<Int> {
        return try {
            val root = JSONObject(jsonString)
            var restoredCount = 0

            root.optJSONObject("state")?.let { s ->
                val currentBig = TasbihNumberUtils.parseNonNegativeBigInteger(s.optString("currentCountText", ""))
                    ?: BigInteger.valueOf(s.optInt("currentCount", 0).coerceAtLeast(0).toLong())
                val targetBig = TasbihNumberUtils.parsePositiveBigInteger(s.optString("targetCountText", ""))
                    ?: BigInteger.valueOf(s.optInt("targetCount", TasbihPresets.DEFAULT_TARGET).coerceAtLeast(1).toLong())
                val lifetimeBig = TasbihNumberUtils.parseNonNegativeBigInteger(s.optString("totalLifetimeCountText", ""))
                    ?: BigInteger.valueOf(s.optLong("totalLifetimeCount", 0L).coerceAtLeast(0L))
                val snapshot = StoredTasbihState(
                    currentCount = currentBig,
                    targetCount = targetBig,
                    selectedDhikr = s.optString("selectedDhikr", TasbihPresets.DEFAULT_DHIKR)
                        .ifBlank { TasbihPresets.DEFAULT_DHIKR },
                    playbackSpeed = PlaybackSpeed.fromMultiplier(
                        PlaybackSpeedConfig.normalize(
                            if (s.has("playbackSpeedMultiplier")) {
                                s.optDouble("playbackSpeedMultiplier", 1.0).toFloat()
                            } else {
                                s.optInt("playbackSpeed", 1).toFloat()
                            }
                        )
                    ),
                    playbackSpeedMultiplier = PlaybackSpeedConfig.normalize(
                        if (s.has("playbackSpeedMultiplier")) {
                            s.optDouble("playbackSpeedMultiplier", 1.0).toFloat()
                        } else {
                            s.optInt("playbackSpeed", 1).toFloat()
                        }
                    ),
                    continueAfterTarget = s.optBoolean("continueAfterTarget", false),
                    isVibrationEnabled = s.optBoolean("isVibrationEnabled", true),
                    isSoundEnabled = s.optBoolean("isSoundEnabled", true),
                    tasbihSoundOption = TasbihSoundOption.fromId(
                        s.optString("tasbihSoundOption", TasbihSoundOption.WATER_DROP_DEFAULT.id)
                    ),
                    isHeartbeatEnabled = s.optBoolean("isHeartbeatEnabled", true),
                    isNightModeEnabled = s.optBoolean("isNightModeEnabled", true),
                    heartScale = s.optDouble("heartScale", HeartAppearanceDefaults.DEFAULT_SCALE.toDouble())
                        .toFloat()
                        .coerceIn(HeartAppearanceDefaults.MIN_SCALE, HeartAppearanceDefaults.MAX_SCALE),
                    heartPosition = HeartPosition.fromId(s.optString("heartPosition", HeartPosition.CENTER.id)),
                    isDhikrVoiceEnabled = s.optBoolean("isDhikrVoiceEnabled", false),
                    isIstighfarChantEnabled = s.optBoolean("isIstighfarChantEnabled", false),
                    isVoicePromptEnabled = s.optBoolean("isVoicePromptEnabled", false),
                    audioVolume = s.optDouble("audioVolume", 0.65).toFloat().coerceIn(0f, 1f),
                    healingSpotsRaw = s.optString("healingSpotsRaw", ""),
                    totalLifetimeCount = lifetimeBig,
                    goodDeedsCount = TasbihNumberUtils.parseNonNegativeBigInteger(s.optString("goodDeedsCountText", ""))
                        ?: BigInteger.ZERO,
                    sinsCalculationMode = SinsCalculationMode.fromId(
                        s.optString("sinsCalculationMode", SinsCalculationMode.OPEN_DECREMENT.id)
                    ),
                    definedSinsInitialBalance = TasbihNumberUtils.parseNonNegativeBigInteger(
                        s.optString("definedSinsInitialBalanceText", "")
                    ) ?: (TasbihNumberUtils.parseSignedBigInteger(s.optString("sinsCountText", ""))
                        ?: BigInteger.ZERO).max(BigInteger.ZERO),
                    sinsCount = (TasbihNumberUtils.parseSignedBigInteger(s.optString("sinsCountText", ""))
                        ?: BigInteger.ZERO).max(BigInteger.ZERO),
                    openSinsCounter = TasbihNumberUtils.parseSignedBigInteger(
                        s.optString("openSinsCounterText", "")
                    ) ?: BigInteger.ZERO,
                    currentGoalIstighfarCount = TasbihNumberUtils.parseNonNegativeBigInteger(
                        s.optString("currentGoalIstighfarText", "")
                    ) ?: BigInteger.ZERO,
                    totalIstighfarAllGoals = TasbihNumberUtils.parseNonNegativeBigInteger(
                        s.optString("totalIstighfarAllGoalsText", "")
                    ) ?: (TasbihNumberUtils.parseNonNegativeBigInteger(s.optString("goodDeedsCountText", ""))
                        ?.divide(BigInteger.TEN)
                        ?: BigInteger.ZERO),
                    directIstighfarAllGoals = TasbihNumberUtils.parseNonNegativeBigInteger(
                        s.optString("directIstighfarAllGoalsText", "")
                    ) ?: run {
                        val total = TasbihNumberUtils.parseNonNegativeBigInteger(
                            s.optString("totalIstighfarAllGoalsText", "")
                        ) ?: (TasbihNumberUtils.parseNonNegativeBigInteger(s.optString("goodDeedsCountText", ""))
                            ?.divide(BigInteger.TEN)
                            ?: BigInteger.ZERO)
                        val external = TasbihNumberUtils.parseNonNegativeBigInteger(
                            s.optString("externalIstighfarAllGoalsText", "")
                        ) ?: BigInteger.ZERO
                        total.subtract(external).max(BigInteger.ZERO)
                    },
                    externalIstighfarAllGoals = TasbihNumberUtils.parseNonNegativeBigInteger(
                        s.optString("externalIstighfarAllGoalsText", "")
                    ) ?: BigInteger.ZERO,
                    currentGoalSinsDecreased = TasbihNumberUtils.parseNonNegativeBigInteger(
                        s.optString("currentGoalSinsDecreasedText", "")
                    ) ?: BigInteger.ZERO,
                    totalSinsDecreasedAllGoals = TasbihNumberUtils.parseNonNegativeBigInteger(
                        s.optString("totalSinsDecreasedAllGoalsText", "")
                    ) ?: BigInteger.ZERO,
                    goalHistoryRaw = s.optString("goalHistoryRaw", ""),
                    lastShownMeaningId = if (s.isNull("lastShownMeaningId")) null else s.optString("lastShownMeaningId", "").takeIf { it.isNotBlank() },
                    lastShownMeaningNumber = s.optInt("lastShownMeaningNumber", 0).coerceAtLeast(0),
                    lastShownMeaningMilestone = s.optLong("lastShownMeaningMilestone", 0L).coerceAtLeast(0L),
                    shownMeaningIdsRaw = s.optString("shownMeaningIdsRaw", ""),
                    activeGoalId = if (s.isNull("activeGoalId")) null else s.optLong("activeGoalId").takeIf { it > 0L },
                    totalDhikrAllGoals = TasbihNumberUtils.parseNonNegativeBigInteger(
                        s.optString("totalDhikrAllGoalsText", "")
                    ) ?: BigInteger.ZERO,
                    directDhikrAllGoals = TasbihNumberUtils.parseNonNegativeBigInteger(
                        s.optString("directDhikrAllGoalsText", "")
                    ) ?: BigInteger.ZERO,
                    externalDhikrAllGoals = TasbihNumberUtils.parseNonNegativeBigInteger(
                        s.optString("externalDhikrAllGoalsText", "")
                    ) ?: BigInteger.ZERO
                )
                preferences.restoreSnapshot(snapshot)
                restoredCount++
            }

            root.optJSONArray("dhikrConfigs")?.let { arr ->
                val existingTexts = dao.getAllDhikrConfigsOnce().map { it.text }.toSet()
                val toInsert = mutableListOf<DhikrConfigEntity>()
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val text = obj.optString("text", "").trim()
                    if (text.isEmpty() || text in existingTexts) continue
                    val targetBig = TasbihNumberUtils.parsePositiveBigInteger(obj.optString("targetCountText", ""))
                        ?: BigInteger.valueOf(obj.optInt("targetCount", 100).coerceAtLeast(1).toLong())
                    toInsert.add(
                        DhikrConfigEntity(
                            text = text,
                            targetCount = TasbihNumberUtils.toSafeIntClamped(targetBig, 1),
                            isCustom = obj.optBoolean("isCustom", true),
                            totalCount = obj.optLong("totalCount", 0L).coerceAtLeast(0L),
                            lastUsedAtMillis = if (obj.isNull("lastUsedAtMillis")) null else obj.optLong("lastUsedAtMillis"),
                            sortOrder = obj.optInt("sortOrder", 100),
                            createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis()),
                            targetCountText = targetBig.toString()
                        )
                    )
                }
                if (toInsert.isNotEmpty()) {
                    dao.insertDhikrConfigs(toInsert)
                    restoredCount += toInsert.size
                }
            }

            root.optJSONArray("wirdSessions")?.let { arr ->
                val existingKeys = dao.getAllWirdSessionsOnce()
                    .map { Triple(it.dhikrText, it.effectiveCountBig.toString(), it.completedAtMillis) to it.effectiveTargetBig.toString() }
                    .toSet()
                val toInsert = mutableListOf<WirdSessionEntity>()
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val text = obj.optString("dhikrText", "").trim()
                    if (text.isEmpty()) continue
                    val countBig = TasbihNumberUtils.parseNonNegativeBigInteger(obj.optString("countText", ""))
                        ?: BigInteger.valueOf(obj.optInt("count", 0).coerceAtLeast(0).toLong())
                    val targetBig = TasbihNumberUtils.parsePositiveBigInteger(obj.optString("targetCountText", ""))
                        ?: BigInteger.valueOf(obj.optInt("targetCount", 100).coerceAtLeast(1).toLong())
                    val completedAt = obj.optLong("completedAtMillis", System.currentTimeMillis())
                    val key = Triple(text, countBig.toString(), completedAt) to targetBig.toString()
                    if (key in existingKeys) continue
                    toInsert.add(
                        WirdSessionEntity(
                            dhikrText = text,
                            count = TasbihNumberUtils.toSafeIntClamped(countBig, 0),
                            targetCount = TasbihNumberUtils.toSafeIntClamped(targetBig, 1),
                            completedAtMillis = completedAt,
                            countText = countBig.toString(),
                            targetCountText = targetBig.toString()
                        )
                    )
                }
                if (toInsert.isNotEmpty()) {
                    dao.insertWirdSessions(toInsert)
                    restoredCount += toInsert.size
                }
            }

            root.optJSONArray("dailyLogs")?.let { arr ->
                val toInsert = mutableListOf<DailyLogEntity>()
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val dateKey = obj.optString("dateKey", "").trim()
                    val text = obj.optString("dhikrText", "").trim()
                    val count = obj.optLong("count", 0L).coerceAtLeast(0L)
                    if (dateKey.isEmpty() || text.isEmpty()) continue
                    val existing = dao.getDailyLogCount(dateKey, text) ?: 0L
                    toInsert.add(DailyLogEntity(dateKey, text, maxOf(existing, count)))
                }
                if (toInsert.isNotEmpty()) {
                    dao.upsertDailyLogs(toInsert)
                    restoredCount += toInsert.size
                }
            }

            root.optJSONArray("externalDhikrLogs")?.let { arr ->
                val toInsert = mutableListOf<ExternalDhikrLogEntity>()
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val opId = obj.optString("operationId", "").trim()
                    val text = obj.optString("dhikrText", TasbihPresets.DEFAULT_DHIKR).trim()
                        .ifEmpty { TasbihPresets.DEFAULT_DHIKR }
                    val addedBig = TasbihNumberUtils.parsePositiveBigInteger(obj.optString("addedCountText", ""))
                        ?: BigInteger.valueOf(obj.optInt("addedCount", 0).toLong()).takeIf { it > BigInteger.ZERO }
                        ?: continue
                    if (opId.isEmpty()) continue
                    val prevBig = TasbihNumberUtils.parseNonNegativeBigInteger(obj.optString("previousCountText", ""))
                        ?: BigInteger.ZERO
                    val newBig = TasbihNumberUtils.parseNonNegativeBigInteger(obj.optString("newCountText", ""))
                        ?: prevBig.add(addedBig)
                    val targetBig = TasbihNumberUtils.parsePositiveBigInteger(obj.optString("targetCountText", ""))
                        ?: BigInteger.valueOf(TasbihPresets.DEFAULT_TARGET.toLong())
                    toInsert.add(
                        ExternalDhikrLogEntity(
                            operationId = opId,
                            dhikrText = text,
                            addedCount = TasbihNumberUtils.toSafeIntClamped(addedBig, 1),
                            addedCountText = addedBig.toString(),
                            previousCountText = prevBig.toString(),
                            newCountText = newBig.toString(),
                            targetCountText = targetBig.toString(),
                            operationType = obj.optString(
                                "operationType",
                                ExternalDhikrLogEntity.TYPE_EXTERNAL_ADDITION
                            ),
                            createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis()),
                            goalId = obj.optLong("goalId", 0L).coerceAtLeast(0L)
                        )
                    )
                }
                if (toInsert.isNotEmpty()) {
                    dao.insertExternalDhikrLogs(toInsert)
                    restoredCount += toInsert.size
                }
            }

            root.optJSONArray("awradGoals")?.let { arr ->
                val existingKeys = dao.getAllGoalsOnce()
                    .map { Triple(it.dhikrText, it.createdAtMillis, it.targetCountText) }
                    .toSet()
                val toInsert = mutableListOf<WirdGoalEntity>()
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val text = obj.optString("dhikrText", "").trim()
                    if (text.isEmpty()) continue
                    val targetText = (TasbihNumberUtils.parsePositiveBigInteger(obj.optString("targetCountText", "100"))
                        ?: BigInteger.valueOf(100L)).toString()
                    val currentText = (TasbihNumberUtils.parseNonNegativeBigInteger(obj.optString("currentCountText", "0"))
                        ?: BigInteger.ZERO).toString()
                    val createdAt = obj.optLong("createdAtMillis", System.currentTimeMillis())
                    val key = Triple(text, createdAt, targetText)
                    if (key in existingKeys) continue
                    toInsert.add(
                        WirdGoalEntity(
                            id = obj.optLong("id", 0L).takeIf { it > 0L } ?: 0L,
                            dhikrText = text,
                            targetCountText = targetText,
                            currentCountText = currentText,
                            description = obj.optString("description", ""),
                            status = WirdGoalStatus.fromId(obj.optString("status", WirdGoalStatus.ACTIVE.id)).id,
                            healingSpotsRaw = obj.optString("healingSpotsRaw", ""),
                            currentGoalIstighfarText = obj.optString("currentGoalIstighfarText", "0"),
                            currentGoalSinsDecreasedText = obj.optString("currentGoalSinsDecreasedText", "0"),
                            createdAtMillis = createdAt,
                            updatedAtMillis = obj.optLong("updatedAtMillis", createdAt)
                        )
                    )
                }
                if (toInsert.isNotEmpty()) {
                    dao.insertGoals(toInsert)
                    restoredCount += toInsert.size
                }
            }

            Result.success(restoredCount)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
