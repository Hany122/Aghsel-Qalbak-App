package com.example

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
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
import com.example.domain.HeartAppearanceDefaults
import com.example.domain.HeartPosition
import com.example.domain.PlaybackSpeed
import com.example.domain.SinsCalculationMode
import com.example.domain.PlaybackSpeedConfig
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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.math.BigInteger

private class SpeedTestFakeRepository(
    initial: StoredTasbihState = StoredTasbihState()
) : TasbihRepository {
    val stored = MutableStateFlow(initial)
    private val sessions = MutableStateFlow<List<WirdSessionEntity>>(emptyList())
    private val customs = MutableStateFlow<List<CustomDhikrEntity>>(emptyList())
    private val configs = MutableStateFlow<List<DhikrConfigEntity>>(emptyList())
    private val logs = MutableStateFlow<List<DailyLogEntity>>(emptyList())
    private val externalLogs = MutableStateFlow<List<ExternalDhikrLogEntity>>(emptyList())
    var speedSaveCalls = 0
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
    }

    override suspend fun saveSelectedDhikr(dhikr: String, id: Long?) {
        stored.value = stored.value.copy(selectedDhikr = dhikr, selectedDhikrId = id)
    }

    override suspend fun savePlaybackSpeed(speed: PlaybackSpeed) {
        savePlaybackSpeedMultiplier(speed.multiplier.toFloat())
    }

    override suspend fun savePlaybackSpeedMultiplier(multiplier: Float) {
        speedSaveCalls++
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
            lastShownMeaningMilestone = lastShownMeaningMilestone.coerceAtLeast(0L),
            shownMeaningIdsRaw = shownMeaningIdsRaw
        )
    }

    override suspend fun recordCompletedWird(dhikrText: String, count: BigInteger, targetCount: BigInteger) {}
    override suspend fun incrementDhikrUsage(dhikrText: String, delta: Long) {}
    override suspend fun addCustomDhikr(text: String, defaultTarget: BigInteger): Long = 1L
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
    ): Result<Boolean> = Result.success(true)

    override suspend fun exportBackupJson(): String = "{}"
    override suspend fun importBackupJson(jsonString: String): Result<Int> = Result.success(0)
}

