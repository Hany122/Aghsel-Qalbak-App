package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.audio.AudioPlaybackOptions
import com.example.audio.TasbihFeedbackPlayer
import com.example.data.local.CustomDhikrEntity
import com.example.data.local.DailyLogEntity
import com.example.data.local.DhikrConfigEntity
import com.example.data.local.ExternalDhikrLogEntity
import com.example.data.local.StoredTasbihState
import com.example.data.local.TasbihDatabase
import com.example.data.local.WirdGoalEntity
import com.example.data.local.WirdGoalStatus
import com.example.data.local.WirdSessionEntity
import com.example.data.local.effectiveCurrentCountBig
import com.example.data.local.effectiveStatus
import com.example.data.local.effectiveTargetBig
import com.example.data.repository.TasbihRepository
import com.example.domain.ActiveSheet
import com.example.domain.HeartAppearanceDefaults
import com.example.domain.HeartPosition
import com.example.domain.PlaybackSpeed
import com.example.domain.PlaybackSpeedConfig
import com.example.domain.SinsCalculationMode
import com.example.domain.SoundDefaults
import com.example.domain.TasbihNumberUtils
import com.example.domain.TasbihPresets
import com.example.domain.TasbihSoundOption
import com.example.domain.TasbihUiState
import com.example.ui.components.SettingsSheet
import com.example.ui.screens.MainTasbihScreen
import com.example.ui.theme.WashHeartTheme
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
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.math.BigInteger

private class AwradFakeRepository(
    initial: StoredTasbihState = StoredTasbihState(),
    initialGoals: List<WirdGoalEntity> = emptyList(),
    initialConfigs: List<DhikrConfigEntity> = emptyList(),
    initialDailyLogs: List<DailyLogEntity> = emptyList(),
    initialExternalLogs: List<ExternalDhikrLogEntity> = emptyList()
) : TasbihRepository {
    val stored = MutableStateFlow(initial)
    private val sessions = MutableStateFlow<List<WirdSessionEntity>>(emptyList())
    private val customs = MutableStateFlow<List<CustomDhikrEntity>>(emptyList())
    val configs = MutableStateFlow(initialConfigs)
    val logs = MutableStateFlow(initialDailyLogs)
    val externalLogs = MutableStateFlow(initialExternalLogs)
    val goalsFlow = MutableStateFlow(initialGoals)
    val backupKeysCreated = mutableListOf<String>()
    private var nextId = (initialGoals.maxOfOrNull { it.id } ?: 0L) + 1L

    override val storedState: Flow<StoredTasbihState> = stored.asStateFlow()
    override val completedWirds: Flow<List<WirdSessionEntity>> = sessions.asStateFlow()
    override val customAdhkar: Flow<List<CustomDhikrEntity>> = customs.asStateFlow()
    override val dhikrConfigs: Flow<List<DhikrConfigEntity>> = configs.asStateFlow()
    override val dailyLogs: Flow<List<DailyLogEntity>> = logs.asStateFlow()
    override val externalDhikrLogs: Flow<List<ExternalDhikrLogEntity>> = externalLogs.asStateFlow()
    override val goals: Flow<List<WirdGoalEntity>> = goalsFlow.asStateFlow()

    override suspend fun ensureSeedAdhkar() {
        if (configs.value.isEmpty()) {
            configs.value = TasbihPresets.builtInSeedAdhkar.mapIndexed { idx, (text, target) ->
                DhikrConfigEntity(
                    id = idx + 1L,
                    text = text,
                    targetCount = target,
                    isCustom = false,
                    sortOrder = idx
                )
            }
        }
    }

    override suspend fun saveAwradDataRepairVersion(version: Int) {
        stored.value = stored.value.copy(awradDataRepairVersion = version)
    }

    override suspend fun saveUniversalDhikrTotals(
        totalDhikrAllGoals: BigInteger,
        directDhikrAllGoals: BigInteger,
        externalDhikrAllGoals: BigInteger
    ) {
        stored.value = stored.value.copy(
            totalDhikrAllGoals = totalDhikrAllGoals,
            directDhikrAllGoals = directDhikrAllGoals,
            externalDhikrAllGoals = externalDhikrAllGoals
        )
    }

    override suspend fun createLocalSafetyBackupIfNeeded(backupKey: String): Boolean {
        if (backupKey in backupKeysCreated) return false
        backupKeysCreated.add(backupKey)
        return true
    }

    override suspend fun getAllDhikrConfigsOnce(): List<DhikrConfigEntity> = configs.value
    override suspend fun getAllDailyLogsOnce(): List<DailyLogEntity> = logs.value
    override suspend fun getAllExternalDhikrLogsOnce(): List<ExternalDhikrLogEntity> = externalLogs.value
    override suspend fun getAllGoalsOnce(): List<WirdGoalEntity> = goalsFlow.value

    override suspend fun createGoal(goal: WirdGoalEntity): Long {
        val assigned = goal.copy(id = nextId++)
        goalsFlow.value = goalsFlow.value + assigned
        return assigned.id
    }

    override suspend fun updateGoalProgress(
        goalId: Long,
        currentCount: BigInteger,
        healingSpotsRaw: String,
        currentGoalIstighfarCount: BigInteger,
        currentGoalSinsDecreased: BigInteger,
        status: WirdGoalStatus,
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
        status: WirdGoalStatus,
        updatedAtMillis: Long
    ) {
        goalsFlow.value = goalsFlow.value.map { g ->
            if (g.id == goalId) {
                g.copy(targetCountText = targetCount.toString(), status = status.id, updatedAtMillis = updatedAtMillis)
            } else g
        }
    }

    override suspend fun updateGoalDhikrAndTarget(
        goalId: Long,
        dhikrText: String,
        targetCount: BigInteger,
        status: WirdGoalStatus,
        updatedAtMillis: Long
    ) {
        goalsFlow.value = goalsFlow.value.map { g ->
            if (g.id == goalId) {
                g.copy(
                    dhikrText = dhikrText,
                    targetCountText = targetCount.toString(),
                    status = status.id,
                    updatedAtMillis = updatedAtMillis
                )
            } else g
        }
    }

    override suspend fun updateGoalStatus(goalId: Long, status: WirdGoalStatus, updatedAtMillis: Long) {
        goalsFlow.value = goalsFlow.value.map { g ->
            if (g.id == goalId) g.copy(status = status.id, updatedAtMillis = updatedAtMillis) else g
        }
    }

    override suspend fun deleteGoal(goalId: Long) {
        goalsFlow.value = goalsFlow.value.filterNot { it.id == goalId }
    }

    override suspend fun saveActiveGoalId(goalId: Long?) {
        stored.value = stored.value.copy(activeGoalId = goalId)
    }

    override suspend fun saveCount(currentCount: BigInteger, totalLifetimeCount: BigInteger) {
        stored.value = stored.value.copy(currentCount = currentCount, totalLifetimeCount = totalLifetimeCount)
    }

    override suspend fun saveGoodDeedsAndSins(goodDeedsCount: BigInteger, sinsCount: BigInteger) {
        stored.value = stored.value.copy(goodDeedsCount = goodDeedsCount, sinsCount = sinsCount)
    }

    override suspend fun saveSinsCount(sinsCount: BigInteger) {
        stored.value = stored.value.copy(sinsCount = sinsCount)
    }

    override suspend fun saveSinsCalculationMode(mode: SinsCalculationMode) {
        stored.value = stored.value.copy(sinsCalculationMode = mode)
    }

    override suspend fun saveDefinedSinsBalance(initialBalance: BigInteger, remainingBalance: BigInteger) {
        stored.value = stored.value.copy(definedSinsInitialBalance = initialBalance, sinsCount = remainingBalance)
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
    }

    override suspend fun saveSelectedDhikr(dhikr: String, id: Long?) {
        stored.value = stored.value.copy(selectedDhikr = dhikr, selectedDhikrId = id)
    }

    override suspend fun savePlaybackSpeed(speed: PlaybackSpeed) = savePlaybackSpeedMultiplier(speed.multiplier.toFloat())
    override suspend fun savePlaybackSpeedMultiplier(multiplier: Float) {
        val norm = PlaybackSpeedConfig.normalize(multiplier)
        stored.value = stored.value.copy(playbackSpeed = PlaybackSpeed.fromMultiplier(norm), playbackSpeedMultiplier = norm)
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
    override suspend fun saveHeartbeatEnabled(enabled: Boolean) {}
    override suspend fun saveNightModeEnabled(enabled: Boolean) {}
    override suspend fun saveHeartScale(scale: Float) {}
    override suspend fun saveHeartPosition(position: HeartPosition) {}
    override suspend fun saveDhikrVoiceEnabled(enabled: Boolean) {}
    override suspend fun saveIstighfarChantEnabled(enabled: Boolean) {}
    override suspend fun saveVoicePromptEnabled(enabled: Boolean) {}
    override suspend fun saveAudioVolume(volume: Float) {
        stored.value = stored.value.copy(audioVolume = volume)
    }
    override suspend fun saveCustomAudio(uri: String?, displayName: String?) {}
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
            lastShownMeaningNumber = lastShownMeaningNumber,
            shownMeaningIdsRaw = shownMeaningIdsRaw,
            lastShownMeaningMilestone = lastShownMeaningMilestone
        )
    }
    override suspend fun recordCompletedWird(dhikrText: String, count: BigInteger, targetCount: BigInteger) {}
    override suspend fun incrementDhikrUsage(dhikrText: String, delta: Long) {}
    override suspend fun addCustomDhikr(text: String, defaultTarget: BigInteger): Long = nextId++
    override suspend fun updateDhikrConfig(item: DhikrConfigEntity) {}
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
        if (externalLogs.value.any { it.operationId == operationId }) return Result.success(false)
        val entry = ExternalDhikrLogEntity(
            id = nextId++,
            operationId = operationId,
            dhikrText = dhikrText,
            addedCount = TasbihNumberUtils.toSafeIntClamped(addedCount, 1),
            addedCountText = addedCount.toString(),
            previousCountText = previousCount.toString(),
            newCountText = newCount.toString(),
            targetCountText = targetCount.toString(),
            createdAtMillis = createdAtMillis,
            goalId = goalId
        )
        externalLogs.value = listOf(entry) + externalLogs.value
        stored.value = stored.value.copy(
            currentCount = newCount,
            totalLifetimeCount = newLifetimeCount,
            healingSpotsRaw = healingSpotsRaw
        )
        return Result.success(true)
    }

    override suspend fun exportBackupJson(): String = "{}"
    override suspend fun importBackupJson(jsonString: String): Result<Int> = Result.success(0)
}

