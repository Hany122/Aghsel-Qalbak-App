package com.example

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.view.View
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.test.core.app.ApplicationProvider
import com.example.domain.TasbihUiState
import com.example.ui.components.BrandSplashScreen
import com.example.ui.components.HeartVfxConfig
import com.example.ui.components.TransformingHeart
import com.example.ui.screens.MainTasbihScreen
import com.example.ui.theme.WashHeartTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.math.BigInteger

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class BrandIdentityAndSplashTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun renderBitmap(view: View): Bitmap {
        val w = view.width.coerceAtLeast(1)
        val h = view.height.coerceAtLeast(1)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bmp))
        return bmp
    }

    @Test
    fun brandPaletteColorsAndDrawablesResolveProperly() {
        val context = ApplicationProvider.getApplicationContext<Context>()

        assertEquals(0xFF0B1020.toInt(), ContextCompat.getColor(context, R.color.brand_deep_night_navy))
        assertEquals(0xFF18355A.toInt(), ContextCompat.getColor(context, R.color.brand_deep_blue))
        assertEquals(0xFFF8E6C8.toInt(), ContextCompat.getColor(context, R.color.brand_warm_gold))
        assertEquals(0xFFC01F3E.toInt(), ContextCompat.getColor(context, R.color.brand_heart_crimson))
        assertEquals(0xFF7FD3FF.toInt(), ContextCompat.getColor(context, R.color.brand_water_blue))

        listOf(
            R.drawable.ic_launcher_background,
            R.drawable.ic_launcher_foreground,
            R.drawable.ic_launcher_monochrome,
            R.drawable.ic_stat_wash_heart,
            R.drawable.ic_splash_system_icon,
            R.drawable.img_splash_heart_layer,
            R.drawable.splash_window_background,
            R.drawable.img_launcher_fg
        ).forEach { resId ->
            assertNotNull("Expected drawable resource $resId to load", ContextCompat.getDrawable(context, resId))
        }

        // Verify instant native splash heart layer has transparent corners (no pink/black box edge).
        val unscaledOpts = BitmapFactory.Options().apply { inScaled = false }
        val splashHeartBmp = BitmapFactory.decodeResource(
            context.resources,
            R.drawable.img_splash_heart_layer,
            unscaledOpts
        )
        assertEquals(512, splashHeartBmp.width)
        assertEquals(512, splashHeartBmp.height)
        assertEquals(0, Color.alpha(splashHeartBmp.getPixel(2, 2)))
        assertTrue(Color.alpha(splashHeartBmp.getPixel(256, 280)) > 200)
    }

    @Test
    fun allFiveDensityMipmapsAreValidPngsWithCircularRoundIconsAndNoWebpDuplicates() {
        val resRoot = File("src/main/res").takeIf { it.exists() } ?: File("app/src/main/res")
        assertTrue("Expected res directory to exist", resRoot.exists())

        val specs = listOf(
            "mipmap-mdpi" to 48,
            "mipmap-hdpi" to 72,
            "mipmap-xhdpi" to 96,
            "mipmap-xxhdpi" to 144,
            "mipmap-xxxhdpi" to 192
        )

        specs.forEach { (dirName, expectedSize) ->
            val dir = File(resRoot, dirName)
            assertFalse("Stale webp should not exist in $dirName", File(dir, "ic_launcher.webp").exists())
            assertFalse("Stale round webp should not exist in $dirName", File(dir, "ic_launcher_round.webp").exists())

            val sqFile = File(dir, "ic_launcher.png")
            val rdFile = File(dir, "ic_launcher_round.png")
            assertTrue("Missing ${sqFile.path}", sqFile.exists())
            assertTrue("Missing ${rdFile.path}", rdFile.exists())

            val sqBmp = BitmapFactory.decodeFile(sqFile.absolutePath)
            val rdBmp = BitmapFactory.decodeFile(rdFile.absolutePath)
            assertEquals("Unexpected width for $dirName", expectedSize, sqBmp.width)
            assertEquals("Unexpected height for $dirName", expectedSize, sqBmp.height)
            assertEquals("Unexpected round width for $dirName", expectedSize, rdBmp.width)
            assertEquals("Unexpected round height for $dirName", expectedSize, rdBmp.height)

            // Verify square launcher matches Deep Night Navy corner and round launcher has transparent corner.
            val cornerSq = sqBmp.getPixel(1, 1)
            assertTrue(
                "Square icon corner should be opaque deep navy in $dirName",
                Color.alpha(cornerSq) == 255 && Color.red(cornerSq) < 25 && Color.blue(cornerSq) < 50
            )
            assertEquals(
                "Round icon corner must be transparent in $dirName",
                0,
                Color.alpha(rdBmp.getPixel(0, 0))
            )
        }
    }

    @Test
    fun brandSplashAnimatesSmoothlyWaitsForReadinessAndRevealsLiveCounterWithoutReset() {
        val readyState = mutableStateOf(false)
        var finished = false
        var hostView: View? = null

        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            hostView = LocalView.current
            WashHeartTheme(forceRtl = true) {
                Box(modifier = Modifier.size(width = 411.dp, height = 915.dp)) {
                    MainTasbihScreen(
                        uiState = TasbihUiState(
                            currentCount = BigInteger.valueOf(42L),
                            targetCount = BigInteger.valueOf(100L),
                            isLoaded = readyState.value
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
                    if (!finished) {
                        BrandSplashScreen(
                            isAppReady = readyState.value,
                            onFinished = { finished = true }
                        )
                    }
                }
            }
        }

        // Immediately at t=0: Deep Night Navy atmospheric gradient (NO white flash & NO pure black gap!).
        composeRule.mainClock.advanceTimeBy(16L)
        composeRule.onNodeWithTag("brand_splash_heart").assertIsDisplayed()
        val firstFrame = renderBitmap(requireNotNull(hostView))
        val corner = firstFrame.getPixel(10, 10)
        assertTrue(
            "Splash first frame must be deep night navy, not white flash or flat black (R=${Color.red(corner)}, G=${Color.green(corner)}, B=${Color.blue(corner)})",
            Color.red(corner) in 5..30 && Color.green(corner) in 10..35 && Color.blue(corner) in 22..55
        )
        val centerFirst = firstFrame.getPixel(firstFrame.width / 2, (firstFrame.height * 0.44f).toInt())
        assertTrue(
            "Splash center on frame 1 should already carry heart/atmospheric glow, not flat black (R=${Color.red(centerFirst)}, G=${Color.green(centerFirst)}, B=${Color.blue(centerFirst)})",
            Color.red(centerFirst) + Color.green(centerFirst) + Color.blue(centerFirst) > 60
        )

        // Mid-reveal: anatomical heart and vocalized title are rendered cleanly.
        composeRule.mainClock.advanceTimeBy(1100L)
        composeRule.onNodeWithTag("brand_splash_heart").assertIsDisplayed()
        composeRule.onNodeWithTag("brand_splash_title")
            .assertIsDisplayed()
            .assertTextEquals("اغْسِلْ قَلْبَكَ")
        val revealedFrame = renderBitmap(requireNotNull(hostView))

        // Verify pixels in center changed significantly (heart & crimson/water glow revealed smoothly).
        var centerDiff = 0L
        val cx0 = (firstFrame.width * 0.25f).toInt()
        val cx1 = (firstFrame.width * 0.75f).toInt()
        val cy0 = (firstFrame.height * 0.25f).toInt()
        val cy1 = (firstFrame.height * 0.65f).toInt()
        for (y in cy0 until cy1 step 8) {
            for (x in cx0 until cx1 step 8) {
                val c1 = firstFrame.getPixel(x, y)
                val c2 = revealedFrame.getPixel(x, y)
                centerDiff += kotlin.math.abs(Color.red(c1) - Color.red(c2)) +
                    kotlin.math.abs(Color.green(c1) - Color.green(c2)) +
                    kotlin.math.abs(Color.blue(c1) - Color.blue(c2))
            }
        }
        assertTrue("Splash center should reveal heart and ripples smoothly (diff=$centerDiff)", centerDiff > 5000L)

        // Still comfortably visible at t ≈ 2.6s so users can read «اغْسِلْ قَلْبَكَ» calmly.
        readyState.value = true
        composeRule.mainClock.advanceTimeBy(1500L) // t ≈ 2616ms
        assertFalse("Splash should remain steady during reading hold (~2.6s)", finished)
        composeRule.onNodeWithTag("brand_splash_title")
            .assertIsDisplayed()
            .assertTextEquals("اغْسِلْ قَلْبَكَ")

        // Still not done before 3.24s hold ends.
        composeRule.mainClock.advanceTimeBy(550L) // t ≈ 3166ms
        assertFalse("Splash should not exit before ~3.24s reading hold completes", finished)

        // Smooth fade exit finishes right around 3.72s (inside 3.5s..4.0s target window).
        composeRule.mainClock.advanceTimeBy(800L) // t ≈ 3966ms
        composeRule.waitForIdle()
        assertTrue("Splash should finish smoothly around 3.72s once ready", finished)
        composeRule.onNodeWithText("42").assertExists()

        composeRule.mainClock.autoAdvance = true
    }

    @Test
    @Config(sdk = [36], qualifiers = "w360dp-h640dp-xhdpi")
    fun brandSplashRendersCleanlyOnCompactPhoneScreen() {
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            WashHeartTheme(forceRtl = true) {
                BrandSplashScreen(
                    isAppReady = false,
                    onFinished = {},
                    modifier = Modifier.size(width = 360.dp, height = 640.dp)
                )
            }
        }
        composeRule.mainClock.advanceTimeBy(1200L)
        composeRule.onNodeWithTag("brand_splash_heart").assertIsDisplayed()
        composeRule.onNodeWithTag("brand_splash_title").assertIsDisplayed()
        composeRule.onNodeWithTag("brand_splash_subtitle").assertIsDisplayed()
        composeRule.mainClock.autoAdvance = true
    }

    @Test
    fun transformingHeartTriggersCelebrationFinishedOnlyAfterFullRevivalCompletes() {
        val pulseState = mutableStateOf(0L)
        val progressState = mutableStateOf(0.5f)
        val goalState = mutableStateOf(false)
        var finishedCalls = 0

        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            WashHeartTheme(forceRtl = true) {
                TransformingHeart(
                    progress = progressState.value,
                    pulseTick = pulseState.value,
                    isGoalReached = goalState.value,
                    healingSpots = emptyList(),
                    isEffectsActive = true,
                    onCelebrationFinished = { finishedCalls++ },
                    modifier = Modifier.size(320.dp)
                )
            }
        }
        composeRule.mainClock.advanceTimeBy(48L)

        // Trigger goal completion tap.
        progressState.value = 1.0f
        goalState.value = true
        pulseState.value = 1L

        // Mid-drop & mid-celebration: dialog callback MUST NOT have fired yet.
        composeRule.mainClock.advanceTimeBy(HeartVfxConfig.IMPACT_MS.toLong() + 400L)
        assertEquals(0, finishedCalls)

        composeRule.mainClock.advanceTimeBy(HeartVfxConfig.REVIVAL_LIFETIME_MS.toLong() / 2L)
        assertEquals(0, finishedCalls)

        // After full drop + full revival completes naturally: fires strictly once!
        composeRule.mainClock.advanceTimeBy(HeartVfxConfig.REVIVAL_LIFETIME_MS.toLong())
        composeRule.waitForIdle()
        assertEquals(1, finishedCalls)

        // Recomposition/idle time must never re-fire celebration finished.
        composeRule.mainClock.advanceTimeBy(1000L)
        assertEquals(1, finishedCalls)

        composeRule.mainClock.autoAdvance = true
    }
}
