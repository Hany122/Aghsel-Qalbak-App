package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.audio.AudioPlaybackOptions
import com.example.audio.TasbihFeedbackPlayer
import com.example.data.local.CustomDhikrEntity
import com.example.data.local.DailyLogEntity
import com.example.data.local.DhikrConfigEntity
import com.example.data.local.ExternalDhikrLogEntity
import com.example.data.local.StoredTasbihState
import com.example.data.local.WirdSessionEntity
import com.example.data.repository.TasbihRepository
import com.example.domain.ActiveSheet
import com.example.domain.GoalDeedsSummary
import com.example.domain.GoodDeedsConfig
import com.example.domain.HeartAppearanceDefaults
import com.example.domain.HeartPosition
import com.example.domain.PlaybackSpeed
import com.example.domain.PlaybackSpeedConfig
import com.example.domain.SinsCalculationMode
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
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.math.BigInteger

private class DeedsTestFakeRepository(
    initial: StoredTasbihState = StoredTasbihState()
) : TasbihRepository {
    val stored = MutableStateFlow(initial)
    private val sessions = MutableStateFlow<List<WirdSessionEntity>>(emptyList())
    private val customs = MutableStateFlow<List<CustomDhikrEntity>>(emptyList())
    private val configs = MutableStateFlow<List<DhikrConfigEntity>>(emptyList())
    private val logs = MutableStateFlow<List<DailyLogEntity>>(emptyList())
    private val externalLogs = MutableStateFlow<List<ExternalDhikrLogEntity>>(emptyList())
    private var nextId = 1L

    override val storedState: Flow<StoredTasbihState> = stored.asStateFlow()
    override val completedWirds: Flow<List<WirdSessionEntity>> = sessions.asStateFlow()
    override val customAdhkar: Flow<List<CustomDhikrEntity>> = customs.asStateFlow()
    override val dhikrConfigs: Flow<List<DhikrConfigEntity>> = configs.asStateFlow()
    override val dailyLogs: Flow<List<DailyLogEntity>> = logs.asStateFlow()
    override val externalDhikrLogs: Flow<List<ExternalDhikrLogEntity>> = externalLogs.asStateFlow()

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
        stored.value = stored.value.copy(sinsCount = sinsCount.max(BigInteger.ZERO))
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

    var failExternalSave: Boolean = false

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
    }

    override suspend fun saveSelectedDhikr(dhikr: String, id: Long?) {
        stored.value = stored.value.copy(selectedDhikr = dhikr, selectedDhikrId = id)
    }

    override suspend fun savePlaybackSpeed(speed: PlaybackSpeed) {
        savePlaybackSpeedMultiplier(speed.multiplier.toFloat())
    }

    override suspend fun savePlaybackSpeedMultiplier(multiplier: Float) {
        val normalized = PlaybackSpeedConfig.normalize(multiplier)
        stored.value = stored.value.copy(
            playbackSpeed = PlaybackSpeed.fromMultiplier(normalized),
            playbackSpeedMultiplier = normalized
        )
    }

    override suspend fun saveContinueAfterTarget(enabled: Boolean) {}
    override suspend fun saveVibrationEnabled(enabled: Boolean) {}
    override suspend fun saveSoundEnabled(enabled: Boolean) {}
    override suspend fun saveTasbihSoundOption(option: TasbihSoundOption) {}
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
            shownMeaningIdsRaw = shownMeaningIdsRaw,
            lastShownMeaningMilestone = lastShownMeaningMilestone.coerceAtLeast(0L)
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
        if (failExternalSave) return Result.failure(IllegalStateException("Simulated save failure"))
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
            createdAtMillis = createdAtMillis
        )
        externalLogs.value = (listOf(entry) + externalLogs.value)
            .sortedWith(compareByDescending<ExternalDhikrLogEntity> { it.createdAtMillis }.thenByDescending { it.id })
        stored.value = stored.value.copy(
            currentCount = newCount,
            totalLifetimeCount = newLifetimeCount,
            healingSpotsRaw = healingSpotsRaw
        )
        return Result.success(true)
    }

    override suspend fun exportBackupJson(): String {
        val s = stored.value
        return JSONObject().apply {
            put("version", 1)
            put("state", JSONObject().apply {
                put("currentCountText", s.currentCount.toString())
                put("targetCountText", s.targetCount.toString())
                put("totalLifetimeCountText", s.totalLifetimeCount.toString())
                put("selectedDhikr", s.selectedDhikr)
                put("goodDeedsCountText", s.goodDeedsCount.max(BigInteger.ZERO).toString())
                put("sinsCalculationMode", s.sinsCalculationMode.id)
                put("definedSinsInitialBalanceText", s.definedSinsInitialBalance.max(BigInteger.ZERO).toString())
                put("sinsCountText", s.sinsCount.max(BigInteger.ZERO).toString())
                put("openSinsCounterText", s.openSinsCounter.toString())
                put("currentGoalIstighfarText", s.currentGoalIstighfarCount.max(BigInteger.ZERO).toString())
                put("totalIstighfarAllGoalsText", s.totalIstighfarAllGoals.max(BigInteger.ZERO).toString())
                put("directIstighfarAllGoalsText", s.directIstighfarAllGoals.max(BigInteger.ZERO).toString())
                put("externalIstighfarAllGoalsText", s.externalIstighfarAllGoals.max(BigInteger.ZERO).toString())
                put("currentGoalSinsDecreasedText", s.currentGoalSinsDecreased.max(BigInteger.ZERO).toString())
                put("totalSinsDecreasedAllGoalsText", s.totalSinsDecreasedAllGoals.max(BigInteger.ZERO).toString())
                put("goalHistoryRaw", s.goalHistoryRaw)
                put("lastShownMeaningId", s.lastShownMeaningId ?: JSONObject.NULL)
                put("lastShownMeaningNumber", s.lastShownMeaningNumber.coerceAtLeast(0))
                put("shownMeaningIdsRaw", s.shownMeaningIdsRaw)
                put("lastShownMeaningMilestone", s.lastShownMeaningMilestone.coerceAtLeast(0L))
            })
        }.toString()
    }

    override suspend fun importBackupJson(jsonString: String): Result<Int> {
        return try {
            val s = JSONObject(jsonString).getJSONObject("state")
            val goodDeeds = TasbihNumberUtils.parseNonNegativeBigInteger(s.optString("goodDeedsCountText", "0"))
                ?: BigInteger.ZERO
            val totalIstighfar = TasbihNumberUtils.parseNonNegativeBigInteger(s.optString("totalIstighfarAllGoalsText", ""))
                ?: goodDeeds.divide(BigInteger.TEN)
            val externalIstighfar = TasbihNumberUtils.parseNonNegativeBigInteger(s.optString("externalIstighfarAllGoalsText", ""))
                ?: BigInteger.ZERO
            val directIstighfar = TasbihNumberUtils.parseNonNegativeBigInteger(s.optString("directIstighfarAllGoalsText", ""))
                ?: totalIstighfar.subtract(externalIstighfar).max(BigInteger.ZERO)
            stored.value = stored.value.copy(
                currentCount = TasbihNumberUtils.parseNonNegativeBigInteger(s.optString("currentCountText", "0")) ?: BigInteger.ZERO,
                targetCount = TasbihNumberUtils.parsePositiveBigInteger(s.optString("targetCountText", "100")) ?: BigInteger.valueOf(100L),
                totalLifetimeCount = TasbihNumberUtils.parseNonNegativeBigInteger(s.optString("totalLifetimeCountText", "0")) ?: BigInteger.ZERO,
                selectedDhikr = s.optString("selectedDhikr", "أستغفر الله"),
                goodDeedsCount = goodDeeds,
                sinsCalculationMode = SinsCalculationMode.fromId(
                    s.optString("sinsCalculationMode", SinsCalculationMode.OPEN_DECREMENT.id)
                ),
                definedSinsInitialBalance = TasbihNumberUtils.parseNonNegativeBigInteger(
                    s.optString("definedSinsInitialBalanceText", "")
                ) ?: (TasbihNumberUtils.parseSignedBigInteger(s.optString("sinsCountText", "0")) ?: BigInteger.ZERO)
                    .max(BigInteger.ZERO),
                sinsCount = (TasbihNumberUtils.parseSignedBigInteger(s.optString("sinsCountText", "0")) ?: BigInteger.ZERO)
                    .max(BigInteger.ZERO),
                openSinsCounter = TasbihNumberUtils.parseSignedBigInteger(
                    s.optString("openSinsCounterText", "0")
                ) ?: BigInteger.ZERO,
                currentGoalIstighfarCount = TasbihNumberUtils.parseNonNegativeBigInteger(s.optString("currentGoalIstighfarText", ""))
                    ?: BigInteger.ZERO,
                totalIstighfarAllGoals = totalIstighfar,
                directIstighfarAllGoals = directIstighfar,
                externalIstighfarAllGoals = externalIstighfar,
                currentGoalSinsDecreased = TasbihNumberUtils.parseNonNegativeBigInteger(s.optString("currentGoalSinsDecreasedText", ""))
                    ?: BigInteger.ZERO,
                totalSinsDecreasedAllGoals = TasbihNumberUtils.parseNonNegativeBigInteger(s.optString("totalSinsDecreasedAllGoalsText", ""))
                    ?: BigInteger.ZERO,
                goalHistoryRaw = s.optString("goalHistoryRaw", ""),
                lastShownMeaningId = if (s.isNull("lastShownMeaningId")) null else s.optString("lastShownMeaningId", "").takeIf { it.isNotBlank() },
                lastShownMeaningNumber = s.optInt("lastShownMeaningNumber", 0).coerceAtLeast(0),
                shownMeaningIdsRaw = s.optString("shownMeaningIdsRaw", ""),
                lastShownMeaningMilestone = s.optLong("lastShownMeaningMilestone", 0L).coerceAtLeast(0L)
            )
            Result.success(1)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

private class SilentDeedsFeedback : TasbihFeedbackPlayer {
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
class GoodDeedsAndSinsLogicTest {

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
    fun istighfarTapsIncrementGoodDeedsBy10AndFloorSinsAtZero() = runTest {
        val repo = DeedsTestFakeRepository(
            StoredTasbihState(sinsCalculationMode = SinsCalculationMode.DEFINED_BALANCE)
        )
        val vm = TasbihViewModel(repo, SilentDeedsFeedback())
        runCurrent()

        val istighfar = vm.uiState.value.dhikrItems.first { it.text == "أستغفر الله" }
        vm.selectDhikrConfig(istighfar)
        runCurrent()

        assertEquals(BigInteger.ZERO, vm.uiState.value.goodDeedsCount)
        assertEquals(BigInteger.ZERO, vm.uiState.value.sinsCount)

        // When sins start at 0, Istighfar adds +10 good deeds and keeps sins floored at 0 (no decrease tick).
        vm.incrementManual()
        runCurrent()
        assertEquals(BigInteger.valueOf(10L), vm.uiState.value.goodDeedsCount)
        assertEquals(BigInteger.valueOf(10L), vm.uiState.value.currentGoalGoodDeeds)
        assertEquals(BigInteger.ONE, vm.uiState.value.currentGoalIstighfarCount)
        assertEquals(BigInteger.ONE, vm.uiState.value.totalIstighfarAllGoals)
        assertEquals(BigInteger.ZERO, vm.uiState.value.sinsCount)
        assertEquals(BigInteger.ZERO, vm.uiState.value.currentGoalSinsDecreased)
        assertEquals(BigInteger.ZERO, vm.uiState.value.totalSinsDecreasedAllGoals)
        assertEquals(1L, vm.uiState.value.goodDeedsTick)
        assertEquals(0L, vm.uiState.value.sinsTick)

        repeat(9) { vm.incrementManual() }
        runCurrent()
        assertEquals(BigInteger.valueOf(100L), vm.uiState.value.goodDeedsCount)
        assertEquals(BigInteger.valueOf(100L), vm.uiState.value.currentGoalGoodDeeds)
        assertEquals(BigInteger.TEN, vm.uiState.value.currentGoalIstighfarCount)
        assertEquals(BigInteger.TEN, vm.uiState.value.totalIstighfarAllGoals)
        assertEquals(BigInteger.ZERO, vm.uiState.value.sinsCount)
        assertEquals(10L, vm.uiState.value.goodDeedsTick)
        assertEquals(0L, vm.uiState.value.sinsTick)
    }

    @Test
    fun symbolicStartingSinsBalanceDecrementsPerIstighfarStopsAtZeroAndValidatesInput() = runTest {
        val repo = DeedsTestFakeRepository(
            StoredTasbihState(sinsCalculationMode = SinsCalculationMode.DEFINED_BALANCE)
        )
        val vm = TasbihViewModel(repo, SilentDeedsFeedback())
        runCurrent()

        // Invalid inputs rejected cleanly without mutating balance.
        assertFalse(vm.setSymbolicSinsBalance(""))
        assertFalse(vm.setSymbolicSinsBalance("   "))
        assertFalse(vm.setSymbolicSinsBalance("-5"))
        assertFalse(vm.setSymbolicSinsBalance("abc"))
        assertFalse(vm.setSymbolicSinsBalance("12.5"))
        assertEquals(BigInteger.ZERO, vm.uiState.value.sinsCount)

        // Arabic-Indic and grouped inputs accepted.
        assertTrue(vm.setSymbolicSinsBalance("١٬٠٠٠"))
        runCurrent()
        assertEquals(BigInteger.valueOf(1000L), vm.uiState.value.sinsCount)

        // Set balance to 3 and tap Istighfar 5 times -> stops at 0 with 3 actual decreases.
        assertTrue(vm.setSymbolicSinsBalance("3"))
        runCurrent()
        assertEquals(BigInteger.valueOf(3L), vm.uiState.value.sinsCount)

        val istighfar = vm.uiState.value.dhikrItems.first { it.text == "أستغفر الله" }
        vm.selectDhikrConfig(istighfar)
        runCurrent()

        vm.incrementManual()
        runCurrent()
        assertEquals(BigInteger.valueOf(10L), vm.uiState.value.goodDeedsCount)
        assertEquals(BigInteger.valueOf(2L), vm.uiState.value.sinsCount)
        assertEquals(BigInteger.ONE, vm.uiState.value.currentGoalSinsDecreased)
        assertEquals(BigInteger.ONE, vm.uiState.value.totalSinsDecreasedAllGoals)
        assertEquals(1L, vm.uiState.value.sinsTick)

        vm.incrementManual()
        vm.incrementManual()
        runCurrent()
        assertEquals(BigInteger.valueOf(30L), vm.uiState.value.goodDeedsCount)
        assertEquals(BigInteger.ZERO, vm.uiState.value.sinsCount)
        assertEquals(BigInteger.valueOf(3L), vm.uiState.value.currentGoalSinsDecreased)
        assertEquals(BigInteger.valueOf(3L), vm.uiState.value.totalSinsDecreasedAllGoals)
        assertEquals(3L, vm.uiState.value.sinsTick)

        // Extra taps at zero NEVER drop sins below 0 or increment decrease counters/tick.
        repeat(2) { vm.incrementManual() }
        runCurrent()
        assertEquals(BigInteger.valueOf(50L), vm.uiState.value.goodDeedsCount)
        assertEquals(BigInteger.ZERO, vm.uiState.value.sinsCount)
        assertEquals(BigInteger.valueOf(3L), vm.uiState.value.currentGoalSinsDecreased)
        assertEquals(BigInteger.valueOf(3L), vm.uiState.value.totalSinsDecreasedAllGoals)
        assertEquals(3L, vm.uiState.value.sinsTick)
        assertEquals(5L, vm.uiState.value.goodDeedsTick)
    }

    @Test
    fun nonIstighfarDhikrDoesNotChangeGoodDeedsOrSins() = runTest {
        val repo = DeedsTestFakeRepository(
            StoredTasbihState(
                sinsCalculationMode = SinsCalculationMode.DEFINED_BALANCE,
                goodDeedsCount = BigInteger.valueOf(40L),
                sinsCount = BigInteger.valueOf(12L),
                totalIstighfarAllGoals = BigInteger.valueOf(4L),
                totalDhikrAllGoals = BigInteger.valueOf(4L)
            )
        )
        val vm = TasbihViewModel(repo, SilentDeedsFeedback())
        runCurrent()

        val subhanAllah = vm.uiState.value.dhikrItems.first { it.text == "سبحان الله" }
        vm.selectDhikrConfig(subhanAllah)
        runCurrent()

        repeat(5) { vm.incrementManual() }
        runCurrent()

        // All dhikr types now reward +10 good deeds and -1 sins; Istighfar-only counter stays isolated at 4.
        assertEquals(BigInteger.valueOf(5L), vm.uiState.value.currentCount)
        assertEquals(BigInteger.valueOf(90L), vm.uiState.value.goodDeedsCount)
        assertEquals(BigInteger.valueOf(7L), vm.uiState.value.sinsCount)
        assertEquals(BigInteger.ZERO, vm.uiState.value.currentGoalIstighfarCount)
        assertEquals(BigInteger.valueOf(4L), vm.uiState.value.totalIstighfarAllGoals)
        assertEquals(BigInteger.valueOf(9L), vm.uiState.value.totalDhikrAllGoals)
        assertEquals(5L, vm.uiState.value.goodDeedsTick)
        assertEquals(5L, vm.uiState.value.sinsTick)
    }

    @Test
    fun autoPlayCountsIstighfarOncePerTickWithoutDoubleCountingEvenAcrossSpeedChanges() = runTest {
        val repo = DeedsTestFakeRepository(
            StoredTasbihState(
                sinsCalculationMode = SinsCalculationMode.DEFINED_BALANCE,
                sinsCount = BigInteger.valueOf(10L)
            )
        )
        val vm = TasbihViewModel(repo, SilentDeedsFeedback())
        runCurrent()

        val istighfar = vm.uiState.value.dhikrItems.first { it.text == "أستغفر الله" }
        vm.selectDhikrConfig(istighfar)
        vm.selectTarget(100)
        vm.startAutoPlay()
        runCurrent()

        // 1.0X -> 2 ticks in 2000ms
        advanceTimeBy(2000L)
        runCurrent()
        assertEquals(BigInteger.valueOf(2L), vm.uiState.value.currentCount)
        assertEquals(BigInteger.valueOf(20L), vm.uiState.value.goodDeedsCount)
        assertEquals(BigInteger.valueOf(8L), vm.uiState.value.sinsCount)
        assertEquals(BigInteger.valueOf(2L), vm.uiState.value.currentGoalIstighfarCount)
        assertEquals(BigInteger.valueOf(2L), vm.uiState.value.currentGoalSinsDecreased)

        // Live switch to 2.0X -> 3 ticks in 1500ms
        vm.setPlaybackSpeedMultiplier(2.0f)
        runCurrent()
        advanceTimeBy(1500L)
        runCurrent()
        assertEquals(BigInteger.valueOf(5L), vm.uiState.value.currentCount)
        assertEquals(BigInteger.valueOf(50L), vm.uiState.value.goodDeedsCount)
        assertEquals(BigInteger.valueOf(5L), vm.uiState.value.sinsCount)
        assertEquals(BigInteger.valueOf(5L), vm.uiState.value.totalIstighfarAllGoals)
        assertEquals(BigInteger.valueOf(5L), vm.uiState.value.totalSinsDecreasedAllGoals)
        assertEquals(5L, vm.uiState.value.goodDeedsTick)
        assertEquals(5L, vm.uiState.value.sinsTick)

        vm.stopAutoPlay()
        runCurrent()
    }

    @Test
    fun perGoalAndCumulativeStatsArchiveCleanlyAndStayIndependentOfTargetEdits() = runTest {
        val repo = DeedsTestFakeRepository(
            StoredTasbihState(
                sinsCalculationMode = SinsCalculationMode.DEFINED_BALANCE,
                sinsCount = BigInteger.valueOf(5L)
            )
        )
        val vm = TasbihViewModel(repo, SilentDeedsFeedback())
        runCurrent()

        val istighfar = vm.uiState.value.dhikrItems.first { it.text == "أستغفر الله" }
        vm.selectDhikrConfig(istighfar)
        vm.selectTarget(1000)

        // Goal 1: 200 Istighfar -> current goal 2000, cumulative 2000, sins balance 0, decreased 5.
        repeat(200) { vm.incrementManual() }
        runCurrent()
        assertEquals(BigInteger.valueOf(200L), vm.uiState.value.currentGoalIstighfarCount)
        assertEquals(BigInteger.valueOf(2000L), vm.uiState.value.currentGoalGoodDeeds)
        assertEquals(BigInteger.valueOf(2000L), vm.uiState.value.goodDeedsCount)
        assertEquals(BigInteger.valueOf(200L), vm.uiState.value.totalIstighfarAllGoals)
        assertEquals(BigInteger.ZERO, vm.uiState.value.sinsCount)
        assertEquals(BigInteger.valueOf(5L), vm.uiState.value.currentGoalSinsDecreased)
        assertEquals(BigInteger.valueOf(5L), vm.uiState.value.totalSinsDecreasedAllGoals)

        // Changing target 1000 -> 2000 must NOT reset, double, or recalculate stats.
        vm.selectTarget(2000)
        runCurrent()
        assertEquals(BigInteger.valueOf(200L), vm.uiState.value.currentCount)
        assertEquals(BigInteger.valueOf(2000L), vm.uiState.value.currentGoalGoodDeeds)
        assertEquals(BigInteger.valueOf(2000L), vm.uiState.value.goodDeedsCount)
        assertEquals(BigInteger.valueOf(200L), vm.uiState.value.totalIstighfarAllGoals)
        assertTrue(vm.uiState.value.goalHistory.isEmpty())

        // Start a new wird -> archives Goal 1 summary, resets per-goal counters, preserves cumulative.
        vm.startNewWird()
        runCurrent()
        assertEquals(BigInteger.ZERO, vm.uiState.value.currentCount)
        assertEquals(BigInteger.ZERO, vm.uiState.value.currentGoalIstighfarCount)
        assertEquals(BigInteger.ZERO, vm.uiState.value.currentGoalGoodDeeds)
        assertEquals(BigInteger.ZERO, vm.uiState.value.currentGoalSinsDecreased)
        assertEquals(BigInteger.valueOf(2000L), vm.uiState.value.goodDeedsCount)
        assertEquals(BigInteger.valueOf(200L), vm.uiState.value.totalIstighfarAllGoals)
        assertEquals(BigInteger.valueOf(5L), vm.uiState.value.totalSinsDecreasedAllGoals)
        assertEquals(1, vm.uiState.value.goalHistory.size)
        val firstArchive = vm.uiState.value.goalHistory.first()
        assertEquals(BigInteger.valueOf(2000L), firstArchive.targetCountBig)
        assertEquals(BigInteger.valueOf(200L), firstArchive.istighfarCountBig)
        assertEquals(BigInteger.valueOf(2000L), firstArchive.goodDeedsBig)
        assertEquals(BigInteger.valueOf(5L), firstArchive.sinsDecreasedBig)

        // Goal 2: target 500, add 50 Istighfar with sins balance = 2 -> balance 0, current decreases 2, total 7.
        vm.selectTarget(500)
        assertTrue(vm.setSymbolicSinsBalance("2"))
        runCurrent()
        repeat(50) { vm.incrementManual() }
        runCurrent()
        assertEquals(BigInteger.valueOf(50L), vm.uiState.value.currentGoalIstighfarCount)
        assertEquals(BigInteger.valueOf(500L), vm.uiState.value.currentGoalGoodDeeds)
        assertEquals(BigInteger.valueOf(2500L), vm.uiState.value.goodDeedsCount)
        assertEquals(BigInteger.valueOf(250L), vm.uiState.value.totalIstighfarAllGoals)
        assertEquals(BigInteger.ZERO, vm.uiState.value.sinsCount)
        assertEquals(BigInteger.valueOf(2L), vm.uiState.value.currentGoalSinsDecreased)
        assertEquals(BigInteger.valueOf(7L), vm.uiState.value.totalSinsDecreasedAllGoals)

        // Resetting counter also archives Goal 2 and preserves all cumulative totals.
        vm.confirmResetCounter()
        runCurrent()
        assertEquals(2, vm.uiState.value.goalHistory.size)
        assertEquals(BigInteger.valueOf(500L), vm.uiState.value.goalHistory.first().goodDeedsBig)
        assertEquals(BigInteger.valueOf(2L), vm.uiState.value.goalHistory.first().sinsDecreasedBig)
        assertEquals(BigInteger.ZERO, vm.uiState.value.currentGoalGoodDeeds)
        assertEquals(BigInteger.valueOf(2500L), vm.uiState.value.goodDeedsCount)
        assertEquals(BigInteger.valueOf(250L), vm.uiState.value.totalIstighfarAllGoals)
        assertEquals(BigInteger.valueOf(7L), vm.uiState.value.totalSinsDecreasedAllGoals)
    }

    @Test
    fun persistenceBackupRoundTripAndLegacyMigrationClampNegativeSinsToZero() = runTest {
        val repo = DeedsTestFakeRepository(
            StoredTasbihState(
                sinsCalculationMode = SinsCalculationMode.DEFINED_BALANCE,
                sinsCount = BigInteger.valueOf(-7L),
                goodDeedsCount = BigInteger.valueOf(150L),
                totalIstighfarAllGoals = BigInteger.valueOf(15L)
            )
        )
        val vm = TasbihViewModel(repo, SilentDeedsFeedback())
        runCurrent()

        // Legacy negative sins balance is safely clamped to 0 on restore.
        assertEquals(BigInteger.ZERO, vm.uiState.value.sinsCount)
        assertEquals(BigInteger.valueOf(150L), vm.uiState.value.goodDeedsCount)
        assertEquals(BigInteger.valueOf(15L), vm.uiState.value.totalIstighfarAllGoals)

        // Legacy backup JSON without totalIstighfarAllGoals and with negative sinsCount migrates cleanly.
        val legacyJson = JSONObject().apply {
            put("version", 1)
            put("state", JSONObject().apply {
                put("currentCountText", "20")
                put("targetCountText", "100")
                put("totalLifetimeCountText", "20")
                put("selectedDhikr", "أستغفر الله")
                put("goodDeedsCountText", "200")
                put("sinsCalculationMode", SinsCalculationMode.DEFINED_BALANCE.id)
                put("sinsCountText", "-12")
            })
        }.toString()
        vm.restoreBackupJson(legacyJson, "ok", "err")
        runCurrent()
        assertEquals(BigInteger.ZERO, vm.uiState.value.sinsCount)
        assertEquals(BigInteger.valueOf(200L), vm.uiState.value.goodDeedsCount)
        assertEquals(BigInteger.valueOf(20L), vm.uiState.value.totalIstighfarAllGoals)

        // Round-trip full backup including goal history and sins decrease stats.
        assertTrue(vm.setSymbolicSinsBalance("10"))
        runCurrent()
        repeat(4) { vm.incrementManual() }
        runCurrent()
        vm.confirmResetCounter()
        runCurrent()

        val exported = vm.buildBackupJson()
        val freshRepo = DeedsTestFakeRepository()
        val freshVm = TasbihViewModel(freshRepo, SilentDeedsFeedback())
        runCurrent()
        freshVm.restoreBackupJson(exported, "ok", "err")
        runCurrent()

        assertEquals(BigInteger.valueOf(240L), freshVm.uiState.value.goodDeedsCount)
        assertEquals(BigInteger.valueOf(24L), freshVm.uiState.value.totalIstighfarAllGoals)
        assertEquals(BigInteger.valueOf(6L), freshVm.uiState.value.sinsCount)
        assertEquals(BigInteger.valueOf(4L), freshVm.uiState.value.totalSinsDecreasedAllGoals)
        assertEquals(1, freshVm.uiState.value.goalHistory.size)
        assertEquals(BigInteger.valueOf(4L), freshVm.uiState.value.goalHistory.first().sinsDecreasedBig)
    }

    @Test
    fun mandatoryDirectPlusExternalIstighfarScenarioPersistsWithoutDoubleCounting() = runTest {
        val repo = DeedsTestFakeRepository(
            StoredTasbihState(
                sinsCalculationMode = SinsCalculationMode.DEFINED_BALANCE,
                sinsCount = BigInteger.valueOf(200L)
            )
        )
        val vm = TasbihViewModel(repo, SilentDeedsFeedback())
        runCurrent()

        val istighfar = vm.uiState.value.dhikrItems.first { it.text == "أستغفر الله" }
        vm.selectDhikrConfig(istighfar)
        vm.selectTarget(1000)
        runCurrent()

        // 1) 100 direct Istighfar taps.
        repeat(100) { vm.incrementManual() }
        runCurrent()
        assertEquals(BigInteger.valueOf(100L), vm.uiState.value.currentCount)
        assertEquals(BigInteger.valueOf(100L), vm.uiState.value.currentGoalIstighfarCount)
        assertEquals(BigInteger.valueOf(1000L), vm.uiState.value.currentGoalGoodDeeds)
        assertEquals(BigInteger.valueOf(1000L), vm.uiState.value.goodDeedsCount)
        assertEquals(BigInteger.valueOf(100L), vm.uiState.value.directIstighfarAllGoals)
        assertEquals(BigInteger.ZERO, vm.uiState.value.externalIstighfarAllGoals)
        assertEquals(BigInteger.valueOf(100L), vm.uiState.value.sinsCount)
        assertEquals(BigInteger.valueOf(100L), vm.uiState.value.currentGoalSinsDecreased)

        // 2) Add 50 external Istighfar.
        assertTrue(vm.addExternalDhikrCount("50", operationId = "op-ext-50", timestampMillis = 1_797_700_000_000L))
        runCurrent()
        assertEquals(BigInteger.valueOf(150L), vm.uiState.value.currentCount)
        assertEquals(BigInteger.valueOf(150L), vm.uiState.value.currentGoalIstighfarCount)
        assertEquals(BigInteger.valueOf(1500L), vm.uiState.value.currentGoalGoodDeeds)
        assertEquals(BigInteger.valueOf(1500L), vm.uiState.value.goodDeedsCount)
        assertEquals(BigInteger.valueOf(100L), vm.uiState.value.directIstighfarAllGoals)
        assertEquals(BigInteger.valueOf(50L), vm.uiState.value.externalIstighfarAllGoals)
        assertEquals(BigInteger.valueOf(50L), vm.uiState.value.sinsCount)
        assertEquals(BigInteger.valueOf(150L), vm.uiState.value.currentGoalSinsDecreased)

        // Duplicate operation ID must NEVER double-count.
        assertFalse(vm.addExternalDhikrCount("50", operationId = "op-ext-50", timestampMillis = 1_797_700_000_000L))
        runCurrent()
        assertEquals(BigInteger.valueOf(150L), vm.uiState.value.currentGoalIstighfarCount)
        assertEquals(BigInteger.valueOf(1500L), vm.uiState.value.goodDeedsCount)

        // 3) Add 25 more external Istighfar -> total 175 istighfar, 1,750 good deeds, 175 sins units decreased.
        assertTrue(vm.addExternalDhikrCount("25", operationId = "op-ext-25", timestampMillis = 1_797_800_000_000L))
        runCurrent()
        assertEquals(BigInteger.valueOf(175L), vm.uiState.value.currentCount)
        assertEquals(BigInteger.valueOf(175L), vm.uiState.value.currentGoalIstighfarCount)
        assertEquals(BigInteger.valueOf(1750L), vm.uiState.value.currentGoalGoodDeeds)
        assertEquals(BigInteger.valueOf(1750L), vm.uiState.value.goodDeedsCount)
        assertEquals(BigInteger.valueOf(175L), vm.uiState.value.totalIstighfarAllGoals)
        assertEquals(BigInteger.valueOf(100L), vm.uiState.value.directIstighfarAllGoals)
        assertEquals(BigInteger.valueOf(75L), vm.uiState.value.externalIstighfarAllGoals)
        assertEquals(BigInteger.valueOf(25L), vm.uiState.value.sinsCount)
        assertEquals(BigInteger.valueOf(175L), vm.uiState.value.currentGoalSinsDecreased)
        assertEquals(BigInteger.valueOf(175L), vm.uiState.value.totalSinsDecreasedAllGoals)
        assertEquals(2, vm.uiState.value.externalDhikrLogs.size)
        assertEquals(BigInteger.valueOf(75L), vm.uiState.value.externalTotalCount)

        // 4) Close and reopen app -> all numbers & logs stay exact with zero double counting.
        val reopened = TasbihViewModel(repo, SilentDeedsFeedback())
        runCurrent()
        assertEquals(BigInteger.valueOf(175L), reopened.uiState.value.currentCount)
        assertEquals(BigInteger.valueOf(175L), reopened.uiState.value.currentGoalIstighfarCount)
        assertEquals(BigInteger.valueOf(1750L), reopened.uiState.value.currentGoalGoodDeeds)
        assertEquals(BigInteger.valueOf(1750L), reopened.uiState.value.goodDeedsCount)
        assertEquals(BigInteger.valueOf(100L), reopened.uiState.value.directIstighfarAllGoals)
        assertEquals(BigInteger.valueOf(75L), reopened.uiState.value.externalIstighfarAllGoals)
        assertEquals(BigInteger.valueOf(25L), reopened.uiState.value.sinsCount)
        assertEquals(BigInteger.valueOf(175L), reopened.uiState.value.currentGoalSinsDecreased)
        assertEquals(BigInteger.valueOf(175L), reopened.uiState.value.totalSinsDecreasedAllGoals)
        assertEquals(listOf("op-ext-25", "op-ext-50"), reopened.uiState.value.externalDhikrLogs.map { it.operationId })

        // Opening external history must NOT mutate counters.
        reopened.openSheet(ActiveSheet.ExternalDhikrHistory)
        runCurrent()
        assertEquals(BigInteger.valueOf(175L), reopened.uiState.value.currentGoalIstighfarCount)
        assertEquals(BigInteger.valueOf(1750L), reopened.uiState.value.goodDeedsCount)

        // 5) Failed external save must NOT mutate deeds, sins, or source totals.
        repo.failExternalSave = true
        reopened.addExternalDhikrCount("30", operationId = "op-fail")
        runCurrent()
        assertEquals(BigInteger.valueOf(175L), reopened.uiState.value.currentGoalIstighfarCount)
        assertEquals(BigInteger.valueOf(1750L), reopened.uiState.value.goodDeedsCount)
        assertEquals(BigInteger.valueOf(25L), reopened.uiState.value.sinsCount)
        assertEquals(BigInteger.valueOf(75L), reopened.uiState.value.externalIstighfarAllGoals)
        repo.failExternalSave = false

        // 6) External addition larger than remaining sins (25) floors sins at 0 and records only 25 decreased units.
        assertTrue(reopened.addExternalDhikrCount("100", operationId = "op-ext-100", timestampMillis = 1_797_900_000_000L))
        runCurrent()
        assertEquals(BigInteger.valueOf(275L), reopened.uiState.value.currentGoalIstighfarCount)
        assertEquals(BigInteger.valueOf(2750L), reopened.uiState.value.goodDeedsCount)
        assertEquals(BigInteger.valueOf(175L), reopened.uiState.value.externalIstighfarAllGoals)
        assertEquals(BigInteger.ZERO, reopened.uiState.value.sinsCount)
        assertEquals(BigInteger.valueOf(200L), reopened.uiState.value.currentGoalSinsDecreased)
        assertEquals(BigInteger.valueOf(200L), reopened.uiState.value.totalSinsDecreasedAllGoals)

        // 7) Non-Istighfar external addition updates universal good deeds/totals while keeping Istighfar-only totals isolated.
        val subhanAllah = reopened.uiState.value.dhikrItems.first { it.text == "سبحان الله" }
        reopened.selectDhikrConfig(subhanAllah)
        runCurrent()
        assertTrue(reopened.addExternalDhikrCount("40", operationId = "op-ext-subhan"))
        runCurrent()
        assertEquals(BigInteger.ZERO, reopened.uiState.value.currentGoalIstighfarCount)
        assertEquals(BigInteger.valueOf(275L), reopened.uiState.value.totalIstighfarAllGoals)
        assertEquals(BigInteger.valueOf(315L), reopened.uiState.value.totalDhikrAllGoals)
        assertEquals(BigInteger.valueOf(3150L), reopened.uiState.value.goodDeedsCount)
        assertEquals(BigInteger.valueOf(175L), reopened.uiState.value.externalIstighfarAllGoals)
        assertEquals(BigInteger.valueOf(215L), reopened.uiState.value.externalDhikrAllGoals)
    }

    @Test
    fun autoPlayAndExternalAdditionCombinedNeverDoubleCount() = runTest {
        val repo = DeedsTestFakeRepository(
            StoredTasbihState(
                sinsCalculationMode = SinsCalculationMode.DEFINED_BALANCE,
                sinsCount = BigInteger.valueOf(100L)
            )
        )
        val vm = TasbihViewModel(repo, SilentDeedsFeedback())
        runCurrent()

        val istighfar = vm.uiState.value.dhikrItems.first { it.text == "أستغفر الله" }
        vm.selectDhikrConfig(istighfar)
        vm.selectTarget(1000)
        vm.startAutoPlay()
        runCurrent()

        advanceTimeBy(3000L) // 3 ticks at 1.0X
        runCurrent()
        assertTrue(vm.addExternalDhikrCount("20", operationId = "op-auto-ext"))
        runCurrent()
        advanceTimeBy(2000L) // 2 more ticks at 1.0X
        runCurrent()
        vm.stopAutoPlay()
        runCurrent()

        assertEquals(BigInteger.valueOf(25L), vm.uiState.value.currentCount)
        assertEquals(BigInteger.valueOf(25L), vm.uiState.value.currentGoalIstighfarCount)
        assertEquals(BigInteger.valueOf(250L), vm.uiState.value.goodDeedsCount)
        assertEquals(BigInteger.valueOf(5L), vm.uiState.value.directIstighfarAllGoals)
        assertEquals(BigInteger.valueOf(20L), vm.uiState.value.externalIstighfarAllGoals)
        assertEquals(BigInteger.valueOf(75L), vm.uiState.value.sinsCount)
        assertEquals(BigInteger.valueOf(25L), vm.uiState.value.totalSinsDecreasedAllGoals)
    }

    @Test
    fun mandatory100Manual50AutoPlay25ExternalScenarioAndDeduplication() = runTest {
        val repo = DeedsTestFakeRepository(
            StoredTasbihState(
                sinsCalculationMode = SinsCalculationMode.DEFINED_BALANCE,
                definedSinsInitialBalance = BigInteger.valueOf(300L),
                sinsCount = BigInteger.valueOf(300L)
            )
        )
        val vm = TasbihViewModel(repo, SilentDeedsFeedback())
        runCurrent()

        val istighfar = vm.uiState.value.dhikrItems.first { it.text == "أستغفر الله" }
        vm.selectDhikrConfig(istighfar)
        vm.selectTarget(1000)

        // 100 manual taps (including one duplicate operationId guard check).
        vm.incrementManual(operationId = "manual-dup-1")
        vm.incrementManual(operationId = "manual-dup-1") // must be ignored
        repeat(99) { vm.incrementManual() }
        runCurrent()
        assertEquals(BigInteger.valueOf(100L), vm.uiState.value.currentCount)
        assertEquals(BigInteger.valueOf(1000L), vm.uiState.value.goodDeedsCount)
        assertEquals(BigInteger.valueOf(200L), vm.uiState.value.sinsCount)

        // 50 auto-play ticks at 1.0X.
        vm.startAutoPlay()
        runCurrent()
        advanceTimeBy(50_000L)
        runCurrent()
        vm.stopAutoPlay()
        runCurrent()
        assertEquals(BigInteger.valueOf(150L), vm.uiState.value.currentCount)
        assertEquals(BigInteger.valueOf(1500L), vm.uiState.value.goodDeedsCount)
        assertEquals(BigInteger.valueOf(150L), vm.uiState.value.sinsCount)

        // 25 confirmed external additions.
        assertTrue(vm.addExternalDhikrCount("25", operationId = "ext-25"))
        runCurrent()
        assertFalse(vm.addExternalDhikrCount("25", operationId = "ext-25"))
        runCurrent()

        // Totals: 175 istighfar, 1,750 points, 125 sins remaining (300 - 175).
        assertEquals(BigInteger.valueOf(175L), vm.uiState.value.currentCount)
        assertEquals(BigInteger.valueOf(175L), vm.uiState.value.totalIstighfarAllGoals)
        assertEquals(BigInteger.valueOf(150L), vm.uiState.value.directIstighfarAllGoals)
        assertEquals(BigInteger.valueOf(25L), vm.uiState.value.externalIstighfarAllGoals)
        assertEquals(BigInteger.valueOf(1750L), vm.uiState.value.goodDeedsCount)
        assertEquals(BigInteger.valueOf(125L), vm.uiState.value.sinsCount)
        assertEquals(BigInteger.valueOf(125L), vm.uiState.value.displayedSinsValue)
        assertEquals(BigInteger.valueOf(175L), vm.uiState.value.totalSinsDecreasedAllGoals)

        // Opening external history multiple times never mutates counters.
        repeat(3) {
            vm.openSheet(ActiveSheet.ExternalDhikrHistory)
            vm.closeSheet()
            runCurrent()
        }
        assertEquals(BigInteger.valueOf(175L), vm.uiState.value.totalIstighfarAllGoals)
        assertEquals(BigInteger.valueOf(1750L), vm.uiState.value.goodDeedsCount)
        assertEquals(BigInteger.valueOf(125L), vm.uiState.value.sinsCount)
    }

    @Test
    fun definedBalance100With120IstighfarStopsAtZeroNotNegative20() = runTest {
        val repo = DeedsTestFakeRepository()
        val vm = TasbihViewModel(repo, SilentDeedsFeedback())
        runCurrent()

        vm.setSinsCalculationMode(SinsCalculationMode.DEFINED_BALANCE)
        assertTrue(vm.setSymbolicSinsBalance("100"))
        vm.selectTarget(1000)
        runCurrent()

        repeat(120) { vm.incrementManual() }
        runCurrent()

        assertEquals(BigInteger.valueOf(120L), vm.uiState.value.totalIstighfarAllGoals)
        assertEquals(BigInteger.valueOf(1200L), vm.uiState.value.goodDeedsCount)
        assertEquals(BigInteger.ZERO, vm.uiState.value.sinsCount)
        assertEquals(BigInteger.ZERO, vm.uiState.value.displayedSinsValue)
        assertEquals(BigInteger.valueOf(100L), vm.uiState.value.definedSinsInitialBalance)
        assertEquals(BigInteger.valueOf(100L), vm.uiState.value.totalSinsDecreasedAllGoals)
        assertEquals(BigInteger.ZERO, vm.uiState.value.openSinsCounter)
    }

    @Test
    fun openDecrementStartsAtZeroAndReachesNegative100After100Istighfar() = runTest {
        val repo = DeedsTestFakeRepository()
        val vm = TasbihViewModel(repo, SilentDeedsFeedback())
        runCurrent()

        vm.setSinsCalculationMode(SinsCalculationMode.OPEN_DECREMENT)
        vm.selectTarget(1000)
        runCurrent()

        assertEquals(BigInteger.ZERO, vm.uiState.value.openSinsCounter)
        assertEquals(BigInteger.ZERO, vm.uiState.value.displayedSinsValue)

        repeat(100) { vm.incrementManual() }
        runCurrent()

        assertEquals(BigInteger.valueOf(100L), vm.uiState.value.totalIstighfarAllGoals)
        assertEquals(BigInteger.valueOf(1000L), vm.uiState.value.goodDeedsCount)
        assertEquals(BigInteger.valueOf(-100L), vm.uiState.value.openSinsCounter)
        assertEquals(BigInteger.valueOf(-100L), vm.uiState.value.displayedSinsValue)
        assertEquals(BigInteger.valueOf(100L), vm.uiState.value.totalSinsDecreasedAllGoals)
        assertEquals(BigInteger.ZERO, vm.uiState.value.sinsCount)
    }

    @Test
    fun switchingModesPreservesIndependentValuesNeverRecountsAndPersistsAcrossRestart() = runTest {
        val repo = DeedsTestFakeRepository(
            StoredTasbihState(sinsCalculationMode = SinsCalculationMode.DEFINED_BALANCE)
        )
        val vm = TasbihViewModel(repo, SilentDeedsFeedback())
        runCurrent()

        vm.selectTarget(1000)
        // Start in Defined Balance mode with initial balance 100, do 30 istighfars -> 70 remaining.
        assertTrue(vm.setSymbolicSinsBalance("100"))
        repeat(30) { vm.incrementManual() }
        runCurrent()
        assertEquals(BigInteger.valueOf(70L), vm.uiState.value.sinsCount)
        assertEquals(BigInteger.valueOf(70L), vm.uiState.value.displayedSinsValue)
        assertEquals(BigInteger.ZERO, vm.uiState.value.openSinsCounter)
        assertEquals(BigInteger.valueOf(300L), vm.uiState.value.goodDeedsCount)

        // Switch to Open Decrement: unified single source of truth derives open counter = -totalIstighfar (-30), while defined stays 70!
        vm.setSinsCalculationMode(SinsCalculationMode.OPEN_DECREMENT)
        runCurrent()
        assertEquals(BigInteger.valueOf(-30L), vm.uiState.value.openSinsCounter)
        assertEquals(BigInteger.valueOf(-30L), vm.uiState.value.displayedSinsValue)
        assertEquals(BigInteger.valueOf(70L), vm.uiState.value.sinsCount)
        assertEquals(BigInteger.valueOf(300L), vm.uiState.value.goodDeedsCount)

        // Do 12 more istighfars (10 manual + 2 external) in Open Decrement -> open becomes -42, defined stays 70.
        repeat(10) { vm.incrementManual() }
        assertTrue(vm.addExternalDhikrCount("2", operationId = "open-ext-2"))
        runCurrent()
        assertEquals(BigInteger.valueOf(-42L), vm.uiState.value.openSinsCounter)
        assertEquals(BigInteger.valueOf(-42L), vm.uiState.value.displayedSinsValue)
        assertEquals(BigInteger.valueOf(70L), vm.uiState.value.sinsCount)
        assertEquals(BigInteger.valueOf(420L), vm.uiState.value.goodDeedsCount)

        // Change target: neither mode nor deeds change.
        vm.selectTarget(5000)
        runCurrent()
        assertEquals(BigInteger.valueOf(-42L), vm.uiState.value.openSinsCounter)
        assertEquals(BigInteger.valueOf(70L), vm.uiState.value.sinsCount)
        assertEquals(BigInteger.valueOf(420L), vm.uiState.value.goodDeedsCount)

        // Simulate app restart while in OPEN_DECREMENT mode.
        val restartedOpen = TasbihViewModel(repo, SilentDeedsFeedback())
        runCurrent()
        assertEquals(SinsCalculationMode.OPEN_DECREMENT, restartedOpen.uiState.value.sinsCalculationMode)
        assertEquals(BigInteger.valueOf(-42L), restartedOpen.uiState.value.openSinsCounter)
        assertEquals(BigInteger.valueOf(-42L), restartedOpen.uiState.value.displayedSinsValue)
        assertEquals(BigInteger.valueOf(70L), restartedOpen.uiState.value.sinsCount)
        assertEquals(BigInteger.valueOf(100L), restartedOpen.uiState.value.definedSinsInitialBalance)
        assertEquals(BigInteger.valueOf(420L), restartedOpen.uiState.value.goodDeedsCount)

        // Switch back to DEFINED_BALANCE: preserved 70 returns, open stays -42!
        restartedOpen.setSinsCalculationMode(SinsCalculationMode.DEFINED_BALANCE)
        runCurrent()
        assertEquals(BigInteger.valueOf(70L), restartedOpen.uiState.value.displayedSinsValue)
        assertEquals(BigInteger.valueOf(-42L), restartedOpen.uiState.value.openSinsCounter)

        // Backup round-trip preserves both modes & negative open counter.
        val exported = restartedOpen.buildBackupJson()
        val freshRepo = DeedsTestFakeRepository()
        val freshVm = TasbihViewModel(freshRepo, SilentDeedsFeedback())
        runCurrent()
        freshVm.restoreBackupJson(exported, "ok", "err")
        runCurrent()
        assertEquals(SinsCalculationMode.DEFINED_BALANCE, freshVm.uiState.value.sinsCalculationMode)
        assertEquals(BigInteger.valueOf(100L), freshVm.uiState.value.definedSinsInitialBalance)
        assertEquals(BigInteger.valueOf(70L), freshVm.uiState.value.sinsCount)
        assertEquals(BigInteger.valueOf(-42L), freshVm.uiState.value.openSinsCounter)

        // openSinsSettings() opens Settings sheet and bumps scroll trigger.
        val prevTrigger = freshVm.uiState.value.settingsScrollToSinsTrigger
        freshVm.openSinsSettings()
        runCurrent()
        assertEquals(ActiveSheet.Settings, freshVm.uiState.value.activeSheet)
        assertTrue(freshVm.uiState.value.settingsScrollToSinsTrigger > prevTrigger)
    }

    @Test
    fun defaultModeIsOpenDecrementOnFreshInstall() = runTest {
        assertEquals(SinsCalculationMode.OPEN_DECREMENT, SinsCalculationMode.fromId(null))
        assertEquals(SinsCalculationMode.OPEN_DECREMENT, SinsCalculationMode.fromId(""))
        assertEquals(SinsCalculationMode.OPEN_DECREMENT, SinsCalculationMode.fromId("unknown"))
        assertEquals(SinsCalculationMode.OPEN_DECREMENT, StoredTasbihState().sinsCalculationMode)
        assertEquals(SinsCalculationMode.OPEN_DECREMENT, TasbihUiState().sinsCalculationMode)

        val repo = DeedsTestFakeRepository()
        val vm = TasbihViewModel(repo, SilentDeedsFeedback())
        runCurrent()

        assertEquals(SinsCalculationMode.OPEN_DECREMENT, vm.uiState.value.sinsCalculationMode)
        assertEquals(BigInteger.ZERO, vm.uiState.value.goodDeedsCount)
        assertEquals(BigInteger.ZERO, vm.uiState.value.openSinsCounter)
        assertEquals(BigInteger.ZERO, vm.uiState.value.displayedSinsValue)

        vm.incrementManual()
        runCurrent()
        assertEquals(BigInteger.TEN, vm.uiState.value.goodDeedsCount)
        assertEquals(BigInteger.valueOf(-1L), vm.uiState.value.openSinsCounter)
        assertEquals(BigInteger.valueOf(-1L), vm.uiState.value.displayedSinsValue)

        // Switching to non-Istighfar tasbih updates universal good deeds & open sins while keeping Istighfar-only counter at 1.
        val subhanAllah = vm.uiState.value.dhikrItems.first { it.text == "سبحان الله" }
        vm.selectDhikrConfig(subhanAllah)
        repeat(5) { vm.incrementManual() }
        runCurrent()
        assertEquals(BigInteger.ONE, vm.uiState.value.totalIstighfarAllGoals)
        assertEquals(BigInteger.valueOf(6L), vm.uiState.value.totalDhikrAllGoals)
        assertEquals(BigInteger.valueOf(60L), vm.uiState.value.goodDeedsCount)
        assertEquals(BigInteger.valueOf(-6L), vm.uiState.value.openSinsCounter)
    }

    @Test
    fun existingUserWith3025IstighfarAndTarget12000ReconcilesAccurately() = runTest {
        val repo = DeedsTestFakeRepository(
            StoredTasbihState(
                selectedDhikr = "أستغفر الله",
                currentCount = BigInteger.valueOf(3025L),
                targetCount = BigInteger.valueOf(12000L),
                totalLifetimeCount = BigInteger.valueOf(3025L),
                goodDeedsCount = BigInteger.ZERO,
                totalIstighfarAllGoals = BigInteger.ZERO,
                openSinsCounter = BigInteger.ZERO,
                sinsCalculationMode = SinsCalculationMode.OPEN_DECREMENT
            )
        )
        val vm = TasbihViewModel(repo, SilentDeedsFeedback())
        runCurrent()

        // Must use actual recorded Istighfars (3,025), NEVER targetCount (12,000).
        assertEquals(BigInteger.valueOf(3025L), vm.uiState.value.totalIstighfarAllGoals)
        assertEquals(BigInteger.valueOf(30250L), vm.uiState.value.goodDeedsCount)
        assertEquals(BigInteger.valueOf(-3025L), vm.uiState.value.openSinsCounter)
        assertEquals(BigInteger.valueOf(-3025L), vm.uiState.value.displayedSinsValue)
        assertEquals(30L, vm.uiState.value.lastShownMeaningMilestone)

        // Next single Istighfar updates cleanly to 3,026 / 30,260 / -3,026 without meaning spam.
        vm.incrementManual()
        runCurrent()
        assertEquals(BigInteger.valueOf(3026L), vm.uiState.value.totalIstighfarAllGoals)
        assertEquals(BigInteger.valueOf(30260L), vm.uiState.value.goodDeedsCount)
        assertEquals(BigInteger.valueOf(-3026L), vm.uiState.value.openSinsCounter)
        assertEquals(BigInteger.valueOf(-3026L), vm.uiState.value.displayedSinsValue)
        assertEquals(null, vm.uiState.value.activeMeaningPopup)

        // Target change never mutates cumulative totals.
        vm.selectTarget(20000)
        runCurrent()
        assertEquals(BigInteger.valueOf(3026L), vm.uiState.value.totalIstighfarAllGoals)
        assertEquals(BigInteger.valueOf(30260L), vm.uiState.value.goodDeedsCount)
        assertEquals(BigInteger.valueOf(-3026L), vm.uiState.value.openSinsCounter)

        // Restart preserves exact reconciled totals without double counting.
        val restarted = TasbihViewModel(repo, SilentDeedsFeedback())
        runCurrent()
        assertEquals(BigInteger.valueOf(3026L), restarted.uiState.value.totalIstighfarAllGoals)
        assertEquals(BigInteger.valueOf(30260L), restarted.uiState.value.goodDeedsCount)
        assertEquals(BigInteger.valueOf(-3026L), restarted.uiState.value.openSinsCounter)
    }

    @Test
    fun staleSinsNegative76RepairsToNegative3087AndTracks3088And3100WithNonIstighfarIsolation() = runTest {
        val repo = DeedsTestFakeRepository(
            StoredTasbihState(
                selectedDhikr = "أستغفر الله",
                currentCount = BigInteger.valueOf(3087L),
                targetCount = BigInteger.valueOf(12000L),
                totalLifetimeCount = BigInteger.valueOf(3087L),
                goodDeedsCount = BigInteger.valueOf(30870L),
                totalIstighfarAllGoals = BigInteger.valueOf(3087L),
                openSinsCounter = BigInteger.valueOf(-76L),
                sinsCalculationMode = SinsCalculationMode.OPEN_DECREMENT
            )
        )
        val vm = TasbihViewModel(repo, SilentDeedsFeedback())
        runCurrent()

        // Stale -76 must be repaired strictly to -3,087 (NEVER -3,163 and good deeds never doubled).
        assertEquals(BigInteger.valueOf(3087L), vm.uiState.value.currentCount)
        assertEquals(BigInteger.valueOf(30870L), vm.uiState.value.goodDeedsCount)
        assertEquals(BigInteger.valueOf(-3087L), vm.uiState.value.openSinsCounter)
        assertEquals(BigInteger.valueOf(-3087L), vm.uiState.value.displayedSinsValue)

        // +1 -> 3,088 -> 30,880 / -3,088
        vm.incrementManual()
        runCurrent()
        assertEquals(BigInteger.valueOf(3088L), vm.uiState.value.currentCount)
        assertEquals(BigInteger.valueOf(30880L), vm.uiState.value.goodDeedsCount)
        assertEquals(BigInteger.valueOf(-3088L), vm.uiState.value.displayedSinsValue)

        // Switch to non-Istighfar goal (سبحان الله) -> universal rewards count +15; Istighfar-only stays 3,088.
        val subhan = vm.uiState.value.dhikrItems.first { it.text == "سبحان الله" }
        vm.selectDhikrConfig(subhan)
        repeat(15) { vm.incrementManual() }
        runCurrent()
        assertEquals(BigInteger.valueOf(3088L), vm.uiState.value.totalIstighfarAllGoals)
        assertEquals(BigInteger.valueOf(3103L), vm.uiState.value.totalDhikrAllGoals)
        assertEquals(BigInteger.valueOf(31030L), vm.uiState.value.goodDeedsCount)
        assertEquals(BigInteger.valueOf(-3103L), vm.uiState.value.displayedSinsValue)

        // Switch back to Istighfar and advance 12 more -> Istighfar 3,100, total dhikr 3,115 -> 31,150 / -3,115.
        val istighfar = vm.uiState.value.dhikrItems.first { it.text == "أستغفر الله" }
        vm.selectDhikrConfig(istighfar)
        repeat(12) { vm.incrementManual() }
        runCurrent()
        assertEquals(BigInteger.valueOf(3100L), vm.uiState.value.totalIstighfarAllGoals)
        assertEquals(BigInteger.valueOf(3115L), vm.uiState.value.totalDhikrAllGoals)
        assertEquals(BigInteger.valueOf(31150L), vm.uiState.value.goodDeedsCount)
        assertEquals(BigInteger.valueOf(-3115L), vm.uiState.value.openSinsCounter)
        assertEquals(BigInteger.valueOf(-3115L), vm.uiState.value.displayedSinsValue)
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class GoodDeedsAndSinsUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun renderHome(
        goodDeeds: BigInteger = BigInteger.valueOf(1100L),
        sins: BigInteger = BigInteger.valueOf(86L),
        sinsCalculationMode: SinsCalculationMode = SinsCalculationMode.DEFINED_BALANCE,
        openSinsCounter: BigInteger = BigInteger.ZERO,
        activeSheet: ActiveSheet? = null,
        currentGoalIstighfar: BigInteger = BigInteger.valueOf(110L),
        totalIstighfar: BigInteger = BigInteger.valueOf(110L),
        directIstighfar: BigInteger = BigInteger.valueOf(110L),
        externalIstighfar: BigInteger = BigInteger.ZERO,
        currentGoalSinsDecreased: BigInteger = BigInteger.valueOf(14L),
        totalSinsDecreased: BigInteger = BigInteger.valueOf(14L),
        goalHistory: List<GoalDeedsSummary> = emptyList(),
        onOpenSheet: (ActiveSheet) -> Unit = {},
        onOpenSinsSettings: () -> Unit = {},
        onCloseSheet: () -> Unit = {}
    ) {
        composeRule.setContent {
            WashHeartTheme(forceRtl = true) {
                MainTasbihScreen(
                    uiState = TasbihUiState(
                        currentCount = BigInteger.valueOf(1100L),
                        targetCount = BigInteger.valueOf(12000L),
                        goodDeedsCount = goodDeeds,
                        sinsCalculationMode = sinsCalculationMode,
                        sinsCount = sins,
                        openSinsCounter = openSinsCounter,
                        currentGoalIstighfarCount = currentGoalIstighfar,
                        totalIstighfarAllGoals = totalIstighfar,
                        directIstighfarAllGoals = directIstighfar,
                        externalIstighfarAllGoals = externalIstighfar,
                        currentGoalSinsDecreased = currentGoalSinsDecreased,
                        totalSinsDecreasedAllGoals = totalSinsDecreased,
                        goalHistory = goalHistory,
                        activeSheet = activeSheet
                    ),
                    isEffectsActive = false,
                    onIncrement = {},
                    onDecrement = {},
                    onToggleAutoPlay = {},
                    onCycleSpeed = {},
                    onSelectSpeed = {},
                    onSelectSpeedMultiplier = {},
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
                    onOpenSinsSettings = onOpenSinsSettings,
                    onCloseSheet = onCloseSheet,
                    onRequestReset = {},
                    onConfirmReset = {},
                    onStartNewWird = {},
                    onContinueAfterGoal = {},
                    onDismissCompletion = {},
                    onDeleteWirdSession = {},
                    onShareAchievement = {}
                )
            }
        }
        composeRule.waitForIdle()
    }

    private fun assertHeaderCapsulesAboveHeart(
        expectedScreenWidthDp: Float,
        checkTitleAbove: Boolean
    ) {
        val sinsBounds = composeRule.onNodeWithTag("sins_card").assertIsDisplayed().getUnclippedBoundsInRoot()
        val deedsBounds = composeRule.onNodeWithTag("good_deeds_card").assertIsDisplayed().getUnclippedBoundsInRoot()
        val heartBounds = composeRule.onNodeWithTag("heart_tasbih_area").assertIsDisplayed().getUnclippedBoundsInRoot()

        assertTrue("sins_card width must be positive: $sinsBounds", (sinsBounds.right - sinsBounds.left).value > 60f)
        assertTrue("good_deeds_card width must be positive: $deedsBounds", (deedsBounds.right - deedsBounds.left).value > 60f)
        assertTrue("sins_card must stay inside left edge: $sinsBounds", sinsBounds.left.value >= -0.5f)
        assertTrue(
            "good_deeds_card must stay inside right edge ($expectedScreenWidthDp): $deedsBounds",
            deedsBounds.right.value <= expectedScreenWidthDp + 1.0f
        )
        assertTrue(
            "Screen LEFT must be Sins ($sinsBounds) left of Good Deeds ($deedsBounds)",
            sinsBounds.right.value <= deedsBounds.left.value + 1.0f
        )
        assertTrue(
            "Sins capsule ($sinsBounds) must sit ABOVE Heart ($heartBounds)",
            sinsBounds.bottom.value <= heartBounds.top.value + 1.0f
        )
        assertTrue(
            "Good Deeds capsule ($deedsBounds) must sit ABOVE Heart ($heartBounds)",
            deedsBounds.bottom.value <= heartBounds.top.value + 1.0f
        )
        if (checkTitleAbove) {
            val titleBounds = composeRule.onNodeWithTag("app_main_title").assertIsDisplayed().getUnclippedBoundsInRoot()
            assertTrue(
                "Title ($titleBounds) must sit ABOVE Sins capsule ($sinsBounds)",
                titleBounds.bottom.value <= sinsBounds.top.value + 1.0f
            )
            assertTrue(
                "Title ($titleBounds) must sit ABOVE Good Deeds capsule ($deedsBounds)",
                titleBounds.bottom.value <= deedsBounds.top.value + 1.0f
            )
        }
    }

    @Test
    @Config(qualifiers = "w411dp-h915dp-xxhdpi")
    fun normalPhonePlacesCapsulesAboveFullWidthHeartWithConciseLabels() {
        var opened: ActiveSheet? = null
        renderHome(
            goodDeeds = BigInteger.valueOf(1100L),
            sins = BigInteger.valueOf(86L),
            onOpenSheet = { opened = it }
        )
        assertHeaderCapsulesAboveHeart(expectedScreenWidthDp = 411f, checkTitleAbove = true)

        val context = ApplicationProvider.getApplicationContext<Context>()
        composeRule.onNodeWithText(context.getString(R.string.label_good_deeds), useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.label_sins), useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("good_deeds_value", useUnmergedTree = true)
            .assertIsDisplayed()
            .assertTextEquals("1,100")
        composeRule.onNodeWithTag("sins_value", useUnmergedTree = true)
            .assertIsDisplayed()
            .assertTextEquals("86")

        val heartBounds = composeRule.onNodeWithTag("heart_tasbih_area").getUnclippedBoundsInRoot()
        assertTrue(
            "Heart hero should reclaim full width (>= 320dp on 411dp phone), got ${heartBounds.right - heartBounds.left}",
            (heartBounds.right - heartBounds.left).value >= 320f
        )

        composeRule.onNodeWithTag("good_deeds_card").performClick()
        assertEquals(ActiveSheet.GoodDeedsDetails, opened)

        composeRule.onNodeWithTag("sins_card").performClick()
        assertEquals(ActiveSheet.SinsDetails, opened)
    }

    @Test
    @Config(qualifiers = "w411dp-h915dp-xxhdpi")
    fun goodDeedsDetailsDialogShowsCurrentGoalCumulativeTotalAndHistory() {
        var dismissed = false
        val history = listOf(
            GoalDeedsSummary(
                dhikrText = "أستغفر الله",
                targetCountText = "1000",
                istighfarCountText = "200",
                goodDeedsText = "2000",
                sinsDecreasedText = "5",
                completedAtMillis = 1_797_700_000_000L
            )
        )
        renderHome(
            goodDeeds = BigInteger.valueOf(2500L),
            currentGoalIstighfar = BigInteger.valueOf(50L),
            totalIstighfar = BigInteger.valueOf(250L),
            directIstighfar = BigInteger.valueOf(175L),
            externalIstighfar = BigInteger.valueOf(75L),
            goalHistory = history,
            activeSheet = ActiveSheet.GoodDeedsDetails,
            onCloseSheet = { dismissed = true }
        )

        composeRule.onNodeWithTag("good_deeds_details_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("details_current_goal_good_deeds", useUnmergedTree = true).assertTextEquals("11,000")
        composeRule.onNodeWithTag("details_cumulative_good_deeds", useUnmergedTree = true).assertTextEquals("2,500")
        composeRule.onNodeWithTag("details_total_istighfar", useUnmergedTree = true).assertTextEquals("250")
        composeRule.onNodeWithTag("details_direct_istighfar", useUnmergedTree = true).assertTextEquals("175")
        composeRule.onNodeWithTag("details_external_istighfar", useUnmergedTree = true).assertTextEquals("75")
        composeRule.onNodeWithText("+2,000", useUnmergedTree = true).assertIsDisplayed()

        composeRule.onNodeWithTag("close_deeds_details_button").performClick()
        assertTrue(dismissed)
    }

    @Test
    @Config(qualifiers = "w411dp-h915dp-xxhdpi")
    fun sinsDetailsDialogShowsModeBalanceDecreasesHistoryAndNavigatesToSettings() {
        var dismissed = false
        var openedSinsSettings = false
        val history = listOf(
            GoalDeedsSummary(
                dhikrText = "أستغفر الله",
                targetCountText = "1000",
                istighfarCountText = "100",
                goodDeedsText = "1000",
                sinsDecreasedText = "3",
                completedAtMillis = 1_797_700_000_000L
            )
        )
        renderHome(
            sins = BigInteger.valueOf(86L),
            sinsCalculationMode = SinsCalculationMode.DEFINED_BALANCE,
            currentGoalSinsDecreased = BigInteger.valueOf(2L),
            totalSinsDecreased = BigInteger.valueOf(5L),
            goalHistory = history,
            activeSheet = ActiveSheet.SinsDetails,
            onOpenSinsSettings = { openedSinsSettings = true },
            onCloseSheet = { dismissed = true }
        )

        composeRule.onNodeWithTag("sins_details_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("details_sins_mode", useUnmergedTree = true).assertTextEquals("رصيد محدد")
        composeRule.onNodeWithTag("details_current_sins_balance", useUnmergedTree = true).assertTextEquals("86")
        composeRule.onNodeWithTag("details_current_goal_sins_decreases", useUnmergedTree = true).assertTextEquals("2")
        composeRule.onNodeWithTag("details_total_sins_decreases", useUnmergedTree = true).assertTextEquals("5")
        composeRule.onNodeWithText("-3", useUnmergedTree = true).assertIsDisplayed()

        composeRule.onNodeWithTag("change_sins_mode_button").performClick()
        assertTrue(openedSinsSettings)

        composeRule.onNodeWithTag("close_deeds_details_button").performClick()
        assertTrue(dismissed)
    }

    @Test
    @Config(qualifiers = "w411dp-h915dp-xxhdpi")
    fun openDecrementModeShowsNegativeValueOnHomeCapsuleAndDetailsDialog() {
        renderHome(
            sins = BigInteger.valueOf(70L),
            sinsCalculationMode = SinsCalculationMode.OPEN_DECREMENT,
            openSinsCounter = BigInteger.valueOf(-100L),
            totalIstighfar = BigInteger.valueOf(100L),
            currentGoalSinsDecreased = BigInteger.valueOf(100L),
            totalSinsDecreased = BigInteger.valueOf(100L),
            activeSheet = ActiveSheet.SinsDetails
        )

        composeRule.onNodeWithTag("sins_value", useUnmergedTree = true)
            .assertIsDisplayed()
            .assertTextEquals("-100")
        composeRule.onNodeWithTag("details_sins_mode", useUnmergedTree = true)
            .assertTextEquals("تناقص مفتوح (الافتراضي)")
        composeRule.onNodeWithTag("details_sins_mode_desc", useUnmergedTree = true)
            .assertTextContains("الوضع الافتراضي", substring = true)
        composeRule.onNodeWithTag("details_current_sins_balance", useUnmergedTree = true).assertTextEquals("-100")
    }

    @Test
    @Config(qualifiers = "w320dp-h568dp-xxhdpi")
    fun smallPhoneRendersWithoutOverlapOrClipping() {
        renderHome()
        assertHeaderCapsulesAboveHeart(expectedScreenWidthDp = 320f, checkTitleAbove = true)
    }

    @Test
    @Config(qualifiers = "w448dp-h998dp-xxhdpi")
    fun largePhoneRendersWithoutOverlapOrClipping() {
        renderHome()
        assertHeaderCapsulesAboveHeart(expectedScreenWidthDp = 448f, checkTitleAbove = true)
    }

    @Test
    @Config(qualifiers = "w844dp-h390dp-xxhdpi")
    fun phoneLandscapeRendersWithoutOverlapOrClipping() {
        renderHome()
        assertHeaderCapsulesAboveHeart(expectedScreenWidthDp = 844f, checkTitleAbove = false)
    }

    @Test
    @Config(qualifiers = "w768dp-h1024dp-xxhdpi")
    fun tabletPortraitRendersWithoutOverlapOrClipping() {
        renderHome()
        assertHeaderCapsulesAboveHeart(expectedScreenWidthDp = 768f, checkTitleAbove = true)
    }

    @Test
    @Config(qualifiers = "w1280dp-h800dp-xxhdpi")
    fun tabletLandscapeRendersWithoutOverlapOrClipping() {
        renderHome()
        assertHeaderCapsulesAboveHeart(expectedScreenWidthDp = 1280f, checkTitleAbove = false)
    }

    @Test
    @Config(qualifiers = "w411dp-h915dp-xxhdpi")
    fun settingsSheetAllowsPresetsAndCustomSymbolicSinsBalance() {
        val appliedValues = mutableListOf<String>()
        composeRule.setContent {
            WashHeartTheme(forceRtl = true) {
                SettingsSheet(
                    playbackSpeed = PlaybackSpeed.SPEED_1X,
                    playbackSpeedMultiplier = 1.0f,
                    isVibrationEnabled = true,
                    isSoundEnabled = false,
                    isHeartbeatEnabled = true,
                    isNightModeEnabled = true,
                    heartScale = HeartAppearanceDefaults.DEFAULT_SCALE,
                    heartPosition = HeartPosition.CENTER,
                    continueAfterTarget = false,
                    isDhikrVoiceEnabled = false,
                    isIstighfarChantEnabled = false,
                    isVoicePromptEnabled = false,
                    audioVolume = 0.75f,
                    customAudioName = null,
                    ttsAvailable = true,
                    sinsCalculationMode = SinsCalculationMode.DEFINED_BALANCE,
                    sinsCount = BigInteger.valueOf(86L),
                    onSelectSpeed = {},
                    onSelectSpeedMultiplier = {},
                    onToggleVibration = {},
                    onToggleSound = {},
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
                    onSetSymbolicSinsBalance = { raw ->
                        appliedValues.add(raw)
                        TasbihNumberUtils.parseNonNegativeBigInteger(raw) != null
                    },
                    onRequestReset = {},
                    onDismiss = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("sins_settings_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("إعدادات السيئات").assertIsDisplayed()
        composeRule.onNodeWithTag("sins_mode_defined_balance_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("sins_mode_open_decrement_button").performScrollTo().assertIsDisplayed()

        for (preset in GoodDeedsConfig.SYMBOLIC_SINS_PRESETS) {
            composeRule.onNodeWithTag("sins_preset_$preset")
                .performScrollTo()
                .assertIsDisplayed()
                .performClick()
            assertEquals(preset.toString(), appliedValues.last())
        }

        val input = composeRule.onNodeWithTag("sins_balance_input").performScrollTo()
        input.performTextClearance()
        input.performTextInput("250")
        composeRule.onNodeWithTag("apply_sins_balance_button").performScrollTo().performClick()
        assertEquals("250", appliedValues.last())
    }

    @Test
    @Config(qualifiers = "w411dp-h915dp-xxhdpi")
    fun settingsSheetOpenDecrementHidesInitialBalanceInputAndShowsOpenValue() {
        var selectedMode: SinsCalculationMode? = null
        composeRule.setContent {
            WashHeartTheme(forceRtl = true) {
                SettingsSheet(
                    playbackSpeed = PlaybackSpeed.SPEED_1X,
                    playbackSpeedMultiplier = 1.0f,
                    isVibrationEnabled = true,
                    isSoundEnabled = false,
                    isHeartbeatEnabled = true,
                    isNightModeEnabled = true,
                    heartScale = HeartAppearanceDefaults.DEFAULT_SCALE,
                    heartPosition = HeartPosition.CENTER,
                    sinsCalculationMode = SinsCalculationMode.OPEN_DECREMENT,
                    definedSinsInitialBalance = BigInteger.valueOf(500L),
                    sinsCount = BigInteger.valueOf(420L),
                    openSinsCounter = BigInteger.valueOf(-45L),
                    continueAfterTarget = false,
                    isDhikrVoiceEnabled = false,
                    isIstighfarChantEnabled = false,
                    isVoicePromptEnabled = false,
                    audioVolume = 0.75f,
                    customAudioName = null,
                    ttsAvailable = true,
                    onSelectSpeed = {},
                    onSelectSpeedMultiplier = {},
                    onToggleVibration = {},
                    onToggleSound = {},
                    onToggleHeartbeat = {},
                    onToggleNightMode = {},
                    onChangeHeartScale = {},
                    onResetHeartScale = {},
                    onSelectHeartPosition = {},
                    onSetSinsCalculationMode = { selectedMode = it },
                    onSetSymbolicSinsBalance = { true },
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

        composeRule.onNodeWithTag("open_sins_mode_info_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("settings_open_sins_value", useUnmergedTree = true).assertTextEquals("-45")
        composeRule.onNodeWithTag("sins_balance_input").assertDoesNotExist()
        composeRule.onNodeWithTag("sins_mode_defined_balance_button").performScrollTo().performClick()
        assertEquals(SinsCalculationMode.DEFINED_BALANCE, selectedMode)
    }

    @Test
    @Config(qualifiers = "w411dp-h915dp-xxhdpi")
    fun settingsSheetDefaultsToOpenDecrementWithDefaultLabel() {
        composeRule.setContent {
            WashHeartTheme(forceRtl = true) {
                SettingsSheet(
                    playbackSpeed = PlaybackSpeed.SPEED_1X,
                    playbackSpeedMultiplier = 1.0f,
                    isVibrationEnabled = true,
                    isSoundEnabled = false,
                    isHeartbeatEnabled = true,
                    isNightModeEnabled = true,
                    heartScale = HeartAppearanceDefaults.DEFAULT_SCALE,
                    heartPosition = HeartPosition.CENTER,
                    continueAfterTarget = false,
                    isDhikrVoiceEnabled = false,
                    isIstighfarChantEnabled = false,
                    isVoicePromptEnabled = false,
                    audioVolume = 0.75f,
                    customAudioName = null,
                    ttsAvailable = true,
                    openSinsCounter = BigInteger.valueOf(-3025L),
                    onSelectSpeed = {},
                    onSelectSpeedMultiplier = {},
                    onToggleVibration = {},
                    onToggleSound = {},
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

        composeRule.onNodeWithTag("sins_mode_open_decrement_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("تناقص مفتوح (الافتراضي)", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("open_sins_mode_info_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("settings_open_sins_value", useUnmergedTree = true).assertTextEquals("-3,025")
        composeRule.onNodeWithTag("sins_balance_input").assertDoesNotExist()
    }
}
