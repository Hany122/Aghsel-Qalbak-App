package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.speech.tts.TextToSpeech
import com.example.R
import com.example.domain.TasbihSoundOption
import com.example.domain.TasbihStatisticsCalculator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

data class AudioPlaybackOptions(
    val vibrationEnabled: Boolean,
    val clickSoundEnabled: Boolean,
    val dhikrVoiceEnabled: Boolean,
    val istighfarChantEnabled: Boolean,
    val voicePromptEnabled: Boolean,
    val volume: Float,
    val customAudioUri: String?,
    val soundOption: TasbihSoundOption = TasbihSoundOption.WATER_DROP_DEFAULT
)

enum class TickVoiceAction {
    NONE,
    BUNDLED_ISTIGHFAR_CHANT,
    CUSTOM_AUDIO,
    TTS_DHIKR
}

object TasbihAudioRouting {
    fun resolveTickVoiceAction(
        dhikrText: String,
        options: AudioPlaybackOptions,
        isAutoPlay: Boolean,
        count: Int,
        ttsAvailable: Boolean
    ): TickVoiceAction {
        val vol = options.volume.coerceIn(0f, 1f)
        if (vol <= 0.01f) return TickVoiceAction.NONE

        // Bundled "استغفر الله" recording plays ONLY for Istighfar dhikr when enabled.
        if (options.istighfarChantEnabled && TasbihStatisticsCalculator.isIstighfar(dhikrText)) {
            return TickVoiceAction.BUNDLED_ISTIGHFAR_CHANT
        }

        val shouldSpeakPrompt = isAutoPlay && options.voicePromptEnabled && (count == 1 || count % 10 == 0)
        if (options.dhikrVoiceEnabled || shouldSpeakPrompt) {
            return if (!options.customAudioUri.isNullOrBlank()) {
                TickVoiceAction.CUSTOM_AUDIO
            } else if (ttsAvailable) {
                TickVoiceAction.TTS_DHIKR
            } else {
                TickVoiceAction.NONE
            }
        }
        return TickVoiceAction.NONE
    }
}

interface TasbihFeedbackPlayer {
    val ttsAvailable: StateFlow<Boolean>
    fun onTick(dhikrText: String, options: AudioPlaybackOptions, isAutoPlay: Boolean, count: Int)
    fun onGoalReached(dhikrText: String, options: AudioPlaybackOptions)
    fun speakPrompt(text: String, volume: Float, customAudioUri: String?)
    fun playIstighfarPreview(volume: Float) = Unit
    fun playSoundEffectPreview(option: TasbihSoundOption, volume: Float) = Unit
    fun stopAudio()
    fun release()
}

fun resolveTasbihSfxRawRes(option: TasbihSoundOption): Int? = when (option) {
    TasbihSoundOption.WATER_DROP_DEFAULT -> R.raw.sfx_water_drop_default
    TasbihSoundOption.WATER_DRIP_SINGLE -> R.raw.sfx_water_drip_single
    TasbihSoundOption.WATER_DRIPS_SOFT -> R.raw.sfx_water_drips_soft
    TasbihSoundOption.SOFT_CLICK -> null
    TasbihSoundOption.EMBER_EXTINGUISH -> R.raw.sfx_ember_extinguish
    TasbihSoundOption.STEAM_EXTINGUISH -> R.raw.sfx_steam_extinguish
    TasbihSoundOption.MATCH_SIZZLE -> R.raw.sfx_match_sizzle
}

