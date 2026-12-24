package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.audio.AudioPlaybackOptions
import com.example.audio.TasbihFeedbackPlayer
import com.example.data.local.StoredTasbihState
import com.example.data.local.TasbihDatabase
import com.example.data.local.TasbihPreferences
import com.example.data.local.effectiveAddedCountBig
import com.example.data.repository.DefaultTasbihRepository
import com.example.domain.ActiveSheet
import com.example.domain.CompletionPhase
import com.example.domain.HeartPosition
import com.example.domain.PlaybackSpeed
import com.example.domain.SinsCalculationMode
import com.example.domain.TasbihNumberUtils
import com.example.domain.TasbihSoundOption
import com.example.ui.components.ExternalDhikrFormatter
import com.example.ui.components.ExternalInputValidation
import com.example.viewmodel.TasbihViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.IOException
import java.math.BigInteger
import java.util.Calendar
import java.util.concurrent.Executor

private class FakeExternalPrefs(
    initial: StoredTasbihState = StoredTasbihState(),
    var failWrites: Boolean = false
) : TasbihPreferences {
    private val flow = MutableStateFlow(initial)
    override val stateFlow: Flow<StoredTasbihState> = flow.asStateFlow()

    override suspend fun updateCountAndLifetime(currentCount: BigInteger, totalLifetimeCount: BigInteger) {
        if (failWrites) throw IOException("simulated write failure")
        flow.value = flow.value.copy(currentCount = currentCount, totalLifetimeCount = totalLifetimeCount)
    }

    override suspend fun saveCountLifetimeAndSpots(
        currentCount: BigInteger,
        totalLifetimeCount: BigInteger,
        healingSpotsRaw: String
    ) {
        if (failWrites) throw IOException("simulated write failure")
        flow.value = flow.value.copy(
            currentCount = currentCount,
            totalLifetimeCount = totalLifetimeCount,
            healingSpotsRaw = healingSpotsRaw
        )
    }

    override suspend fun saveGoodDeedsAndSins(goodDeedsCount: BigInteger, sinsCount: BigInteger) {
        if (failWrites) throw IOException("simulated write failure")
        flow.value = flow.value.copy(
            goodDeedsCount = goodDeedsCount.max(BigInteger.ZERO),
            sinsCount = sinsCount.max(BigInteger.ZERO)
        )
    }

    override suspend fun saveSinsCount(sinsCount: BigInteger) {
        if (failWrites) throw IOException("simulated write failure")
        flow.value = flow.value.copy(
            sinsCount = sinsCount.max(BigInteger.ZERO)
        )
    }

    override suspend fun saveSinsCalculationMode(mode: SinsCalculationMode) {
        if (failWrites) throw IOException("simulated write failure")
        flow.value = flow.value.copy(sinsCalculationMode = mode)
    }

    override suspend fun saveDefinedSinsBalance(
        initialBalance: BigInteger,
        remainingBalance: BigInteger
    ) {
        if (failWrites) throw IOException("simulated write failure")
        flow.value = flow.value.copy(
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
        if (failWrites) throw IOException("simulated write failure")
        flow.value = flow.value.copy(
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
        if (failWrites) throw IOException("simulated write failure")
        flow.value = flow.value.copy(
            currentCount = BigInteger.ZERO,
            healingSpotsRaw = "",
            currentGoalIstighfarCount = BigInteger.ZERO,
            currentGoalSinsDecreased = BigInteger.ZERO,
            goalHistoryRaw = goalHistoryRaw
        )
    }

    override suspend fun saveTargetCount(targetCount: BigInteger) {
        flow.value = flow.value.copy(targetCount = targetCount)
    }
    override suspend fun saveSelectedDhikr(dhikr: String, id: Long?) {
        flow.value = flow.value.copy(selectedDhikr = dhikr, selectedDhikrId = id)
    }
    override suspend fun savePlaybackSpeed(speed: PlaybackSpeed) {}
    override suspend fun savePlaybackSpeedMultiplier(multiplier: Float) {}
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
        flow.value = flow.value.copy(healingSpotsRaw = raw)
    }
    override suspend fun resetCurrentCountOnly() {
        flow.value = flow.value.copy(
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
        if (failWrites) throw IOException("simulated write failure")
        flow.value = flow.value.copy(
            lastShownMeaningId = lastShownMeaningId,
            lastShownMeaningNumber = lastShownMeaningNumber.coerceAtLeast(0),
            lastShownMeaningMilestone = lastShownMeaningMilestone.coerceAtLeast(0L),
            shownMeaningIdsRaw = shownMeaningIdsRaw
        )
    }
    override suspend fun restoreSnapshot(snapshot: StoredTasbihState) {
        flow.value = snapshot
    }
}

private class SilentExternalFeedback : TasbihFeedbackPlayer {
    var goalReachedCount = 0
    var tickCount = 0
    override val ttsAvailable: StateFlow<Boolean> = MutableStateFlow(false)
    override fun onTick(dhikrText: String, options: AudioPlaybackOptions, isAutoPlay: Boolean, count: Int) {
        tickCount++
    }
    override fun onGoalReached(dhikrText: String, options: AudioPlaybackOptions) {
        goalReachedCount++
    }
    override fun speakPrompt(text: String, volume: Float, customAudioUri: String?) {}
    override fun stopAudio() {}
    override fun release() {}
}

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExternalDhikrTrackingTest {

    private val directExecutor = Executor { runnable -> runnable.run() }
    private val testDispatcher = StandardTestDispatcher()
    private lateinit var db: TasbihDatabase

    private fun newInMemoryDb(): TasbihDatabase {
        val context = ApplicationProvider.getApplicationContext<Context>()
        return Room.inMemoryDatabaseBuilder(context, TasbihDatabase::class.java)
            .allowMainThreadQueries()
            .setQueryExecutor(directExecutor)
            .setTransactionExecutor(directExecutor)
            .build()
    }

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        db = newInMemoryDb()
    }

    @After
    fun tearDown() {
        db.close()
        Dispatchers.resetMain()
    }

    @Test
    fun cumulativeAdditionsPersistKeepTargetOrderNewestFirstAndPreventDuplicates() = runTest {
        val prefs = FakeExternalPrefs(
            StoredTasbihState(
                currentCount = BigInteger.valueOf(2000L),
                targetCount = BigInteger.valueOf(10000L),
                totalLifetimeCount = BigInteger.valueOf(2000L)
            )
        )
        val repo = DefaultTasbihRepository(prefs, db.tasbihDao())
        val feedback = SilentExternalFeedback()
        val vm = TasbihViewModel(repo, feedback)
        runCurrent()

        val t1 = 1_797_700_000_000L
        val t2 = 1_797_800_000_000L
        val t3 = 1_797_900_000_000L

        // 1) 2,000 + 2,000 = 4,000 / 10,000 (progress 20% -> 40%, zero tap ticks, zero celebration)
        assertTrue(vm.addExternalDhikrCount("2000", operationId = "op-1", timestampMillis = t1))
        runCurrent()
        assertEquals(BigInteger.valueOf(4000L), vm.uiState.value.currentCount)
        assertEquals(BigInteger.valueOf(10000L), vm.uiState.value.targetCount)
        assertEquals(0.40f, vm.uiState.value.progress, 0.0001f)
        assertEquals(40, vm.uiState.value.purityPercent)
        assertEquals(0L, vm.uiState.value.pulseTick)
        assertEquals(0, feedback.tickCount)
        assertEquals(0, feedback.goalReachedCount)
        assertEquals(CompletionPhase.NORMAL, vm.uiState.value.completionPhase)

        // Duplicate op-1 must NOT add again or duplicate row.
        assertFalse(vm.addExternalDhikrCount("2000", operationId = "op-1", timestampMillis = t1))
        runCurrent()
        assertEquals(BigInteger.valueOf(4000L), vm.uiState.value.currentCount)
        assertEquals(1, vm.uiState.value.externalDhikrLogs.size)

        // 2) 4,000 + 500 = 4,500
        assertTrue(vm.addExternalDhikrCount("500", operationId = "op-2", timestampMillis = t2))
        runCurrent()
        assertEquals(BigInteger.valueOf(4500L), vm.uiState.value.currentCount)
        assertEquals(BigInteger.valueOf(10000L), vm.uiState.value.targetCount)

        // 3) 4,500 + 1,000 = 5,500
        assertTrue(vm.addExternalDhikrCount("1000", operationId = "op-3", timestampMillis = t3))
        runCurrent()
        assertEquals(BigInteger.valueOf(5500L), vm.uiState.value.currentCount)
        assertEquals(BigInteger.valueOf(10000L), vm.uiState.value.targetCount)

        // Permanent heart regions accumulated monotonically without clearing earlier regions.
        assertTrue(vm.uiState.value.healingSpots.size >= 120)
        assertTrue(vm.uiState.value.healingSpots.size <= 240)

        // Reopen ViewModel simulating app restart -> counts, target, and logs survive in newest-first order.
        val reopened = TasbihViewModel(repo, SilentExternalFeedback())
        runCurrent()
        assertEquals(BigInteger.valueOf(5500L), reopened.uiState.value.currentCount)
        assertEquals(BigInteger.valueOf(10000L), reopened.uiState.value.targetCount)
        assertEquals(3, reopened.uiState.value.externalDhikrLogs.size)
        assertEquals(listOf("op-3", "op-2", "op-1"), reopened.uiState.value.externalDhikrLogs.map { it.operationId })
        assertEquals(BigInteger.valueOf(3500L), reopened.uiState.value.externalTotalCount)
        assertEquals(
            reopened.uiState.value.externalTotalCount,
            reopened.uiState.value.externalDhikrLogs.fold(BigInteger.ZERO) { acc, e -> acc.add(e.effectiveAddedCountBig) }
        )

        // Opening history sheet never mutates count or target.
        reopened.openSheet(ActiveSheet.ExternalDhikrHistory)
        runCurrent()
        assertEquals(BigInteger.valueOf(5500L), reopened.uiState.value.currentCount)
        assertEquals(BigInteger.valueOf(10000L), reopened.uiState.value.targetCount)
    }

    @Test
    fun rollbackPreventsCounterLogDriftWhenPreferencesWriteFails() = runTest {
        val prefs = FakeExternalPrefs(
            StoredTasbihState(
                currentCount = BigInteger.valueOf(2000L),
                targetCount = BigInteger.valueOf(10000L),
                totalLifetimeCount = BigInteger.valueOf(2000L)
            ),
            failWrites = true
        )
        val repo = DefaultTasbihRepository(prefs, db.tasbihDao())
        val vm = TasbihViewModel(repo, SilentExternalFeedback())
        runCurrent()

        vm.addExternalDhikrCount("1500", operationId = "op-fail")
        runCurrent()

        // Both counter and Room log must remain completely unchanged.
        assertEquals(BigInteger.valueOf(2000L), vm.uiState.value.currentCount)
        assertEquals(0, db.tasbihDao().getAllExternalDhikrLogsOnce().size)
        assertTrue(vm.uiState.value.externalAddError != null)
    }

    @Test
    fun reachingAndExceedingGoalPreservesOverflowAndCelebratesOnce() = runTest {
        // Case A: Exact target (9,000 + 1,000 = 10,000)
        val prefsExact = FakeExternalPrefs(
            StoredTasbihState(
                currentCount = BigInteger.valueOf(9000L),
                targetCount = BigInteger.valueOf(10000L),
                totalLifetimeCount = BigInteger.valueOf(9000L)
            )
        )
        val feedbackExact = SilentExternalFeedback()
        val vmExact = TasbihViewModel(DefaultTasbihRepository(prefsExact, db.tasbihDao()), feedbackExact)
        runCurrent()

        assertTrue(vmExact.addExternalDhikrCount("1000", operationId = "op-exact"))
        runCurrent()
        assertEquals(BigInteger.valueOf(10000L), vmExact.uiState.value.currentCount)
        assertEquals(CompletionPhase.CELEBRATION, vmExact.uiState.value.completionPhase)
        assertFalse(vmExact.uiState.value.showCompletionDialog)
        assertEquals(1L, vmExact.uiState.value.externalCelebrationTrigger)
        assertEquals(1, feedbackExact.goalReachedCount)

        vmExact.onCelebrationFinished()
        runCurrent()
        assertEquals(CompletionPhase.COMPLETION_DIALOG, vmExact.uiState.value.completionPhase)
        assertTrue(vmExact.uiState.value.showCompletionDialog)

        // Calling callback again must be idempotent.
        vmExact.onCelebrationFinished()
        runCurrent()
        assertEquals(1, feedbackExact.goalReachedCount)

        // Case B: Exceeding target (9,000 + 2,000 = 11,000 — never clamped!)
        val db2 = newInMemoryDb()
        try {
            val prefsOver = FakeExternalPrefs(
                StoredTasbihState(
                    currentCount = BigInteger.valueOf(9000L),
                    targetCount = BigInteger.valueOf(10000L),
                    totalLifetimeCount = BigInteger.valueOf(9000L)
                )
            )
            val feedbackOver = SilentExternalFeedback()
            val vmOver = TasbihViewModel(DefaultTasbihRepository(prefsOver, db2.tasbihDao()), feedbackOver)
            runCurrent()

            assertTrue(vmOver.addExternalDhikrCount("2000", operationId = "op-over"))
            runCurrent()
            assertEquals(BigInteger.valueOf(11000L), vmOver.uiState.value.currentCount)
            assertEquals(BigInteger.valueOf(10000L), vmOver.uiState.value.targetCount)
            assertEquals(1.0f, vmOver.uiState.value.progress, 0.0001f)
            assertEquals(CompletionPhase.CELEBRATION, vmOver.uiState.value.completionPhase)
            assertFalse(vmOver.uiState.value.showCompletionDialog)

            vmOver.onCelebrationFinished()
            runCurrent()
            assertEquals(CompletionPhase.COMPLETION_DIALOG, vmOver.uiState.value.completionPhase)
            assertTrue(vmOver.uiState.value.showCompletionDialog)

            // Additional addition while already past goal must NOT re-trigger celebration.
            vmOver.continueAfterGoal()
            runCurrent()
            assertTrue(vmOver.addExternalDhikrCount("500", operationId = "op-after"))
            runCurrent()
            assertEquals(BigInteger.valueOf(11500L), vmOver.uiState.value.currentCount)
            assertEquals(1, feedbackOver.goalReachedCount)
            assertEquals(CompletionPhase.NORMAL, vmOver.uiState.value.completionPhase)
        } finally {
            db2.close()
        }
    }

    @Test
    fun inputValidationFormattingAndBackupWorkStrictly() {
        assertEquals(ExternalInputValidation.Empty, ExternalDhikrFormatter.validateInput(""))
        assertEquals(ExternalInputValidation.Empty, ExternalDhikrFormatter.validateInput("   "))
        assertEquals(ExternalInputValidation.Zero, ExternalDhikrFormatter.validateInput("0"))
        assertEquals(ExternalInputValidation.Zero, ExternalDhikrFormatter.validateInput("000"))
        assertEquals(ExternalInputValidation.Negative, ExternalDhikrFormatter.validateInput("-50"))
        assertEquals(ExternalInputValidation.Invalid, ExternalDhikrFormatter.validateInput("abc"))
        assertEquals(ExternalInputValidation.Invalid, ExternalDhikrFormatter.validateInput("12.5"))
        assertEquals(ExternalInputValidation.Invalid, ExternalDhikrFormatter.validateInput("100$"))

        val huge = BigInteger("1000000000000")
        assertEquals(ExternalInputValidation.Valid(huge), ExternalDhikrFormatter.validateInput("1,000,000,000,000"))
        assertEquals(
            ExternalInputValidation.Valid(BigInteger.valueOf(2000L)),
            ExternalDhikrFormatter.validateInput("٢٬٠٠٠")
        )

        // Interpolation sanity check for smooth counter animation.
        assertEquals(
            BigInteger.valueOf(3000L),
            TasbihNumberUtils.interpolateBigInteger(BigInteger.valueOf(2000L), BigInteger.valueOf(4000L), 0.5f)
        )

        // Arabic local date & time format check.
        val cal = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 22, 20, 30, 0)
        }
        val dateStr = ExternalDhikrFormatter.formatArabicDate(cal.timeInMillis)
        val timeStr = ExternalDhikrFormatter.formatArabicTime(cal.timeInMillis)
        assertTrue("Expected year 2026 in '$dateStr'", dateStr.contains("2026"))
        assertTrue("Expected day 22 in '$dateStr'", dateStr.contains("22"))
        assertEquals("08:30 مساءً", timeStr)

        // Backup export/import preserves external dhikr logs.
        runBlocking {
            val prefs = FakeExternalPrefs()
            val repo = DefaultTasbihRepository(prefs, db.tasbihDao())
            repo.recordExternalDhikrAddition(
                operationId = "op-bk-1",
                dhikrText = "أستغفر الله",
                addedCount = BigInteger.valueOf(2000L),
                previousCount = BigInteger.ZERO,
                newCount = BigInteger.valueOf(2000L),
                newLifetimeCount = BigInteger.valueOf(2000L),
                targetCount = BigInteger.valueOf(10000L),
                healingSpotsRaw = "",
                crossedGoal = false,
                createdAtMillis = cal.timeInMillis
            )
            val json = repo.exportBackupJson()
            assertTrue(json.contains("op-bk-1"))
            assertTrue(json.contains("externalDhikrLogs"))

            val dbRestored = newInMemoryDb()
            try {
                val repoRestored = DefaultTasbihRepository(FakeExternalPrefs(), dbRestored.tasbihDao())
                val importRes = repoRestored.importBackupJson(json)
                assertTrue(importRes.isSuccess)
                val restoredLogs = dbRestored.tasbihDao().getAllExternalDhikrLogsOnce()
                assertEquals(1, restoredLogs.size)
                assertEquals("op-bk-1", restoredLogs.first().operationId)
                assertEquals(BigInteger.valueOf(2000L), restoredLogs.first().effectiveAddedCountBig)
            } finally {
                dbRestored.close()
            }
        }
    }
}
