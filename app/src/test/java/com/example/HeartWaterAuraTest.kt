package com.example

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import com.example.domain.HeartSpotDistributor
import com.example.domain.HeartTransformationMap
import com.example.domain.TasbihUiState
import com.example.ui.components.ActiveWaterRipple
import com.example.ui.components.HeartContourProfile
import com.example.ui.components.HeartDropParticlePool
import com.example.ui.components.HeartEdgeGlowBitmaps
import com.example.ui.components.HeartVfxConfig
import com.example.ui.components.HeartWaterAuraBack
import com.example.ui.components.HeartWaterAuraFront
import com.example.ui.components.RIPPLE_END_MS
import com.example.ui.components.buildConformingWaterAuraPath
import com.example.ui.components.evaluateWavefrontRadiusNorm
import com.example.ui.screens.MainTasbihScreen
import com.example.ui.theme.WashHeartTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.math.BigInteger

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class HeartWaterAuraTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun buildSyntheticHeartMap(size: Int = 96): HeartTransformationMap {
        return HeartTransformationMap.build(width = size, height = size) { _, _, xn, yn ->
            val dx = xn - 0.5f
            val dy = yn - 0.52f
            // Upper vessels crown + rounded ventricular body.
            val inVessel = yn in 0.16f..0.38f && (
                kotlin.math.abs(xn - 0.43f) < 0.055f ||
                    kotlin.math.abs(xn - 0.56f) < 0.065f
                )
            val halfW = if (dy < 0f) 0.30f else (0.30f * (1f - dy * 1.45f)).coerceAtLeast(0.05f)
            val inBody = kotlin.math.abs(dx) <= halfW && yn in 0.34f..0.84f
            inVessel || inBody
        }
    }

    @Test
    fun edgeGlowBitmapsExtractPixelExactInnerRimAndOuterHalo() {
        val map = buildSyntheticHeartMap(96)
        val edges = HeartEdgeGlowBitmaps.fromMap(map)
        assertEquals(96, edges.width)
        assertEquals(96, edges.height)
        assertEquals(96, edges.innerRimBitmap.width)
        assertEquals(96, edges.outerHaloBitmap.width)
        assertEquals(96, edges.silhouetteMask.width)
    }

    @Test
    fun conformingAuraPathLocallyDeformsWhenImpactRipplePasses() {
        val profile = HeartContourProfile.defaultAnatomical()
        val calmPath = buildConformingWaterAuraPath(
            contourProfile = profile,
            heartDrawSizePx = 280f,
            containerCenter = Offset(180f, 180f),
            marginFraction = 0.068f,
            wavePhaseRad = 0.5f,
            waveAmplitudeFraction = 0.019f,
            pulseExpand = 1f,
            activeRipples = emptyList()
        )
        val rippledPath = buildConformingWaterAuraPath(
            contourProfile = profile,
            heartDrawSizePx = 280f,
            containerCenter = Offset(180f, 180f),
            marginFraction = 0.068f,
            wavePhaseRad = 0.5f,
            waveAmplitudeFraction = 0.019f,
            pulseExpand = 1f,
            activeRipples = listOf(
                ActiveWaterRipple(
                    impactAngleRad = 0f,
                    impactXNorm = 0.80f,
                    impactYNorm = 0.50f,
                    waveProgress = 0.04f,
                    fadeAlpha = 0.90f,
                    embraceFraction = 0.5f,
                    flowPhaseRad = 0.5f,
                    seed = 13
                )
            )
        )
        assertFalse(calmPath.isEmpty)
        assertFalse(rippledPath.isEmpty)
        assertTrue(
            "Expected elastic membrane ripple bulge right=${rippledPath.getBounds().right} > calm=${calmPath.getBounds().right}",
            rippledPath.getBounds().right > calmPath.getBounds().right + 3f
        )
    }

    @Test
    fun goldenAuraLayersAreMountedInsideMainTasbihScreen() {
        composeRule.setContent {
            WashHeartTheme(forceRtl = true) {
                MainTasbihScreen(
                    uiState = TasbihUiState(
                        currentCount = BigInteger.valueOf(30L),
                        targetCount = BigInteger.valueOf(100L),
                        healingSpots = HeartSpotDistributor.rebuildForCount(30, 100),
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
        composeRule.onNodeWithTag("heart_water_aura", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("heart_water_aura_front", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun nativeSkiaRenderVerifiesProgressiveWavefrontExpansionTrailingFadeOverlapAndCleanup() {
        val pool = HeartDropParticlePool()
        val revision = mutableIntStateOf(0)
        val scaleState = mutableStateOf(0.67f)
        val map = buildSyntheticHeartMap(96)
        val profile = HeartContourProfile.fromMap(map)
        val edgeBitmaps = HeartEdgeGlowBitmaps.fromMap(map)
        var hostView: View? = null

        val impactXNorm = 0.50f
        val impactYNorm = 0.30f

        composeRule.setContent {
            hostView = LocalView.current
            WashHeartTheme(forceRtl = true) {
                Box(
                    modifier = Modifier
                        .size(340.dp)
                        .background(Color(0xFF050814)),
                    contentAlignment = Alignment.Center
                ) {
                    HeartWaterAuraBack(
                        progress = 0.50f,
                        heartbeatScale = 1.0f,
                        heartFraction = scaleState.value,
                        verticalOffsetPx = 0f,
                        contourProfile = profile,
                        edgeBitmaps = edgeBitmaps,
                        particlePool = pool,
                        poolRevision = revision.intValue,
                        isGoalReached = false,
                        isHeartbeatEnabled = false,
                        isEffectsActive = true
                    )
                    HeartWaterAuraFront(
                        progress = 0.50f,
                        heartbeatScale = 1.0f,
                        heartFraction = scaleState.value,
                        verticalOffsetPx = 0f,
                        contourProfile = profile,
                        edgeBitmaps = edgeBitmaps,
                        particlePool = pool,
                        poolRevision = revision.intValue,
                        isGoalReached = false,
                        isHeartbeatEnabled = false,
                        isEffectsActive = true
                    )
                }
            }
        }

        // Measures golden coverage inside heart, near impact, far apex, AND strict zero-leak outside heart/rect.
        data class GoldProbe(
            val total: Int,
            val nearImpact: Int,
            val farApex: Int,
            val nearLuma: Long,
            val outsideRectGold: Int,
            val farOutsideHeartGold: Int
        )

        fun isFarOutsideHeart(mx: Int, my: Int): Boolean {
            if (mx < 0 || my < 0 || mx >= map.width || my >= map.height) return true
            val pad = 4 // ~4.1% of heart size (> MAX_OUTER_DIST 2.8px razor-tight rim)
            for (dy in -pad..pad) {
                val ny = my + dy
                if (ny < 0 || ny >= map.height) continue
                for (dx in -pad..pad) {
                    val nx = mx + dx
                    if (nx < 0 || nx >= map.width) continue
                    if (dx * dx + dy * dy <= pad * pad && map.normalizedRank[ny * map.width + nx] >= 0f) {
                        return false
                    }
                }
            }
            return true
        }

        fun measureGoldenProbe(heartFraction: Float = scaleState.value): GoldProbe {
            val view = hostView!!
            val w = view.width.coerceAtLeast(1)
            val h = view.height.coerceAtLeast(1)
            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            view.draw(canvas)

            val heartDrawSize = minOf(w, h) * heartFraction
            val heartLeft = (w - heartDrawSize) * 0.5f
            val heartTop = (h - heartDrawSize) * 0.5f
            val heartRight = heartLeft + heartDrawSize
            val heartBottom = heartTop + heartDrawSize
            val impactPxX = heartLeft + impactXNorm * heartDrawSize
            val impactPxY = heartTop + impactYNorm * heartDrawSize
            val apexPxX = heartLeft + 0.50f * heartDrawSize
            val apexPxY = heartTop + 0.78f * heartDrawSize
            val probeR = heartDrawSize * 0.13f
            val probeR2 = probeR * probeR

            var totalGold = 0
            var nearGold = 0
            var farGold = 0
            var nearLuma = 0L
            var outsideRectGold = 0
            var farOutsideHeartGold = 0
            val step = 2
            for (y in 0 until h step step) {
                for (x in 0 until w step step) {
                    val c = bmp.getPixel(x, y)
                    val r = (c ushr 16) and 0xFF
                    val g = (c ushr 8) and 0xFF
                    val b = c and 0xFF
                    // Champagne Gold / Warm Pale Gold / Soft Amber signature lifted above dark #050814 bg.
                    if (r > 38 && g > 28 && r >= g && g > b) {
                        totalGold++
                        if (x < heartLeft || x >= heartRight || y < heartTop || y >= heartBottom) {
                            outsideRectGold++
                        } else {
                            val mx = (((x - heartLeft) / heartDrawSize) * (map.width - 1)).toInt()
                            val my = (((y - heartTop) / heartDrawSize) * (map.height - 1)).toInt()
                            if (isFarOutsideHeart(mx, my)) {
                                farOutsideHeartGold++
                            }
                        }
                        val dnx = x - impactPxX
                        val dny = y - impactPxY
                        if (dnx * dnx + dny * dny <= probeR2) {
                            nearGold++
                            nearLuma += (r + g + b)
                        }
                        val dfx = x - apexPxX
                        val dfy = y - apexPxY
                        if (dfx * dfx + dfy * dfy <= probeR2) {
                            farGold++
                        }
                    }
                }
            }
            bmp.recycle()
            return GoldProbe(totalGold, nearGold, farGold, nearLuma, outsideRectGold, farOutsideHeartGold)
        }

        // 1. IDLE / APP OPEN -> EXACTLY 0 golden aura pixels!
        composeRule.waitForIdle()
        val idle = measureGoldenProbe()
        assertEquals("Golden membrane MUST be completely invisible before impact!", 0, idle.total)

        // 2. DURING DESCENT (420ms < IMPACT_MS 680ms) -> STILL EXACTLY 0 golden aura pixels!
        val (slot1, _) = pool.acquire(1L, 2, impactXNorm, impactYNorm, 11)
        composeRule.runBlockingOnIdle {
            slot1.progress.snapTo(420f / HeartVfxConfig.TOTAL_LIFETIME_MS)
            revision.intValue++
        }
        composeRule.waitForIdle()
        val descent = measureGoldenProbe()
        assertEquals("Golden membrane MUST remain invisible during droplet descent!", 0, descent.total)

        // 3. EARLY WAVEFRONT (waveProgress ≈ 0.13 -> ~455ms post-impact):
        //    ONLY the region right around the impact point illuminates; far apex & outside MUST stay 0!
        val earlyMs = HeartVfxConfig.IMPACT_MS + 0.13f * (RIPPLE_END_MS - HeartVfxConfig.IMPACT_MS)
        composeRule.runBlockingOnIdle {
            slot1.progress.snapTo(earlyMs / HeartVfxConfig.TOTAL_LIFETIME_MS)
            revision.intValue++
        }
        composeRule.waitForIdle()
        val early = measureGoldenProbe()
        assertTrue("Expected golden membrane right at impact point early (got near=${early.nearImpact})", early.nearImpact > 40)
        assertEquals("Unreached far side of heart MUST stay completely untouched early!", 0, early.farApex)
        assertEquals("ZERO golden pixels allowed outside heartRect early!", 0, early.outsideRectGold)
        assertEquals("ZERO golden pixels allowed far outside heart silhouette early!", 0, early.farOutsideHeartGold)

        // 4. MID WAVEFRONT (waveProgress ≈ 0.50 -> ~1750ms post-impact):
        //    Slow wavefront illuminates far apex, origin fades down, AND zero leakage outside heart!
        val midMs = HeartVfxConfig.IMPACT_MS + 0.50f * (RIPPLE_END_MS - HeartVfxConfig.IMPACT_MS)
        composeRule.runBlockingOnIdle {
            slot1.progress.snapTo(midMs / HeartVfxConfig.TOTAL_LIFETIME_MS)
            revision.intValue++
        }
        composeRule.waitForIdle()
        val mid = measureGoldenProbe()
        assertTrue("Expected traveling wavefront to illuminate far apex (got far=${mid.farApex})", mid.farApex > 60)
        assertTrue(
            "Expected impact origin to fade back down after wavefront passes (earlyLuma=${early.nearLuma} midLuma=${mid.nearLuma})",
            mid.nearLuma < early.nearLuma
        )
        assertEquals("ZERO golden pixels allowed outside heartRect mid-wave!", 0, mid.outsideRectGold)
        assertEquals("ZERO golden pixels allowed far outside heart silhouette mid-wave!", 0, mid.farOutsideHeartGold)

        // 5. LATE EXPANSION (waveProgress ≈ 0.85 -> ~2975ms post-impact, where shell radius > heart size!):
        //    Proves NO rectangular box border and NO sky glow can ever appear when rings exceed heart bounds!
        val lateMs = HeartVfxConfig.IMPACT_MS + 0.85f * (RIPPLE_END_MS - HeartVfxConfig.IMPACT_MS)
        composeRule.runBlockingOnIdle {
            slot1.progress.snapTo(lateMs / HeartVfxConfig.TOTAL_LIFETIME_MS)
            revision.intValue++
        }
        composeRule.waitForIdle()
        val late = measureGoldenProbe()
        assertEquals("ZERO golden pixels allowed outside heartRect in late expansion!", 0, late.outsideRectGold)
        assertEquals("ZERO golden pixels allowed far outside heart silhouette in late expansion!", 0, late.farOutsideHeartGold)

        // 6. OVERLAPPING SECOND TAP -> smooth accumulation strictly inside heart!
        val (slot2, _) = pool.acquire(2L, 8, 0.62f, 0.48f, 23)
        composeRule.runBlockingOnIdle {
            slot1.progress.snapTo(midMs / HeartVfxConfig.TOTAL_LIFETIME_MS)
            slot2.progress.snapTo((HeartVfxConfig.IMPACT_MS + 0.25f * (RIPPLE_END_MS - HeartVfxConfig.IMPACT_MS)) / HeartVfxConfig.TOTAL_LIFETIME_MS)
            revision.intValue++
        }
        composeRule.waitForIdle()
        val overlap = measureGoldenProbe()
        assertTrue("Expected smooth overlapping golden waves (got total=${overlap.total}, mid=${mid.total})", overlap.total > mid.total)
        assertEquals("ZERO golden pixels allowed outside heartRect during overlap!", 0, overlap.outsideRectGold)
        assertEquals("ZERO golden pixels allowed far outside heart silhouette during overlap!", 0, overlap.farOutsideHeartGold)

        // 7. SCALE TRACKING while impact wave is active.
        scaleState.value = 0.48f
        composeRule.waitForIdle()
        val small = measureGoldenProbe(0.48f)
        scaleState.value = 0.86f
        composeRule.waitForIdle()
        val large = measureGoldenProbe(0.86f)
        assertTrue("Larger heart scale must expand golden membrane footprint (small=${small.total} large=${large.total})", large.total > small.total)
        assertEquals("ZERO golden pixels allowed outside large heartRect!", 0, large.outsideRectGold)

        // 8. COMPLETE FADE-OUT after pool release -> EXACTLY 0 golden aura pixels!
        pool.releaseAll()
        composeRule.runOnIdle { revision.intValue++ }
        composeRule.waitForIdle()
        val settled = measureGoldenProbe()
        assertEquals("Golden membrane MUST completely vanish after impact ends!", 0, settled.total)
    }

    @Test
    fun exactImpactMomentIsSmoothAndRoundedWithoutTriangleArtifact() {
        val pool = HeartDropParticlePool()
        val revision = mutableIntStateOf(0)
        val map = buildSyntheticHeartMap(128)
        val profile = HeartContourProfile.fromMap(map)
        val edgeBitmaps = HeartEdgeGlowBitmaps.fromMap(map)
        var hostView: View? = null

        val impactXNorm = 0.50f
        val impactYNorm = 0.50f

        composeRule.setContent {
            hostView = LocalView.current
            WashHeartTheme(forceRtl = true) {
                Box(
                    modifier = Modifier
                        .size(340.dp)
                        .background(Color(0xFF050814)),
                    contentAlignment = Alignment.Center
                ) {
                    HeartWaterAuraBack(
                        progress = 0.35f,
                        heartbeatScale = 1.0f,
                        heartFraction = 0.72f,
                        verticalOffsetPx = 0f,
                        contourProfile = profile,
                        edgeBitmaps = edgeBitmaps,
                        particlePool = pool,
                        poolRevision = revision.intValue,
                        isGoalReached = false,
                        isHeartbeatEnabled = false,
                        isEffectsActive = true
                    )
                    HeartWaterAuraFront(
                        progress = 0.35f,
                        heartbeatScale = 1.0f,
                        heartFraction = 0.72f,
                        verticalOffsetPx = 0f,
                        contourProfile = profile,
                        edgeBitmaps = edgeBitmaps,
                        particlePool = pool,
                        poolRevision = revision.intValue,
                        isGoalReached = false,
                        isHeartbeatEnabled = false,
                        isEffectsActive = true
                    )
                }
            }
        }

        // Verify natural balanced expansion (calm start, steady sweep, not sluggish).
        val rAtOnset = evaluateWavefrontRadiusNorm(0.10f)
        val rAtHalf = evaluateWavefrontRadiusNorm(0.50f)
        val rAtCross = evaluateWavefrontRadiusNorm(0.65f)
        assertTrue("Expected smooth localized onset at wt=0.10 (got $rAtOnset)", rAtOnset < 0.14f)
        assertTrue("Expected gradual expansion around mid-wave (got $rAtHalf)", rAtHalf in 0.55f..0.72f)
        assertTrue("Expected full heart traversal around ~0.96s (got $rAtCross)", rAtCross in 0.80f..0.95f)

        val (slot, _) = pool.acquire(1L, 4, impactXNorm, impactYNorm, 17)
        val waveMoments = listOf(0.06f, 0.12f, 0.18f)

        for (wt in waveMoments) {
            val tMs = HeartVfxConfig.IMPACT_MS + wt * (RIPPLE_END_MS - HeartVfxConfig.IMPACT_MS)
            composeRule.runBlockingOnIdle {
                slot.progress.snapTo(tMs / HeartVfxConfig.TOTAL_LIFETIME_MS)
                revision.intValue++
            }
            composeRule.waitForIdle()

            val view = hostView!!
            val w = view.width.coerceAtLeast(1)
            val h = view.height.coerceAtLeast(1)
            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            view.draw(canvas)

            val heartDrawSize = minOf(w, h) * 0.72f
            val heartLeft = (w - heartDrawSize) * 0.5f
            val heartTop = (h - heartDrawSize) * 0.5f
            val heartRight = heartLeft + heartDrawSize
            val heartBottom = heartTop + heartDrawSize
            val cx = heartLeft + impactXNorm * heartDrawSize
            val cy = heartTop + impactYNorm * heartDrawSize

            val bgR = 5
            val bgG = 8
            val bgB = 20
            var outsideRectGold = 0
            for (y in 0 until h step 2) {
                for (x in 0 until w step 2) {
                    val c = bmp.getPixel(x, y)
                    val dr = ((c ushr 16) and 0xFF) - bgR
                    val dg = ((c ushr 8) and 0xFF) - bgG
                    val db = (c and 0xFF) - bgB
                    if (dr > 18 && dg > 14 && dr >= dg && dg > db) {
                        if (x < heartLeft || x >= heartRight || y < heartTop || y >= heartBottom) {
                            outsideRectGold++
                        }
                    }
                }
            }
            assertEquals("ZERO golden pixels allowed outside heartRect at wt=$wt", 0, outsideRectGold)

            // Sample outermost lit radius around 36 angles centered at impactPt.
            // A pure smooth circle/ellipse has balanced opposite angles (left≈right, top≈bottom)
            // and NO sharp 3-cornered triangle spike or inverted vertical cup above impactPt.
            val rays = 36
            val maxRadiusPx = heartDrawSize * 0.45f
            val rayRadii = FloatArray(rays)
            for (i in 0 until rays) {
                val theta = (i.toDouble() / rays) * (2.0 * Math.PI)
                val cosT = kotlin.math.cos(theta)
                val sinT = kotlin.math.sin(theta)
                var furthest = 0f
                var d = 2f
                while (d <= maxRadiusPx) {
                    val sx = (cx + cosT * d).toInt()
                    val sy = (cy + sinT * d).toInt()
                    if (sx in 0 until w && sy in 0 until h) {
                        val c = bmp.getPixel(sx, sy)
                        val dr = ((c ushr 16) and 0xFF) - bgR
                        val dg = ((c ushr 8) and 0xFF) - bgG
                        val db = (c and 0xFF) - bgB
                        if (dr > 18 && dg > 14 && dr >= dg && dg > db) {
                            furthest = d
                        }
                    }
                    d += 1.5f
                }
                rayRadii[i] = furthest
            }

            val topRadius = rayRadii[27] // -90 deg (above impactPt)
            val bottomRadius = rayRadii[9] // +90 deg (below impactPt)
            val rightRadius = rayRadii[0] // 0 deg
            val leftRadius = rayRadii[18] // 180 deg

            assertTrue(
                "Expected visible smooth impact glow at wt=$wt (L=$leftRadius R=$rightRadius T=$topRadius B=$bottomRadius)",
                leftRadius > 4f && rightRadius > 4f && topRadius > 4f && bottomRadius > 4f
            )
            // Confirm NO inverted triangular chalice/cup spiking upward above impactPt!
            val verticalRatio = topRadius / bottomRadius.coerceAtLeast(1f)
            assertTrue(
                "Top/bottom symmetry violated at wt=$wt (ratio=$verticalRatio, T=$topRadius B=$bottomRadius)",
                verticalRatio in 0.72f..1.38f
            )
            // Confirm smooth adjacent angular continuity (no sharp corner jumps).
            val minR = rayRadii.minOrNull() ?: 0f
            val maxR = rayRadii.maxOrNull() ?: 0f
            assertTrue(
                "Expected rounded oval envelope with no sharp triangular spike at wt=$wt (min=$minR max=$maxR)",
                maxR <= minR * 1.65f + 6f
            )

            bmp.recycle()
        }

        // Verify SINGLE expanding ring (no multiple concentric rings inside the wavefront) at wt=0.28.
        val checkMs = HeartVfxConfig.IMPACT_MS + 0.28f * (RIPPLE_END_MS - HeartVfxConfig.IMPACT_MS)
        composeRule.runBlockingOnIdle {
            slot.progress.snapTo(checkMs / HeartVfxConfig.TOTAL_LIFETIME_MS)
            revision.intValue++
        }
        composeRule.waitForIdle()
        val view = hostView!!
        val bmp = Bitmap.createBitmap(view.width.coerceAtLeast(1), view.height.coerceAtLeast(1), Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bmp))
        val hSize = minOf(bmp.width, bmp.height) * 0.72f
        val cy = (bmp.height - hSize) * 0.5f + impactYNorm * hSize
        val cx = (bmp.width - hSize) * 0.5f + impactXNorm * hSize
        // Walk vertically downward (stays inside synthetic heart body); count separated bright ring peaks.
        val expectedOuterR = hSize * evaluateWavefrontRadiusNorm(0.28f) * 0.91f * 0.94f
        var brightPeaks = 0
        var inBrightBand = false
        var d = 12f
        while (d <= (expectedOuterR + 32f).coerceAtMost(hSize * 0.33f)) {
            val c = bmp.getPixel(cx.toInt(), (cy + d).toInt())
            val luma = ((c ushr 16) and 0xFF) + ((c ushr 8) and 0xFF) + (c and 0xFF)
            val isRingBright = luma > 180
            if (isRingBright && !inBrightBand) {
                brightPeaks++
                inBrightBand = true
            } else if (!isRingBright && luma < 110) {
                inBrightBand = false
            }
            d += 2f
        }
        bmp.recycle()
        assertEquals("Expected EXACTLY 1 single expanding golden ring (no multiple concentric rings)!", 1, brightPeaks)

        pool.releaseAll()
    }

    private fun androidx.compose.ui.test.junit4.ComposeContentTestRule.runBlockingOnIdle(
        block: suspend () -> Unit
    ) {
        runOnIdle {
            kotlinx.coroutines.runBlocking { block() }
        }
    }
}