private class SilentAwradFeedback : TasbihFeedbackPlayer {
    override val ttsAvailable: StateFlow<Boolean> = MutableStateFlow(false)
    val tickOptions = mutableListOf<AudioPlaybackOptions>()
    override fun onTick(dhikrText: String, options: AudioPlaybackOptions, isAutoPlay: Boolean, count: Int) {
        tickOptions.add(options)
    }
    override fun onGoalReached(dhikrText: String, options: AudioPlaybackOptions) {}
    override fun speakPrompt(text: String, volume: Float, customAudioUri: String?) {}
    override fun stopAudio() {}
    override fun release() {}
}

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AwradGoalsLogicTest {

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
    fun legacySingleGoalMigratesCleanlyAndRepairsStaleSinsCounter() = runTest {
        val repo = AwradFakeRepository(
            initial = StoredTasbihState(
                selectedDhikr = "أستغفر الله",
                currentCount = BigInteger.valueOf(3087L),
                targetCount = BigInteger.valueOf(12000L),
                totalLifetimeCount = BigInteger.valueOf(3087L),
                goodDeedsCount = BigInteger.valueOf(30870L),
                totalIstighfarAllGoals = BigInteger.valueOf(3087L),
                openSinsCounter = BigInteger.valueOf(-76L),
                sinsCalculationMode = SinsCalculationMode.OPEN_DECREMENT
            ),
            initialGoals = emptyList()
        )
        val vm = TasbihViewModel(repo, SilentAwradFeedback())
        runCurrent()

        // Migrated single goal preserves exact count & target
        assertEquals(1, vm.uiState.value.goals.size)
        val migrated = vm.uiState.value.goals.first()
        assertEquals("أستغفر الله", migrated.dhikrText)
        assertEquals(BigInteger.valueOf(3087L), migrated.effectiveCurrentCountBig)
        assertEquals(BigInteger.valueOf(12000L), migrated.effectiveTargetBig)
        assertEquals(migrated.id, vm.uiState.value.activeGoalId)

        // Sins counter repaired from stale -76 to -3,087
        assertEquals(BigInteger.valueOf(30870L), vm.uiState.value.goodDeedsCount)
        assertEquals(BigInteger.valueOf(-3087L), vm.uiState.value.openSinsCounter)
        assertEquals(BigInteger.valueOf(-3087L), vm.uiState.value.displayedSinsValue)
    }

    @Test
    fun allNineMandatoryMultiGoalScenariosWorkWithCompleteIsolation() = runTest {
        val repo = AwradFakeRepository(
            initial = StoredTasbihState(
                selectedDhikr = "سبحان الله",
                currentCount = BigInteger.ZERO,
                targetCount = BigInteger.valueOf(300L),
                sinsCalculationMode = SinsCalculationMode.OPEN_DECREMENT
            )
        )
        val vm = TasbihViewModel(repo, SilentAwradFeedback())
        runCurrent()

        // 1) Goal 1: سبحان الله -> 100 / 300
        val goal1Id = requireNotNull(vm.uiState.value.activeGoalId)
        repeat(100) { vm.incrementManual() }
        runCurrent()
        assertEquals(BigInteger.valueOf(100L), vm.uiState.value.currentCount)
        assertEquals(BigInteger.valueOf(300L), vm.uiState.value.safeTarget)
        assertEquals(BigInteger.valueOf(1000L), vm.uiState.value.goodDeedsCount)
        assertEquals(BigInteger.valueOf(-100L), vm.uiState.value.displayedSinsValue)
        assertEquals(BigInteger.ZERO, vm.uiState.value.totalIstighfarAllGoals)

        // 2) Create Goal 2: أستغفر الله (target 500), do NOT auto-activate first (default false)
        assertTrue(vm.createGoal("أستغفر الله", "٥٠٠", "ورد المساء", activateImmediately = false))
        runCurrent()
        assertEquals(goal1Id, vm.uiState.value.activeGoalId)
        assertEquals(2, vm.uiState.value.goals.size)
        val goal2Id = vm.uiState.value.goals.first { it.dhikrText == "أستغفر الله" }.id

        // Switch to Goal 2 and complete 200 / 500 -> universal total 300 (3,000 / -300), Istighfar-only 200
        vm.activateGoal(goal2Id)
        runCurrent()
        assertEquals(goal2Id, vm.uiState.value.activeGoalId)
        assertEquals(BigInteger.ZERO, vm.uiState.value.currentCount)
        assertEquals(BigInteger.valueOf(500L), vm.uiState.value.safeTarget)
        repeat(200) { vm.incrementManual() }
        runCurrent()
        assertEquals(BigInteger.valueOf(200L), vm.uiState.value.currentCount)
        assertEquals(BigInteger.valueOf(3000L), vm.uiState.value.goodDeedsCount)
        assertEquals(BigInteger.valueOf(-300L), vm.uiState.value.displayedSinsValue)
        assertEquals(BigInteger.valueOf(200L), vm.uiState.value.totalIstighfarAllGoals)

        // 3) Switch back to Goal 1 (سبحان الله) -> exact 100 / 300, universal totals untouched!
        vm.activateGoal(goal1Id)
        runCurrent()
        assertEquals(BigInteger.valueOf(100L), vm.uiState.value.currentCount)
        assertEquals(BigInteger.valueOf(300L), vm.uiState.value.safeTarget)
        assertEquals(BigInteger.valueOf(3000L), vm.uiState.value.goodDeedsCount)
        assertEquals(BigInteger.valueOf(-300L), vm.uiState.value.displayedSinsValue)

        // 4) Return to Goal 2 (أستغفر الله) -> exact 200 / 500
        vm.activateGoal(goal2Id)
        runCurrent()
        assertEquals(BigInteger.valueOf(200L), vm.uiState.value.currentCount)
        assertEquals(BigInteger.valueOf(500L), vm.uiState.value.safeTarget)

        // 5) Restart app -> preserves all goals and active goal exact counts
        val restarted = TasbihViewModel(repo, SilentAwradFeedback())
        runCurrent()
        assertEquals(2, restarted.uiState.value.goals.size)
        assertEquals(goal2Id, restarted.uiState.value.activeGoalId)
        assertEquals(BigInteger.valueOf(200L), restarted.uiState.value.currentCount)
        assertEquals(BigInteger.valueOf(500L), restarted.uiState.value.safeTarget)
        val persistedGoal1 = restarted.uiState.value.goals.first { it.id == goal1Id }
        assertEquals(BigInteger.valueOf(100L), persistedGoal1.effectiveCurrentCountBig)
        assertEquals(BigInteger.valueOf(300L), persistedGoal1.effectiveTargetBig)

        // 6) Add 3rd goal (الحمد لله, 1000) without affecting others
        assertTrue(restarted.createGoal("الحمد لله", "1000", "بعد الصلاة", activateImmediately = false))
        runCurrent()
        assertEquals(3, restarted.uiState.value.goals.size)
        assertEquals(goal2Id, restarted.uiState.value.activeGoalId)
        assertEquals(BigInteger.valueOf(200L), restarted.uiState.value.currentCount)
        val goal3Id = restarted.uiState.value.goals.first { it.dhikrText == "الحمد لله" }.id

        // 7) Auto-play + switch stops old timer cleanly, preserves speed multiplier, zero double count/leak
        restarted.setPlaybackSpeedMultiplier(2.0f)
        restarted.startAutoPlay()
        runCurrent()
        advanceTimeBy(1000L) // 2 ticks at 2.0X -> Goal 2 becomes 202
        runCurrent()
        assertEquals(BigInteger.valueOf(202L), restarted.uiState.value.currentCount)
        restarted.activateGoal(goal3Id)
        runCurrent()
        assertFalse(restarted.uiState.value.isAutoPlaying)
        assertEquals(2.0f, restarted.uiState.value.playbackSpeedMultiplier, 0.001f)
        advanceTimeBy(2000L) // must NOT tick into Goal 3
        runCurrent()
        assertEquals(BigInteger.ZERO, restarted.uiState.value.currentCount)
        assertEquals(BigInteger.valueOf(202L), restarted.uiState.value.goals.first { it.id == goal2Id }.effectiveCurrentCountBig)

        // 8) External dhikr addition applies ONLY to active goal (Goal 3) and stores goalId
        assertTrue(restarted.addExternalDhikrCount("50", operationId = "ext-goal3-50"))
        runCurrent()
        assertEquals(BigInteger.valueOf(50L), restarted.uiState.value.currentCount)
        assertEquals(BigInteger.valueOf(202L), restarted.uiState.value.goals.first { it.id == goal2Id }.effectiveCurrentCountBig)
        assertEquals(BigInteger.valueOf(100L), restarted.uiState.value.goals.first { it.id == goal1Id }.effectiveCurrentCountBig)
        assertEquals(goal3Id, restarted.uiState.value.externalDhikrLogs.first().goalId)
        // Goal 3 external add (+50 الحمد لله) updates universal totals (100+202+50 = 352) while Istighfar-only stays 202
        assertEquals(BigInteger.valueOf(202L), restarted.uiState.value.totalIstighfarAllGoals)
        assertEquals(BigInteger.valueOf(352L), restarted.uiState.value.totalDhikrAllGoals)
        assertEquals(BigInteger.valueOf(3520L), restarted.uiState.value.goodDeedsCount)
        assertEquals(BigInteger.valueOf(-352L), restarted.uiState.value.displayedSinsValue)

        // Edit target without resetting count, pause/resume, delete (cannot delete sole goal)
        assertTrue(restarted.updateGoalTarget(goal3Id, "2000"))
        runCurrent()
        assertEquals(BigInteger.valueOf(50L), restarted.uiState.value.currentCount)
        assertEquals(BigInteger.valueOf(2000L), restarted.uiState.value.safeTarget)

        restarted.toggleGoalPaused(goal1Id)
        runCurrent()
        assertEquals(WirdGoalStatus.PAUSED, restarted.uiState.value.goals.first { it.id == goal1Id }.effectiveStatus)
        restarted.toggleGoalPaused(goal1Id)
        runCurrent()
        assertEquals(WirdGoalStatus.ACTIVE, restarted.uiState.value.goals.first { it.id == goal1Id }.effectiveStatus)

        restarted.deleteGoal(goal1Id)
        runCurrent()
        assertEquals(2, restarted.uiState.value.goals.size)
        restarted.deleteGoal(goal2Id)
        runCurrent()
        assertEquals(1, restarted.uiState.value.goals.size)
        // Attempt deleting sole remaining goal must be rejected
        restarted.deleteGoal(goal3Id)
        runCurrent()
        assertEquals(1, restarted.uiState.value.goals.size)
    }

    @Test
    fun defaultSoundIsPureWaterDropletOnAtMediumVolumeAndSupportsRestoreDefaults() = runTest {
        assertTrue(SoundDefaults.DEFAULT_SOUND_ENABLED)
        assertEquals(TasbihSoundOption.WATER_DROP_DEFAULT, SoundDefaults.DEFAULT_SOUND_OPTION)
        assertEquals(0.65f, SoundDefaults.DEFAULT_AUDIO_VOLUME, 0.001f)
        assertTrue(StoredTasbihState().isSoundEnabled)
        assertEquals(TasbihSoundOption.WATER_DROP_DEFAULT, StoredTasbihState().tasbihSoundOption)
        assertEquals(0.65f, StoredTasbihState().audioVolume, 0.001f)
        assertTrue(TasbihUiState().isSoundEnabled)
        assertEquals(0.65f, TasbihUiState().audioVolume, 0.001f)

        val repo = AwradFakeRepository()
        val feedback = SilentAwradFeedback()
        val vm = TasbihViewModel(repo, feedback)
        runCurrent()

        assertTrue(vm.uiState.value.isSoundEnabled)
        assertEquals(TasbihSoundOption.WATER_DROP_DEFAULT, vm.uiState.value.tasbihSoundOption)
        assertEquals(0.65f, vm.uiState.value.audioVolume, 0.001f)

        // Tap sends default sound ON at 0.65f
        vm.incrementManual()
        runCurrent()
        assertEquals(1, feedback.tickOptions.size)
        assertTrue(feedback.tickOptions.first().clickSoundEnabled)
        assertEquals(TasbihSoundOption.WATER_DROP_DEFAULT, feedback.tickOptions.first().soundOption)
        assertEquals(0.65f, feedback.tickOptions.first().volume, 0.001f)

        // User turns sound off & changes option + volume -> persists across restart
        vm.toggleSound()
        vm.selectTasbihSoundOption(TasbihSoundOption.SOFT_CLICK)
        vm.setAudioVolume(0.25f)
        runCurrent()
        val restarted = TasbihViewModel(repo, SilentAwradFeedback())
        runCurrent()
        assertFalse(restarted.uiState.value.isSoundEnabled)
        assertEquals(TasbihSoundOption.SOFT_CLICK, restarted.uiState.value.tasbihSoundOption)
        assertEquals(0.25f, restarted.uiState.value.audioVolume, 0.001f)

        // Restore defaults brings back WATER_DROP_DEFAULT ON at 0.65f
        restarted.restoreDefaultSoundSettings()
        runCurrent()
        assertTrue(restarted.uiState.value.isSoundEnabled)
        assertEquals(TasbihSoundOption.WATER_DROP_DEFAULT, restarted.uiState.value.tasbihSoundOption)
        assertEquals(0.65f, restarted.uiState.value.audioVolume, 0.001f)
    }

    @Test
    fun roomDaoPersistsAwradGoalsCrudCorrectly() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, TasbihDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val dao = db.tasbihDao()
            val id = dao.insertGoal(
                WirdGoalEntity(
                    dhikrText = "سبحان الله",
                    targetCountText = "300",
                    currentCountText = "100",
                    description = "ورد الصباح"
                )
            )
            assertTrue(id > 0L)
            val fetched = dao.getGoalById(id)
            assertNotNull(fetched)
            assertEquals("سبحان الله", fetched!!.dhikrText)
            assertEquals("100", fetched.currentCountText)
            dao.updateGoalProgress(id, "150", "", "0", "0", WirdGoalStatus.ACTIVE.id, 12345L)
            assertEquals("150", dao.getGoalById(id)!!.currentCountText)
            dao.deleteGoalById(id)
            assertEquals(0, dao.countGoals())
        } finally {
            db.close()
        }
    }

    @Test
    fun exactScreenshotBugRestores3230And2FromSubhanAllahAndIsolatesSelectDhikrConfig() = runTest {
        val istighfarCfg = DhikrConfigEntity(
            id = 1L,
            text = "أستغفر الله",
            targetCount = 12000,
            targetCountText = "12000",
            totalCount = 3230L,
            isCustom = false,
            sortOrder = 0
        )
        val subhanCfg = DhikrConfigEntity(
            id = 2L,
            text = "سبحان الله",
            targetCount = 15,
            targetCountText = "15",
            totalCount = 2L,
            isCustom = false,
            sortOrder = 1
        )
        val hamdCfg = DhikrConfigEntity(
            id = 3L,
            text = "الحمد لله",
            targetCount = 33,
            targetCountText = "33",
            totalCount = 0L,
            isCustom = false,
            sortOrder = 2
        )
        val corruptedRow = WirdGoalEntity(
            id = 1L,
            dhikrText = "سبحان الله",
            targetCountText = "15",
            currentCountText = "4",
            status = WirdGoalStatus.ACTIVE.id
        )
        val repo = AwradFakeRepository(
            initial = StoredTasbihState(
                selectedDhikr = "سبحان الله",
                selectedDhikrId = 2L,
                currentCount = BigInteger.valueOf(4L),
                targetCount = BigInteger.valueOf(15L),
                totalLifetimeCount = BigInteger.valueOf(3232L),
                goodDeedsCount = BigInteger.valueOf(32300L),
                totalIstighfarAllGoals = BigInteger.valueOf(3230L),
                openSinsCounter = BigInteger.valueOf(-3230L),
                sinsCalculationMode = SinsCalculationMode.OPEN_DECREMENT,
                activeGoalId = 1L,
                awradDataRepairVersion = 0
            ),
            initialGoals = listOf(corruptedRow),
            initialConfigs = listOf(istighfarCfg, subhanCfg, hamdCfg)
        )

        val vm = TasbihViewModel(repo, SilentAwradFeedback())
        runCurrent()

        // Safety backup created BEFORE repair and repair flag persisted
        assertEquals(listOf("pre_awrad_restore_v1"), repo.backupKeysCreated)
        assertEquals(1, repo.stored.value.awradDataRepairVersion)

        // Active screen on سبحان الله restored 4 -> 2 / 15
        assertEquals("سبحان الله", vm.uiState.value.selectedDhikr)
        assertEquals(BigInteger.valueOf(2L), vm.uiState.value.currentCount)
        assertEquals(BigInteger.valueOf(15L), vm.uiState.value.safeTarget)

        // Independent row created for أستغفر الله restored to 3,230 / 12,000
        val istighfarGoal = vm.uiState.value.goals.first { it.dhikrText == "أستغفر الله" }
        assertEquals(BigInteger.valueOf(3230L), istighfarGoal.effectiveCurrentCountBig)
        assertEquals(BigInteger.valueOf(12000L), istighfarGoal.effectiveTargetBig)

        // Universal reconciliation across ALL existing dhikr records (3,230 أستغفر الله + 2 سبحان الله = 3,232)
        assertEquals(BigInteger.valueOf(3230L), vm.uiState.value.totalIstighfarAllGoals)
        assertEquals(BigInteger.valueOf(3232L), vm.uiState.value.totalDhikrAllGoals)
        assertEquals(BigInteger.valueOf(32320L), vm.uiState.value.goodDeedsCount)
        assertEquals(BigInteger.valueOf(-3232L), vm.uiState.value.displayedSinsValue)

        // Increment سبحان الله 2 -> 5 via home counter; أستغفر الله stays 3,230 while universal total becomes 3,235
        repeat(3) { vm.incrementManual() }
        runCurrent()
        assertEquals(BigInteger.valueOf(5L), vm.uiState.value.currentCount)
        assertEquals(BigInteger.valueOf(3230L), vm.uiState.value.totalIstighfarAllGoals)
        assertEquals(BigInteger.valueOf(3235L), vm.uiState.value.totalDhikrAllGoals)
        assertEquals(BigInteger.valueOf(32350L), vm.uiState.value.goodDeedsCount)
        assertEquals(BigInteger.valueOf(-3235L), vm.uiState.value.displayedSinsValue)
        assertEquals(
            BigInteger.valueOf(3230L),
            vm.uiState.value.goals.first { it.dhikrText == "أستغفر الله" }.effectiveCurrentCountBig
        )

        // Switch via DhikrPickerSheet (selectDhikrConfig) to أستغفر الله -> shows exact 3,230 / 12,000
        vm.selectDhikrConfig(istighfarCfg)
        runCurrent()
        assertEquals("أستغفر الله", vm.uiState.value.selectedDhikr)
        assertEquals(1L, vm.uiState.value.selectedDhikrId)
        assertEquals(BigInteger.valueOf(3230L), vm.uiState.value.currentCount)
        assertEquals(BigInteger.valueOf(12000L), vm.uiState.value.safeTarget)

        // Increment أستغفر الله 3,230 -> 3,231; universal 3,236 -> deeds 32,360; sins -3,236; سبحان الله stays 5 / 15
        vm.incrementManual()
        runCurrent()
        assertEquals(BigInteger.valueOf(3231L), vm.uiState.value.currentCount)
        assertEquals(BigInteger.valueOf(3231L), vm.uiState.value.totalIstighfarAllGoals)
        assertEquals(BigInteger.valueOf(3236L), vm.uiState.value.totalDhikrAllGoals)
        assertEquals(BigInteger.valueOf(32360L), vm.uiState.value.goodDeedsCount)
        assertEquals(BigInteger.valueOf(-3236L), vm.uiState.value.displayedSinsValue)
        assertEquals(
            BigInteger.valueOf(5L),
            vm.uiState.value.goals.first { it.dhikrText == "سبحان الله" }.effectiveCurrentCountBig
        )

        // Switch to a brand new dhikr (الحمد لله, 0 / 33) via selectDhikrConfig
        vm.selectDhikrConfig(hamdCfg)
        runCurrent()
        assertEquals("الحمد لله", vm.uiState.value.selectedDhikr)
        assertEquals(BigInteger.ZERO, vm.uiState.value.currentCount)
        assertEquals(BigInteger.valueOf(33L), vm.uiState.value.safeTarget)
        assertEquals(3, vm.uiState.value.goals.size)

        // Switch back and forth multiple times
        vm.selectDhikrConfig(subhanCfg)
        runCurrent()
        assertEquals(BigInteger.valueOf(5L), vm.uiState.value.currentCount)
        vm.selectDhikrConfig(istighfarCfg)
        runCurrent()
        assertEquals(BigInteger.valueOf(3231L), vm.uiState.value.currentCount)

        // Simulate full app / phone restart (fresh ViewModel reading persisted repository)
        val restarted = TasbihViewModel(repo, SilentAwradFeedback())
        runCurrent()
        assertEquals("أستغفر الله", restarted.uiState.value.selectedDhikr)
        assertEquals(BigInteger.valueOf(3231L), restarted.uiState.value.currentCount)
        assertEquals(BigInteger.valueOf(12000L), restarted.uiState.value.safeTarget)
        assertEquals(
            BigInteger.valueOf(5L),
            restarted.uiState.value.goals.first { it.dhikrText == "سبحان الله" }.effectiveCurrentCountBig
        )
        assertEquals(BigInteger.valueOf(3236L), restarted.uiState.value.totalDhikrAllGoals)
        assertEquals(BigInteger.valueOf(32360L), restarted.uiState.value.goodDeedsCount)
        assertEquals(BigInteger.valueOf(-3236L), restarted.uiState.value.displayedSinsValue)

        // Intentional reset after repair must stay 0 across restart (never resurrected!)
        restarted.selectDhikrConfig(subhanCfg)
        runCurrent()
        restarted.confirmResetCounter()
        runCurrent()
        assertEquals(BigInteger.ZERO, restarted.uiState.value.currentCount)
        val restartedAfterReset = TasbihViewModel(repo, SilentAwradFeedback())
        runCurrent()
        assertEquals("سبحان الله", restartedAfterReset.uiState.value.selectedDhikr)
        assertEquals(BigInteger.ZERO, restartedAfterReset.uiState.value.currentCount)
        assertEquals(
            BigInteger.valueOf(3231L),
            restartedAfterReset.uiState.value.goals.first { it.dhikrText == "أستغفر الله" }.effectiveCurrentCountBig
        )
    }

    @Test
    fun exactScreenshotBugRestores3230And2FromIstighfarAndHandlesAutoPlayAndExternalAdd() = runTest {
        val istighfarCfg = DhikrConfigEntity(
            id = 1L,
            text = "أستغفر الله",
            targetCount = 12000,
            targetCountText = "12000",
            totalCount = 3230L,
            isCustom = false,
            sortOrder = 0
        )
        val subhanCfg = DhikrConfigEntity(
            id = 2L,
            text = "سبحان الله",
            targetCount = 15,
            targetCountText = "15",
            totalCount = 2L,
            isCustom = false,
            sortOrder = 1
        )
        val corruptedRow = WirdGoalEntity(
            id = 1L,
            dhikrText = "أستغفر الله",
            targetCountText = "12000",
            currentCountText = "4",
            status = WirdGoalStatus.ACTIVE.id
        )
        val repo = AwradFakeRepository(
            initial = StoredTasbihState(
                selectedDhikr = "أستغفر الله",
                selectedDhikrId = 1L,
                currentCount = BigInteger.valueOf(4L),
                targetCount = BigInteger.valueOf(12000L),
                totalLifetimeCount = BigInteger.valueOf(3232L),
                goodDeedsCount = BigInteger.valueOf(32300L),
                totalIstighfarAllGoals = BigInteger.valueOf(3230L),
                openSinsCounter = BigInteger.valueOf(-3230L),
                sinsCalculationMode = SinsCalculationMode.OPEN_DECREMENT,
                activeGoalId = 1L,
                awradDataRepairVersion = 0
            ),
            initialGoals = listOf(corruptedRow),
            initialConfigs = listOf(istighfarCfg, subhanCfg)
        )

        val vm = TasbihViewModel(repo, SilentAwradFeedback())
        runCurrent()

        assertEquals(BigInteger.valueOf(3230L), vm.uiState.value.currentCount)
        assertEquals(BigInteger.valueOf(12000L), vm.uiState.value.safeTarget)
        assertEquals(
            BigInteger.valueOf(2L),
            vm.uiState.value.goals.first { it.dhikrText == "سبحان الله" }.effectiveCurrentCountBig
        )

        // Start auto-play on أستغفر الله (2.0X = 500ms/tick -> 2 ticks = 3,232), then switch via selectDhikrConfig
        vm.setPlaybackSpeedMultiplier(2.0f)
        vm.startAutoPlay()
        runCurrent()
        advanceTimeBy(1000L)
        runCurrent()
        assertEquals(BigInteger.valueOf(3232L), vm.uiState.value.currentCount)

        vm.selectDhikrConfig(subhanCfg)
        runCurrent()
        assertFalse(vm.uiState.value.isAutoPlaying)
        assertEquals(2.0f, vm.uiState.value.playbackSpeedMultiplier, 0.001f)
        advanceTimeBy(2000L)
        runCurrent()
        // No leaked tick into سبحان الله
        assertEquals(BigInteger.valueOf(2L), vm.uiState.value.currentCount)
        assertEquals(
            BigInteger.valueOf(3232L),
            vm.uiState.value.goals.first { it.dhikrText == "أستغفر الله" }.effectiveCurrentCountBig
        )

        // External dhikr addition applies ONLY to active goal (سبحان الله) with its goalId
        val subhanGoalId = requireNotNull(vm.uiState.value.activeGoalId)
        assertTrue(vm.addExternalDhikrCount("3", operationId = "ext-subhan-3"))
        runCurrent()
        assertEquals(BigInteger.valueOf(5L), vm.uiState.value.currentCount)
        assertEquals(subhanGoalId, vm.uiState.value.externalDhikrLogs.first().goalId)
        assertEquals(
            BigInteger.valueOf(3232L),
            vm.uiState.value.goals.first { it.dhikrText == "أستغفر الله" }.effectiveCurrentCountBig
        )
        // 3,232 أستغفر الله + 2 سبحان الله + 3 external سبحان الله = 3,237 total dhikr -> 32,370 / -3,237
        assertEquals(BigInteger.valueOf(3232L), vm.uiState.value.totalIstighfarAllGoals)
        assertEquals(BigInteger.valueOf(3237L), vm.uiState.value.totalDhikrAllGoals)
        assertEquals(BigInteger.valueOf(32370L), vm.uiState.value.goodDeedsCount)
        assertEquals(BigInteger.valueOf(-3237L), vm.uiState.value.displayedSinsValue)
    }

    @Test
    fun upgradeFromEmptyAwradGoalsRestoresProvenCountsWithoutResurrectingArchivedHistory() = runTest {
        val istighfarCfg = DhikrConfigEntity(
            id = 1L,
            text = "أستغفر الله",
            targetCount = 12000,
            targetCountText = "12000",
            totalCount = 1200L,
            isCustom = false,
            sortOrder = 0
        )
        val subhanCfg = DhikrConfigEntity(
            id = 2L,
            text = "سبحان الله",
            targetCount = 15,
            targetCountText = "15",
            totalCount = 2L,
            isCustom = false,
            sortOrder = 1
        )
        // User previously archived 1,000 Istighfar, current active goal is legitimately 200.
        val historyJson = com.example.domain.GoalDeedsSummary.serializeList(
            listOf(
                com.example.domain.GoalDeedsSummary(
                    dhikrText = "أستغفر الله",
                    targetCountText = "1000",
                    istighfarCountText = "1000",
                    goodDeedsText = "10000",
                    sinsDecreasedText = "1000",
                    completedAtMillis = 1000L
                )
            )
        )
        val repo = AwradFakeRepository(
            initial = StoredTasbihState(
                selectedDhikr = "أستغفر الله",
                selectedDhikrId = 1L,
                currentCount = BigInteger.valueOf(200L),
                targetCount = BigInteger.valueOf(12000L),
                totalLifetimeCount = BigInteger.valueOf(1202L),
                goodDeedsCount = BigInteger.valueOf(12000L),
                totalIstighfarAllGoals = BigInteger.valueOf(1200L),
                currentGoalIstighfarCount = BigInteger.valueOf(200L),
                goalHistoryRaw = historyJson,
                awradDataRepairVersion = 0
            ),
            initialGoals = emptyList(),
            initialConfigs = listOf(istighfarCfg, subhanCfg)
        )

        val vm = TasbihViewModel(repo, SilentAwradFeedback())
        runCurrent()

        // Must preserve 200 (never resurrect archived 1,000!) and still create سبحان الله = 2 / 15
        // Universal good deeds include all existing dhikrs (1,200 + 2 = 1,202 -> 12,020 / -1,202)
        assertEquals(BigInteger.valueOf(200L), vm.uiState.value.currentCount)
        assertEquals(
            BigInteger.valueOf(2L),
            vm.uiState.value.goals.first { it.dhikrText == "سبحان الله" }.effectiveCurrentCountBig
        )
        assertEquals(BigInteger.valueOf(1202L), vm.uiState.value.totalDhikrAllGoals)
        assertEquals(BigInteger.valueOf(12020L), vm.uiState.value.goodDeedsCount)
        assertEquals(BigInteger.valueOf(-1202L), vm.uiState.value.displayedSinsValue)
    }

    @Test
    fun universalDhikrRewardsCountAllTypesAcrossSwitchingExternalAutoPlayAndRestart() = runTest {
        val repo = AwradFakeRepository(
            initial = StoredTasbihState(
                selectedDhikr = "أستغفر الله",
                currentCount = BigInteger.ZERO,
                targetCount = BigInteger.valueOf(500L),
                sinsCalculationMode = SinsCalculationMode.OPEN_DECREMENT
            )
        )
        val vm = TasbihViewModel(repo, SilentAwradFeedback())
        runCurrent()

        val istighfar = vm.uiState.value.dhikrItems.first { it.text == "أستغفر الله" }
        val subhan = vm.uiState.value.dhikrItems.first { it.text == "سبحان الله" }
        val hamd = vm.uiState.value.dhikrItems.first { it.text == "الحمد لله" }
        val takbir = vm.uiState.value.dhikrItems.first { it.text == "الله أكبر" }
        val tahlil = vm.uiState.value.dhikrItems.first { it.text == "لا إله إلا الله" }
        val salawat = vm.uiState.value.dhikrItems.first { it.text == "اللهم صل وسلم على نبينا محمد" }

        // 1) 100 استغفار -> 1,000 حسنة، -100 سيئات
        vm.selectDhikrConfig(istighfar)
        vm.selectTarget(500)
        repeat(100) { vm.incrementManual() }
        runCurrent()
        assertEquals(BigInteger.valueOf(100L), vm.uiState.value.totalDhikrAllGoals)
        assertEquals(BigInteger.valueOf(1000L), vm.uiState.value.goodDeedsCount)
        assertEquals(BigInteger.valueOf(-100L), vm.uiState.value.displayedSinsValue)
        assertEquals(BigInteger.valueOf(100L), vm.uiState.value.totalIstighfarAllGoals)
        assertEquals(1, vm.uiState.value.activeMeaningPopup?.number)
        vm.dismissMeaningPopup()

        // 2) +100 سبحان الله -> الإجمالي 200، الحسنات 2,000، السيئات -200 (دون إطلاق نافذة معاني الاستغفار)
        vm.selectDhikrConfig(subhan)
        vm.selectTarget(500)
        repeat(100) { vm.incrementManual() }
        runCurrent()
        assertEquals(BigInteger.valueOf(100L), vm.uiState.value.currentCount)
        assertEquals(BigInteger.valueOf(200L), vm.uiState.value.totalDhikrAllGoals)
        assertEquals(BigInteger.valueOf(2000L), vm.uiState.value.goodDeedsCount)
        assertEquals(BigInteger.valueOf(-200L), vm.uiState.value.displayedSinsValue)
        assertEquals(BigInteger.valueOf(100L), vm.uiState.value.totalIstighfarAllGoals)
        assertEquals(null, vm.uiState.value.activeMeaningPopup)

        // 3) +50 الحمد لله -> الإجمالي 250، الحسنات 2,500، السيئات -250
        vm.selectDhikrConfig(hamd)
        vm.selectTarget(500)
        repeat(50) { vm.incrementManual() }
        runCurrent()
        assertEquals(BigInteger.valueOf(50L), vm.uiState.value.currentCount)
        assertEquals(BigInteger.valueOf(250L), vm.uiState.value.totalDhikrAllGoals)
        assertEquals(BigInteger.valueOf(2500L), vm.uiState.value.goodDeedsCount)
        assertEquals(BigInteger.valueOf(-250L), vm.uiState.value.displayedSinsValue)

        // Opening sheets/dialogs & switching goals NEVER adds or resets totals
        vm.openSheet(ActiveSheet.GoodDeedsDetails)
        vm.openSheet(ActiveSheet.SinsDetails)
        vm.openSheet(ActiveSheet.ExternalDhikrHistory)
        vm.closeSheet()
        vm.selectDhikrConfig(istighfar)
        vm.selectDhikrConfig(subhan)
        vm.selectDhikrConfig(hamd)
        runCurrent()
        assertEquals(BigInteger.valueOf(250L), vm.uiState.value.totalDhikrAllGoals)
        assertEquals(BigInteger.valueOf(2500L), vm.uiState.value.goodDeedsCount)
        assertEquals(BigInteger.valueOf(-250L), vm.uiState.value.displayedSinsValue)

        // Deduplication: same operationId must NEVER count twice (direct & external)
        vm.incrementManual(operationId = "dup-direct-1")
        vm.incrementManual(operationId = "dup-direct-1")
        runCurrent()
        assertEquals(BigInteger.valueOf(251L), vm.uiState.value.totalDhikrAllGoals)
        assertTrue(vm.addExternalDhikrCount("9", operationId = "dup-ext-9"))
        assertFalse(vm.addExternalDhikrCount("9", operationId = "dup-ext-9"))
        runCurrent()
        assertEquals(BigInteger.valueOf(260L), vm.uiState.value.totalDhikrAllGoals)
        assertEquals(BigInteger.valueOf(2600L), vm.uiState.value.goodDeedsCount)
        assertEquals(BigInteger.valueOf(-260L), vm.uiState.value.displayedSinsValue)

        // All remaining dhikrs + custom dhikr + auto-play tick
        vm.selectDhikrConfig(takbir)
        vm.incrementManual()
        vm.selectDhikrConfig(tahlil)
        vm.incrementManual()
        vm.selectDhikrConfig(salawat)
        vm.incrementManual()
        assertTrue(vm.addCustomDhikr("سبحان الله العظيم وبحمده", "100"))
        runCurrent()
        vm.setPlaybackSpeedMultiplier(2.0f)
        vm.startAutoPlay()
        runCurrent()
        advanceTimeBy(1000L) // 2 auto-play ticks on custom dhikr
        runCurrent()
        vm.stopAutoPlay()
        assertEquals(BigInteger.valueOf(265L), vm.uiState.value.totalDhikrAllGoals)
        assertEquals(BigInteger.valueOf(2650L), vm.uiState.value.goodDeedsCount)
        assertEquals(BigInteger.valueOf(-265L), vm.uiState.value.displayedSinsValue)

        // Restart preserves exact universal totals & individual goal counters
        val restarted = TasbihViewModel(repo, SilentAwradFeedback())
        runCurrent()
        assertEquals(BigInteger.valueOf(265L), restarted.uiState.value.totalDhikrAllGoals)
        assertEquals(BigInteger.valueOf(2650L), restarted.uiState.value.goodDeedsCount)
        assertEquals(BigInteger.valueOf(-265L), restarted.uiState.value.displayedSinsValue)
        assertEquals(
            BigInteger.valueOf(100L),
            restarted.uiState.value.goals.first { it.dhikrText == "أستغفر الله" }.effectiveCurrentCountBig
        )
        assertEquals(
            BigInteger.valueOf(100L),
            restarted.uiState.value.goals.first { it.dhikrText == "سبحان الله" }.effectiveCurrentCountBig
        )

        // Defined balance mode decrements on ALL dhikr types and never drops below 0
        restarted.setSinsCalculationMode(SinsCalculationMode.DEFINED_BALANCE)
        assertTrue(restarted.setSymbolicSinsBalance("5"))
        runCurrent()
        restarted.selectDhikrConfig(subhan)
        repeat(3) { restarted.incrementManual() }
        runCurrent()
        assertEquals(BigInteger.valueOf(2L), restarted.uiState.value.displayedSinsValue)
        restarted.selectDhikrConfig(hamd)
        repeat(4) { restarted.incrementManual() }
        runCurrent()
        assertEquals(BigInteger.ZERO, restarted.uiState.value.displayedSinsValue)
        assertEquals(BigInteger.valueOf(272L), restarted.uiState.value.totalDhikrAllGoals)
        assertEquals(BigInteger.valueOf(2720L), restarted.uiState.value.goodDeedsCount)
    }

    @Test
    fun roomFileDatabasePreservesIndependentGoalsAcrossCloseAndReopen() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbFile = context.getDatabasePath("awrad_restart_test_${System.nanoTime()}.db")
        try {
            val db1 = Room.databaseBuilder(context, TasbihDatabase::class.java, dbFile.absolutePath)
                .allowMainThreadQueries()
                .build()
            val dao1 = db1.tasbihDao()
            val id1 = dao1.insertGoal(
                WirdGoalEntity(dhikrText = "أستغفر الله", targetCountText = "12000", currentCountText = "3231")
            )
            val id2 = dao1.insertGoal(
                WirdGoalEntity(dhikrText = "سبحان الله", targetCountText = "15", currentCountText = "5")
            )
            db1.close()

            val db2 = Room.databaseBuilder(context, TasbihDatabase::class.java, dbFile.absolutePath)
                .allowMainThreadQueries()
                .build()
            val dao2 = db2.tasbihDao()
            val g1 = dao2.getGoalById(id1)
            val g2 = dao2.getGoalById(id2)
            assertNotNull(g1)
            assertNotNull(g2)
            assertEquals("3231", g1!!.currentCountText)
            assertEquals("12000", g1.targetCountText)
            assertEquals("5", g2!!.currentCountText)
            assertEquals("15", g2.targetCountText)
            db2.close()
        } finally {
            dbFile.delete()
        }
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AwradGoalsUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val sampleGoals = listOf(
        WirdGoalEntity(
            id = 1L,
            dhikrText = "سبحان الله",
            targetCountText = "300",
            currentCountText = "100",
            description = "ورد الصباح",
            status = WirdGoalStatus.ACTIVE.id
        ),
        WirdGoalEntity(
            id = 2L,
            dhikrText = "أستغفر الله",
            targetCountText = "500",
            currentCountText = "200",
            status = WirdGoalStatus.ACTIVE.id
        )
    )

    private fun renderMain(
        activeSheet: ActiveSheet? = null,
        onOpenSheet: (ActiveSheet) -> Unit = {},
        onCreateGoal: (String, String, String, Boolean) -> Boolean = { _, _, _, _ -> true },
        onActivateGoal: (Long) -> Unit = {},
        onUpdateGoalTarget: (Long, String) -> Boolean = { _, _ -> true },
        onToggleGoalPaused: (Long) -> Unit = {},
        onDeleteGoal: (Long) -> Unit = {}
    ) {
        composeRule.setContent {
            WashHeartTheme(forceRtl = true) {
                MainTasbihScreen(
                    uiState = TasbihUiState(
                        isLoaded = true,
                        selectedDhikr = "سبحان الله",
                        currentCount = BigInteger.valueOf(100L),
                        targetCount = BigInteger.valueOf(300L),
                        goals = sampleGoals,
                        activeGoalId = 1L,
                        activeSheet = activeSheet
                    ),
                    isEffectsActive = false,
                    onIncrement = {},
                    onDecrement = {},
                    onToggleAutoPlay = {},
                    onCycleSpeed = {},
                    onSelectSpeed = {},
                    onSelectDhikrItem = {},
                    onAddCustomDhikr = { _, _ -> true },
                    onRequestEditDhikr = {},
                    onUpdateDhikrConfig = { _, _, _ -> true },
                    onRequestDeleteDhikr = {},
                    onConfirmDeleteDhikr = {},
                    onSelectTarget = {},
                    onApplyCustomTarget = { true },
                    onToggleVibration = {},
                    onToggleSound = {},
                    onToggleHeartbeat = {},
                    onToggleNightMode = {},
                    onToggleContinueAfterTarget = {},
                    onToggleDhikrVoice = {},
                    onToggleIstighfarChant = {},
                    onToggleVoicePrompt = {},
                    onChangeVolume = {},
                    onPickCustomAudio = {},
                    onClearCustomAudio = {},
                    onPreviewAudio = {},
                    onSelectStatsPeriod = {},
                    onExportBackup = {},
                    onImportBackup = {},
                    onRequestClearHistory = {},
                    onConfirmClearHistory = {},
                    onOpenSheet = onOpenSheet,
                    onCloseSheet = {},
                    onRequestReset = {},
                    onConfirmReset = {},
                    onStartNewWird = {},
                    onContinueAfterGoal = {},
                    onDismissCompletion = {},
                    onDeleteWirdSession = {},
                    onShareAchievement = {},
                    onCreateGoal = onCreateGoal,
                    onActivateGoal = onActivateGoal,
                    onUpdateGoalTarget = onUpdateGoalTarget,
                    onToggleGoalPaused = onToggleGoalPaused,
                    onDeleteGoal = onDeleteGoal
                )
            }
        }
        composeRule.waitForIdle()
    }

    @Test
    fun homeAwradButtonOpensManagerAndShowsBothGoals() {
        var opened: ActiveSheet? = null
        renderMain(activeSheet = null, onOpenSheet = { opened = it })
        composeRule.onNodeWithTag("open_awrad_button").assertIsDisplayed().performClick()
        assertEquals(ActiveSheet.AwradManager, opened)
    }

    @Test
    fun awradManagerSheetDisplaysGoalCardsAndQuickActivate() {
        var activatedId: Long? = null
        var opened: ActiveSheet? = null
        renderMain(
            activeSheet = ActiveSheet.AwradManager,
            onOpenSheet = { opened = it },
            onActivateGoal = { activatedId = it }
        )
        composeRule.onNodeWithTag("awrad_manager_sheet").assertIsDisplayed()
        composeRule.onNodeWithTag("awrad_goal_card_1").assertIsDisplayed()
        composeRule.onNodeWithTag("awrad_goal_card_2").assertIsDisplayed()
        composeRule.onNodeWithTag("awrad_goal_progress_1", useUnmergedTree = true).assertTextEquals("100 / 300")
        composeRule.onNodeWithTag("awrad_goal_progress_2", useUnmergedTree = true).assertTextEquals("200 / 500")
        composeRule.onNodeWithTag("awrad_quick_activate_2").performClick()
        assertEquals(2L, activatedId)
        composeRule.onNodeWithTag("open_create_goal_button").performClick()
        assertEquals(ActiveSheet.CreateGoal, opened)
    }

    @Test
    fun createGoalDialogCreatesGoalWithArabicIndicDigitsAndDefaultActivateOff() {
        var createdDhikr = ""
        var createdTarget = ""
        var createdActivate = true
        renderMain(
            activeSheet = ActiveSheet.CreateGoal,
            onCreateGoal = { d, t, _, act ->
                createdDhikr = d
                createdTarget = t
                createdActivate = act
                true
            }
        )
        composeRule.onNodeWithTag("create_goal_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("create_goal_preset_2").performClick() // الحمد لله
        val targetField = composeRule.onNodeWithTag("create_goal_target_input")
        targetField.performTextClearance()
        targetField.performTextInput("٧٠٠")
        composeRule.onNodeWithTag("confirm_create_goal_button").performClick()
        assertEquals("الحمد لله", createdDhikr)
        assertEquals("٧٠٠", createdTarget)
        assertFalse(createdActivate)
    }

    @Test
    fun goalDetailsDialogSupportsActivateEditTargetAndDelete() {
        var activatedId: Long? = null
        var updatedTarget = ""
        var deletedId: Long? = null
        renderMain(
            activeSheet = ActiveSheet.GoalDetails(2L),
            onActivateGoal = { activatedId = it },
            onUpdateGoalTarget = { _, raw -> updatedTarget = raw; true },
            onDeleteGoal = { deletedId = it }
        )
        composeRule.onNodeWithTag("goal_details_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("activate_goal_button").performClick()
        assertEquals(2L, activatedId)

        composeRule.onNodeWithTag("edit_goal_target_button").performClick()
        val input = composeRule.onNodeWithTag("edit_goal_target_input").performScrollTo()
        input.performTextClearance()
        input.performTextInput("800")
        composeRule.onNodeWithTag("save_goal_target_button").performScrollTo().performClick()
        assertEquals("800", updatedTarget)

        composeRule.onNodeWithTag("delete_goal_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("confirm_delete_goal_button").performClick()
        assertEquals(2L, deletedId)
    }

    @Test
    fun settingsSheetDisplaysSoundEffectsSectionAndRestoreDefaultsButton() {
        var restored = false
        composeRule.setContent {
            WashHeartTheme(forceRtl = true) {
                SettingsSheet(
                    playbackSpeed = PlaybackSpeed.SPEED_1X,
                    isVibrationEnabled = true,
                    isSoundEnabled = true,
                    tasbihSoundOption = TasbihSoundOption.WATER_DROP_DEFAULT,
                    isHeartbeatEnabled = true,
                    isNightModeEnabled = true,
                    heartScale = HeartAppearanceDefaults.DEFAULT_SCALE,
                    heartPosition = HeartPosition.CENTER,
                    continueAfterTarget = false,
                    isDhikrVoiceEnabled = false,
                    isIstighfarChantEnabled = false,
                    isVoicePromptEnabled = false,
                    audioVolume = 0.65f,
                    customAudioName = null,
                    ttsAvailable = true,
                    onSelectSpeed = {},
                    onToggleVibration = {},
                    onToggleSound = {},
                    onRestoreDefaultSound = { restored = true },
                    onToggleHeartbeat = {},
                    onToggleNightMode = {},
                    onChangeHeartScale = {},
                    onResetHeartScale = {},
                    onSelectHeartPosition = {},
                    onToggleContinueAfterTarget = {},
                    onToggleDhikrVoice = {},
                    onToggleIstighfarChant = {},
                    onToggleVoicePrompt = {},
                    onChangeVolume = {},
                    onPickCustomAudio = {},
                    onClearCustomAudio = {},
                    onPreviewAudio = {},
                    onRequestReset = {},
                    onDismiss = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("sound_effects_section_title").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("الأصوات والمؤثرات الصوتية").assertIsDisplayed()
        composeRule.onNodeWithTag("restore_default_sound_button").performScrollTo().assertIsDisplayed().performClick()
        assertTrue(restored)
    }
}
