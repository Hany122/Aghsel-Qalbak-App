package com.example

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.view.View
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.audio.resolveTasbihSfxRawRes
import com.example.domain.ActiveSheet
import com.example.domain.HeartAppearanceDefaults
import com.example.domain.TasbihNumberUtils
import com.example.domain.TasbihSoundOption
import com.example.domain.TasbihUiState
import com.example.ui.components.StarrySkyBackground
import com.example.ui.components.computeSkyAtmosphere
import com.example.ui.screens.MainTasbihScreen
import com.example.ui.theme.WashHeartTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.math.BigInteger
import kotlin.math.abs

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class DynamicSkyAndSoundOptionsTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun renderBitmap(view: View): Bitmap {
        val w = view.width.coerceAtLeast(1)
        val h = view.height.coerceAtLeast(1)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bmp))
        return bmp
    }

    private fun avgRegionLuminance(bmp: Bitmap, yStartFrac: Float, yEndFrac: Float): Float {
        val y0 = (bmp.height * yStartFrac).toInt().coerceIn(0, bmp.height - 1)
        val y1 = (bmp.height * yEndFrac).toInt().coerceIn(y0 + 1, bmp.height)
        var sum = 0.0
        var count = 0
        for (y in y0 until y1 step 6) {
            for (x in 0 until bmp.width step 6) {
                val c = bmp.getPixel(x, y)
                val r = Color.red(c) / 255.0
                val g = Color.green(c) / 255.0
                val b = Color.blue(c) / 255.0
                sum += 0.2126 * r + 0.7152 * g + 0.0722 * b
                count++
            }
        }
        return if (count > 0) (sum / count).toFloat() else 0f
    }

    @Test
    fun skyAtmosphereTransitionsMonotonicallyFromDeepNightToBalancedDaylight() {
        val stages = listOf(0.0f, 0.25f, 0.50f, 0.75f, 1.0f).map { computeSkyAtmosphere(it, true) }

        // Starts in deep dark night (sRGB luminance < 0.12) with visible moon & stars and dark clouds.
        assertTrue("Initial night sky must be dark (${stages[0].averageSkyLuminance})", stages[0].averageSkyLuminance < 0.10f)
        assertTrue("Initial clouds must be dark (${stages[0].averageCloudLuminance})", stages[0].averageCloudLuminance < 0.15f)
        assertEquals(1f, stages[0].starAlpha, 0.01f)
        assertEquals(1f, stages[0].moonAlpha, 0.01f)

        // Monotonically brightens sky & clouds as progress rises 0 -> 0.25 -> 0.50 -> 0.75 -> 1.0.
        for (i in 0 until stages.lastIndex) {
            assertTrue(
                "Sky luminance should rise from step $i (${stages[i].averageSkyLuminance}) to ${i + 1} (${stages[i + 1].averageSkyLuminance})",
                stages[i + 1].averageSkyLuminance > stages[i].averageSkyLuminance
            )
            assertTrue(
                "Cloud luminance should rise from step $i (${stages[i].averageCloudLuminance}) to ${i + 1} (${stages[i + 1].averageCloudLuminance})",
                stages[i + 1].averageCloudLuminance > stages[i].averageCloudLuminance
            )
        }

        // Mid-stage dawn/sunrise glow and soft atmospheric mist peak gently during sunrise.
        assertTrue(
            "Horizon dawn glow at 50% should exceed initial night glow",
            stages[2].horizonGlowAlpha > stages[0].horizonGlowAlpha + 0.30f
        )
        assertTrue(
            "Soft dawn mist at sunrise should exceed night (${stages[2].dawnMistAlpha})",
            stages[2].dawnMistAlpha > stages[0].dawnMistAlpha + 0.12f
        )
        assertTrue(
            "Rising sun climbs upward from horizon toward morning sky",
            stages[4].sunCenterYFraction < stages[2].sunCenterYFraction
        )

        // Full daylight is soft, balanced, not blown-out harsh white, with stars/moon faded out.
        assertTrue("Daylight sky should be bright yet soft (${stages[4].averageSkyLuminance})", stages[4].averageSkyLuminance in 0.45f..0.88f)
        assertTrue("Daylight clouds should be bright luminous soft white (${stages[4].averageCloudLuminance})", stages[4].averageCloudLuminance > 0.65f)
        assertEquals(0f, stages[4].starAlpha, 0.01f)
        assertEquals(0f, stages[4].moonAlpha, 0.01f)

        // Resetting back to 0 returns exactly to night state.
        assertEquals(stages[0].zenithColor, computeSkyAtmosphere(0f, true).zenithColor)
    }

    @Test
    fun skyProgressionMatchesUnlimitedBigIntegerTargetsIdentically() {
        val ratioSmall = TasbihNumberUtils.exactProgress(
            BigInteger.valueOf(50L),
            BigInteger.valueOf(100L)
        )
        val ratioHuge = TasbihNumberUtils.exactProgress(
            BigInteger("5000000000"),
            BigInteger("10000000000")
        )
        assertEquals(0.5f, ratioSmall, 0.001f)
        assertEquals(ratioSmall, ratioHuge, 0.001f)
        assertEquals(
            computeSkyAtmosphere(ratioSmall).zenithColor,
            computeSkyAtmosphere(ratioHuge).zenithColor
        )
    }

    @Test
    fun nativeRenderVerifiesDaylightBrighteningAndParallaxCloudMovement() {
        val progressState = mutableStateOf(0f)
        val driftState = mutableStateOf(0.0f)
        var hostView: View? = null

        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            hostView = LocalView.current
            WashHeartTheme(forceRtl = true) {
                StarrySkyBackground(
                    progress = progressState.value,
                    isNightModeEnabled = true,
                    cloudDriftOverride = driftState.value,
                    modifier = Modifier.size(width = 411.dp, height = 915.dp)
                )
            }
        }
        composeRule.mainClock.advanceTimeBy(64L)
        val nightBmp = renderBitmap(requireNotNull(hostView))

        // Advance progress to 0.5 (Dawn/Sunrise) and settle animateFloatAsState (520ms).
        progressState.value = 0.5f
        composeRule.mainClock.advanceTimeBy(700L)
        val dawnBmp = renderBitmap(requireNotNull(hostView))

        // Advance progress to 1.0 (Full soft daylight) and settle.
        progressState.value = 1.0f
        composeRule.mainClock.advanceTimeBy(700L)
        val dayBmp = renderBitmap(requireNotNull(hostView))

        val nightSkyLum = avgRegionLuminance(nightBmp, 0.05f, 0.45f)
        val dawnSkyLum = avgRegionLuminance(dawnBmp, 0.05f, 0.45f)
        val daySkyLum = avgRegionLuminance(dayBmp, 0.05f, 0.45f)

        assertTrue("Night upper sky should be dark ($nightSkyLum)", nightSkyLum < 0.13f)
        assertTrue("Dawn upper sky ($dawnSkyLum) should brighten over night ($nightSkyLum)", dawnSkyLum > nightSkyLum + 0.08f)
        assertTrue("Day upper sky ($daySkyLum) should brighten over dawn ($dawnSkyLum)", daySkyLum > dawnSkyLum + 0.15f)

        val nightCloudLum = avgRegionLuminance(nightBmp, 0.80f, 0.96f)
        val dayCloudLum = avgRegionLuminance(dayBmp, 0.80f, 0.96f)
        assertTrue("Clouds must brighten substantially from night ($nightCloudLum) to day ($dayCloudLum)", dayCloudLum > nightCloudLum + 0.40f)

        // Move cloud parallax drift offset and verify lower cloud region actually shifts while upper sky stays calm.
        driftState.value = 0.42f
        composeRule.mainClock.advanceTimeBy(48L)
        val shiftedDayBmp = renderBitmap(requireNotNull(hostView))

        var cloudDiff = 0L
        val y0 = (dayBmp.height * 0.78f).toInt()
        val y1 = (dayBmp.height * 0.98f).toInt()
        for (y in y0 until y1 step 6) {
            for (x in 0 until dayBmp.width step 6) {
                val c1 = dayBmp.getPixel(x, y)
                val c2 = shiftedDayBmp.getPixel(x, y)
                cloudDiff += abs(Color.red(c1) - Color.red(c2)) +
                    abs(Color.green(c1) - Color.green(c2)) +
                    abs(Color.blue(c1) - Color.blue(c2))
            }
        }
        assertTrue("Lower clouds must shift horizontally with parallax drift (diff=$cloudDiff)", cloudDiff > 2000L)
        composeRule.mainClock.autoAdvance = true
    }

    @Test
    fun allUploadedSfxResourcesArePackagedAndMappedProperly() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertNull(resolveTasbihSfxRawRes(TasbihSoundOption.SOFT_CLICK))

        listOf(
            TasbihSoundOption.WATER_DROP_DEFAULT,
            TasbihSoundOption.WATER_DRIP_SINGLE,
            TasbihSoundOption.WATER_DRIPS_SOFT,
            TasbihSoundOption.EMBER_EXTINGUISH,
            TasbihSoundOption.STEAM_EXTINGUISH,
            TasbihSoundOption.MATCH_SIZZLE
        ).forEach { option ->
            val resId = resolveTasbihSfxRawRes(option)
            assertNotNull("Expected raw resource mapping for $option", resId)
            val bytes = context.resources.openRawResource(resId!!).use { it.readBytes() }
            assertTrue("Expected packaged MP3 for $option to be non-empty", bytes.size > 10_000)
        }
    }

    @Test
    fun defaultHeartScaleIsGiantAndSettingsShowsAllSevenSoundOptions() {
        assertEquals(1.60f, HeartAppearanceDefaults.DEFAULT_SCALE, 0.001f)
        assertEquals(0.62f, HeartAppearanceDefaults.BASE_HEART_FRACTION, 0.001f)
        assertEquals(1.60f, TasbihUiState().heartScale, 0.001f)
        assertEquals(TasbihSoundOption.WATER_DROP_DEFAULT, TasbihUiState().tasbihSoundOption)
        assertEquals(TasbihSoundOption.WATER_DROP_DEFAULT, TasbihSoundOption.fromId(null))

        var selected: TasbihSoundOption? = null
        var previewed: TasbihSoundOption? = null
        composeRule.setContent {
            WashHeartTheme(forceRtl = true) {
                MainTasbihScreen(
                    uiState = TasbihUiState(
                        activeSheet = ActiveSheet.Settings,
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
                    onSelectTasbihSoundOption = { selected = it },
                    onPreviewTasbihSoundOption = { previewed = it },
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
        composeRule.onNodeWithTag("tasbih_sound_options_card").assertExists()
        composeRule.onNodeWithTag("sound_option_water_drop_default").assertExists()
        composeRule.onNodeWithTag("sound_option_water_drip_single").assertExists()
        composeRule.onNodeWithTag("sound_option_water_drips_soft").assertExists()
        composeRule.onNodeWithTag("sound_option_soft_click").assertExists()
        composeRule.onNodeWithTag("sound_option_ember_extinguish").assertExists()
        composeRule.onNodeWithTag("sound_option_steam_extinguish").assertExists()
        composeRule.onNodeWithTag("sound_option_match_sizzle").performScrollTo().performClick()
        composeRule.waitForIdle()

        assertEquals(TasbihSoundOption.MATCH_SIZZLE, selected)
        assertEquals(TasbihSoundOption.MATCH_SIZZLE, previewed)
    }
}
