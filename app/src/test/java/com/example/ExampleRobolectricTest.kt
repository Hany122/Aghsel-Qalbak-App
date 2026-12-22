package com.example

import androidx.compose.foundation.layout.size
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import com.example.domain.ActiveSheet
import com.example.domain.HeartSpotDistributor
import com.example.domain.TasbihStatistics
import com.example.domain.TasbihUiState
import com.example.ui.screens.MainTasbihScreen
import com.example.ui.theme.WashHeartTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.math.BigInteger

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp-xxhdpi")
class ExampleRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun mainScreenDisplaysHeartSpotsAndSupportsIncrementAndDecrement() {
        var count = 0
        val spots = HeartSpotDistributor.rebuildForCount(25, 100)
        composeRule.setContent {
            WashHeartTheme(forceRtl = true) {
                MainTasbihScreen(
                    uiState = TasbihUiState(
                        currentCount = BigInteger.valueOf(25L),
                        targetCount = BigInteger.valueOf(100L),
                        healingSpots = spots,
                        isLoaded = true
                    ),
                    isEffectsActive = false,
                    onIncrement = { count++ },
                    onDecrement = { count-- },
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

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("app_main_title").assertIsDisplayed()
        composeRule.onNodeWithTag("heart_stage_label").assertIsDisplayed()
        composeRule.onNodeWithText("25").assertIsDisplayed()
        composeRule.onNodeWithText("/ 100").assertIsDisplayed()

        composeRule.onNodeWithTag("heart_tasbih_area").performClick()
        composeRule.onNodeWithTag("circular_counter_button").performClick()
        composeRule.onNodeWithTag("decrement_count_button").performClick()
        composeRule.waitForIdle()

        assertEquals(1, count)
    }

    @Test
    fun statisticsSheetDisplaysMetricsAndBackupActions() {
        composeRule.setContent {
            WashHeartTheme(forceRtl = true) {
                MainTasbihScreen(
                    uiState = TasbihUiState(
                        currentCount = BigInteger.valueOf(50L),
                        targetCount = BigInteger.valueOf(100L),
                        activeSheet = ActiveSheet.History,
                        statistics = TasbihStatistics(
                            totalTasbihs = 320,
                            totalIstighfar = 200,
                            totalSalawat = 120,
                            todayCount = 50,
                            completedWirdsCount = 3
                        ),
                        isLoaded = true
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

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("statistics_sheet").assertIsDisplayed()
        composeRule.onNodeWithTag("export_backup_button").assertIsDisplayed()
        composeRule.onNodeWithTag("import_backup_button").assertIsDisplayed()
        composeRule.onNodeWithText("320").assertIsDisplayed()
        composeRule.onNodeWithText("200").assertIsDisplayed()
        composeRule.onNodeWithText("120").assertIsDisplayed()
    }

    @Test
    fun rapidTapBeadDropsAdvanceAndSettleCleanly() {
        val state = androidx.compose.runtime.mutableStateOf(
            TasbihUiState(
                currentCount = BigInteger.ZERO,
                targetCount = BigInteger.valueOf(100L),
                isLoaded = true
            )
        )
        composeRule.setContent {
            WashHeartTheme(forceRtl = true) {
                MainTasbihScreen(
                    uiState = state.value,
                    isEffectsActive = true,
                    onIncrement = {
                        val s = state.value
                        val nextCount = s.currentCount + BigInteger.ONE
                        val spot = HeartSpotDistributor.nextSpotBig(
                            id = nextCount.toLong(),
                            tapIndex = nextCount.toInt(),
                            targetCount = s.safeTarget,
                            existingSpots = s.healingSpots
                        )
                        state.value = s.copy(
                            currentCount = nextCount,
                            pulseTick = s.pulseTick + 1L,
                            healingSpots = s.healingSpots + spot
                        )
                    },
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

        // Fire 5 rapid taps faster than the 1200ms staggered VFX lifetime to confirm clean pool recycling.
        composeRule.mainClock.autoAdvance = false
        repeat(5) {
            composeRule.onNodeWithTag("heart_tasbih_area").performClick()
            composeRule.mainClock.advanceTimeBy(120L)
        }
        composeRule.mainClock.advanceTimeBy(1800L)
        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()

        assertEquals(BigInteger.valueOf(5L), state.value.currentCount)
        assertEquals(5, state.value.healingSpots.size)
        composeRule.onNodeWithText("5").assertIsDisplayed()
    }

    @Test
    fun settingsSheetDisplaysHeartSizeAndPositionControls() {
        var resetCalled = false
        var selectedPos: com.example.domain.HeartPosition? = null
        composeRule.setContent {
            WashHeartTheme(forceRtl = true) {
                MainTasbihScreen(
                    uiState = TasbihUiState(
                        activeSheet = ActiveSheet.Settings,
                        heartScale = 1.35f,
                        heartPosition = com.example.domain.HeartPosition.CENTER,
                        isLoaded = true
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
                    onChangeHeartScale = {},
                    onResetHeartScale = { resetCalled = true },
                    onSelectHeartPosition = { selectedPos = it },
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

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("heart_scale_value_label").assertExists()
        composeRule.onNodeWithText("135%").assertExists()
        composeRule.onNodeWithTag("heart_scale_slider").assertExists()
        composeRule.onNodeWithTag("reset_heart_scale_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("heart_pos_top").performScrollTo().performClick()
        composeRule.waitForIdle()

        assertEquals(true, resetCalled)
        assertEquals(com.example.domain.HeartPosition.TOP, selectedPos)
    }

    @Test
    fun debugVfxLifecycleRendersAndCompletesAcrossTapsAndSizes() {
        val countState = androidx.compose.runtime.mutableStateOf(0)
        val tickState = androidx.compose.runtime.mutableStateOf(0L)
        val scaleState = androidx.compose.runtime.mutableStateOf(1.20f)
        var lastStatus = com.example.ui.components.VfxDebugStatus()
        var sawDropStarted = false
        var sawDropInProgress = false
        var sawImpact = false
        var sawRendering = false
        var maxFrames = 0
        var hostView: android.view.View? = null

        composeRule.setContent {
            hostView = androidx.compose.ui.platform.LocalView.current
            WashHeartTheme(forceRtl = true) {
                com.example.ui.components.TransformingHeart(
                    progress = countState.value / 100f,
                    pulseTick = tickState.value,
                    isGoalReached = false,
                    healingSpots = emptyList(),
                    heartScale = scaleState.value,
                    isHeartbeatEnabled = false,
                    isEffectsActive = true,
                    activeBeadIndex = countState.value % 13,
                    debugVfxEnabled = true,
                    modifier = androidx.compose.ui.Modifier.size(354.dp),
                    onDebugStatusChange = { status ->
                        lastStatus = status
                        if (status.dropStarted) sawDropStarted = true
                        if (status.dropInProgress) sawDropInProgress = true
                        if (status.impactTriggered) sawImpact = true
                        if (status.vfxRendering) sawRendering = true
                        if (status.renderedFrames > maxFrames) maxFrames = status.renderedFrames
                    }
                )
            }
        }

        fun renderSnapshotAndCountBrightPixels(): Int {
            val view = hostView ?: return 0
            val w = view.width.coerceAtLeast(1)
            val h = view.height.coerceAtLeast(1)
            val bmp = android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888)
            val canvas = android.graphics.Canvas(bmp)
            view.draw(canvas)
            var brightWhite = 0
            val step = 4
            for (y in 0 until h step step) {
                for (x in 0 until w step step) {
                    val c = bmp.getPixel(x, y)
                    val a = (c ushr 24) and 0xFF
                    val r = (c ushr 16) and 0xFF
                    val g = (c ushr 8) and 0xFF
                    val b = c and 0xFF
                    if (a > 128 && r > 220 && g > 220 && b > 220) {
                        brightWhite++
                    }
                }
            }
            bmp.recycle()
            return brightWhite
        }

        composeRule.waitForIdle()
        val baselineBrightPixels = renderSnapshotAndCountBrightPixels()

        // 1. Single tap lifecycle trace across descent (0-500ms) -> impact (500-1300ms) -> completion.
        composeRule.mainClock.autoAdvance = false
        countState.value = 1
        tickState.value = 1L

        var descentBrightPixels = 0
        var impactBrightPixels = 0
        for (step in 1..23) {
            composeRule.mainClock.advanceTimeBy(100L)
            val bright = renderSnapshotAndCountBrightPixels()
            val elapsedMs = step * 100
            if (elapsedMs in 200..640) {
                descentBrightPixels = maxOf(descentBrightPixels, bright)
            } else if (elapsedMs in 680..1850) {
                impactBrightPixels = maxOf(impactBrightPixels, bright)
            }
        }
        composeRule.mainClock.advanceTimeBy(600L)
        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()
        val settledBrightPixels = renderSnapshotAndCountBrightPixels()

        val diag = "started=$sawDropStarted inProgress=$sawDropInProgress rendering=$sawRendering impact=$sawImpact maxFrames=$maxFrames last=$lastStatus"
        org.junit.Assert.assertTrue("Drop must start ($diag)", sawDropStarted)
        org.junit.Assert.assertTrue("Drop must animate in progress ($diag)", sawDropInProgress)
        org.junit.Assert.assertTrue("Canvas VFX draw pass must execute ($diag)", sawRendering)
        org.junit.Assert.assertTrue("Impact milestone must trigger ($diag)", sawImpact)
        org.junit.Assert.assertTrue("Multiple frames must render ($diag)", maxFrames > 0)
        org.junit.Assert.assertTrue("VFX must complete cleanly ($diag)", lastStatus.vfxCompleted)
        assertEquals(0, lastStatus.activeSlots)

        // 2. 10 consecutive rapid taps across heart scales 70%, 120%, 180%.
        val scales = listOf(0.70f, 1.20f, 1.80f)
        composeRule.mainClock.autoAdvance = false
        repeat(10) { idx ->
            scaleState.value = scales[idx % scales.size]
            countState.value = idx + 2
            tickState.value = (idx + 2).toLong()
            composeRule.mainClock.advanceTimeBy(100L)
            renderSnapshotAndCountBrightPixels()
        }
        composeRule.mainClock.advanceTimeBy(2800L)
        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()

        org.junit.Assert.assertTrue("Pool must drain cleanly after 10 rapid taps", lastStatus.vfxCompleted)
        assertEquals(0, lastStatus.activeSlots)
        composeRule.onNodeWithTag("vfx_debug_hud").assertExists()
    }

    @Test
    fun productionScreenHidesDebugVfxHud() {
        composeRule.setContent {
            WashHeartTheme(forceRtl = true) {
                MainTasbihScreen(
                    uiState = TasbihUiState(
                        currentCount = BigInteger.ZERO,
                        targetCount = BigInteger.valueOf(100L),
                        isLoaded = true
                    ),
                    isEffectsActive = true,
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
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("vfx_debug_hud").assertDoesNotExist()
    }
}
