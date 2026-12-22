package com.example

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import com.example.ui.components.TasbihBeadsArc
import com.example.ui.components.TransformingHeart
import com.example.ui.components.VfxDebugStatus
import com.example.ui.theme.WashHeartTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class HeartVfxNativeRenderTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun nativeSkiaRenderConfirmsSmoothDropletGoldenMembraneNoRedFlashAndCleanup() {
        val countState = mutableStateOf(0)
        val tickState = mutableStateOf(0L)
        var lastStatus = VfxDebugStatus()
        var hostView: View? = null

        composeRule.setContent {
            hostView = LocalView.current
            WashHeartTheme(forceRtl = true) {
                Box(
                    modifier = Modifier
                        .size(354.dp)
                        .background(Color(0xFF0A0F1D))
                ) {
                    TasbihBeadsArc(
                        currentCount = countState.value,
                        pulseTick = tickState.value,
                        progress = countState.value / 100f,
                        isGoalReached = false
                    )
                    TransformingHeart(
                        progress = countState.value / 100f,
                        pulseTick = tickState.value,
                        isGoalReached = false,
                        healingSpots = emptyList(),
                        heartScale = 1.20f,
                        isHeartbeatEnabled = false,
                        isEffectsActive = true,
                        activeBeadIndex = countState.value % 13,
                        debugVfxEnabled = false,
                        onDebugStatusChange = { lastStatus = it },
                        modifier = Modifier.size(354.dp)
                    )
                }
            }
        }

        data class ColorMetrics(val white: Int, val gold: Int, val crimson: Int)

        fun renderAndMeasure(): ColorMetrics {
            val view = hostView!!
            val w = view.width.coerceAtLeast(1)
            val h = view.height.coerceAtLeast(1)
            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            view.draw(canvas)
            var brightWhite = 0
            var warmGold = 0
            var brightCrimson = 0
            val step = 3
            for (y in 0 until h step step) {
                for (x in 0 until w step step) {
                    val c = bmp.getPixel(x, y)
                    val a = (c ushr 24) and 0xFF
                    val r = (c ushr 16) and 0xFF
                    val g = (c ushr 8) and 0xFF
                    val b = c and 0xFF
                    if (a > 128 && r > 230 && g > 230 && b > 230) brightWhite++
                    if (a > 128 && r > 90 && g > 65 && r >= g && g > b && (r - b) > 22) warmGold++
                    if (a > 128 && r > 180 && g < 80 && b < 95) brightCrimson++
                }
            }
            bmp.recycle()
            return ColorMetrics(brightWhite, warmGold, brightCrimson)
        }

        composeRule.waitForIdle()
        val base = renderAndMeasure()

        composeRule.mainClock.autoAdvance = false
        countState.value = 1
        tickState.value = 1L

        var maxDescentVisible = 0
        var maxImpactGold = base.gold
        var maxImpactCrimson = base.crimson
        val frameStats = mutableListOf<String>()
        for (step in 1..23) {
            composeRule.mainClock.advanceTimeBy(100L)
            val m = renderAndMeasure()
            val ms = step * 100
            frameStats.add("${ms}ms:(w=${m.white},g=${m.gold},r=${m.crimson})")
            if (ms in 200..640) {
                maxDescentVisible = maxOf(maxDescentVisible, (m.white - base.white) + (m.gold - base.gold))
            }
            if (ms in 680..1950) {
                maxImpactGold = maxOf(maxImpactGold, m.gold)
                maxImpactCrimson = maxOf(maxImpactCrimson, m.crimson)
            }
        }
        composeRule.mainClock.advanceTimeBy(600L)
        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()
        val settled = renderAndMeasure()

        val summary = "base=$base maxDescentDelta=$maxDescentVisible maxImpactGold=$maxImpactGold maxImpactCrimson=$maxImpactCrimson settled=$settled status=$lastStatus frames=$frameStats"
        assertTrue("Water droplet must render visibly during smooth descent! $summary", maxDescentVisible > 15)
        assertTrue("Impact must render progressive Champagne-Gold liquid membrane! $summary", maxImpactGold > base.gold + 40)
        assertTrue("Impact MUST NOT produce a red/crimson flash spike! $summary", maxImpactCrimson <= base.crimson + 8)
        assertTrue("Temporary golden membrane must fade back cleanly! $summary", settled.gold <= base.gold + 30)
        assertTrue("VFX lifecycle must complete cleanly! $summary", lastStatus.vfxCompleted)
        assertEquals(0, lastStatus.activeSlots)
    }
}
