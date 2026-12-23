package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import com.example.audio.AudioPlaybackOptions
import com.example.audio.TasbihFeedbackPlayer
import com.example.data.local.CustomDhikrEntity
import com.example.data.local.DailyLogEntity
import com.example.data.local.DhikrConfigEntity
import com.example.data.local.ExternalDhikrLogEntity
import com.example.data.local.StoredTasbihState
import com.example.data.local.WirdSessionEntity
import com.example.data.repository.TasbihRepository
import com.example.domain.GoodDeedsConfig
import com.example.domain.HeartAppearanceDefaults
import com.example.domain.HeartPosition
import com.example.domain.PlaybackSpeed
import com.example.domain.PlaybackSpeedConfig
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
            sinsCount = sinsCount
        )
    }

    override suspend fun saveSinsCount(sinsCount: BigInteger) {
        stored.value = stored.value.copy(sinsCount = sinsCount)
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
        stored.value = stored.value.copy(currentCount = BigInteger.ZERO, healingSpotsRaw = "")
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
        createdAtMillis: Long
    ): Result<Boolean> = Result.success(true)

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
                put("sinsCountText", s.sinsCount.toString())
            })
        }.toString()
    }

    override suspend fun importBackupJson(jsonString: String): Result<Int> {
        return try {
            val s = JSONObject(jsonString).getJSONObject("state")
            stored.value = stored.value.copy(
                currentCount = TasbihNumberUtils.parseNonNegativeBigInteger(s.optString("currentCountText", "0")) ?: BigInteger.ZERO,
                targetCount = TasbihNumberUtils.parsePositiveBigInteger(s.optString("targetCountText", "100")) ?: BigInteger.valueOf(100L),
                totalLifetimeCount = TasbihNumberUtils.parseNonNegativeBigInteger(s.optString("totalLifetimeCountText", "0")) ?: BigInteger.ZERO,
                selectedDhikr = s.optString("selectedDhikr", "أستغفر الله"),
                goodDeedsCount = TasbihNumberUtils.parseNonNegativeBigInteger(s.optString("goodDeedsCountText", "0")) ?: BigInteger.ZERO,
                sinsCount = TasbihNumberUtils.parseSignedBigInteger(s.optString("sinsCountText", "0")) ?: BigInteger.ZERO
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
    fun singleAndMultipleIstighfarTapsIncrementGoodDeedsBy10AndDecrementSinsBelowZero() = runTest {
        val repo = DeedsTestFakeRepository()
        val vm = TasbihViewModel(repo, SilentDeedsFeedback())
        runCurrent()

        val istighfar = vm.uiState.value.dhikrItems.first { it.text == "أستغفر الله" }
        vm.selectDhikrConfig(istighfar)
        runCurrent()

        assertEquals(BigInteger.ZERO, vm.uiState.value.goodDeedsCount)
        assertEquals(BigInteger.ZERO, vm.uiState.value.sinsCount)

        // Single tap: +10 good deeds, -1 sin (goes negative below 0) and both tick.
        vm.incrementManual()
        runCurrent()
        assertEquals(BigInteger.valueOf(10L), vm.uiState.value.goodDeedsCount)
        assertEquals(BigInteger.valueOf(-1L), vm.uiState.value.sinsCount)
        assertEquals(1L, vm.uiState.value.goodDeedsTick)
        assertEquals(1L, vm.uiState.value.sinsTick)

        // Tap 2 & 3 -> (+20, -2), (+30, -3)
        vm.incrementManual()
        runCurrent()
        assertEquals(BigInteger.valueOf(20L), vm.uiState.value.goodDeedsCount)
        assertEquals(BigInteger.valueOf(-2L), vm.uiState.value.sinsCount)
        vm.incrementManual()
        runCurrent()
        assertEquals(BigInteger.valueOf(30L), vm.uiState.value.goodDeedsCount)
        assertEquals(BigInteger.valueOf(-3L), vm.uiState.value.sinsCount)

        // Reach 10 total taps -> +100 good deeds, -10 sins
        repeat(7) { vm.incrementManual() }
        runCurrent()
        assertEquals(BigInteger.valueOf(100L), vm.uiState.value.goodDeedsCount)
        assertEquals(BigInteger.valueOf(-10L), vm.uiState.value.sinsCount)
        assertEquals(10L, vm.uiState.value.goodDeedsTick)
        assertEquals(10L, vm.uiState.value.sinsTick)
    }

    @Test
    fun symbolicStartingSinsBalanceDecrementsPerIstighfarStopsAtZeroAndValidatesInput() = runTest {
        val repo = DeedsTestFakeRepository()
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

        // Set symbolic starting sins balance to 3 and tap Istighfar 5 times.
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
        assertEquals(1L, vm.uiState.value.sinsTick)

        vm.incrementManual()
        runCurrent()
        assertEquals(BigInteger.valueOf(20L), vm.uiState.value.goodDeedsCount)
        assertEquals(BigInteger.ONE, vm.uiState.value.sinsCount)
        assertEquals(2L, vm.uiState.value.sinsTick)

        vm.incrementManual()
        runCurrent()
        assertEquals(BigInteger.valueOf(30L), vm.uiState.value.goodDeedsCount)
        assertEquals(BigInteger.ZERO, vm.uiState.value.sinsCount)
        assertEquals(3L, vm.uiState.value.sinsTick)

        // Further taps continue into negative values (-1, -2) and keep pulsing sinsTick.
        repeat(2) { vm.incrementManual() }
        runCurrent()
        assertEquals(BigInteger.valueOf(50L), vm.uiState.value.goodDeedsCount)
        assertEquals(BigInteger.valueOf(-2L), vm.uiState.value.sinsCount)
        assertEquals(5L, vm.uiState.value.sinsTick)
        assertEquals(5L, vm.uiState.value.goodDeedsTick)
    }

    @Test
    fun nonIstighfarDhikrDoesNotChangeGoodDeedsOrSins() = runTest {
        val repo = DeedsTestFakeRepository(
            StoredTasbihState(
                goodDeedsCount = BigInteger.valueOf(40L),
                sinsCount = BigInteger.valueOf(12L)
            )
        )
        val vm = TasbihViewModel(repo, SilentDeedsFeedback())
        runCurrent()

        val subhanAllah = vm.uiState.value.dhikrItems.first { it.text == "سبحان الله" }
        vm.selectDhikrConfig(subhanAllah)
        runCurrent()

        repeat(5) { vm.incrementManual() }
        runCurrent()

        assertEquals(BigInteger.valueOf(5L), vm.uiState.value.currentCount)
        assertEquals(BigInteger.valueOf(40L), vm.uiState.value.goodDeedsCount)
        assertEquals(BigInteger.valueOf(12L), vm.uiState.value.sinsCount)
        assertEquals(0L, vm.uiState.value.goodDeedsTick)
        assertEquals(0L, vm.uiState.value.sinsTick)
    }

    @Test
    fun autoPlayCountsIstighfarOncePerTickWithoutDoubleCountingEvenAcrossSpeedChanges() = runTest {
        val repo = DeedsTestFakeRepository(
            StoredTasbihState(sinsCount = BigInteger.valueOf(10L))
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

        // Live switch to 2.0X -> 3 ticks in 1500ms
        vm.setPlaybackSpeedMultiplier(2.0f)
        runCurrent()
        advanceTimeBy(1500L)
        runCurrent()
        assertEquals(BigInteger.valueOf(5L), vm.uiState.value.currentCount)
        assertEquals(BigInteger.valueOf(50L), vm.uiState.value.goodDeedsCount)
        assertEquals(BigInteger.valueOf(5L), vm.uiState.value.sinsCount)
        assertEquals(5L, vm.uiState.value.goodDeedsTick)
        assertEquals(5L, vm.uiState.value.sinsTick)

        vm.stopAutoPlay()
        runCurrent()
    }

    @Test
    fun persistenceBackupRoundTripAndIndependenceFromTargetOrResetWork() = runTest {
        val repo = DeedsTestFakeRepository(
            StoredTasbihState(sinsCount = BigInteger.valueOf(50L))
        )
        val vm = TasbihViewModel(repo, SilentDeedsFeedback())
        runCurrent()

        val istighfar = vm.uiState.value.dhikrItems.first { it.text == "أستغفر الله" }
        vm.selectDhikrConfig(istighfar)
        vm.selectTarget(3)
        repeat(3) { vm.incrementManual() }
        runCurrent()

        // Reaching target does NOT reset good deeds or sins.
        assertEquals(BigInteger.valueOf(30L), vm.uiState.value.goodDeedsCount)
        assertEquals(BigInteger.valueOf(47L), vm.uiState.value.sinsCount)

        // Start new wird -> current count resets, deeds/sins remain intact.
        vm.onCelebrationFinished()
        runCurrent()
        vm.startNewWird()
        runCurrent()
        assertEquals(BigInteger.ZERO, vm.uiState.value.currentCount)
        assertEquals(BigInteger.valueOf(30L), vm.uiState.value.goodDeedsCount)
        assertEquals(BigInteger.valueOf(47L), vm.uiState.value.sinsCount)

        // Change target & reset counter -> deeds/sins remain intact.
        vm.selectTarget(500)
        vm.incrementManual()
        runCurrent()
        vm.confirmResetCounter()
        runCurrent()
        assertEquals(BigInteger.ZERO, vm.uiState.value.currentCount)
        assertEquals(BigInteger.valueOf(40L), vm.uiState.value.goodDeedsCount)
        assertEquals(BigInteger.valueOf(46L), vm.uiState.value.sinsCount)

        // Simulate closing and reopening app -> persisted exact negative value restored!
        val reopened = TasbihViewModel(repo, SilentDeedsFeedback())
        runCurrent()
        assertEquals(BigInteger.valueOf(40L), reopened.uiState.value.goodDeedsCount)
        assertEquals(BigInteger.valueOf(46L), reopened.uiState.value.sinsCount)

        // Drive sins negative via Istighfar and verify persistence + backup JSON round-trip.
        assertTrue(reopened.setSymbolicSinsBalance("1"))
        runCurrent()
        repeat(5) { reopened.incrementManual() }
        runCurrent()
        assertEquals(BigInteger.valueOf(90L), reopened.uiState.value.goodDeedsCount)
        assertEquals(BigInteger.valueOf(-4L), reopened.uiState.value.sinsCount)

        val reopenedNegative = TasbihViewModel(repo, SilentDeedsFeedback())
        runCurrent()
        assertEquals(BigInteger.valueOf(-4L), reopenedNegative.uiState.value.sinsCount)

        val backupJson = reopenedNegative.buildBackupJson()
        assertTrue(reopenedNegative.setSymbolicSinsBalance("0"))
        runCurrent()
        assertEquals(BigInteger.ZERO, reopenedNegative.uiState.value.sinsCount)

        reopenedNegative.restoreBackupJson(backupJson, "ok", "err")
        runCurrent()
        assertEquals(BigInteger.valueOf(90L), reopenedNegative.uiState.value.goodDeedsCount)
        assertEquals(BigInteger.valueOf(-4L), reopenedNegative.uiState.value.sinsCount)

        // Verify signed parser handles Arabic-Indic negative and grouped numbers cleanly.
        assertEquals(BigInteger.valueOf(-1234L), TasbihNumberUtils.parseSignedBigInteger("-1,234"))
        assertEquals(BigInteger.valueOf(-1234L), TasbihNumberUtils.parseSignedBigInteger("−١٬٢٣٤"))
        assertEquals("-1,234", TasbihNumberUtils.formatWithGrouping(BigInteger.valueOf(-1234L)))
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
        sins: BigInteger = BigInteger.valueOf(86L)
    ) {
        composeRule.setContent {
            WashHeartTheme(forceRtl = true) {
                MainTasbihScreen(
                    uiState = TasbihUiState(
                        currentCount = BigInteger.valueOf(1100L),
                        targetCount = BigInteger.valueOf(12000L),
                        goodDeedsCount = goodDeeds,
                        sinsCount = sins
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
                    onOpenSheet = {},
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
    }

    private fun assertDeedsLayoutNonOverlapping(expectedScreenWidthDp: Float) {
        val sinsNode = composeRule.onNodeWithTag("sins_card").assertIsDisplayed()
        val heartNode = composeRule.onNodeWithTag("heart_tasbih_area").assertIsDisplayed()
        val deedsNode = composeRule.onNodeWithTag("good_deeds_card").assertIsDisplayed()

        val sinsBounds = sinsNode.getUnclippedBoundsInRoot()
        val heartBounds = heartNode.getUnclippedBoundsInRoot()
        val deedsBounds = deedsNode.getUnclippedBoundsInRoot()

        assertTrue("sins_card width must be positive", (sinsBounds.right - sinsBounds.left).value > 40f)
        assertTrue("good_deeds_card width must be positive", (deedsBounds.right - deedsBounds.left).value > 40f)
        assertTrue("sins_card must stay inside left edge: $sinsBounds", sinsBounds.left.value >= -0.5f)
        assertTrue(
            "good_deeds_card must stay inside right edge ($expectedScreenWidthDp): $deedsBounds",
            deedsBounds.right.value <= expectedScreenWidthDp + 1.0f
        )
        assertTrue(
            "Screen LEFT must be Sins ($sinsBounds) left of Heart ($heartBounds)",
            sinsBounds.right.value <= heartBounds.left.value + 1.0f
        )
        assertTrue(
            "Screen RIGHT must be Good Deeds ($deedsBounds) right of Heart ($heartBounds)",
            heartBounds.right.value <= deedsBounds.left.value + 1.0f
        )
    }

    @Test
    @Config(qualifiers = "w411dp-h915dp-xxhdpi")
    fun normalPhonePlacesSinsLeftHeartCenterGoodDeedsRightWithGroupedValues() {
        renderHome(goodDeeds = BigInteger.valueOf(1100L), sins = BigInteger.valueOf(-86L))
        assertDeedsLayoutNonOverlapping(411f)
        composeRule.onNodeWithText("حسنات رمزية", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithText("سيئات رمزية", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("good_deeds_value", useUnmergedTree = true)
            .assertIsDisplayed()
            .assertTextEquals("1,100")
        composeRule.onNodeWithTag("sins_value", useUnmergedTree = true)
            .assertIsDisplayed()
            .assertTextEquals("-86")
        val heartBounds = composeRule.onNodeWithTag("heart_tasbih_area").getUnclippedBoundsInRoot()
        assertTrue(
            "Heart hero should expand to >= 250dp on 411dp phone, got ${heartBounds.right - heartBounds.left}",
            (heartBounds.right - heartBounds.left).value >= 250f
        )
    }

    @Test
    @Config(qualifiers = "w320dp-h568dp-xxhdpi")
    fun smallPhoneRendersWithoutOverlapOrClipping() {
        renderHome()
        assertDeedsLayoutNonOverlapping(320f)
    }

    @Test
    @Config(qualifiers = "w448dp-h998dp-xxhdpi")
    fun largePhoneRendersWithoutOverlapOrClipping() {
        renderHome()
        assertDeedsLayoutNonOverlapping(448f)
    }

    @Test
    @Config(qualifiers = "w844dp-h390dp-xxhdpi")
    fun phoneLandscapeRendersWithoutOverlapOrClipping() {
        renderHome()
        assertDeedsLayoutNonOverlapping(844f)
    }

    @Test
    @Config(qualifiers = "w768dp-h1024dp-xxhdpi")
    fun tabletPortraitRendersWithoutOverlapOrClipping() {
        renderHome()
        assertDeedsLayoutNonOverlapping(768f)
    }

    @Test
    @Config(qualifiers = "w1280dp-h800dp-xxhdpi")
    fun tabletLandscapeRendersWithoutOverlapOrClipping() {
        renderHome()
        assertDeedsLayoutNonOverlapping(1280f)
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

        composeRule.onNodeWithTag("sins_settings_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("الرصيد الرمزي للسيئات").assertIsDisplayed()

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
}
