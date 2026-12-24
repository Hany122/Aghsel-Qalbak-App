package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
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
import com.example.domain.IstighfarBatch01
import com.example.domain.IstighfarMeaningsLibrary
import com.example.domain.PlaybackSpeed
import com.example.domain.PlaybackSpeedConfig
import com.example.domain.SinsCalculationMode
import com.example.domain.TasbihNumberUtils
import com.example.domain.TasbihPresets
import com.example.domain.TasbihSoundOption
import com.example.domain.TasbihUiState
import com.example.ui.components.IstighfarMeaningPopupOverlay
import com.example.ui.components.IstighfarMeaningsLibrarySheet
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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.math.BigInteger

private class MeaningsTestFakeRepository(
    initial: StoredTasbihState = StoredTasbihState()
) : TasbihRepository {
    val stored = MutableStateFlow(initial)
    private val sessions = MutableStateFlow<List<WirdSessionEntity>>(emptyList())
    private val customs = MutableStateFlow<List<CustomDhikrEntity>>(emptyList())
    private val configs = MutableStateFlow<List<DhikrConfigEntity>>(emptyList())
    private val logs = MutableStateFlow<List<DailyLogEntity>>(emptyList())
    private val externalLogs = MutableStateFlow<List<ExternalDhikrLogEntity>>(emptyList())
    private var nextId = 1L
    var failExternalSave: Boolean = false
    var meaningsSaveCalls: Int = 0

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
        meaningsSaveCalls++
        stored.value = stored.value.copy(
            lastShownMeaningId = lastShownMeaningId,
            lastShownMeaningNumber = lastShownMeaningNumber.coerceAtLeast(0),
            lastShownMeaningMilestone = lastShownMeaningMilestone.coerceAtLeast(0L),
            shownMeaningIdsRaw = shownMeaningIdsRaw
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
                put("totalIstighfarAllGoalsText", s.totalIstighfarAllGoals.max(BigInteger.ZERO).toString())
                put("lastShownMeaningId", s.lastShownMeaningId ?: JSONObject.NULL)
                put("lastShownMeaningNumber", s.lastShownMeaningNumber.coerceAtLeast(0))
                put("lastShownMeaningMilestone", s.lastShownMeaningMilestone.coerceAtLeast(0L))
                put("shownMeaningIdsRaw", s.shownMeaningIdsRaw)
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
                totalIstighfarAllGoals = TasbihNumberUtils.parseNonNegativeBigInteger(s.optString("totalIstighfarAllGoalsText", "0")) ?: BigInteger.ZERO,
                lastShownMeaningId = if (s.isNull("lastShownMeaningId")) null else s.optString("lastShownMeaningId", "").takeIf { it.isNotBlank() },
                lastShownMeaningNumber = s.optInt("lastShownMeaningNumber", 0).coerceAtLeast(0),
                lastShownMeaningMilestone = s.optLong("lastShownMeaningMilestone", 0L).coerceAtLeast(0L),
                shownMeaningIdsRaw = s.optString("shownMeaningIdsRaw", "")
            )
            Result.success(1)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

private class SilentMeaningsFeedback : TasbihFeedbackPlayer {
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
class IstighfarMeaningsLogicTest {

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
    fun batch01HasExactly30UniqueSequentialVerbatimMeaningsAnd100Interval() {
        assertEquals(100L, IstighfarMeaningsLibrary.ISTIGHFAR_PER_MEANING)
        assertEquals(1, IstighfarMeaningsLibrary.registeredBatches.size)
        assertEquals("ISTIGHFAR_BATCH_01", IstighfarBatch01.BATCH_ID)
        assertEquals(1, IstighfarBatch01.BATCH_NUMBER)
        assertFalse(IstighfarMeaningsLibrary.hasDuplicatesInRawBatches())

        val meanings = IstighfarMeaningsLibrary.allMeanings
        assertEquals(30, meanings.size)
        assertEquals((1..30).toList(), meanings.map { it.number })
        assertEquals(30, meanings.map { it.id }.toSet().size)

        meanings.forEach { item ->
            assertEquals("ISTIGHFAR_BATCH_01", item.batchId)
            assertEquals(1, item.batchNumber)
            assertTrue("Title blank for #${item.number}", item.title.isNotBlank())
            assertTrue("Text blank for #${item.number}", item.text.isNotBlank())
            assertFalse("Reference blank for #${item.number}", item.reference.isNullOrBlank())
        }

        // Exact verbatim spot checks preserving Quranic diacritics, quotes, and newlines.
        val m1 = meanings.first { it.number == 1 }
        assertEquals("ISTIGHFAR_BATCH_01_001", m1.id)
        assertEquals("ما معنى الاستغفار؟", m1.title)
        assertEquals(
            "الاستغفار هو أن تسأل الله أن يغفر ذنبك، ويستر تقصيرك، ويتجاوز عن خطئك. فهو سؤال العبد ربَّه المغفرة والرحمة.",
            m1.text
        )
        assertEquals("سورة النساء، الآية 110.", m1.reference)

        val m30 = meanings.first { it.number == 30 }
        assertEquals("ISTIGHFAR_BATCH_01_030", m30.id)
        assertEquals("اجعل الاستغفار بداية جديدة", m30.title)
        assertEquals("معنى تربوي مستفاد من سورة التحريم، الآية 8.", m30.reference)
    }

    @Test
    fun mandatory100Interval_99Zero_100One_101None_199None_200Second_RestartNoRepeat_300Third() = runTest {
        val repo = MeaningsTestFakeRepository()
        val vm = TasbihViewModel(repo, SilentMeaningsFeedback())
        runCurrent()

        val istighfar = vm.uiState.value.dhikrItems.first { it.text == "أستغفر الله" }
        vm.selectDhikrConfig(istighfar)
        vm.selectTarget(1000)
        runCurrent()

        // 1) 99 Istighfars -> ZERO popups.
        repeat(99) { vm.incrementManual() }
        runCurrent()
        assertEquals(BigInteger.valueOf(99L), vm.uiState.value.totalIstighfarAllGoals)
        assertNull(vm.uiState.value.activeMeaningPopup)
        assertTrue(vm.uiState.value.shownMeaningIds.isEmpty())
        assertEquals(0L, vm.uiState.value.lastShownMeaningMilestone)

        // 2) 100th Istighfar -> FIRST meaning appears once.
        vm.incrementManual()
        runCurrent()
        assertEquals(BigInteger.valueOf(100L), vm.uiState.value.totalIstighfarAllGoals)
        assertEquals(1, vm.uiState.value.activeMeaningPopup?.number)
        assertEquals("ISTIGHFAR_BATCH_01_001", vm.uiState.value.lastShownMeaningId)
        assertEquals(1L, vm.uiState.value.lastShownMeaningMilestone)
        assertEquals(setOf("ISTIGHFAR_BATCH_01_001"), vm.uiState.value.shownMeaningIds)

        // Dismissing popup never mutates counts.
        vm.dismissMeaningPopup()
        runCurrent()
        assertNull(vm.uiState.value.activeMeaningPopup)
        assertEquals(BigInteger.valueOf(100L), vm.uiState.value.currentCount)
        assertEquals(BigInteger.valueOf(100L), vm.uiState.value.totalIstighfarAllGoals)

        // 3) 101st Istighfar -> NO new popup.
        vm.incrementManual()
        runCurrent()
        assertEquals(BigInteger.valueOf(101L), vm.uiState.value.totalIstighfarAllGoals)
        assertNull(vm.uiState.value.activeMeaningPopup)

        // 4) Advance through 199 -> NO new popup.
        repeat(98) { vm.incrementManual() }
        runCurrent()
        assertEquals(BigInteger.valueOf(199L), vm.uiState.value.totalIstighfarAllGoals)
        assertNull(vm.uiState.value.activeMeaningPopup)
        assertEquals(1, vm.uiState.value.shownMeaningIds.size)

        // 5) 200th Istighfar via auto-play at 1.0X -> SECOND meaning appears WITHOUT pausing auto-play.
        vm.startAutoPlay()
        runCurrent()
        advanceTimeBy(1_000L)
        runCurrent()
        assertEquals(BigInteger.valueOf(200L), vm.uiState.value.totalIstighfarAllGoals)
        assertTrue("Auto-play must NOT pause when meaning popup appears", vm.uiState.value.isAutoPlaying)
        assertEquals(2, vm.uiState.value.activeMeaningPopup?.number)
        assertEquals(2L, vm.uiState.value.lastShownMeaningMilestone)
        vm.stopAutoPlay()
        vm.dismissMeaningPopup()
        runCurrent()

        // 6) Restart app at 200 -> SECOND meaning MUST NOT repeat.
        val restartedAt200 = TasbihViewModel(repo, SilentMeaningsFeedback())
        runCurrent()
        assertEquals(BigInteger.valueOf(200L), restartedAt200.uiState.value.totalIstighfarAllGoals)
        assertNull(restartedAt200.uiState.value.activeMeaningPopup)
        assertEquals(2L, restartedAt200.uiState.value.lastShownMeaningMilestone)
        assertEquals(setOf("ISTIGHFAR_BATCH_01_001", "ISTIGHFAR_BATCH_01_002"), restartedAt200.uiState.value.shownMeaningIds)

        // 201..299 -> NO new popup.
        repeat(99) { restartedAt200.incrementManual() }
        runCurrent()
        assertEquals(BigInteger.valueOf(299L), restartedAt200.uiState.value.totalIstighfarAllGoals)
        assertNull(restartedAt200.uiState.value.activeMeaningPopup)

        // 7) 300th Istighfar -> THIRD meaning appears once.
        restartedAt200.incrementManual()
        runCurrent()
        assertEquals(BigInteger.valueOf(300L), restartedAt200.uiState.value.totalIstighfarAllGoals)
        assertEquals(3, restartedAt200.uiState.value.activeMeaningPopup?.number)
        assertEquals(3L, restartedAt200.uiState.value.lastShownMeaningMilestone)
        assertEquals(
            setOf("ISTIGHFAR_BATCH_01_001", "ISTIGHFAR_BATCH_01_002", "ISTIGHFAR_BATCH_01_003"),
            restartedAt200.uiState.value.shownMeaningIds
        )
    }

    @Test
    fun existingUserAt3022NeverGetsCatchUpSpamAndShowsNextMeaningOnlyAt3100() = runTest {
        val repo = MeaningsTestFakeRepository(
            StoredTasbihState(
                currentCount = BigInteger.valueOf(3022L),
                targetCount = BigInteger.valueOf(12000L),
                totalLifetimeCount = BigInteger.valueOf(3022L),
                goodDeedsCount = BigInteger.valueOf(30220L),
                totalIstighfarAllGoals = BigInteger.valueOf(3022L),
                openSinsCounter = BigInteger.valueOf(-3022L),
                shownMeaningIdsRaw = "" // Simulates existing user upgrading with zero shown meanings!
            )
        )
        val vm = TasbihViewModel(repo, SilentMeaningsFeedback())
        runCurrent()

        assertEquals(30L, vm.uiState.value.lastShownMeaningMilestone)
        assertNull(vm.uiState.value.activeMeaningPopup)

        // 3023, 3024, ..., 3099 -> ZERO popups!
        repeat(77) { vm.incrementManual() }
        runCurrent()
        assertEquals(BigInteger.valueOf(3099L), vm.uiState.value.totalIstighfarAllGoals)
        assertNull(vm.uiState.value.activeMeaningPopup)
        assertTrue(vm.uiState.value.shownMeaningIds.isEmpty())

        // 3100 -> ONE meaning appears, milestone advances to 31.
        vm.incrementManual()
        runCurrent()
        assertEquals(BigInteger.valueOf(3100L), vm.uiState.value.totalIstighfarAllGoals)
        assertEquals(1, vm.uiState.value.activeMeaningPopup?.number)
        assertEquals(31L, vm.uiState.value.lastShownMeaningMilestone)
        vm.dismissMeaningPopup()
        runCurrent()

        // 3101..3110 -> ZERO popups!
        repeat(10) { vm.incrementManual() }
        runCurrent()
        assertEquals(BigInteger.valueOf(3110L), vm.uiState.value.totalIstighfarAllGoals)
        assertNull(vm.uiState.value.activeMeaningPopup)
        assertEquals(1, vm.uiState.value.shownMeaningIds.size)
    }

    @Test
    fun externalAdditionsTriggerOnceOn100MilestoneAndDuplicatesOrFailuresNeverTrigger() = runTest {
        val repo = MeaningsTestFakeRepository()
        val vm = TasbihViewModel(repo, SilentMeaningsFeedback())
        runCurrent()

        val istighfar = vm.uiState.value.dhikrItems.first { it.text == "أستغفر الله" }
        vm.selectDhikrConfig(istighfar)
        vm.selectTarget(1000)

        // Failed external save must NOT show meaning or persist progress.
        repo.failExternalSave = true
        vm.addExternalDhikrCount("150", operationId = "op-fail-meaning")
        runCurrent()
        assertNull(vm.uiState.value.activeMeaningPopup)
        assertTrue(vm.uiState.value.shownMeaningIds.isEmpty())
        assertEquals(0, repo.meaningsSaveCalls)
        repo.failExternalSave = false

        // Confirmed external jump 0 -> 250 crosses 100-milestone -> shows ONE meaning (#1) and gates at milestone 2 (next at 300).
        assertTrue(vm.addExternalDhikrCount("250", operationId = "op-ext-250"))
        runCurrent()
        assertEquals(1, vm.uiState.value.activeMeaningPopup?.number)
        assertEquals(2L, vm.uiState.value.lastShownMeaningMilestone)
        assertEquals(setOf("ISTIGHFAR_BATCH_01_001"), vm.uiState.value.shownMeaningIds)

        // Duplicate operationId must NOT advance or mutate meanings.
        assertFalse(vm.addExternalDhikrCount("250", operationId = "op-ext-250"))
        runCurrent()
        assertEquals(1, vm.uiState.value.activeMeaningPopup?.number)

        vm.dismissMeaningPopup()
        // 251 -> 299 stays completely silent!
        repeat(49) { vm.incrementManual() }
        runCurrent()
        assertEquals(BigInteger.valueOf(299L), vm.uiState.value.totalIstighfarAllGoals)
        assertNull(vm.uiState.value.activeMeaningPopup)

        // 300 triggers #2!
        vm.incrementManual()
        runCurrent()
        assertEquals(2, vm.uiState.value.activeMeaningPopup?.number)
        assertEquals(3L, vm.uiState.value.lastShownMeaningMilestone)
    }

    @Test
    fun nonIstighfarDhikrTargetChangeResetLibraryBrowseNeverTriggerAndBackupRoundTripWorks() = runTest {
        val repo = MeaningsTestFakeRepository()
        val vm = TasbihViewModel(repo, SilentMeaningsFeedback())
        runCurrent()

        val subhanAllah = vm.uiState.value.dhikrItems.first { it.text == "سبحان الله" }
        vm.selectDhikrConfig(subhanAllah)
        vm.selectTarget(500)
        repeat(150) { vm.incrementManual() }
        runCurrent()
        assertNull(vm.uiState.value.activeMeaningPopup)
        assertTrue(vm.uiState.value.shownMeaningIds.isEmpty())
        assertEquals(BigInteger.ZERO, vm.uiState.value.totalIstighfarAllGoals)

        // Reach 100 Istighfar, dismiss, change target, reset, start new wird, browse library.
        val istighfar = vm.uiState.value.dhikrItems.first { it.text == "أستغفر الله" }
        vm.selectDhikrConfig(istighfar)
        vm.selectTarget(500)
        repeat(100) { vm.incrementManual() }
        runCurrent()
        assertEquals(1, vm.uiState.value.activeMeaningPopup?.number)
        vm.dismissMeaningPopup()

        vm.selectTarget(2000)
        vm.confirmResetCounter()
        vm.startNewWird()
        vm.openMeaningsLibrary()
        vm.closeSheet()
        runCurrent()

        assertEquals(BigInteger.ZERO, vm.uiState.value.currentCount)
        assertEquals(BigInteger.valueOf(100L), vm.uiState.value.totalIstighfarAllGoals)
        assertEquals(BigInteger.valueOf(250L), vm.uiState.value.totalDhikrAllGoals)
        assertEquals(BigInteger.valueOf(2500L), vm.uiState.value.goodDeedsCount)
        assertEquals(BigInteger.valueOf(-250L), vm.uiState.value.openSinsCounter)
        assertEquals(1L, vm.uiState.value.lastShownMeaningMilestone)
        assertEquals(setOf("ISTIGHFAR_BATCH_01_001"), vm.uiState.value.shownMeaningIds)

        // Backup JSON round-trip preserves meanings milestone & shown IDs.
        val backupJson = vm.buildBackupJson()
        val freshRepo = MeaningsTestFakeRepository()
        val freshVm = TasbihViewModel(freshRepo, SilentMeaningsFeedback())
        runCurrent()
        freshVm.restoreBackupJson(backupJson, "ok", "err")
        runCurrent()
        assertEquals("ISTIGHFAR_BATCH_01_001", freshVm.uiState.value.lastShownMeaningId)
        assertEquals(1, freshVm.uiState.value.lastShownMeaningNumber)
        assertEquals(1L, freshVm.uiState.value.lastShownMeaningMilestone)
        assertEquals(setOf("ISTIGHFAR_BATCH_01_001"), freshVm.uiState.value.shownMeaningIds)
    }

    @Test
    fun afterAll30MeaningsShownThresholdIsNullAndZeroRepeats() {
        val allIds = IstighfarMeaningsLibrary.allMeanings.map { it.id }.toSet()
        assertNull(
            IstighfarMeaningsLibrary.meaningOnMilestoneCrossed(
                previousTotalIstighfar = BigInteger.valueOf(3099L),
                newTotalIstighfar = BigInteger.valueOf(3100L),
                lastTriggeredMilestone = 30L,
                shownMeaningIds = allIds
            )
        )
        assertNull(
            IstighfarMeaningsLibrary.nextMeaningThreshold(
                shownMeaningIds = allIds,
                totalIstighfarAllGoals = BigInteger.valueOf(3100L)
            )
        )
        assertEquals(
            3100L,
            IstighfarMeaningsLibrary.nextMeaningThreshold(
                shownMeaningIds = emptySet(),
                totalIstighfarAllGoals = BigInteger.valueOf(3022L)
            )
        )
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class IstighfarMeaningsUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun meaningPopupDisplaysTitleBadgeTextReferenceAndHandlesDismissButtons() {
        var dismissCount = 0
        val sample = IstighfarMeaningsLibrary.allMeanings.first { it.number == 13 }

        composeRule.setContent {
            WashHeartTheme(forceRtl = true) {
                IstighfarMeaningPopupOverlay(
                    meaning = sample,
                    onDismiss = { dismissCount++ }
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("istighfar_meaning_popup").assertIsDisplayed()
        composeRule.onNodeWithText("من معاني الاستغفار").assertIsDisplayed()
        composeRule.onNodeWithTag("meaning_popup_badge", useUnmergedTree = true)
            .assertTextContains("13", substring = true)
            .assertTextContains("01", substring = true)
        composeRule.onNodeWithTag("meaning_popup_title", useUnmergedTree = true)
            .assertTextEquals(sample.title)
        composeRule.onNodeWithTag("meaning_popup_text", useUnmergedTree = true)
            .assertTextEquals(sample.text)
        composeRule.onNodeWithTag("meaning_popup_reference", useUnmergedTree = true)
            .assertTextContains(sample.reference!!, substring = true)

        composeRule.onNodeWithTag("meaning_popup_continue_button").performClick()
        assertEquals(1, dismissCount)

        composeRule.onNodeWithTag("meaning_popup_close_button").performClick()
        assertEquals(2, dismissCount)
    }

    @Test
    fun librarySheetListsAll30MeaningsOpensReaderAndNavigatesPrevNextAndBack() {
        val meanings = IstighfarMeaningsLibrary.allMeanings
        val shownIds = setOf("ISTIGHFAR_BATCH_01_001", "ISTIGHFAR_BATCH_01_002")

        composeRule.setContent {
            WashHeartTheme(forceRtl = true) {
                IstighfarMeaningsLibrarySheet(
                    meanings = meanings,
                    shownMeaningIds = shownIds,
                    totalIstighfarAllGoals = BigInteger.valueOf(240L),
                    onDismiss = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("meanings_library_sheet").assertIsDisplayed()
        composeRule.onNodeWithTag("meanings_progress_summary", useUnmergedTree = true)
            .assertTextContains("2", substring = true)
            .assertTextContains("30", substring = true)

        // Verify next meaning displays 300 milestone!
        composeRule.onNodeWithText("المعنى القادم عند 300 استغفار", substring = true).assertIsDisplayed()

        // Verify item #30 is reachable in the list and item #1 opens reader.
        composeRule.onNodeWithTag("meanings_library_list").performScrollToIndex(29)
        composeRule.onNodeWithTag("meaning_list_item_30").assertIsDisplayed()
        composeRule.onNodeWithTag("meanings_library_list").performScrollToIndex(0)
        composeRule.onNodeWithTag("meaning_list_item_1").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("meanings_reader_card").assertIsDisplayed()
        composeRule.onNodeWithTag("meanings_reader_title", useUnmergedTree = true)
            .assertTextEquals(meanings[0].title)
        composeRule.onNodeWithTag("meanings_reader_text", useUnmergedTree = true)
            .assertTextEquals(meanings[0].text)
        composeRule.onNodeWithTag("meanings_reader_reference", useUnmergedTree = true)
            .assertTextContains(meanings[0].reference!!, substring = true)
        composeRule.onNodeWithTag("meanings_prev_button").assertIsNotEnabled()
        composeRule.onNodeWithTag("meanings_next_button").assertIsEnabled()

        composeRule.onNodeWithTag("meanings_next_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("meanings_reader_title", useUnmergedTree = true)
            .assertTextEquals(meanings[1].title)
        composeRule.onNodeWithTag("meanings_prev_button").assertIsEnabled()

        composeRule.onNodeWithTag("meanings_prev_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("meanings_reader_title", useUnmergedTree = true)
            .assertTextEquals(meanings[0].title)

        composeRule.onNodeWithTag("meanings_back_to_list_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("meanings_library_list").assertIsDisplayed()
    }

    @Test
    fun homeScreenTopBarButtonOpensMeaningsLibraryAndPopupRendersOverHome() {
        var openedSheet: ActiveSheet? = null
        var dismissedPopup = false
        val activeMeaning = IstighfarMeaningsLibrary.allMeanings.first()

        composeRule.setContent {
            WashHeartTheme(forceRtl = true) {
                MainTasbihScreen(
                    uiState = TasbihUiState(
                        currentCount = BigInteger.valueOf(100L),
                        targetCount = BigInteger.valueOf(1000L),
                        totalIstighfarAllGoals = BigInteger.valueOf(100L),
                        activeMeaningPopup = activeMeaning,
                        shownMeaningIds = setOf(activeMeaning.id)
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
                    onOpenSheet = { openedSheet = it },
                    onCloseSheet = {},
                    onDismissMeaningPopup = { dismissedPopup = true },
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

        composeRule.onNodeWithTag("open_meanings_library_button").assertIsDisplayed().performClick()
        assertEquals(ActiveSheet.MeaningsLibrary, openedSheet)

        composeRule.onNodeWithTag("istighfar_meaning_popup").assertIsDisplayed()
        composeRule.onNodeWithTag("meaning_popup_continue_button").performClick()
        assertTrue(dismissedPopup)
    }

    @Test
    fun settingsSheetOpensMeaningsLibrary() {
        var libraryOpened = false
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
                    onOpenMeaningsLibrary = { libraryOpened = true },
                    onRequestReset = {},
                    onDismiss = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("settings_meanings_library_button")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        assertTrue(libraryOpened)
    }
}
