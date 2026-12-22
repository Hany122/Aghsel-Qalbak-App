package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.audio.AudioPlaybackOptions
import com.example.audio.TasbihAudioRouting
import com.example.audio.TickVoiceAction
import com.example.domain.TasbihStatisticsCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class IstighfarAudioRoutingTest {

    private fun options(
        istighfarEnabled: Boolean = true,
        dhikrVoiceEnabled: Boolean = false,
        voicePromptEnabled: Boolean = false,
        volume: Float = 0.75f,
        customAudioUri: String? = null
    ) = AudioPlaybackOptions(
        vibrationEnabled = true,
        clickSoundEnabled = false,
        dhikrVoiceEnabled = dhikrVoiceEnabled,
        istighfarChantEnabled = istighfarEnabled,
        voicePromptEnabled = voicePromptEnabled,
        volume = volume,
        customAudioUri = customAudioUri
    )

    @Test
    fun isIstighfarMatchesWithAndWithoutDiacriticsAndRejectsOtherAdhkar() {
        assertTrue(TasbihStatisticsCalculator.isIstighfar("أستغفر الله"))
        assertTrue(TasbihStatisticsCalculator.isIstighfar("أَسْتَغْفِرُ اللهَ"))
        assertTrue(TasbihStatisticsCalculator.isIstighfar("استغفر الله العظيم"))
        assertTrue(TasbihStatisticsCalculator.isIstighfar("اَسْتَغْفِرُ اللَّهَ وَأَتُوبُ إِلَيْهِ"))
        assertTrue(TasbihStatisticsCalculator.isIstighfar("استغفار"))

        assertFalse(TasbihStatisticsCalculator.isIstighfar("سبحان الله"))
        assertFalse(TasbihStatisticsCalculator.isIstighfar("الحمد لله"))
        assertFalse(TasbihStatisticsCalculator.isIstighfar("الله أكبر"))
        assertFalse(TasbihStatisticsCalculator.isIstighfar("لا إله إلا الله"))
        assertFalse(TasbihStatisticsCalculator.isIstighfar("سبحان الله وبحمده"))
        assertFalse(TasbihStatisticsCalculator.isIstighfar("اللهم صل وسلم على نبينا محمد"))
        assertFalse(TasbihStatisticsCalculator.isIstighfar("لا حول ولا قوة إلا بالله"))
    }

    @Test
    fun bundledIstighfarPlaysOnlyForIstighfarWhenToggleEnabled() {
        // Manual tap on Istighfar with toggle ON -> plays bundled MP3 even without TTS.
        assertEquals(
            TickVoiceAction.BUNDLED_ISTIGHFAR_CHANT,
            TasbihAudioRouting.resolveTickVoiceAction(
                dhikrText = "أستغفر الله",
                options = options(istighfarEnabled = true),
                isAutoPlay = false,
                count = 1,
                ttsAvailable = false
            )
        )

        // Auto-play tick on diacritized Istighfar -> plays bundled MP3 on every tick.
        assertEquals(
            TickVoiceAction.BUNDLED_ISTIGHFAR_CHANT,
            TasbihAudioRouting.resolveTickVoiceAction(
                dhikrText = "أَسْتَغْفِرُ اللهَ",
                options = options(istighfarEnabled = true, customAudioUri = "content://other/audio.mp3"),
                isAutoPlay = true,
                count = 7,
                ttsAvailable = true
            )
        )

        // Non-Istighfar dhikr with toggle ON -> NEVER plays bundled Istighfar MP3.
        listOf(
            "سبحان الله",
            "الحمد لله",
            "الله أكبر",
            "اللهم صل وسلم على نبينا محمد"
        ).forEach { dhikr ->
            assertEquals(
                TickVoiceAction.NONE,
                TasbihAudioRouting.resolveTickVoiceAction(
                    dhikrText = dhikr,
                    options = options(istighfarEnabled = true),
                    isAutoPlay = false,
                    count = 3,
                    ttsAvailable = true
                )
            )
        }
    }

    @Test
    fun toggleOffOrMutedNeverPlaysBundledIstighfar() {
        assertEquals(
            TickVoiceAction.NONE,
            TasbihAudioRouting.resolveTickVoiceAction(
                dhikrText = "أستغفر الله",
                options = options(istighfarEnabled = false),
                isAutoPlay = false,
                count = 1,
                ttsAvailable = true
            )
        )

        assertEquals(
            TickVoiceAction.NONE,
            TasbihAudioRouting.resolveTickVoiceAction(
                dhikrText = "أستغفر الله",
                options = options(istighfarEnabled = true, volume = 0f),
                isAutoPlay = true,
                count = 1,
                ttsAvailable = true
            )
        )
    }

    @Test
    fun nonIstighfarDhikrStillSupportsTtsAndCustomAudioWhenEnabled() {
        assertEquals(
            TickVoiceAction.TTS_DHIKR,
            TasbihAudioRouting.resolveTickVoiceAction(
                dhikrText = "سبحان الله",
                options = options(istighfarEnabled = true, dhikrVoiceEnabled = true),
                isAutoPlay = false,
                count = 1,
                ttsAvailable = true
            )
        )

        assertEquals(
            TickVoiceAction.CUSTOM_AUDIO,
            TasbihAudioRouting.resolveTickVoiceAction(
                dhikrText = "الحمد لله",
                options = options(
                    istighfarEnabled = true,
                    dhikrVoiceEnabled = true,
                    customAudioUri = "content://media/audio.mp3"
                ),
                isAutoPlay = false,
                count = 2,
                ttsAvailable = false
            )
        )
    }

    @Test
    fun bundledIstighfarRawResourceIsPackagedAndNonEmpty() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val bytes = context.resources.openRawResource(R.raw.istighfar_chant).use { it.readBytes() }
        assertTrue("Expected bundled MP3 resource to be non-empty", bytes.size > 10_000)
    }
}