private class SilentSpeedFeedback : TasbihFeedbackPlayer {
    override val ttsAvailable: StateFlow<Boolean> = MutableStateFlow(false)
    override fun onTick(dhikrText: String, options: AudioPlaybackOptions, isAutoPlay: Boolean, count: Int) {}
    override fun onGoalReached(dhikrText: String, options: AudioPlaybackOptions) {}
    override fun speakPrompt(text: String, volume: Float, customAudioUri: String?) {}
    override fun stopAudio() {}
    override fun release() {}
}

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AutoPlaySpeedAndHomeUiTest {

    @get:Rule
    val composeRule = createComposeRule()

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
    fun playbackSpeedConfigNormalizesIntervalsLabelsAndStepsAccurately() {
        // Clamping and rounding.
        assertEquals(0.5f, PlaybackSpeedConfig.normalize(0.1f), 0.001f)
        assertEquals(3.0f, PlaybackSpeedConfig.normalize(5.0f), 0.001f)
        assertEquals(1.0f, PlaybackSpeedConfig.normalize(Float.NaN), 0.001f)
        assertEquals(1.0f, PlaybackSpeedConfig.normalize(Float.POSITIVE_INFINITY), 0.001f)
        assertEquals(1.2f, PlaybackSpeedConfig.normalize(1.24f), 0.001f)
        assertEquals(1.3f, PlaybackSpeedConfig.normalize(1.26f), 0.001f)

        // Exact formula: NewInterval = BaseInterval (1000ms) / SpeedMultiplier.
        assertEquals(2000L, PlaybackSpeedConfig.intervalMs(0.5f))
        assertEquals(1667L, PlaybackSpeedConfig.intervalMs(0.6f))
        assertEquals(1429L, PlaybackSpeedConfig.intervalMs(0.7f))
        assertEquals(1250L, PlaybackSpeedConfig.intervalMs(0.8f))
        assertEquals(1111L, PlaybackSpeedConfig.intervalMs(0.9f))
        assertEquals(1000L, PlaybackSpeedConfig.intervalMs(1.0f))
        assertEquals(909L, PlaybackSpeedConfig.intervalMs(1.1f))
        assertEquals(667L, PlaybackSpeedConfig.intervalMs(1.5f))
        assertEquals(500L, PlaybackSpeedConfig.intervalMs(2.0f))
        assertEquals(400L, PlaybackSpeedConfig.intervalMs(2.5f))
        assertEquals(333L, PlaybackSpeedConfig.intervalMs(3.0f))

        // Uppercase X labels.
        assertEquals("0.5X", PlaybackSpeedConfig.formatLabel(0.5f))
        assertEquals("0.7X", PlaybackSpeedConfig.formatLabel(0.7f))
        assertEquals("1.0X", PlaybackSpeedConfig.formatLabel(1.0f))
        assertEquals("1.5X", PlaybackSpeedConfig.formatLabel(1.5f))
        assertEquals("2.5X", PlaybackSpeedConfig.formatLabel(2.5f))
        assertEquals("3.0X", PlaybackSpeedConfig.formatLabel(3.0f))

        // Steps & cycling.
        assertEquals(0.5f, PlaybackSpeedConfig.stepDown(0.5f), 0.001f)
        assertEquals(0.9f, PlaybackSpeedConfig.stepDown(1.0f), 0.001f)
        assertEquals(1.1f, PlaybackSpeedConfig.stepUp(1.0f), 0.001f)
        assertEquals(3.0f, PlaybackSpeedConfig.stepUp(3.0f), 0.001f)
        assertEquals(1.5f, PlaybackSpeedConfig.nextCycle(1.0f), 0.001f)
        assertEquals(0.5f, PlaybackSpeedConfig.nextCycle(3.0f), 0.001f)
    }

    @Test
    fun liveSpeedChangesApplyImmediatelyWithoutDoubleTicksOrLostProgressAndPersist() = runTest {
        val repo = SpeedTestFakeRepository()
        val vm = TasbihViewModel(repo, SilentSpeedFeedback())
        runCurrent()

        // Default speed for new users is 1.0X.
        assertEquals(1.0f, vm.uiState.value.playbackSpeedMultiplier, 0.001f)

        vm.selectTarget(100)
        vm.startAutoPlay()
        runCurrent()

        // 1.0X: 1 tick per 1000ms.
        advanceTimeBy(1000L)
        runCurrent()
        assertEquals(BigInteger.valueOf(1L), vm.uiState.value.currentCount)

        // Live switch to 0.5X (2000ms interval) without stopping manually.
        vm.setPlaybackSpeedMultiplier(0.5f)
        runCurrent()
        assertTrue(vm.uiState.value.isAutoPlaying)
        assertEquals(0.5f, vm.uiState.value.playbackSpeedMultiplier, 0.001f)
        assertEquals(BigInteger.valueOf(1L), vm.uiState.value.currentCount)

        // At 1000ms there must be NO tick yet (old timer cancelled cleanly!).
        advanceTimeBy(1000L)
        runCurrent()
        assertEquals(BigInteger.valueOf(1L), vm.uiState.value.currentCount)
        // At 2000ms exactly 1 tick fires.
        advanceTimeBy(1000L)
        runCurrent()
        assertEquals(BigInteger.valueOf(2L), vm.uiState.value.currentCount)

        // Live switch to 0.7X (1429ms interval).
        vm.setPlaybackSpeedMultiplier(0.7f)
        runCurrent()
        advanceTimeBy(1428L)
        runCurrent()
        assertEquals(BigInteger.valueOf(2L), vm.uiState.value.currentCount)
        advanceTimeBy(1L)
        runCurrent()
        assertEquals(BigInteger.valueOf(3L), vm.uiState.value.currentCount)

        // Live switch to 1.5X (667ms interval) + micro-drag duplicate value must not reset timer/spam saves.
        val savesBefore = repo.speedSaveCalls
        vm.setPlaybackSpeedMultiplier(1.5f)
        vm.setPlaybackSpeedMultiplier(1.51f) // normalizes to 1.5f -> ignored!
        runCurrent()
        assertEquals(savesBefore + 1, repo.speedSaveCalls)
        advanceTimeBy(667L)
        runCurrent()
        assertEquals(BigInteger.valueOf(4L), vm.uiState.value.currentCount)

        // Live switch to 2.5X (400ms interval).
        vm.setPlaybackSpeedMultiplier(2.5f)
        runCurrent()
        advanceTimeBy(800L)
        runCurrent()
        assertEquals(BigInteger.valueOf(6L), vm.uiState.value.currentCount)

        // Live switch to 3.0X (333ms interval).
        vm.setPlaybackSpeedMultiplier(3.0f)
        runCurrent()
        advanceTimeBy(999L)
        runCurrent()
        assertEquals(BigInteger.valueOf(9L), vm.uiState.value.currentCount)

        // Rapid speed switches must leave ONLY the latest timer active (zero double ticks).
        vm.setPlaybackSpeedMultiplier(2.0f)
        vm.setPlaybackSpeedMultiplier(3.0f)
        vm.setPlaybackSpeedMultiplier(0.5f)
        runCurrent()
        advanceTimeBy(1999L)
        runCurrent()
        assertEquals(BigInteger.valueOf(9L), vm.uiState.value.currentCount)
        advanceTimeBy(1L)
        runCurrent()
        assertEquals(BigInteger.valueOf(10L), vm.uiState.value.currentCount)

        vm.stopAutoPlay()
        runCurrent()
        assertFalse(vm.uiState.value.isAutoPlaying)

        // Persistence across ViewModel recreation (app restart).
        vm.setPlaybackSpeedMultiplier(1.7f)
        runCurrent()
        val reopened = TasbihViewModel(repo, SilentSpeedFeedback())
        runCurrent()
        assertEquals(1.7f, reopened.uiState.value.playbackSpeedMultiplier, 0.001f)
        assertEquals(BigInteger.valueOf(10L), reopened.uiState.value.currentCount)
    }

    @Test
    fun homeScreenShowsClearSpeedReadoutAndShrunkAccessibleExternalButtons() {
        var openedSheet: ActiveSheet? = null
        var cycleCalls = 0
        composeRule.setContent {
            WashHeartTheme(forceRtl = true) {
                MainTasbihScreen(
                    uiState = TasbihUiState(
                        currentCount = BigInteger.valueOf(12L),
                        targetCount = BigInteger.valueOf(100L),
                        playbackSpeedMultiplier = 1.5f
                    ),
                    isEffectsActive = false,
                    onIncrement = {},
                    onDecrement = {},
                    onToggleAutoPlay = {},
                    onCycleSpeed = { cycleCalls++ },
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
                    onOpenSheet = { openedSheet = it },
                    onCloseSheet = {},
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

        // Home speed readout displays clear uppercase decimal speed.
        composeRule.onNodeWithTag("home_speed_value_label", useUnmergedTree = true)
            .assertIsDisplayed()
            .assertTextEquals("1.5X")
        composeRule.onNodeWithTag("speed_cycle_button").performClick()
        assertEquals(1, cycleCalls)

        // Both shrunk buttons stay visible, clickable, and preserve >= 48dp accessible touch height.
        val addNode = composeRule.onNodeWithTag("open_external_add_button").assertIsDisplayed()
        val historyNode = composeRule.onNodeWithTag("open_external_history_button").assertIsDisplayed()
        val addBounds = addNode.getUnclippedBoundsInRoot()
        val historyBounds = historyNode.getUnclippedBoundsInRoot()
        assertTrue(
            "Touch target height for add button must be >= 48dp, got ${addBounds.bottom - addBounds.top}",
            (addBounds.bottom - addBounds.top).value >= 47.5f
        )
        assertTrue(
            "Touch target height for history button must be >= 48dp, got ${historyBounds.bottom - historyBounds.top}",
            (historyBounds.bottom - historyBounds.top).value >= 47.5f
        )

        addNode.performClick()
        assertEquals(ActiveSheet.ExternalDhikrAdd, openedSheet)
        historyNode.performClick()
        assertEquals(ActiveSheet.ExternalDhikrHistory, openedSheet)
    }

    @Test
    fun settingsSheetSpeedSliderControlsPresetsStepButtonsAndResetWork() {
        val selectedValues = mutableListOf<Float>()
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
                    onSelectSpeed = {},
                    onSelectSpeedMultiplier = { selectedValues.add(it) },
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

        composeRule.onNodeWithText("سرعة التشغيل التلقائي").assertIsDisplayed()
        composeRule.onNodeWithTag("speed_value_label").assertIsDisplayed().assertTextEquals("1.0X")
        composeRule.onNodeWithTag("playback_speed_slider").assertIsDisplayed()
        // Each endpoint label appears twice: slider min/max readout and quick preset chip.
        composeRule.onAllNodesWithText("0.5X").assertCountEquals(2)
        composeRule.onAllNodesWithText("3.0X").assertCountEquals(2)
        composeRule.onNodeWithTag("speed_interval_desc").assertIsDisplayed()

        composeRule.onNodeWithTag("decrease_speed_button").performClick()
        assertEquals(0.9f, selectedValues.last(), 0.001f)

        composeRule.onNodeWithTag("increase_speed_button").performClick()
        assertEquals(1.1f, selectedValues.last(), 0.001f)

        composeRule.onNodeWithTag("reset_speed_button").performClick()
        assertEquals(1.0f, selectedValues.last(), 0.001f)

        // Verify all quick preset chips (0.5X, 0.7X, 0.8X, 1.0X, 1.5X, 2.0X, 2.5X, 3.0X).
        for (preset in PlaybackSpeedConfig.QUICK_PRESETS) {
            val label = PlaybackSpeedConfig.formatLabel(preset)
            composeRule.onNodeWithTag("speed_option_$label")
                .performScrollTo()
                .assertIsDisplayed()
                .performClick()
            assertEquals(preset, selectedValues.last(), 0.001f)
        }
    }
}
