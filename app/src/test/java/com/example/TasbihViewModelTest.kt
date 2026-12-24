package com.example

import com.example.audio.AudioPlaybackOptions
import com.example.audio.TasbihFeedbackPlayer
import com.example.data.local.CustomDhikrEntity
import com.example.data.local.DailyLogEntity
import com.example.data.local.DhikrConfigEntity
import com.example.data.local.StoredTasbihState
import com.example.data.local.WirdSessionEntity
import com.example.data.repository.TasbihRepository
import com.example.domain.CompletionPhase
import com.example.domain.HeartAppearanceDefaults
import com.example.domain.HeartImpactSpot
import com.example.domain.HeartPosition
import com.example.domain.HeartSpotDistributor
import com.example.domain.HeartStage
import com.example.domain.PlaybackSpeed
import com.example.domain.SinsCalculationMode
import com.example.domain.TasbihPresets
import com.example.domain.TasbihSoundOption
import com.example.domain.TasbihStatisticsCalculator
import com.example.viewmodel.TasbihViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.json.JSONArray
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.math.BigInteger

private class InMemoryTasbihRepository(
    initial: StoredTasbihState = StoredTasbihState()
) : TasbihRepository {
    private val stored = MutableStateFlow(initial)
    private val sessions = MutableStateFlow<List<WirdSessionEntity>>(emptyList())
    private val customs = MutableStateFlow<List<CustomDhikrEntity>>(emptyList())
    private val configs = MutableStateFlow<List<DhikrConfigEntity>>(emptyList())
    private val logs = MutableStateFlow<List<DailyLogEntity>>(emptyList())
    private val externalLogs = MutableStateFlow<List<com.example.data.local.ExternalDhikrLogEntity>>(emptyList())
    private var nextId = 1L

    override val storedState: Flow<StoredTasbihState> = stored.asStateFlow()
    override val completedWirds: Flow<List<WirdSessionEntity>> = sessions.asStateFlow()
    override val customAdhkar: Flow<List<CustomDhikrEntity>> = customs.asStateFlow()
    override val dhikrConfigs: Flow<List<DhikrConfigEntity>> = configs.asStateFlow()
    override val dailyLogs: Flow<List<DailyLogEntity>> = logs.asStateFlow()
    override val externalDhikrLogs: Flow<List<com.example.data.local.ExternalDhikrLogEntity>> = externalLogs.asStateFlow()

    override suspend fun ensureSeedAdhkar() {
        if (configs.value.isEmpty()) {
            configs.value = TasbihPresets.builtInSeedAdhkar.mapIndexed { idx, (text, target) ->
                DhikrConfigEntity(
                    id = nextId++,
                    text = text,
                    targetCount = target,
                    isCustom = false,
                    sortOrder = idx
                )
            }
        }
    }

    override suspend fun saveCount(currentCount: BigInteger, totalLifetimeCount: BigInteger) {
        stored.value = stored.value.copy(
            currentCount = currentCount,
            totalLifetimeCount = totalLifetimeCount
        )
    }

    override suspend fun saveGoodDeedsAndSins(goodDeedsCount: BigInteger, sinsCount: BigInteger) {
        stored.value = stored.value.copy(
            goodDeedsCount = goodDeedsCount.max(BigInteger.ZERO),
            sinsCount = sinsCount.max(BigInteger.ZERO)
        )
    }

    override suspend fun saveSinsCount(sinsCount: BigInteger) {
        stored.value = stored.value.copy(
            sinsCount = sinsCount.max(BigInteger.ZERO)
        )
    }

    override suspend fun saveSinsCalculationMode(mode: SinsCalculationMode) {
        stored.value = stored.value.copy(sinsCalculationMode = mode)
    }

    override suspend fun saveDefinedSinsBalance(
        initialBalance: BigInteger,
        remainingBalance: BigInteger
    ) {
        stored.value = stored.value.copy(
            definedSinsInitialBalance = initialBalance.max(BigInteger.ZERO),
            sinsCount = remainingBalance.max(BigInteger.ZERO)
        )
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
        stored.value = stored.value.copy(
            goodDeedsCount = goodDeedsCount.max(BigInteger.ZERO),
            sinsCount = sinsCount.max(BigInteger.ZERO),
            openSinsCounter = openSinsCounter,
            currentGoalIstighfarCount = currentGoalIstighfarCount.max(BigInteger.ZERO),
            totalIstighfarAllGoals = totalIstighfarAllGoals.max(BigInteger.ZERO),
            directIstighfarAllGoals = directIstighfarAllGoals.max(BigInteger.ZERO),
            externalIstighfarAllGoals = externalIstighfarAllGoals.max(BigInteger.ZERO),
            currentGoalSinsDecreased = currentGoalSinsDecreased.max(BigInteger.ZERO),
            totalSinsDecreasedAllGoals = totalSinsDecreasedAllGoals.max(BigInteger.ZERO)
        )
    }

    override suspend fun archiveGoalAndResetCurrentCount(goalHistoryRaw: String) {
        stored.value = stored.value.copy(
            currentCount = BigInteger.ZERO,
            healingSpotsRaw = "",
            currentGoalIstighfarCount = BigInteger.ZERO,
            currentGoalSinsDecreased = BigInteger.ZERO,
            goalHistoryRaw = goalHistoryRaw
        )
    }

    override suspend fun saveTarget(targetCount: BigInteger, activeDhikrText: String) {
        stored.value = stored.value.copy(targetCount = targetCount)
        configs.value = configs.value.map {
            if (it.text == activeDhikrText) {
                it.copy(
                    targetCount = com.example.domain.TasbihNumberUtils.toSafeIntClamped(targetCount, 1),
                    targetCountText = targetCount.toString()
                )
            } else it
        }
    }

    override suspend fun saveSelectedDhikr(dhikr: String, id: Long?) {
        stored.value = stored.value.copy(selectedDhikr = dhikr, selectedDhikrId = id)
    }

    override suspend fun savePlaybackSpeed(speed: PlaybackSpeed) {
        savePlaybackSpeedMultiplier(speed.multiplier.toFloat())
    }

    override suspend fun savePlaybackSpeedMultiplier(multiplier: Float) {
        val normalized = com.example.domain.PlaybackSpeedConfig.normalize(multiplier)
        stored.value = stored.value.copy(
            playbackSpeed = PlaybackSpeed.fromMultiplier(normalized),
            playbackSpeedMultiplier = normalized
        )
    }

    override suspend fun saveContinueAfterTarget(enabled: Boolean) {
        stored.value = stored.value.copy(continueAfterTarget = enabled)
    }

    override suspend fun saveVibrationEnabled(enabled: Boolean) {
        stored.value = stored.value.copy(isVibrationEnabled = enabled)
    }

    override suspend fun saveSoundEnabled(enabled: Boolean) {
        stored.value = stored.value.copy(isSoundEnabled = enabled)
    }

    override suspend fun saveTasbihSoundOption(option: TasbihSoundOption) {
        stored.value = stored.value.copy(tasbihSoundOption = option)
    }

    override suspend fun saveHeartbeatEnabled(enabled: Boolean) {
        stored.value = stored.value.copy(isHeartbeatEnabled = enabled)
    }

    override suspend fun saveNightModeEnabled(enabled: Boolean) {
        stored.value = stored.value.copy(isNightModeEnabled = enabled)
    }

    override suspend fun saveHeartScale(scale: Float) {
        stored.value = stored.value.copy(
            heartScale = scale.coerceIn(
                HeartAppearanceDefaults.MIN_SCALE,
                HeartAppearanceDefaults.MAX_SCALE
            )
        )
    }

    override suspend fun saveHeartPosition(position: HeartPosition) {
        stored.value = stored.value.copy(heartPosition = position)
    }

    override suspend fun saveDhikrVoiceEnabled(enabled: Boolean) {
        stored.value = stored.value.copy(isDhikrVoiceEnabled = enabled)
    }

    override suspend fun saveIstighfarChantEnabled(enabled: Boolean) {
        stored.value = stored.value.copy(isIstighfarChantEnabled = enabled)
    }

    override suspend fun saveVoicePromptEnabled(enabled: Boolean) {
        stored.value = stored.value.copy(isVoicePromptEnabled = enabled)
    }

    override suspend fun saveAudioVolume(volume: Float) {
        stored.value = stored.value.copy(audioVolume = volume)
    }

    override suspend fun saveCustomAudio(uri: String?, displayName: String?) {
        stored.value = stored.value.copy(customAudioUri = uri, customAudioName = displayName)
    }

    override suspend fun saveHealingSpotsRaw(raw: String) {
        stored.value = stored.value.copy(healingSpotsRaw = raw)
    }

    override suspend fun resetCurrentCountOnly() {
        stored.value = stored.value.copy(
            currentCount = BigInteger.ZERO,
            healingSpotsRaw = "",
            currentGoalIstighfarCount = BigInteger.ZERO,
            currentGoalSinsDecreased = BigInteger.ZERO
        )
    }

    override suspend fun saveMeaningsProgress(
        lastShownMeaningId: String?,
        lastShownMeaningNumber: Int,
        shownMeaningIdsRaw: String,
        lastShownMeaningMilestone: Long
    ) {
        stored.value = stored.value.copy(
            lastShownMeaningId = lastShownMeaningId,
            lastShownMeaningNumber = lastShownMeaningNumber.coerceAtLeast(0),
            lastShownMeaningMilestone = lastShownMeaningMilestone.coerceAtLeast(0L),
            shownMeaningIdsRaw = shownMeaningIdsRaw
        )
    }

    override suspend fun recordCompletedWird(dhikrText: String, count: BigInteger, targetCount: BigInteger) {
        sessions.value = listOf(
            WirdSessionEntity(
                id = nextId++,
                dhikrText = dhikrText,
                count = com.example.domain.TasbihNumberUtils.toSafeIntClamped(count, 0),
                targetCount = com.example.domain.TasbihNumberUtils.toSafeIntClamped(targetCount, 1),
                countText = count.toString(),
                targetCountText = targetCount.toString()
            )
        ) + sessions.value
    }

    override suspend fun incrementDhikrUsage(dhikrText: String, delta: Long) {
        val dateKey = TasbihStatisticsCalculator.todayKey()
        val currentList = logs.value.toMutableList()
        val idx = currentList.indexOfFirst { it.dateKey == dateKey && it.dhikrText == dhikrText }
        if (idx >= 0) {
            val updated = (currentList[idx].count + delta).coerceAtLeast(0L)
            currentList[idx] = currentList[idx].copy(count = updated)
        } else if (delta > 0) {
            currentList.add(DailyLogEntity(dateKey = dateKey, dhikrText = dhikrText, count = delta))
        }
        logs.value = currentList

        configs.value = configs.value.map {
            if (it.text == dhikrText) it.copy(totalCount = (it.totalCount + delta).coerceAtLeast(0L), lastUsedAtMillis = 123456L) else it
        }
    }

    override suspend fun addCustomDhikr(text: String, defaultTarget: BigInteger): Long {
        val id = nextId++
        configs.value = listOf(
            DhikrConfigEntity(
                id = id,
                text = text,
                targetCount = com.example.domain.TasbihNumberUtils.toSafeIntClamped(defaultTarget, 1),
                isCustom = true,
                sortOrder = 100,
                targetCountText = defaultTarget.toString()
            )
        ) + configs.value
        return id
    }

    override suspend fun updateDhikrConfig(item: DhikrConfigEntity) {
        configs.value = configs.value.map { if (it.id == item.id) item else it }
    }

    override suspend fun deleteCustomDhikrConfig(id: Long) {
        configs.value = configs.value.filterNot { it.id == id && it.isCustom }
    }

    override suspend fun deleteCustomDhikr(id: Long) {
        customs.value = customs.value.filterNot { it.id == id }
    }

    override suspend fun deleteWirdSession(id: Long) {
        sessions.value = sessions.value.filterNot { it.id == id }
    }

    override suspend fun clearAllHistory() {
        sessions.value = emptyList()
        logs.value = emptyList()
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
        if (externalLogs.value.any { it.operationId == operationId }) return Result.success(false)
        val entry = com.example.data.local.ExternalDhikrLogEntity(
            id = nextId++,
            operationId = operationId,
            dhikrText = dhikrText,
            addedCount = com.example.domain.TasbihNumberUtils.toSafeIntClamped(addedCount, 1),
            addedCountText = addedCount.toString(),
            previousCountText = previousCount.toString(),
            newCountText = newCount.toString(),
            targetCountText = targetCount.toString(),
            createdAtMillis = createdAtMillis
        )
        externalLogs.value = (listOf(entry) + externalLogs.value)
            .sortedWith(compareByDescending<com.example.data.local.ExternalDhikrLogEntity> { it.createdAtMillis }.thenByDescending { it.id })
        stored.value = stored.value.copy(
            currentCount = newCount,
            totalLifetimeCount = newLifetimeCount,
            healingSpotsRaw = healingSpotsRaw
        )
        if (crossedGoal) {
            recordCompletedWird(dhikrText, newCount, targetCount)
        }
        return Result.success(true)
    }

    override suspend fun exportBackupJson(): String {
        val s = stored.value
        return JSONObject().apply {
            put("version", 1)
            put("state", JSONObject().apply {
                put("currentCount", com.example.domain.TasbihNumberUtils.toSafeIntClamped(s.currentCount, 0))
                put("currentCountText", s.currentCount.toString())
                put("targetCount", com.example.domain.TasbihNumberUtils.toSafeIntClamped(s.targetCount, 1))
                put("targetCountText", s.targetCount.toString())
                put("selectedDhikr", s.selectedDhikr)
                put("healingSpotsRaw", s.healingSpotsRaw)
                put("totalLifetimeCount", com.example.domain.TasbihNumberUtils.toSafeLongClamped(s.totalLifetimeCount, 0L))
                put("totalLifetimeCountText", s.totalLifetimeCount.toString())
                put("goodDeedsCountText", s.goodDeedsCount.max(BigInteger.ZERO).toString())
                put("sinsCountText", s.sinsCount.toString())
                put("heartScale", s.heartScale.toDouble())
                put("heartPosition", s.heartPosition.id)
                put("tasbihSoundOption", s.tasbihSoundOption.id)
            })
            put("wirdSessions", JSONArray().apply {
                sessions.value.forEach { ws ->
                    put(JSONObject().apply {
                        put("dhikrText", ws.dhikrText)
                        put("count", ws.count)
                        put("countText", ws.countText)
                        put("targetCount", ws.targetCount)
                        put("targetCountText", ws.targetCountText)
                    })
                }
            })
        }.toString()
    }

    override suspend fun importBackupJson(jsonString: String): Result<Int> {
        return try {
            val root = JSONObject(jsonString)
            root.optJSONObject("state")?.let { s ->
                val cur = com.example.domain.TasbihNumberUtils.parseNonNegativeBigInteger(s.optString("currentCountText", ""))
                    ?: BigInteger.valueOf(s.getInt("currentCount").toLong())
                val tgt = com.example.domain.TasbihNumberUtils.parsePositiveBigInteger(s.optString("targetCountText", ""))
                    ?: BigInteger.valueOf(s.getInt("targetCount").toLong())
                val life = com.example.domain.TasbihNumberUtils.parseNonNegativeBigInteger(s.optString("totalLifetimeCountText", ""))
                    ?: BigInteger.valueOf(s.getLong("totalLifetimeCount"))
                val goodDeeds = com.example.domain.TasbihNumberUtils.parseNonNegativeBigInteger(s.optString("goodDeedsCountText", ""))
                    ?: stored.value.goodDeedsCount
                val sins = com.example.domain.TasbihNumberUtils.parseSignedBigInteger(s.optString("sinsCountText", ""))
                    ?: stored.value.sinsCount
                stored.value = stored.value.copy(
                    currentCount = cur,
                    targetCount = tgt,
                    selectedDhikr = s.getString("selectedDhikr"),
                    healingSpotsRaw = s.optString("healingSpotsRaw", ""),
                    totalLifetimeCount = life,
                    goodDeedsCount = goodDeeds,
                    sinsCount = sins,
                    heartScale = s.optDouble("heartScale", HeartAppearanceDefaults.DEFAULT_SCALE.toDouble())
                        .toFloat()
                        .coerceIn(HeartAppearanceDefaults.MIN_SCALE, HeartAppearanceDefaults.MAX_SCALE),
                    heartPosition = HeartPosition.fromId(s.optString("heartPosition", HeartPosition.CENTER.id)),
                    tasbihSoundOption = TasbihSoundOption.fromId(
                        s.optString("tasbihSoundOption", TasbihSoundOption.WATER_DROP_DEFAULT.id)
                    )
                )
            }
            Result.success(1)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

private class RecordingFeedbackPlayer : TasbihFeedbackPlayer {
    var tickCount = 0
    var goalCount = 0
    override val ttsAvailable: StateFlow<Boolean> = MutableStateFlow(true)

    override fun onTick(dhikrText: String, options: AudioPlaybackOptions, isAutoPlay: Boolean, count: Int) {
        tickCount++
    }

    override fun onGoalReached(dhikrText: String, options: AudioPlaybackOptions) {
        goalCount++
    }

    override fun speakPrompt(text: String, volume: Float, customAudioUri: String?) = Unit
    override fun stopAudio() = Unit
    override fun release() = Unit
}

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TasbihViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var repository: InMemoryTasbihRepository
    private lateinit var feedback: RecordingFeedbackPlayer

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        repository = InMemoryTasbihRepository()
        feedback = RecordingFeedbackPlayer()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun beadDropHealingSpotsAccumulateAt1_10_50_100AndPersistAcrossReopen() = runTest {
        val vm = TasbihViewModel(repository, feedback)
        runCurrent()
        vm.selectTarget(100)
        runCurrent()

        vm.incrementManual()
        runCurrent()
        assertEquals(1, vm.uiState.value.healingSpots.size)
        val firstSpot = vm.uiState.value.healingSpots.first()
        assertTrue(firstSpot.xNorm in 0.24f..0.74f)
        assertTrue(firstSpot.yNorm in 0.12f..0.87f)
        assertTrue(HeartSpotDistributor.isInsideHeartSilhouette(firstSpot.xNorm, firstSpot.yNorm))

        repeat(9) { vm.incrementManual() }
        runCurrent()
        assertEquals(10, vm.uiState.value.healingSpots.size)

        repeat(40) { vm.incrementManual() }
        runCurrent()
        assertEquals(50, vm.uiState.value.healingSpots.size)
        // Confirm previous spot #1 was retained untouched.
        assertEquals(firstSpot.xNorm, vm.uiState.value.healingSpots.first().xNorm, 0.001f)

        repeat(50) { vm.incrementManual() }
        runCurrent()
        assertEquals(BigInteger.valueOf(100L), vm.uiState.value.currentCount)
        assertEquals(100, vm.uiState.value.healingSpots.size)
        assertEquals(HeartStage.STAGE_100, vm.uiState.value.heartStage)

        // Simulate closing and reopening the app — exact spots must restore!
        val reopened = TasbihViewModel(repository, RecordingFeedbackPlayer())
        runCurrent()
        assertEquals(BigInteger.valueOf(100L), reopened.uiState.value.currentCount)
        assertEquals(100, reopened.uiState.value.healingSpots.size)
        assertEquals(firstSpot.xNorm, reopened.uiState.value.healingSpots.first().xNorm, 0.001f)

        // Confirming Reset clears BOTH count and all red healing spots.
        reopened.confirmResetCounter()
        runCurrent()
        assertEquals(BigInteger.ZERO, reopened.uiState.value.currentCount)
        assertTrue(reopened.uiState.value.healingSpots.isEmpty())
    }

    @Test
    fun decrementRemovesLastSpotAndRevertsHeartStage() = runTest {
        val vm = TasbihViewModel(repository, feedback)
        runCurrent()
        vm.selectTarget(4)
        repeat(4) { vm.incrementManual() }
        runCurrent()
        assertEquals(4, vm.uiState.value.healingSpots.size)
        assertEquals(HeartStage.STAGE_100, vm.uiState.value.heartStage)

        vm.decrementManual()
        runCurrent()
        assertEquals(BigInteger.valueOf(3L), vm.uiState.value.currentCount)
        assertEquals(3, vm.uiState.value.healingSpots.size)
        assertEquals(HeartStage.STAGE_75, vm.uiState.value.heartStage)
    }

    @Test
    fun statisticsTrackIstighfarSalawatTodayWeekAndMonth() = runTest {
        val vm = TasbihViewModel(repository, feedback)
        runCurrent()

        val istighfarItem = vm.uiState.value.dhikrItems.first { it.text == "أستغفر الله" }
        val salawatItem = vm.uiState.value.dhikrItems.first { it.text == "اللهم صل وسلم على نبينا محمد" }

        vm.selectDhikrConfig(istighfarItem)
        repeat(6) { vm.incrementManual() }
        runCurrent()

        vm.selectDhikrConfig(salawatItem)
        repeat(4) { vm.incrementManual() }
        runCurrent()

        val stats = vm.uiState.value.statistics
        assertEquals(10L, stats.totalTasbihs)
        assertEquals(6L, stats.totalIstighfar)
        assertEquals(4L, stats.totalSalawat)
        assertEquals(10L, stats.todayCount)
        assertEquals(10L, stats.weekCount)
        assertEquals(10L, stats.monthCount)
    }

    @Test
    fun backupExportAndImportRoundTripRestoresStateAndSpots() = runTest {
        val vm = TasbihViewModel(repository, feedback)
        runCurrent()
        repeat(5) { vm.incrementManual() }
        runCurrent()

        val exportedJson = vm.buildBackupJson()
        vm.confirmResetCounter()
        runCurrent()
        assertEquals(BigInteger.ZERO, vm.uiState.value.currentCount)

        vm.restoreBackupJson(exportedJson, "ok", "err")
        runCurrent()

        assertEquals(BigInteger.valueOf(5L), vm.uiState.value.currentCount)
        assertEquals(5, vm.uiState.value.healingSpots.size)
        assertEquals("ok", vm.uiState.value.statusMessage)
    }

    @Test
    fun clearHistoryRemovesLogsAndSessionsButKeepsDhikrList() = runTest {
        val vm = TasbihViewModel(repository, feedback)
        runCurrent()
        vm.selectTarget(2)
        repeat(2) { vm.incrementManual() }
        runCurrent()
        assertEquals(1, vm.uiState.value.completedWirds.size)

        vm.confirmClearHistory()
        runCurrent()
        assertTrue(vm.uiState.value.completedWirds.isEmpty())
        assertTrue(vm.uiState.value.dailyLogs.isEmpty())
        assertEquals(9, vm.uiState.value.dhikrItems.size)
    }

    @Test
    fun autoPlayTicksChangesSpeedAndStopsAtTarget() = runTest {
        val vm = TasbihViewModel(repository, feedback)
        runCurrent()
        vm.selectTarget(10)
        vm.startAutoPlay()
        runCurrent()

        advanceTimeBy(1000L)
        runCurrent()
        assertEquals(BigInteger.ONE, vm.uiState.value.currentCount)

        vm.setPlaybackSpeed(PlaybackSpeed.SPEED_2X)
        runCurrent()
        advanceTimeBy(1000L)
        runCurrent()
        assertEquals(BigInteger.valueOf(3L), vm.uiState.value.currentCount)

        vm.setPlaybackSpeed(PlaybackSpeed.SPEED_3X)
        runCurrent()
        advanceTimeBy(1000L)
        runCurrent()
        assertEquals(BigInteger.valueOf(6L), vm.uiState.value.currentCount)

        advanceTimeBy(2000L)
        runCurrent()
        assertEquals(BigInteger.TEN, vm.uiState.value.currentCount)
        assertFalse(vm.uiState.value.isAutoPlaying)
        assertEquals(CompletionPhase.CELEBRATION, vm.uiState.value.completionPhase)
        assertFalse(vm.uiState.value.showCompletionDialog)
        assertEquals(1, feedback.goalCount)

        vm.onCelebrationFinished()
        runCurrent()
        assertEquals(CompletionPhase.COMPLETION_DIALOG, vm.uiState.value.completionPhase)
        assertTrue(vm.uiState.value.showCompletionDialog)
    }

    @Test
    fun celebrationFirstThenDialogBlocksExtraTapsHandlesResetAndRepeatsOnNewWird() = runTest {
        val vm = TasbihViewModel(repository, feedback)
        runCurrent()
        vm.selectTarget(3)
        runCurrent()

        repeat(2) { vm.incrementManual() }
        runCurrent()
        assertEquals(CompletionPhase.NORMAL, vm.uiState.value.completionPhase)
        assertFalse(vm.uiState.value.showCompletionDialog)

        // Reaching target enters CELEBRATION without showing dialog yet.
        vm.incrementManual()
        runCurrent()
        assertEquals(BigInteger.valueOf(3L), vm.uiState.value.currentCount)
        assertEquals(CompletionPhase.CELEBRATION, vm.uiState.value.completionPhase)
        assertFalse(vm.uiState.value.showCompletionDialog)

        // Extra taps while celebrating are paused for this completed wird.
        vm.incrementManual()
        runCurrent()
        assertEquals(BigInteger.valueOf(3L), vm.uiState.value.currentCount)
        assertEquals(CompletionPhase.CELEBRATION, vm.uiState.value.completionPhase)

        // Reset during celebration cancels back to NORMAL and ignores stale finish callbacks.
        vm.confirmResetCounter()
        runCurrent()
        assertEquals(CompletionPhase.NORMAL, vm.uiState.value.completionPhase)
        vm.onCelebrationFinished()
        runCurrent()
        assertEquals(CompletionPhase.NORMAL, vm.uiState.value.completionPhase)
        assertFalse(vm.uiState.value.showCompletionDialog)

        // Complete again -> CELEBRATION -> real finish -> COMPLETION_DIALOG -> startNewWird resets cleanly.
        repeat(3) { vm.incrementManual() }
        runCurrent()
        assertEquals(CompletionPhase.CELEBRATION, vm.uiState.value.completionPhase)
        assertFalse(vm.uiState.value.showCompletionDialog)

        vm.onCelebrationFinished()
        runCurrent()
        assertEquals(CompletionPhase.COMPLETION_DIALOG, vm.uiState.value.completionPhase)
        assertTrue(vm.uiState.value.showCompletionDialog)

        // Repeated callback is idempotent.
        vm.onCelebrationFinished()
        runCurrent()
        assertEquals(CompletionPhase.COMPLETION_DIALOG, vm.uiState.value.completionPhase)

        vm.startNewWird()
        runCurrent()
        assertEquals(BigInteger.ZERO, vm.uiState.value.currentCount)
        assertEquals(CompletionPhase.NORMAL, vm.uiState.value.completionPhase)
        assertFalse(vm.uiState.value.showCompletionDialog)

        // Sequence works identically on the next wird.
        repeat(3) { vm.incrementManual() }
        runCurrent()
        assertEquals(CompletionPhase.CELEBRATION, vm.uiState.value.completionPhase)
        assertFalse(vm.uiState.value.showCompletionDialog)
    }

    @Test
    fun serializationRoundTripPreservesHeartImpactSpots() {
        val spots = listOf(
            HeartImpactSpot(1L, 0.45f, 0.52f, 0.12f, 42, 3),
            HeartImpactSpot(2L, 0.61f, 0.44f, 0.12f, 99, 7)
        )
        val raw = HeartImpactSpot.serializeList(spots)
        val parsed = HeartImpactSpot.parseList(raw)

        assertEquals(2, parsed.size)
        assertEquals(0.45f, parsed[0].xNorm, 0.001f)
        assertEquals(7, parsed[1].sourceBeadIndex)
    }

    @Test
    fun heartSpotProgressionStaysBalancedAndNeverTurnsFullyRedBefore100() {
        val target = 100
        val spots = HeartSpotDistributor.rebuildForCount(target, target)
        assertEquals(target, spots.size)

        // Every spot must be strictly inside the anatomical heart silhouette bounds.
        spots.forEach { spot ->
            assertTrue(
                "Spot (${spot.xNorm}, ${spot.yNorm}) outside heart silhouette",
                HeartSpotDistributor.isInsideHeartSilhouette(spot.xNorm, spot.yNorm)
            )
            assertTrue(
                "Spot radius ${spot.radiusNorm} exceeds safe target cap",
                spot.radiusNorm <= HeartSpotDistributor.maxSafeRadiusForTarget(target)
            )
        }

        // Estimate anatomical surface coverage across a grid of points inside the heart silhouette.
        val samplePoints = ArrayList<Pair<Float, Float>>()
        for (iy in 0 until 40) {
            val y = 0.12f + iy * (0.74f / 39f)
            for (ix in 0 until 40) {
                val x = 0.24f + ix * (0.50f / 39f)
                if (HeartSpotDistributor.isInsideHeartSilhouette(x, y)) {
                    samplePoints.add(x to y)
                }
            }
        }

        fun estimateMeanCoverage(count: Int): Float {
            val subset = spots.take(count)
            var total = 0f
            for ((px, py) in samplePoints) {
                var cov = 0f
                for (s in subset) {
                    val dx = px - s.xNorm
                    val dy = py - s.yNorm
                    val d = kotlin.math.sqrt(dx * dx + dy * dy) / s.radiusNorm
                    var a = if (d >= 1f) 0f else if (d < 0.52f) 1f else (1f - (d - 0.52f) / 0.48f)
                    for (k in 0 until 3) {
                        val ang = ((s.seed * 13 + k * 119) % 360) * Math.PI / 180.0
                        val dist = s.radiusNorm * (0.28f + 0.14f * ((s.seed + k * 7) % 3) / 2f)
                        val lcx = s.xNorm + (kotlin.math.cos(ang) * dist).toFloat()
                        val lcy = s.yNorm + (kotlin.math.sin(ang) * dist).toFloat()
                        val lr = s.radiusNorm * (0.56f + 0.14f * ((s.seed + k * 5) % 2))
                        val ld = kotlin.math.sqrt((px - lcx) * (px - lcx) + (py - lcy) * (py - lcy)) / lr
                        val la = if (ld >= 1f) 0f else if (ld < 0.52f) 0.94f else 0.94f * (1f - (ld - 0.52f) / 0.48f)
                        if (la > a) a = la
                    }
                    if (a > 0f) cov = 1f - (1f - cov) * (1f - a)
                }
                total += cov
            }
            return total / samplePoints.size.toFloat()
        }

        val c0 = estimateMeanCoverage(0)
        val c10 = estimateMeanCoverage(10)
        val c25 = estimateMeanCoverage(25)
        val c50 = estimateMeanCoverage(50)
        val c75 = estimateMeanCoverage(75)
        val c90 = estimateMeanCoverage(90)
        val c99 = estimateMeanCoverage(99)

        assertEquals(0f, c0, 0.001f)
        assertTrue("Expected 10/100 sparse red (<20%), got $c10", c10 in 0.04f..0.20f)
        assertTrue("Expected 25/100 limited red (<38%), got $c25", c25 in 0.14f..0.38f)
        assertTrue("Expected 50/100 balanced red/black (~40-60%), got $c50", c50 in 0.36f..0.60f)
        assertTrue("Expected 75/100 mostly red with dark left (<85%), got $c75", c75 in 0.55f..0.85f)
        assertTrue("Expected 90/100 heavily red with pockets (<92%), got $c90", c90 in 0.65f..0.92f)
        assertTrue("Expected 99/100 still keeping small dark traces (<96%), got $c99", c99 < 0.96f)
        assertTrue("Coverage must grow monotonically", c10 < c25 && c25 < c50 && c50 < c75 && c75 < c90 && c90 < c99)
    }

    @Test
    fun legacyOversizedPersistedSpotsAreRecalibratedOnRestore() = runTest {
        val legacyHugeSpots = listOf(
            HeartImpactSpot(1L, 0.50f, 0.50f, 0.18f, 10, 1),
            HeartImpactSpot(2L, 0.20f, 0.20f, 0.18f, 20, 2) // outside silhouette!
        )
        val seededRepo = InMemoryTasbihRepository(
            StoredTasbihState(
                currentCount = BigInteger.valueOf(2L),
                targetCount = BigInteger.valueOf(100L),
                healingSpotsRaw = HeartImpactSpot.serializeList(legacyHugeSpots)
            )
        )
        val vm = TasbihViewModel(seededRepo, RecordingFeedbackPlayer())
        runCurrent()

        val maxSafe = HeartSpotDistributor.maxSafeRadiusForTarget(100)
        assertEquals(2, vm.uiState.value.healingSpots.size)
        vm.uiState.value.healingSpots.forEach { spot ->
            assertTrue("Spot radius ${spot.radiusNorm} should be <= $maxSafe", spot.radiusNorm <= maxSafe)
            assertTrue(
                "Recalibrated spot (${spot.xNorm}, ${spot.yNorm}) should lie inside silhouette",
                HeartSpotDistributor.isInsideHeartSilhouette(spot.xNorm, spot.yNorm)
            )
        }
    }

    @Test
    fun targetChangePreservesCountAndRecalculatesProgress() = runTest {
        val vm = TasbihViewModel(repository, feedback)
        runCurrent()
        vm.selectTarget(100)
        repeat(50) { vm.incrementManual() }
        runCurrent()

        assertEquals(BigInteger.valueOf(50L), vm.uiState.value.currentCount)
        assertEquals(0.50f, vm.uiState.value.progress, 0.001f)

        vm.selectTarget(1000)
        runCurrent()
        assertEquals(BigInteger.valueOf(50L), vm.uiState.value.currentCount)
        assertEquals(BigInteger.valueOf(1000L), vm.uiState.value.targetCount)
        assertEquals(0.05f, vm.uiState.value.progress, 0.001f)

        // Simulate app close & reopen -> exact progress 50 / 1000 = 5% restored!
        val reopened = TasbihViewModel(repository, RecordingFeedbackPlayer())
        runCurrent()
        assertEquals(BigInteger.valueOf(50L), reopened.uiState.value.currentCount)
        assertEquals(BigInteger.valueOf(1000L), reopened.uiState.value.targetCount)
        assertEquals(0.05f, reopened.uiState.value.progress, 0.001f)
    }

    @Test
    fun heartSizeAndPositionClampPersistResetAndRoundTripInBackup() = runTest {
        val vm = TasbihViewModel(repository, feedback)
        runCurrent()

        assertEquals(1.60f, vm.uiState.value.heartScale, 0.001f)
        assertEquals(HeartPosition.CENTER, vm.uiState.value.heartPosition)
        assertEquals(TasbihSoundOption.WATER_DROP_DEFAULT, vm.uiState.value.tasbihSoundOption)

        vm.setHeartScale(0.30f)
        runCurrent()
        assertEquals(0.70f, vm.uiState.value.heartScale, 0.001f)

        vm.setHeartScale(2.50f)
        runCurrent()
        assertEquals(1.80f, vm.uiState.value.heartScale, 0.001f)

        vm.setHeartScale(1.70f)
        vm.setHeartPosition(HeartPosition.TOP)
        runCurrent()

        val exported = vm.buildBackupJson()

        // Reopen app -> size & position must persist cleanly.
        val reopened = TasbihViewModel(repository, RecordingFeedbackPlayer())
        runCurrent()
        assertEquals(1.70f, reopened.uiState.value.heartScale, 0.001f)
        assertEquals(HeartPosition.TOP, reopened.uiState.value.heartPosition)

        // Reset scale back to default 160% & move to bottom.
        reopened.resetHeartScale()
        reopened.setHeartPosition(HeartPosition.BOTTOM)
        runCurrent()
        assertEquals(1.60f, reopened.uiState.value.heartScale, 0.001f)
        assertEquals(HeartPosition.BOTTOM, reopened.uiState.value.heartPosition)

        // Import earlier backup -> restores 170% & TOP cleanly.
        reopened.restoreBackupJson(exported, "ok", "err")
        runCurrent()
        assertEquals(1.70f, reopened.uiState.value.heartScale, 0.001f)
        assertEquals(HeartPosition.TOP, reopened.uiState.value.heartPosition)
    }
}
