package com.example

import com.example.audio.AudioPlaybackOptions
import com.example.audio.TasbihFeedbackPlayer
import com.example.data.local.CustomDhikrEntity
import com.example.data.local.DailyLogEntity
import com.example.data.local.DhikrConfigEntity
import com.example.data.local.StoredTasbihState
import com.example.data.local.WirdSessionEntity
import com.example.data.local.effectiveCurrentCountBig
import com.example.data.local.effectiveTargetBig
import com.example.data.repository.TasbihRepository
import com.example.domain.CompletionPhase
import com.example.domain.HeartPosition
import com.example.domain.HeartSpotDistributor
import com.example.domain.HeartStage
import com.example.domain.PlaybackSpeed
import com.example.domain.SinsCalculationMode
import com.example.domain.TasbihNumberUtils
import com.example.domain.TasbihPresets
import com.example.domain.TasbihUiState
import com.example.viewmodel.TasbihViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.math.BigInteger

private class BigTargetFakeRepository(
    initial: StoredTasbihState = StoredTasbihState()
) : TasbihRepository {
    val storedFlow = MutableStateFlow(initial)
    private val configsFlow = MutableStateFlow<List<DhikrConfigEntity>>(emptyList())
    private val sessionsFlow = MutableStateFlow<List<WirdSessionEntity>>(emptyList())
    private val logsFlow = MutableStateFlow<List<DailyLogEntity>>(emptyList())
    private val customsFlow = MutableStateFlow<List<CustomDhikrEntity>>(emptyList())
    private val externalLogsFlow = MutableStateFlow<List<com.example.data.local.ExternalDhikrLogEntity>>(emptyList())
    private val goalsFlow = MutableStateFlow<List<com.example.data.local.WirdGoalEntity>>(emptyList())
    private var nextId = 1L

    override val storedState: Flow<StoredTasbihState> = storedFlow.asStateFlow()
    override val completedWirds: Flow<List<WirdSessionEntity>> = sessionsFlow.asStateFlow()
    override val customAdhkar: Flow<List<CustomDhikrEntity>> = customsFlow.asStateFlow()
    override val dhikrConfigs: Flow<List<DhikrConfigEntity>> = configsFlow.asStateFlow()
    override val dailyLogs: Flow<List<DailyLogEntity>> = logsFlow.asStateFlow()
    override val externalDhikrLogs: Flow<List<com.example.data.local.ExternalDhikrLogEntity>> = externalLogsFlow.asStateFlow()
    override val goals: Flow<List<com.example.data.local.WirdGoalEntity>> = goalsFlow.asStateFlow()

    override suspend fun getAllGoalsOnce(): List<com.example.data.local.WirdGoalEntity> = goalsFlow.value

    override suspend fun createGoal(goal: com.example.data.local.WirdGoalEntity): Long {
        val created = goal.copy(id = nextId++)
        goalsFlow.value = goalsFlow.value + created
        return created.id
    }

    override suspend fun updateGoalProgress(
        goalId: Long,
        currentCount: BigInteger,
        healingSpotsRaw: String,
        currentGoalIstighfarCount: BigInteger,
        currentGoalSinsDecreased: BigInteger,
        status: com.example.data.local.WirdGoalStatus,
        updatedAtMillis: Long
    ) {
        goalsFlow.value = goalsFlow.value.map { g ->
            if (g.id == goalId) {
                g.copy(
                    currentCountText = currentCount.toString(),
                    healingSpotsRaw = healingSpotsRaw,
                    currentGoalIstighfarText = currentGoalIstighfarCount.toString(),
                    currentGoalSinsDecreasedText = currentGoalSinsDecreased.toString(),
                    status = status.id,
                    updatedAtMillis = updatedAtMillis
                )
            } else g
        }
    }

    override suspend fun updateGoalTarget(
        goalId: Long,
        targetCount: BigInteger,
        status: com.example.data.local.WirdGoalStatus,
        updatedAtMillis: Long
    ) {
        goalsFlow.value = goalsFlow.value.map { g ->
            if (g.id == goalId) g.copy(targetCountText = targetCount.toString(), status = status.id, updatedAtMillis = updatedAtMillis) else g
        }
    }

    override suspend fun updateGoalDhikrAndTarget(
        goalId: Long,
        dhikrText: String,
        targetCount: BigInteger,
        status: com.example.data.local.WirdGoalStatus,
        updatedAtMillis: Long
    ) {
        goalsFlow.value = goalsFlow.value.map { g ->
            if (g.id == goalId) g.copy(dhikrText = dhikrText, targetCountText = targetCount.toString(), status = status.id, updatedAtMillis = updatedAtMillis) else g
        }
    }

    override suspend fun updateGoalStatus(goalId: Long, status: com.example.data.local.WirdGoalStatus, updatedAtMillis: Long) {
        goalsFlow.value = goalsFlow.value.map { g ->
            if (g.id == goalId) g.copy(status = status.id, updatedAtMillis = updatedAtMillis) else g
        }
    }

    override suspend fun deleteGoal(goalId: Long) {
        goalsFlow.value = goalsFlow.value.filterNot { it.id == goalId }
    }

    override suspend fun ensureSeedAdhkar() {
        if (configsFlow.value.isEmpty()) {
            configsFlow.value = TasbihPresets.builtInSeedAdhkar.mapIndexed { idx, (text, target) ->
                DhikrConfigEntity(
                    id = nextId++,
                    text = text,
                    targetCount = target,
                    sortOrder = idx,
                    targetCountText = target.toString()
                )
            }
        }
    }

    override suspend fun saveCount(currentCount: BigInteger, totalLifetimeCount: BigInteger) {
        storedFlow.value = storedFlow.value.copy(
            currentCount = currentCount,
            totalLifetimeCount = totalLifetimeCount
        )
    }

    override suspend fun saveGoodDeedsAndSins(goodDeedsCount: BigInteger, sinsCount: BigInteger) {
        storedFlow.value = storedFlow.value.copy(
            goodDeedsCount = goodDeedsCount.max(BigInteger.ZERO),
            sinsCount = sinsCount.max(BigInteger.ZERO)
        )
    }

    override suspend fun saveSinsCount(sinsCount: BigInteger) {
        storedFlow.value = storedFlow.value.copy(
            sinsCount = sinsCount.max(BigInteger.ZERO)
        )
    }

    override suspend fun saveSinsCalculationMode(mode: SinsCalculationMode) {
        storedFlow.value = storedFlow.value.copy(sinsCalculationMode = mode)
    }

    override suspend fun saveDefinedSinsBalance(
        initialBalance: BigInteger,
        remainingBalance: BigInteger
    ) {
        storedFlow.value = storedFlow.value.copy(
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
        storedFlow.value = storedFlow.value.copy(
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
        storedFlow.value = storedFlow.value.copy(
            currentCount = BigInteger.ZERO,
            healingSpotsRaw = "",
            currentGoalIstighfarCount = BigInteger.ZERO,
            currentGoalSinsDecreased = BigInteger.ZERO,
            goalHistoryRaw = goalHistoryRaw
        )
    }

    override suspend fun saveTarget(targetCount: BigInteger, activeDhikrText: String) {
        storedFlow.value = storedFlow.value.copy(targetCount = targetCount)
        configsFlow.value = configsFlow.value.map {
            if (it.text == activeDhikrText) {
                it.copy(
                    targetCount = TasbihNumberUtils.toSafeIntClamped(targetCount, 1),
                    targetCountText = targetCount.toString()
                )
            } else it
        }
    }

    override suspend fun saveSelectedDhikr(dhikr: String, id: Long?) {
        storedFlow.value = storedFlow.value.copy(selectedDhikr = dhikr, selectedDhikrId = id)
    }

    override suspend fun savePlaybackSpeed(speed: PlaybackSpeed) {}
    override suspend fun savePlaybackSpeedMultiplier(multiplier: Float) {}
    override suspend fun saveContinueAfterTarget(enabled: Boolean) {}
    override suspend fun saveVibrationEnabled(enabled: Boolean) {}
    override suspend fun saveSoundEnabled(enabled: Boolean) {}
    override suspend fun saveTasbihSoundOption(option: com.example.domain.TasbihSoundOption) {}
    override suspend fun saveHeartbeatEnabled(enabled: Boolean) {}
    override suspend fun saveNightModeEnabled(enabled: Boolean) {}
    override suspend fun saveHeartScale(scale: Float) {}
    override suspend fun saveHeartPosition(position: HeartPosition) {}
    override suspend fun saveDhikrVoiceEnabled(enabled: Boolean) {}
    override suspend fun saveIstighfarChantEnabled(enabled: Boolean) {}
    override suspend fun saveVoicePromptEnabled(enabled: Boolean) {}
    override suspend fun saveAudioVolume(volume: Float) {}
    override suspend fun saveCustomAudio(uri: String?, displayName: String?) {}
    override suspend fun saveHealingSpotsRaw(raw: String) {
        storedFlow.value = storedFlow.value.copy(healingSpotsRaw = raw)
    }
    override suspend fun resetCurrentCountOnly() {
        storedFlow.value = storedFlow.value.copy(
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
        storedFlow.value = storedFlow.value.copy(
            lastShownMeaningId = lastShownMeaningId,
            lastShownMeaningNumber = lastShownMeaningNumber.coerceAtLeast(0),
            lastShownMeaningMilestone = lastShownMeaningMilestone.coerceAtLeast(0L),
            shownMeaningIdsRaw = shownMeaningIdsRaw
        )
    }
    override suspend fun recordCompletedWird(dhikrText: String, count: BigInteger, targetCount: BigInteger) {
        sessionsFlow.value = listOf(
            WirdSessionEntity(
                id = nextId++,
                dhikrText = dhikrText,
                count = TasbihNumberUtils.toSafeIntClamped(count, 0),
                targetCount = TasbihNumberUtils.toSafeIntClamped(targetCount, 1),
                countText = count.toString(),
                targetCountText = targetCount.toString()
            )
        ) + sessionsFlow.value
    }
    override suspend fun incrementDhikrUsage(dhikrText: String, delta: Long) {}
    override suspend fun addCustomDhikr(text: String, defaultTarget: BigInteger): Long {
        val id = nextId++
        configsFlow.value = listOf(
            DhikrConfigEntity(
                id = id,
                text = text,
                targetCount = TasbihNumberUtils.toSafeIntClamped(defaultTarget, 1),
                isCustom = true,
                targetCountText = defaultTarget.toString()
            )
        ) + configsFlow.value
        return id
    }
    override suspend fun updateDhikrConfig(item: DhikrConfigEntity) {
        configsFlow.value = configsFlow.value.map { if (it.id == item.id) item else it }
    }
    override suspend fun deleteCustomDhikrConfig(id: Long) {}
    override suspend fun deleteCustomDhikr(id: Long) {}
    override suspend fun deleteWirdSession(id: Long) {}
    override suspend fun clearAllHistory() {}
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
        if (externalLogsFlow.value.any { it.operationId == operationId }) return Result.success(false)
        val entry = com.example.data.local.ExternalDhikrLogEntity(
            id = nextId++,
            operationId = operationId,
            dhikrText = dhikrText,
            addedCount = TasbihNumberUtils.toSafeIntClamped(addedCount, 1),
            addedCountText = addedCount.toString(),
            previousCountText = previousCount.toString(),
            newCountText = newCount.toString(),
            targetCountText = targetCount.toString(),
            createdAtMillis = createdAtMillis
        )
        externalLogsFlow.value = listOf(entry) + externalLogsFlow.value
        storedFlow.value = storedFlow.value.copy(
            currentCount = newCount,
            totalLifetimeCount = newLifetimeCount,
            healingSpotsRaw = healingSpotsRaw
        )
        return Result.success(true)
    }
    override suspend fun exportBackupJson(): String = "{}"
    override suspend fun importBackupJson(jsonString: String): Result<Int> = Result.success(0)
}

private class NoOpFeedback : TasbihFeedbackPlayer {
    override val ttsAvailable: StateFlow<Boolean> = MutableStateFlow(false)
    override fun onTick(dhikrText: String, options: AudioPlaybackOptions, isAutoPlay: Boolean, count: Int) {}
    override fun onGoalReached(dhikrText: String, options: AudioPlaybackOptions) {}
    override fun speakPrompt(text: String, volume: Float, customAudioUri: String?) {}
    override fun stopAudio() {}
    override fun release() {}
}

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class UnlimitedTargetTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun parsesAndFormatsAllRequiredTargetsAndRejectsInvalidInputs() {
        val cases = listOf(
            "1000" to "1,000",
            "100000" to "100,000",
            "1000000" to "1,000,000",
            "1000000000" to "1,000,000,000",
            "1000000000000" to "1,000,000,000,000",
            "1000000000000000000" to "1,000,000,000,000,000,000",
            "١٬٠٠٠٬٠٠٠٬٠٠٠٬٠٠٠" to "1,000,000,000,000",
            "1,000,000,000,000" to "1,000,000,000,000"
        )
        for ((raw, expectedFormatted) in cases) {
            val parsed = TasbihNumberUtils.parsePositiveBigInteger(raw)
            assertNotNull("Expected valid parse for $raw", parsed)
            assertEquals(expectedFormatted, TasbihNumberUtils.formatWithGrouping(parsed!!))
        }

        // Invalid targets must be rejected strictly.
        val invalid = listOf("", "   ", "0", "0000", "-5", "10.5", "abc", "12a34")
        for (raw in invalid) {
            assertNull("Expected rejection for '$raw'", TasbihNumberUtils.parsePositiveBigInteger(raw))
        }
    }

    @Test
    fun allRequiredTargetsPersistIncrementCompareAndPreserveExactProgress() = runTest {
        val targets = listOf(
            BigInteger("1000"),
            BigInteger("100000"),
            BigInteger("1000000"),
            BigInteger("1000000000"),
            BigInteger("1000000000000"),
            BigInteger("1000000000000000000")
        )

        for (target in targets) {
            val almostDone = target - BigInteger.ONE
            val repo = BigTargetFakeRepository(
                StoredTasbihState(
                    currentCount = almostDone,
                    targetCount = target,
                    totalLifetimeCount = almostDone
                )
            )
            val vm = TasbihViewModel(repo, NoOpFeedback())
            runCurrent()

            // Verify exact restore without Int/Long truncation.
            assertEquals(almostDone, vm.uiState.value.currentCount)
            assertEquals(target, vm.uiState.value.targetCount)
            assertFalse("Target - 1 must NOT be marked complete for $target", vm.uiState.value.isGoalReached)

            // Exact comparison & increment crossing target.
            vm.incrementManual()
            runCurrent()
            assertEquals(target, vm.uiState.value.currentCount)
            assertTrue("Target == target MUST be marked complete for $target", vm.uiState.value.isGoalReached)
            assertEquals(1.0f, vm.uiState.value.progress, 0.000001f)
            assertEquals(100, vm.uiState.value.purityPercent)
            assertEquals(HeartStage.STAGE_100, vm.uiState.value.heartStage)

            // Verify celebration plays first, blocks extra taps, then dialog appears and continue increments past target.
            assertEquals(CompletionPhase.CELEBRATION, vm.uiState.value.completionPhase)
            assertFalse(vm.uiState.value.showCompletionDialog)
            vm.incrementManual()
            runCurrent()
            assertEquals(target, vm.uiState.value.currentCount)

            vm.onCelebrationFinished()
            runCurrent()
            assertEquals(CompletionPhase.COMPLETION_DIALOG, vm.uiState.value.completionPhase)
            assertTrue(vm.uiState.value.showCompletionDialog)

            vm.continueAfterGoal()
            runCurrent()
            assertEquals(CompletionPhase.NORMAL, vm.uiState.value.completionPhase)
            assertFalse(vm.uiState.value.showCompletionDialog)

            vm.incrementManual()
            runCurrent()
            assertEquals(target + BigInteger.ONE, vm.uiState.value.currentCount)

            // Simulate app restart -> exact values survive intact.
            val reopened = TasbihViewModel(repo, NoOpFeedback())
            runCurrent()
            assertEquals(target + BigInteger.ONE, reopened.uiState.value.currentCount)
            assertEquals(target, reopened.uiState.value.targetCount)

            // HeartSpotDistributor must stay fast & bounded (<= 240 spots) even for 10^18!
            val rebuilt = HeartSpotDistributor.rebuildForCountBig(target, target)
            assertTrue("Spots must stay capped <= 240 for $target", rebuilt.size <= 240)
        }
    }

    @Test
    fun exactProgressFractionsRemainAccurateForTrillionTarget() {
        val trillion = BigInteger("1000000000000")
        val q25 = BigInteger("250000000000")
        val q50 = BigInteger("500000000000")
        val q75 = BigInteger("750000000000")

        assertEquals(0.0f, TasbihUiState(BigInteger.ZERO, trillion).progress, 0.000001f)
        assertEquals(0.25f, TasbihUiState(q25, trillion).progress, 0.000001f)
        assertEquals(HeartStage.STAGE_25, TasbihUiState(q25, trillion).heartStage)
        assertEquals(25, TasbihUiState(q25, trillion).purityPercent)

        assertEquals(0.50f, TasbihUiState(q50, trillion).progress, 0.000001f)
        assertEquals(HeartStage.STAGE_50, TasbihUiState(q50, trillion).heartStage)
        assertEquals(50, TasbihUiState(q50, trillion).purityPercent)

        assertEquals(0.75f, TasbihUiState(q75, trillion).progress, 0.000001f)
        assertEquals(HeartStage.STAGE_75, TasbihUiState(q75, trillion).heartStage)
        assertEquals(75, TasbihUiState(q75, trillion).purityPercent)

        assertEquals(1.0f, TasbihUiState(trillion, trillion).progress, 0.000001f)
        assertEquals(HeartStage.STAGE_100, TasbihUiState(trillion, trillion).heartStage)
        assertEquals(100, TasbihUiState(trillion, trillion).purityPercent)

        // Exact integer floor: trillion - 1 is 99%, NEVER prematurely rounded to 100%!
        assertEquals(99, TasbihUiState(trillion - BigInteger.ONE, trillion).purityPercent)
        assertFalse(TasbihUiState(trillion - BigInteger.ONE, trillion).isGoalReached)
    }

    @Test
    fun midSessionTargetEditAndPerDhikrTrillionTargetsPreserveCurrentCount() = runTest {
        val repo = BigTargetFakeRepository()
        val vm = TasbihViewModel(repo, NoOpFeedback())
        runCurrent()

        repeat(25) { vm.incrementManual() }
        runCurrent()
        assertEquals(BigInteger.valueOf(25L), vm.uiState.value.currentCount)

        // Raise target to 1,000,000,000,000 mid-session -> count stays exactly 25!
        assertTrue(vm.applyCustomTarget("1,000,000,000,000"))
        runCurrent()
        assertEquals(BigInteger.valueOf(25L), vm.uiState.value.currentCount)
        assertEquals(BigInteger("1000000000000"), vm.uiState.value.targetCount)

        // Add a custom dhikr with a 1,000,000,000 target and confirm it starts isolated at 0 while outgoing keeps 25.
        assertTrue(vm.addCustomDhikr("سبحان الله وبحمده", "1000000000"))
        runCurrent()
        assertEquals(BigInteger("1000000000"), vm.uiState.value.targetCount)
        assertEquals(BigInteger.ZERO, vm.uiState.value.currentCount)
        val savedCustom = vm.uiState.value.dhikrItems.first { it.isCustom }
        assertEquals(BigInteger("1000000000"), savedCustom.effectiveTargetBig)

        repeat(7) { vm.incrementManual() }
        runCurrent()
        assertEquals(BigInteger.valueOf(7L), vm.uiState.value.currentCount)

        // Edit per-dhikr target up to 10^12 while preserving its own count (7) and original goal count (25).
        assertTrue(vm.updateDhikrConfig(savedCustom, savedCustom.text, "1000000000000"))
        runCurrent()
        assertEquals(BigInteger("1000000000000"), vm.uiState.value.targetCount)
        assertEquals(BigInteger.valueOf(7L), vm.uiState.value.currentCount)
        assertEquals(
            BigInteger.valueOf(25L),
            vm.uiState.value.goals.first { it.dhikrText != savedCustom.text }.effectiveCurrentCountBig
        )
    }
}