class AndroidTasbihFeedbackPlayer(
    context: Context
) : TasbihFeedbackPlayer, TextToSpeech.OnInitListener {

    private val appContext = context.applicationContext
    private val soundScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val _ttsAvailable = MutableStateFlow(false)
    override val ttsAvailable: StateFlow<Boolean> = _ttsAvailable.asStateFlow()

    private var tts: TextToSpeech? = null
    private var mediaPlayer: MediaPlayer? = null

    private val istighfarPlayerLock = Any()
    private var istighfarPlayer: MediaPlayer? = null

    private val sfxPlayersLock = Any()
    private val sfxPlayers = mutableMapOf<TasbihSoundOption, MediaPlayer>()

    private val tickPcm: ShortArray by lazy { generateBeadClickPcm(sampleRate = 22050) }
    private val chimePcm: ShortArray by lazy { generateCompletionChimePcm(sampleRate = 22050) }

    init {
        preloadDefaultDropletSfx()
        try {
            tts = TextToSpeech(appContext, this)
        } catch (_: Exception) {
            _ttsAvailable.value = false
        }
    }

    private fun preloadDefaultDropletSfx() {
        val defaultOption = TasbihSoundOption.WATER_DROP_DEFAULT
        val rawRes = resolveTasbihSfxRawRes(defaultOption) ?: return
        soundScope.launch {
            synchronized(sfxPlayersLock) {
                if (sfxPlayers[defaultOption] == null) {
                    createPreparedSfxPlayer(defaultOption, rawRes)?.let { player ->
                        sfxPlayers[defaultOption] = player
                    }
                }
            }
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val engine = tts ?: return
            val arabicLocale = Locale.forLanguageTag("ar")
            val langResult = engine.setLanguage(arabicLocale)
            val usable = langResult != TextToSpeech.LANG_MISSING_DATA &&
                langResult != TextToSpeech.LANG_NOT_SUPPORTED
            engine.setSpeechRate(0.95f)
            engine.setPitch(1.0f)
            _ttsAvailable.value = usable
        } else {
            _ttsAvailable.value = false
        }
    }

    override fun onTick(
        dhikrText: String,
        options: AudioPlaybackOptions,
        isAutoPlay: Boolean,
        count: Int
    ) {
        val vol = options.volume.coerceIn(0f, 1f)
        if (options.vibrationEnabled) vibrateTick()
        if (options.clickSoundEnabled && vol > 0.01f) {
            playTasbihClickOrEffect(options.soundOption, vol)
        }

        val action = TasbihAudioRouting.resolveTickVoiceAction(
            dhikrText = dhikrText,
            options = options,
            isAutoPlay = isAutoPlay,
            count = count,
            ttsAvailable = _ttsAvailable.value
        )
        when (action) {
            TickVoiceAction.BUNDLED_ISTIGHFAR_CHANT -> playBundledIstighfarChant(vol)
            TickVoiceAction.CUSTOM_AUDIO -> options.customAudioUri?.let { playCustomAudio(it, vol) }
            TickVoiceAction.TTS_DHIKR -> speakText(dhikrText, vol, queueMode = TextToSpeech.QUEUE_FLUSH)
            TickVoiceAction.NONE -> Unit
        }
    }

    override fun onGoalReached(dhikrText: String, options: AudioPlaybackOptions) {
        val vol = options.volume.coerceIn(0f, 1f)
        if (options.vibrationEnabled) vibrateCompletion()
        if (options.clickSoundEnabled && vol > 0.01f) {
            playPcmAsync(chimePcm, sampleRate = 22050, volume = vol)
        }
        when {
            (options.dhikrVoiceEnabled || options.voicePromptEnabled) && vol > 0.01f && _ttsAvailable.value -> {
                speakText("ما شاء الله، أتممت وردك", vol, queueMode = TextToSpeech.QUEUE_FLUSH)
            }
            options.istighfarChantEnabled &&
                TasbihStatisticsCalculator.isIstighfar(dhikrText) &&
                vol > 0.01f -> {
                playBundledIstighfarChant(vol)
            }
        }
    }

    override fun speakPrompt(text: String, volume: Float, customAudioUri: String?) {
        val vol = volume.coerceIn(0f, 1f)
        if (vol <= 0.01f) return
        if (!customAudioUri.isNullOrBlank()) {
            playCustomAudio(customAudioUri, vol)
        } else if (_ttsAvailable.value) {
            speakText(text, vol, queueMode = TextToSpeech.QUEUE_FLUSH)
        }
    }

    override fun playIstighfarPreview(volume: Float) {
        val vol = volume.coerceIn(0f, 1f)
        if (vol <= 0.01f) return
        playBundledIstighfarChant(vol)
    }

    override fun playSoundEffectPreview(option: TasbihSoundOption, volume: Float) {
        val vol = volume.coerceIn(0f, 1f).takeIf { it > 0.01f } ?: 0.75f
        playTasbihClickOrEffect(option, vol)
    }

    override fun stopAudio() {
        try {
            tts?.stop()
        } catch (_: Exception) {
        }
        releaseMediaPlayer()
        stopIstighfarPlayer()
        stopSfxPlayers()
    }

    override fun release() {
        stopAudio()
        releaseIstighfarPlayer()
        releaseSfxPlayers()
        try {
            tts?.shutdown()
        } catch (_: Exception) {
        }
        tts = null
    }

    private fun speakText(text: String, volume: Float, queueMode: Int) {
        try {
            val params = Bundle().apply {
                putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, volume)
            }
            tts?.speak(text, queueMode, params, "tasbih_${System.currentTimeMillis()}")
        } catch (_: Exception) {
            // Gracefully ignore when TTS service is busy or unavailable.
        }
    }

    private fun playBundledIstighfarChant(volume: Float) {
        soundScope.launch {
            synchronized(istighfarPlayerLock) {
                try {
                    val player = istighfarPlayer ?: createPreparedIstighfarPlayer() ?: return@synchronized
                    istighfarPlayer = player
                    try {
                        if (player.isPlaying) {
                            player.pause()
                        }
                    } catch (_: Exception) {
                    }
                    player.seekTo(0)
                    player.setVolume(volume, volume)
                    player.start()
                } catch (_: Exception) {
                    releaseIstighfarPlayerLocked()
                    try {
                        val recreated = createPreparedIstighfarPlayer() ?: return@synchronized
                        istighfarPlayer = recreated
                        recreated.setVolume(volume, volume)
                        recreated.start()
                    } catch (_: Exception) {
                        releaseIstighfarPlayerLocked()
                    }
                }
            }
        }
    }

    private fun createPreparedIstighfarPlayer(): MediaPlayer? {
        return try {
            val player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                appContext.resources.openRawResourceFd(R.raw.istighfar_chant).use { afd ->
                    setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                }
                setOnErrorListener { mp, _, _ ->
                    synchronized(istighfarPlayerLock) {
                        try {
                            mp.release()
                        } catch (_: Exception) {
                        }
                        if (istighfarPlayer === mp) {
                            istighfarPlayer = null
                        }
                    }
                    true
                }
                prepare()
            }
            player
        } catch (_: Exception) {
            null
        }
    }

    private fun stopIstighfarPlayer() {
        synchronized(istighfarPlayerLock) {
            val player = istighfarPlayer ?: return
            try {
                if (player.isPlaying) {
                    player.pause()
                }
                player.seekTo(0)
            } catch (_: Exception) {
                releaseIstighfarPlayerLocked()
            }
        }
    }

    private fun releaseIstighfarPlayer() {
        synchronized(istighfarPlayerLock) {
            releaseIstighfarPlayerLocked()
        }
    }

    private fun releaseIstighfarPlayerLocked() {
        try {
            istighfarPlayer?.release()
        } catch (_: Exception) {
        }
        istighfarPlayer = null
    }

    private fun playTasbihClickOrEffect(option: TasbihSoundOption, volume: Float) {
        val rawRes = resolveTasbihSfxRawRes(option)
        if (rawRes == null) {
            playPcmAsync(tickPcm, sampleRate = 22050, volume = volume)
            return
        }
        soundScope.launch {
            synchronized(sfxPlayersLock) {
                try {
                    val player = sfxPlayers[option]
                        ?: createPreparedSfxPlayer(option, rawRes)
                        ?: return@synchronized
                    sfxPlayers[option] = player
                    try {
                        if (player.isPlaying) {
                            player.pause()
                        }
                    } catch (_: Exception) {
                    }
                    player.seekTo(0)
                    player.setVolume(volume, volume)
                    player.start()
                } catch (_: Exception) {
                    releaseSfxPlayerLocked(option)
                    try {
                        val recreated = createPreparedSfxPlayer(option, rawRes) ?: return@synchronized
                        sfxPlayers[option] = recreated
                        recreated.setVolume(volume, volume)
                        recreated.start()
                    } catch (_: Exception) {
                        releaseSfxPlayerLocked(option)
                    }
                }
            }
        }
    }

    private fun createPreparedSfxPlayer(option: TasbihSoundOption, rawRes: Int): MediaPlayer? {
        return try {
            MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                appContext.resources.openRawResourceFd(rawRes).use { afd ->
                    setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                }
                setOnErrorListener { mp, _, _ ->
                    synchronized(sfxPlayersLock) {
                        try {
                            mp.release()
                        } catch (_: Exception) {
                        }
                        if (sfxPlayers[option] === mp) {
                            sfxPlayers.remove(option)
                        }
                    }
                    true
                }
                prepare()
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun stopSfxPlayers() {
        synchronized(sfxPlayersLock) {
            sfxPlayers.values.toList().forEach { player ->
                try {
                    if (player.isPlaying) {
                        player.pause()
                    }
                    player.seekTo(0)
                } catch (_: Exception) {
                }
            }
        }
    }

    private fun releaseSfxPlayerLocked(option: TasbihSoundOption) {
        try {
            sfxPlayers.remove(option)?.release()
        } catch (_: Exception) {
        }
    }

    private fun releaseSfxPlayers() {
        synchronized(sfxPlayersLock) {
            sfxPlayers.values.forEach { player ->
                try {
                    player.release()
                } catch (_: Exception) {
                }
            }
            sfxPlayers.clear()
        }
    }

    private fun playCustomAudio(uriString: String, volume: Float) {
        soundScope.launch {
            try {
                releaseMediaPlayer()
                val uri = Uri.parse(uriString)
                val player = MediaPlayer().apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                    setDataSource(appContext, uri)
                    setVolume(volume, volume)
                    setOnCompletionListener { mp ->
                        try {
                            mp.release()
                        } catch (_: Exception) {
                        }
                        if (mediaPlayer === mp) mediaPlayer = null
                    }
                    setOnErrorListener { mp, _, _ ->
                        try {
                            mp.release()
                        } catch (_: Exception) {
                        }
                        if (mediaPlayer === mp) mediaPlayer = null
                        true
                    }
                    prepare()
                    start()
                }
                mediaPlayer = player
            } catch (_: Exception) {
                releaseMediaPlayer()
            }
        }
    }

    private fun releaseMediaPlayer() {
        try {
            mediaPlayer?.stop()
        } catch (_: Exception) {
        }
        try {
            mediaPlayer?.release()
        } catch (_: Exception) {
        }
        mediaPlayer = null
    }

    private fun getVibrator(): Vibrator? {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val manager = appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                manager?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun vibrateTick() {
        try {
            val vibrator = getVibrator() ?: return
            if (!vibrator.hasVibrator()) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(22L, 85))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(22L)
            }
        } catch (_: Exception) {
        }
    }

    private fun vibrateCompletion() {
        try {
            val vibrator = getVibrator() ?: return
            if (!vibrator.hasVibrator()) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val timings = longArrayOf(0L, 65L, 80L, 110L)
                val amplitudes = intArrayOf(0, 140, 0, 210)
                vibrator.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(longArrayOf(0L, 65L, 80L, 110L), -1)
            }
        } catch (_: Exception) {
        }
    }

    private fun playPcmAsync(samples: ShortArray, sampleRate: Int, volume: Float) {
        soundScope.launch {
            var track: AudioTrack? = null
            try {
                val byteCount = samples.size * 2
                track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(byteCount)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                track.write(samples, 0, samples.size)
                track.setVolume(volume)
                track.play()
                val durationMs = (samples.size * 1000L / sampleRate) + 40L
                kotlinx.coroutines.delay(durationMs)
            } catch (_: Exception) {
            } finally {
                try {
                    track?.stop()
                    track?.release()
                } catch (_: Exception) {
                }
            }
        }
    }

    private fun generateBeadClickPcm(sampleRate: Int): ShortArray {
        val count = (sampleRate * 0.045).toInt()
        return ShortArray(count) { i ->
            val t = i.toDouble() / sampleRate
            val envelope = exp(-t * 95.0)
            val body = sin(2.0 * PI * 680.0 * t) * 0.6 + sin(2.0 * PI * 1420.0 * t) * 0.4
            (body * envelope * 9000.0).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
    }

    private fun generateCompletionChimePcm(sampleRate: Int): ShortArray {
        val count = (sampleRate * 0.72).toInt()
        return ShortArray(count) { i ->
            val t = i.toDouble() / sampleRate
            val env1 = exp(-t * 4.5)
            val note1 = sin(2.0 * PI * 523.25 * t) * env1 * 0.45
            val t2 = (t - 0.14).coerceAtLeast(0.0)
            val env2 = if (t >= 0.14) exp(-t2 * 3.8) else 0.0
            val note2 = sin(2.0 * PI * 659.25 * t2) * env2 * 0.55
            ((note1 + note2) * 10500.0).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
    }
}
