package com.example

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import com.example.domain.HeartSpotDistributor
import com.example.domain.TasbihUiState
import com.example.ui.components.TASBIH_BEAD_COUNT
import com.example.ui.components.TASBIH_RING_CROWN_DEG
import com.example.ui.components.TASBIH_RING_RADIUS_X_FRAC
import com.example.ui.components.TASBIH_RING_RADIUS_Y_FRAC
import com.example.ui.components.TASBIH_RING_STEP_DEG
import com.example.ui.components.TasbihBeadsArc
import com.example.ui.components.computeTasbihBeadCenter
import com.example.ui.components.computeTasbihRingAngleDeg
import com.example.ui.components.computeTasbihRingCrownCenter
import com.example.ui.screens.MainTasbihScreen
import com.example.ui.theme.WashHeartTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.math.BigInteger
import kotlin.math.abs
import kotlin.math.hypot

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class TasbihWaterRingTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun ringGeometryMaintainsClosedCircleConstantRadiusAndEqualSpacing() {
        val w = 1000f
        val h = 1000f
        val cx = w * 0.5f
        val cy = h * 0.485f
        val rx = w * TASBIH_RING_RADIUS_X_FRAC
        val ry = h * TASBIH_RING_RADIUS_Y_FRAC

        // Crown droplet center at rotation=0 matches beadIndex=0 pixel-for-pixel.
        val crown = computeTasbihRingCrownCenter(w, h)
        val slot0 = computeTasbihBeadCenter(0, w, h, microShiftDeg = 0f)
        assertEquals(crown.x, slot0.x, 0.01f)
        assertEquals(crown.y, slot0.y, 0.01f)
        assertEquals(TASBIH_RING_CROWN_DEG, computeTasbihRingAngleDeg(0, 0f), 0.001f)

        // Check across multiple rotation offsets (including mid-transition and full wrap-around).
        for (rot in listOf(0f, 13.8f, TASBIH_RING_STEP_DEG, 145f, 360f, 720f + TASBIH_RING_STEP_DEG)) {
            val centers = (0 until TASBIH_BEAD_COUNT).map { i ->
                computeTasbihBeadCenter(i, w, h, microShiftDeg = rot)
            }

            // Every droplet lies strictly on the exact constant-radius closed ellipse.
            for (pt in centers) {
                val nx = (pt.x - cx) / rx
                val ny = (pt.y - cy) / ry
                val normR = hypot(nx, ny)
                assertEquals("Ring radius must stay constant at rot=$rot", 1f, normR, 0.001f)
            }

            // Uniform angular spacing between consecutive droplets (no clumping or gaps).
            for (i in 0 until TASBIH_BEAD_COUNT) {
                val a0 = computeTasbihRingAngleDeg(i, rot)
                val a1 = computeTasbihRingAngleDeg((i + 1) % TASBIH_BEAD_COUNT, rot)
                val diff = (a1 - a0 + 360f) % 360f
                assertEquals("Equal angular spacing required at rot=$rot", TASBIH_RING_STEP_DEG, diff, 0.01f)
            }

            // Zero visual overlap between any pair of droplets (max droplet diameter << min center spacing).
            val maxDropletDiameter = (minOf(w, h) * 0.036f * 1.04f) * 2.2f
            for (i in centers.indices) {
                for (j in i + 1 until centers.size) {
                    val dist = hypot(centers[i].x - centers[j].x, centers[i].y - centers[j].y)
                    assertTrue(
                        "Droplets $i and $j overlap at rot=$rot (dist=$dist, minAllowed=$maxDropletDiameter)",
                        dist > maxDropletDiameter
                    )
                }
            }
        }
    }

    @Test
    fun livingWaterDropletRingIsMountedInMainTasbihScreen() {
        composeRule.setContent {
            WashHeartTheme(forceRtl = true) {
                MainTasbihScreen(
                    uiState = TasbihUiState(
                        currentCount = BigInteger.valueOf(5L),
                        targetCount = BigInteger.valueOf(33L),
                        healingSpots = HeartSpotDistributor.rebuildForCount(5, 33),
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
        composeRule.onNodeWithTag("tasbih_water_ring", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun nativeSkiaRenderVerifiesClosedWaterRingRotationAndRecoveryAcrossRapidTaps() {
        val countState = mutableIntStateOf(0)
        val tickState = mutableLongStateOf(0L)
        var hostView: View? = null

        composeRule.setContent {
            hostView = LocalView.current
            WashHeartTheme(forceRtl = true) {
                Box(
                    modifier = Modifier
                        .size(340.dp)
                        .background(Color(0xFF050814))
                ) {
                    TasbihBeadsArc(
                        currentCount = countState.intValue,
                        pulseTick = tickState.longValue,
                        progress = (countState.intValue / 33f).coerceIn(0f, 1f),
                        isGoalReached = false
                    )
                }
            }
        }

        fun countQuadrantLitPixels(): IntArray {
            val view = hostView!!
            val w = view.width.coerceAtLeast(1)
            val h = view.height.coerceAtLeast(1)
            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            view.draw(Canvas(bmp))
            // [top, right, bottom, left] counts lifted above #050814 background.
            val counts = IntArray(4)
            val midX = w * 0.5f
            val midY = h * 0.485f
            for (y in 0 until h step 3) {
                for (x in 0 until w step 3) {
                    val c = bmp.getPixel(x, y)
                    val dr = ((c ushr 16) and 0xFF) - 5
                    val dg = ((c ushr 8) and 0xFF) - 8
                    val db = (c and 0xFF) - 20
                    if (dr > 30 || dg > 30 || db > 35) {
                        val dx = x - midX
                        val dy = y - midY
                        if (abs(dy) >= abs(dx)) {
                            if (dy < 0) counts[0]++ else counts[2]++
                        } else {
                            if (dx > 0) counts[1]++ else counts[3]++
                        }
                    }
                }
            }
            bmp.recycle()
            return counts
        }

        composeRule.waitForIdle()
        val idle = countQuadrantLitPixels()
        // Closed 360-degree ring must visibly render water droplets in ALL 4 quadrants (including bottom!).
        for (q in 0..3) {
            assertTrue("Expected visible water droplets in quadrant $q at idle (got ${idle.toList()})", idle[q] > 60)
        }

        // Fire 5 consecutive taps and verify ring remains continuous with zero quadrant disappearance.
        composeRule.mainClock.autoAdvance = false
        repeat(5) { idx ->
            countState.intValue = idx + 1
            tickState.longValue = (idx + 1).toLong()
            composeRule.mainClock.advanceTimeBy(180L)
            val mid = countQuadrantLitPixels()
            assertTrue("Left/right/bottom ring droplets must stay visible during tap ${idx + 1}: ${mid.toList()}", mid[1] > 40 && mid[2] > 40 && mid[3] > 40)
        }

        // Let rotation and re-condensation settle completely.
        composeRule.mainClock.advanceTimeBy(1200L)
        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()
        val settled = countQuadrantLitPixels()
        for (q in 0..3) {
            assertTrue("All 4 ring quadrants must recover cleanly after rapid taps (got ${settled.toList()})", settled[q] > 60)
        }
    }
}
