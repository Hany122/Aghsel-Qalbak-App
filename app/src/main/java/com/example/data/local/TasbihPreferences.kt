package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.HeartAppearanceDefaults
import com.example.domain.HeartPosition
import com.example.domain.PlaybackSpeed
import com.example.domain.PlaybackSpeedConfig
import com.example.domain.SinsCalculationMode
import com.example.domain.TasbihNumberUtils
import com.example.domain.TasbihPresets
import com.example.domain.TasbihSoundOption
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException
import java.math.BigInteger
import kotlin.math.roundToInt

private val Context.tasbihDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "wash_heart_tasbih_prefs"
)

data class StoredTasbihState(
    val currentCount: BigInteger = BigInteger.ZERO,
    val targetCount: BigInteger = BigInteger.valueOf(TasbihPresets.DEFAULT_TARGET.toLong()),
    val selectedDhikr: String = TasbihPresets.DEFAULT_DHIKR,
    val selectedDhikrId: Long? = null,
    val playbackSpeed: PlaybackSpeed = PlaybackSpeed.SPEED_1X,
    val playbackSpeedMultiplier: Float = PlaybackSpeedConfig.DEFAULT_MULTIPLIER,
    val continueAfterTarget: Boolean = false,
    val isVibrationEnabled: Boolean = true,
    val isSoundEnabled: Boolean = true,
    val tasbihSoundOption: TasbihSoundOption = TasbihSoundOption.WATER_DROP_DEFAULT,
    val isHeartbeatEnabled: Boolean = true,
    val isNightModeEnabled: Boolean = true,
    val heartScale: Float = HeartAppearanceDefaults.DEFAULT_SCALE,
    val heartPosition: HeartPosition = HeartPosition.CENTER,
    val isDhikrVoiceEnabled: Boolean = false,
    val isIstighfarChantEnabled: Boolean = false,
    val isVoicePromptEnabled: Boolean = false,
    val audioVolume: Float = 0.65f,
    val customAudioUri: String? = null,
    val customAudioName: String? = null,
    val healingSpotsRaw: String = "",
    val totalLifetimeCount: BigInteger = BigInteger.ZERO,
    val goodDeedsCount: BigInteger = BigInteger.ZERO,
    val sinsCalculationMode: SinsCalculationMode = SinsCalculationMode.OPEN_DECREMENT,
    val definedSinsInitialBalance: BigInteger = BigInteger.ZERO,
    val sinsCount: BigInteger = BigInteger.ZERO,
    val openSinsCounter: BigInteger = BigInteger.ZERO,
    val currentGoalIstighfarCount: BigInteger = BigInteger.ZERO,
    val totalIstighfarAllGoals: BigInteger = BigInteger.ZERO,
    val directIstighfarAllGoals: BigInteger = BigInteger.ZERO,
    val externalIstighfarAllGoals: BigInteger = BigInteger.ZERO,
    val currentGoalSinsDecreased: BigInteger = BigInteger.ZERO,
    val totalSinsDecreasedAllGoals: BigInteger = BigInteger.ZERO,
    val goalHistoryRaw: String = "",
    val lastShownMeaningId: String? = null,
    val lastShownMeaningNumber: Int = 0,
    val lastShownMeaningMilestone: Long = 0L,
    val shownMeaningIdsRaw: String = "",
    val activeGoalId: Long? = null,
    val awradDataRepairVersion: Int = 0,
    val totalDhikrAllGoals: BigInteger = BigInteger.ZERO,
    val directDhikrAllGoals: BigInteger = BigInteger.ZERO,
    val externalDhikrAllGoals: BigInteger = BigInteger.ZERO
)

interface TasbihPreferences {
    val stateFlow: Flow<StoredTasbihState>
    suspend fun updateCountAndLifetime(currentCount: BigInteger, totalLifetimeCount: BigInteger)
    suspend fun saveCountLifetimeAndSpots(
        currentCount: BigInteger,
        totalLifetimeCount: BigInteger,
        healingSpotsRaw: String
    )
    suspend fun saveTargetCount(targetCount: BigInteger)
    suspend fun saveSelectedDhikr(dhikr: String, id: Long? = null)
    suspend fun savePlaybackSpeed(speed: PlaybackSpeed)
    suspend fun savePlaybackSpeedMultiplier(multiplier: Float)
    suspend fun saveContinueAfterTarget(enabled: Boolean)
    suspend fun saveVibrationEnabled(enabled: Boolean)
    suspend fun saveSoundEnabled(enabled: Boolean)
    suspend fun saveTasbihSoundOption(option: TasbihSoundOption)
    suspend fun saveHeartbeatEnabled(enabled: Boolean)
    suspend fun saveNightModeEnabled(enabled: Boolean)
    suspend fun saveHeartScale(scale: Float)
    suspend fun saveHeartPosition(position: HeartPosition)
    suspend fun saveDhikrVoiceEnabled(enabled: Boolean)
    suspend fun saveIstighfarChantEnabled(enabled: Boolean)
    suspend fun saveVoicePromptEnabled(enabled: Boolean)
    suspend fun saveAudioVolume(volume: Float)
    suspend fun saveCustomAudio(uri: String?, displayName: String?)
    suspend fun saveHealingSpotsRaw(raw: String)
    suspend fun saveGoodDeedsAndSins(goodDeedsCount: BigInteger, sinsCount: BigInteger)
    suspend fun saveSinsCount(sinsCount: BigInteger)
    suspend fun saveSinsCalculationMode(mode: SinsCalculationMode)
    suspend fun saveDefinedSinsBalance(initialBalance: BigInteger, remainingBalance: BigInteger)
    suspend fun saveDeedsStats(
        goodDeedsCount: BigInteger,
        sinsCount: BigInteger,
        openSinsCounter: BigInteger,
        currentGoalIstighfarCount: BigInteger,
        totalIstighfarAllGoals: BigInteger,
        directIstighfarAllGoals: BigInteger,
        externalIstighfarAllGoals: BigInteger,
        currentGoalSinsDecreased: BigInteger,
        totalSinsDecreasedAllGoals: BigInteger
    )
    suspend fun archiveGoalAndResetCurrentCount(goalHistoryRaw: String)
    suspend fun resetCurrentCountOnly()
    suspend fun saveMeaningsProgress(
        lastShownMeaningId: String?,
        lastShownMeaningNumber: Int,
        shownMeaningIdsRaw: String,
        lastShownMeaningMilestone: Long = 0L
    )
    suspend fun saveActiveGoalId(goalId: Long?) = Unit
    suspend fun saveAwradDataRepairVersion(version: Int) = Unit
    suspend fun saveUniversalDhikrTotals(
        totalDhikrAllGoals: BigInteger,
        directDhikrAllGoals: BigInteger,
        externalDhikrAllGoals: BigInteger
    ) = Unit
    suspend fun restoreSnapshot(snapshot: StoredTasbihState)
}

class DataStoreTasbihPreferences(
    private val context: Context
) : TasbihPreferences {

    private object Keys {
        val CURRENT_COUNT = intPreferencesKey("current_count")
        val CURRENT_COUNT_BIG = stringPreferencesKey("current_count_big")
        val TARGET_COUNT = intPreferencesKey("target_count")
        val TARGET_COUNT_BIG = stringPreferencesKey("target_count_big")
        val SELECTED_DHIKR = stringPreferencesKey("selected_dhikr")
        val SELECTED_DHIKR_ID = longPreferencesKey("selected_dhikr_id")
        val PLAYBACK_SPEED = intPreferencesKey("playback_speed")
        val PLAYBACK_SPEED_MULTIPLIER = floatPreferencesKey("playback_speed_multiplier")
        val CONTINUE_AFTER_TARGET = booleanPreferencesKey("continue_after_target")
        val VIBRATION_ENABLED = booleanPreferencesKey("vibration_enabled")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val TASBIH_SOUND_OPTION = stringPreferencesKey("tasbih_sound_option")
        val HEARTBEAT_ENABLED = booleanPreferencesKey("heartbeat_enabled")
        val NIGHT_MODE_ENABLED = booleanPreferencesKey("night_mode_enabled")
        val HEART_SCALE = floatPreferencesKey("heart_scale")
        val HEART_POSITION = stringPreferencesKey("heart_position")
        val DHIKR_VOICE_ENABLED = booleanPreferencesKey("dhikr_voice_enabled")
        val ISTIGHFAR_CHANT_ENABLED = booleanPreferencesKey("istighfar_chant_enabled")
        val VOICE_PROMPT_ENABLED = booleanPreferencesKey("voice_prompt_enabled")
        val AUDIO_VOLUME = floatPreferencesKey("audio_volume")
        val CUSTOM_AUDIO_URI = stringPreferencesKey("custom_audio_uri")
        val CUSTOM_AUDIO_NAME = stringPreferencesKey("custom_audio_name")
        val HEALING_SPOTS_RAW = stringPreferencesKey("healing_spots_raw")
        val TOTAL_LIFETIME_COUNT = longPreferencesKey("total_lifetime_count")
        val TOTAL_LIFETIME_COUNT_BIG = stringPreferencesKey("total_lifetime_count_big")
        val GOOD_DEEDS_COUNT_BIG = stringPreferencesKey("good_deeds_count_big")
        val SINS_CALCULATION_MODE = stringPreferencesKey("sins_calculation_mode")
        val DEFINED_SINS_INITIAL_BALANCE_BIG = stringPreferencesKey("defined_sins_initial_balance_big")
        val SINS_COUNT_BIG = stringPreferencesKey("sins_count_big")
        val OPEN_SINS_COUNTER_BIG = stringPreferencesKey("open_sins_counter_big")
        val CURRENT_GOAL_ISTIGHFAR_BIG = stringPreferencesKey("current_goal_istighfar_big")
        val TOTAL_ISTIGHFAR_ALL_GOALS_BIG = stringPreferencesKey("total_istighfar_all_goals_big")
        val DIRECT_ISTIGHFAR_ALL_GOALS_BIG = stringPreferencesKey("direct_istighfar_all_goals_big")
        val EXTERNAL_ISTIGHFAR_ALL_GOALS_BIG = stringPreferencesKey("external_istighfar_all_goals_big")
        val CURRENT_GOAL_SINS_DECREASED_BIG = stringPreferencesKey("current_goal_sins_decreased_big")
        val TOTAL_SINS_DECREASED_ALL_GOALS_BIG = stringPreferencesKey("total_sins_decreased_all_goals_big")
        val GOAL_HISTORY_JSON = stringPreferencesKey("goal_history_json")
        val LAST_SHOWN_MEANING_ID = stringPreferencesKey("last_shown_meaning_id")
        val LAST_SHOWN_MEANING_NUMBER = intPreferencesKey("last_shown_meaning_number")
        val LAST_SHOWN_MEANING_MILESTONE = longPreferencesKey("last_shown_meaning_milestone")
        val SHOWN_MEANING_IDS_JSON = stringPreferencesKey("shown_meaning_ids_json")
        val ACTIVE_GOAL_ID = longPreferencesKey("active_goal_id")
        val AWRAD_DATA_REPAIR_VERSION = intPreferencesKey("awrad_data_repair_version")
        val TOTAL_DHIKR_ALL_GOALS_BIG = stringPreferencesKey("total_dhikr_all_goals_big")
        val DIRECT_DHIKR_ALL_GOALS_BIG = stringPreferencesKey("direct_dhikr_all_goals_big")
        val EXTERNAL_DHIKR_ALL_GOALS_BIG = stringPreferencesKey("external_dhikr_all_goals_big")
    }

    override val stateFlow: Flow<StoredTasbihState> = context.tasbihDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            val currentBig = TasbihNumberUtils.parseNonNegativeBigInteger(prefs[Keys.CURRENT_COUNT_BIG])
                ?: BigInteger.valueOf((prefs[Keys.CURRENT_COUNT] ?: 0).coerceAtLeast(0).toLong())
            val targetBig = TasbihNumberUtils.parsePositiveBigInteger(prefs[Keys.TARGET_COUNT_BIG].orEmpty())
                ?: BigInteger.valueOf((prefs[Keys.TARGET_COUNT] ?: TasbihPresets.DEFAULT_TARGET).coerceAtLeast(1).toLong())
            val lifetimeBig = TasbihNumberUtils.parseNonNegativeBigInteger(prefs[Keys.TOTAL_LIFETIME_COUNT_BIG])
                ?: BigInteger.valueOf((prefs[Keys.TOTAL_LIFETIME_COUNT] ?: 0L).coerceAtLeast(0L))

            StoredTasbihState(
                currentCount = currentBig,
                targetCount = targetBig,
                selectedDhikr = prefs[Keys.SELECTED_DHIKR]?.takeIf { it.isNotBlank() }
                    ?: TasbihPresets.DEFAULT_DHIKR,
                selectedDhikrId = prefs[Keys.SELECTED_DHIKR_ID],
                playbackSpeed = PlaybackSpeed.fromMultiplier(
                    PlaybackSpeedConfig.normalize(
                        prefs[Keys.PLAYBACK_SPEED_MULTIPLIER]
                            ?: prefs[Keys.PLAYBACK_SPEED]?.toFloat()
                            ?: PlaybackSpeedConfig.DEFAULT_MULTIPLIER
                    )
                ),
                playbackSpeedMultiplier = PlaybackSpeedConfig.normalize(
                    prefs[Keys.PLAYBACK_SPEED_MULTIPLIER]
                        ?: prefs[Keys.PLAYBACK_SPEED]?.toFloat()
                        ?: PlaybackSpeedConfig.DEFAULT_MULTIPLIER
                ),
                continueAfterTarget = prefs[Keys.CONTINUE_AFTER_TARGET] ?: false,
                isVibrationEnabled = prefs[Keys.VIBRATION_ENABLED] ?: true,
                isSoundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
                tasbihSoundOption = TasbihSoundOption.fromId(prefs[Keys.TASBIH_SOUND_OPTION]),
                isHeartbeatEnabled = prefs[Keys.HEARTBEAT_ENABLED] ?: true,
                isNightModeEnabled = prefs[Keys.NIGHT_MODE_ENABLED] ?: true,
                heartScale = (prefs[Keys.HEART_SCALE] ?: HeartAppearanceDefaults.DEFAULT_SCALE)
                    .coerceIn(HeartAppearanceDefaults.MIN_SCALE, HeartAppearanceDefaults.MAX_SCALE),
                heartPosition = HeartPosition.fromId(prefs[Keys.HEART_POSITION]),
                isDhikrVoiceEnabled = prefs[Keys.DHIKR_VOICE_ENABLED] ?: false,
                isIstighfarChantEnabled = prefs[Keys.ISTIGHFAR_CHANT_ENABLED] ?: false,
                isVoicePromptEnabled = prefs[Keys.VOICE_PROMPT_ENABLED] ?: false,
                audioVolume = (prefs[Keys.AUDIO_VOLUME] ?: 0.65f).coerceIn(0f, 1f),
                customAudioUri = prefs[Keys.CUSTOM_AUDIO_URI],
                customAudioName = prefs[Keys.CUSTOM_AUDIO_NAME],
                healingSpotsRaw = prefs[Keys.HEALING_SPOTS_RAW] ?: "",
                totalLifetimeCount = lifetimeBig,
                goodDeedsCount = TasbihNumberUtils.parseNonNegativeBigInteger(prefs[Keys.GOOD_DEEDS_COUNT_BIG])
                    ?: BigInteger.ZERO,
                sinsCalculationMode = SinsCalculationMode.fromId(prefs[Keys.SINS_CALCULATION_MODE]),
                definedSinsInitialBalance = TasbihNumberUtils.parseNonNegativeBigInteger(
                    prefs[Keys.DEFINED_SINS_INITIAL_BALANCE_BIG]
                ) ?: (TasbihNumberUtils.parseSignedBigInteger(prefs[Keys.SINS_COUNT_BIG])
                    ?: BigInteger.ZERO).max(BigInteger.ZERO),
                sinsCount = (TasbihNumberUtils.parseSignedBigInteger(prefs[Keys.SINS_COUNT_BIG])
                    ?: BigInteger.ZERO).max(BigInteger.ZERO),
                openSinsCounter = TasbihNumberUtils.parseSignedBigInteger(prefs[Keys.OPEN_SINS_COUNTER_BIG])
                    ?: BigInteger.ZERO,
                currentGoalIstighfarCount = TasbihNumberUtils.parseNonNegativeBigInteger(prefs[Keys.CURRENT_GOAL_ISTIGHFAR_BIG])
                    ?: BigInteger.ZERO,
                totalIstighfarAllGoals = TasbihNumberUtils.parseNonNegativeBigInteger(prefs[Keys.TOTAL_ISTIGHFAR_ALL_GOALS_BIG])
                    ?: (TasbihNumberUtils.parseNonNegativeBigInteger(prefs[Keys.GOOD_DEEDS_COUNT_BIG])
                        ?.divide(BigInteger.TEN)
                        ?: BigInteger.ZERO),
                directIstighfarAllGoals = TasbihNumberUtils.parseNonNegativeBigInteger(prefs[Keys.DIRECT_ISTIGHFAR_ALL_GOALS_BIG])
                    ?: run {
                        val total = TasbihNumberUtils.parseNonNegativeBigInteger(prefs[Keys.TOTAL_ISTIGHFAR_ALL_GOALS_BIG])
                            ?: (TasbihNumberUtils.parseNonNegativeBigInteger(prefs[Keys.GOOD_DEEDS_COUNT_BIG])
                                ?.divide(BigInteger.TEN)
                                ?: BigInteger.ZERO)
                        val external = TasbihNumberUtils.parseNonNegativeBigInteger(prefs[Keys.EXTERNAL_ISTIGHFAR_ALL_GOALS_BIG])
                            ?: BigInteger.ZERO
                        total.subtract(external).max(BigInteger.ZERO)
                    },
                externalIstighfarAllGoals = TasbihNumberUtils.parseNonNegativeBigInteger(prefs[Keys.EXTERNAL_ISTIGHFAR_ALL_GOALS_BIG])
                    ?: BigInteger.ZERO,
                currentGoalSinsDecreased = TasbihNumberUtils.parseNonNegativeBigInteger(prefs[Keys.CURRENT_GOAL_SINS_DECREASED_BIG])
                    ?: BigInteger.ZERO,
                totalSinsDecreasedAllGoals = TasbihNumberUtils.parseNonNegativeBigInteger(prefs[Keys.TOTAL_SINS_DECREASED_ALL_GOALS_BIG])
                    ?: BigInteger.ZERO,
                goalHistoryRaw = prefs[Keys.GOAL_HISTORY_JSON] ?: "",
                lastShownMeaningId = prefs[Keys.LAST_SHOWN_MEANING_ID],
                lastShownMeaningNumber = (prefs[Keys.LAST_SHOWN_MEANING_NUMBER] ?: 0).coerceAtLeast(0),
                lastShownMeaningMilestone = (prefs[Keys.LAST_SHOWN_MEANING_MILESTONE] ?: 0L).coerceAtLeast(0L),
                shownMeaningIdsRaw = prefs[Keys.SHOWN_MEANING_IDS_JSON] ?: "",
                activeGoalId = prefs[Keys.ACTIVE_GOAL_ID]?.takeIf { it > 0L },
                awradDataRepairVersion = prefs[Keys.AWRAD_DATA_REPAIR_VERSION] ?: 0,
                totalDhikrAllGoals = TasbihNumberUtils.parseNonNegativeBigInteger(prefs[Keys.TOTAL_DHIKR_ALL_GOALS_BIG])
                    ?: BigInteger.ZERO,
                directDhikrAllGoals = TasbihNumberUtils.parseNonNegativeBigInteger(prefs[Keys.DIRECT_DHIKR_ALL_GOALS_BIG])
                    ?: BigInteger.ZERO,
                externalDhikrAllGoals = TasbihNumberUtils.parseNonNegativeBigInteger(prefs[Keys.EXTERNAL_DHIKR_ALL_GOALS_BIG])
                    ?: BigInteger.ZERO
            )
        }

    override suspend fun updateCountAndLifetime(currentCount: BigInteger, totalLifetimeCount: BigInteger) {
        val safeCurrent = if (currentCount >= BigInteger.ZERO) currentCount else BigInteger.ZERO
        val safeLifetime = if (totalLifetimeCount >= BigInteger.ZERO) totalLifetimeCount else BigInteger.ZERO
        context.tasbihDataStore.edit { prefs ->
            prefs[Keys.CURRENT_COUNT_BIG] = safeCurrent.toString()
            prefs[Keys.CURRENT_COUNT] = TasbihNumberUtils.toSafeIntClamped(safeCurrent, 0)
            prefs[Keys.TOTAL_LIFETIME_COUNT_BIG] = safeLifetime.toString()
            prefs[Keys.TOTAL_LIFETIME_COUNT] = TasbihNumberUtils.toSafeLongClamped(safeLifetime, 0L)
        }
    }

    override suspend fun saveCountLifetimeAndSpots(
        currentCount: BigInteger,
        totalLifetimeCount: BigInteger,
        healingSpotsRaw: String
    ) {
        val safeCurrent = if (currentCount >= BigInteger.ZERO) currentCount else BigInteger.ZERO
        val safeLifetime = if (totalLifetimeCount >= BigInteger.ZERO) totalLifetimeCount else BigInteger.ZERO
        context.tasbihDataStore.edit { prefs ->
            prefs[Keys.CURRENT_COUNT_BIG] = safeCurrent.toString()
            prefs[Keys.CURRENT_COUNT] = TasbihNumberUtils.toSafeIntClamped(safeCurrent, 0)
            prefs[Keys.TOTAL_LIFETIME_COUNT_BIG] = safeLifetime.toString()
            prefs[Keys.TOTAL_LIFETIME_COUNT] = TasbihNumberUtils.toSafeLongClamped(safeLifetime, 0L)
            prefs[Keys.HEALING_SPOTS_RAW] = healingSpotsRaw
        }
    }

    override suspend fun saveTargetCount(targetCount: BigInteger) {
        val safeTarget = if (targetCount > BigInteger.ZERO) targetCount else BigInteger.ONE
        context.tasbihDataStore.edit { prefs ->
            prefs[Keys.TARGET_COUNT_BIG] = safeTarget.toString()
            prefs[Keys.TARGET_COUNT] = TasbihNumberUtils.toSafeIntClamped(safeTarget, 1)
        }
    }

    override suspend fun saveSelectedDhikr(dhikr: String, id: Long?) {
        context.tasbihDataStore.edit { prefs ->
            prefs[Keys.SELECTED_DHIKR] = dhikr
            if (id != null) {
                prefs[Keys.SELECTED_DHIKR_ID] = id
            }
        }
    }

    override suspend fun savePlaybackSpeed(speed: PlaybackSpeed) {
        savePlaybackSpeedMultiplier(speed.multiplier.toFloat())
    }

    override suspend fun savePlaybackSpeedMultiplier(multiplier: Float) {
        val normalized = PlaybackSpeedConfig.normalize(multiplier)
        context.tasbihDataStore.edit { prefs ->
            prefs[Keys.PLAYBACK_SPEED_MULTIPLIER] = normalized
            prefs[Keys.PLAYBACK_SPEED] = normalized.roundToInt().coerceIn(1, 3)
        }
    }

    override suspend fun saveContinueAfterTarget(enabled: Boolean) {
        context.tasbihDataStore.edit { prefs ->
            prefs[Keys.CONTINUE_AFTER_TARGET] = enabled
        }
    }

    override suspend fun saveVibrationEnabled(enabled: Boolean) {
        context.tasbihDataStore.edit { prefs ->
            prefs[Keys.VIBRATION_ENABLED] = enabled
        }
    }

    override suspend fun saveSoundEnabled(enabled: Boolean) {
        context.tasbihDataStore.edit { prefs ->
            prefs[Keys.SOUND_ENABLED] = enabled
        }
    }

    override suspend fun saveTasbihSoundOption(option: TasbihSoundOption) {
        context.tasbihDataStore.edit { prefs ->
            prefs[Keys.TASBIH_SOUND_OPTION] = option.id
        }
    }

    override suspend fun saveHeartbeatEnabled(enabled: Boolean) {
        context.tasbihDataStore.edit { prefs ->
            prefs[Keys.HEARTBEAT_ENABLED] = enabled
        }
    }

    override suspend fun saveNightModeEnabled(enabled: Boolean) {
        context.tasbihDataStore.edit { prefs ->
            prefs[Keys.NIGHT_MODE_ENABLED] = enabled
        }
    }

    override suspend fun saveHeartScale(scale: Float) {
        context.tasbihDataStore.edit { prefs ->
            prefs[Keys.HEART_SCALE] = scale.coerceIn(
                HeartAppearanceDefaults.MIN_SCALE,
                HeartAppearanceDefaults.MAX_SCALE
            )
        }
    }

    override suspend fun saveHeartPosition(position: HeartPosition) {
        context.tasbihDataStore.edit { prefs ->
            prefs[Keys.HEART_POSITION] = position.id
        }
    }

    override suspend fun saveDhikrVoiceEnabled(enabled: Boolean) {
        context.tasbihDataStore.edit { prefs ->
            prefs[Keys.DHIKR_VOICE_ENABLED] = enabled
        }
    }

    override suspend fun saveIstighfarChantEnabled(enabled: Boolean) {
        context.tasbihDataStore.edit { prefs ->
            prefs[Keys.ISTIGHFAR_CHANT_ENABLED] = enabled
        }
    }

    override suspend fun saveVoicePromptEnabled(enabled: Boolean) {
        context.tasbihDataStore.edit { prefs ->
            prefs[Keys.VOICE_PROMPT_ENABLED] = enabled
        }
    }

    override suspend fun saveAudioVolume(volume: Float) {
        context.tasbihDataStore.edit { prefs ->
            prefs[Keys.AUDIO_VOLUME] = volume.coerceIn(0f, 1f)
        }
    }

    override suspend fun saveCustomAudio(uri: String?, displayName: String?) {
        context.tasbihDataStore.edit { prefs ->
            if (uri.isNullOrBlank()) {
                prefs.remove(Keys.CUSTOM_AUDIO_URI)
                prefs.remove(Keys.CUSTOM_AUDIO_NAME)
            } else {
                prefs[Keys.CUSTOM_AUDIO_URI] = uri
                prefs[Keys.CUSTOM_AUDIO_NAME] = displayName ?: "تسجيل صوتي"
            }
        }
    }

    override suspend fun saveHealingSpotsRaw(raw: String) {
        context.tasbihDataStore.edit { prefs ->
            prefs[Keys.HEALING_SPOTS_RAW] = raw
        }
    }

    override suspend fun saveGoodDeedsAndSins(goodDeedsCount: BigInteger, sinsCount: BigInteger) {
        val safeGood = if (goodDeedsCount >= BigInteger.ZERO) goodDeedsCount else BigInteger.ZERO
        val safeSins = if (sinsCount >= BigInteger.ZERO) sinsCount else BigInteger.ZERO
        context.tasbihDataStore.edit { prefs ->
            prefs[Keys.GOOD_DEEDS_COUNT_BIG] = safeGood.toString()
            prefs[Keys.SINS_COUNT_BIG] = safeSins.toString()
        }
    }

    override suspend fun saveSinsCount(sinsCount: BigInteger) {
        val safeSins = if (sinsCount >= BigInteger.ZERO) sinsCount else BigInteger.ZERO
        context.tasbihDataStore.edit { prefs ->
            prefs[Keys.SINS_COUNT_BIG] = safeSins.toString()
        }
    }

    override suspend fun saveSinsCalculationMode(mode: SinsCalculationMode) {
        context.tasbihDataStore.edit { prefs ->
            prefs[Keys.SINS_CALCULATION_MODE] = mode.id
        }
    }

    override suspend fun saveDefinedSinsBalance(
        initialBalance: BigInteger,
        remainingBalance: BigInteger
    ) {
        context.tasbihDataStore.edit { prefs ->
            prefs[Keys.DEFINED_SINS_INITIAL_BALANCE_BIG] = initialBalance.max(BigInteger.ZERO).toString()
            prefs[Keys.SINS_COUNT_BIG] = remainingBalance.max(BigInteger.ZERO).toString()
        }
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
        context.tasbihDataStore.edit { prefs ->
            prefs[Keys.GOOD_DEEDS_COUNT_BIG] = goodDeedsCount.max(BigInteger.ZERO).toString()
            prefs[Keys.SINS_COUNT_BIG] = sinsCount.max(BigInteger.ZERO).toString()
            prefs[Keys.OPEN_SINS_COUNTER_BIG] = openSinsCounter.toString()
            prefs[Keys.CURRENT_GOAL_ISTIGHFAR_BIG] = currentGoalIstighfarCount.max(BigInteger.ZERO).toString()
            prefs[Keys.TOTAL_ISTIGHFAR_ALL_GOALS_BIG] = totalIstighfarAllGoals.max(BigInteger.ZERO).toString()
            prefs[Keys.DIRECT_ISTIGHFAR_ALL_GOALS_BIG] = directIstighfarAllGoals.max(BigInteger.ZERO).toString()
            prefs[Keys.EXTERNAL_ISTIGHFAR_ALL_GOALS_BIG] = externalIstighfarAllGoals.max(BigInteger.ZERO).toString()
            prefs[Keys.CURRENT_GOAL_SINS_DECREASED_BIG] = currentGoalSinsDecreased.max(BigInteger.ZERO).toString()
            prefs[Keys.TOTAL_SINS_DECREASED_ALL_GOALS_BIG] = totalSinsDecreasedAllGoals.max(BigInteger.ZERO).toString()
        }
    }

    override suspend fun archiveGoalAndResetCurrentCount(goalHistoryRaw: String) {
        context.tasbihDataStore.edit { prefs ->
            prefs[Keys.CURRENT_COUNT_BIG] = "0"
            prefs[Keys.CURRENT_COUNT] = 0
            prefs[Keys.HEALING_SPOTS_RAW] = ""
            prefs[Keys.CURRENT_GOAL_ISTIGHFAR_BIG] = "0"
            prefs[Keys.CURRENT_GOAL_SINS_DECREASED_BIG] = "0"
            prefs[Keys.GOAL_HISTORY_JSON] = goalHistoryRaw
        }
    }

    override suspend fun resetCurrentCountOnly() {
        context.tasbihDataStore.edit { prefs ->
            prefs[Keys.CURRENT_COUNT_BIG] = "0"
            prefs[Keys.CURRENT_COUNT] = 0
            prefs[Keys.HEALING_SPOTS_RAW] = ""
            prefs[Keys.CURRENT_GOAL_ISTIGHFAR_BIG] = "0"
            prefs[Keys.CURRENT_GOAL_SINS_DECREASED_BIG] = "0"
        }
    }

    override suspend fun saveMeaningsProgress(
        lastShownMeaningId: String?,
        lastShownMeaningNumber: Int,
        shownMeaningIdsRaw: String,
        lastShownMeaningMilestone: Long
    ) {
        context.tasbihDataStore.edit { prefs ->
            if (lastShownMeaningId.isNullOrBlank()) {
                prefs.remove(Keys.LAST_SHOWN_MEANING_ID)
            } else {
                prefs[Keys.LAST_SHOWN_MEANING_ID] = lastShownMeaningId
            }
            prefs[Keys.LAST_SHOWN_MEANING_NUMBER] = lastShownMeaningNumber.coerceAtLeast(0)
            prefs[Keys.LAST_SHOWN_MEANING_MILESTONE] = lastShownMeaningMilestone.coerceAtLeast(0L)
            prefs[Keys.SHOWN_MEANING_IDS_JSON] = shownMeaningIdsRaw
        }
    }

    override suspend fun saveActiveGoalId(goalId: Long?) {
        context.tasbihDataStore.edit { prefs ->
            if (goalId == null || goalId <= 0L) {
                prefs.remove(Keys.ACTIVE_GOAL_ID)
            } else {
                prefs[Keys.ACTIVE_GOAL_ID] = goalId
            }
        }
    }

    override suspend fun saveAwradDataRepairVersion(version: Int) {
        context.tasbihDataStore.edit { prefs ->
            prefs[Keys.AWRAD_DATA_REPAIR_VERSION] = version
        }
    }

    override suspend fun saveUniversalDhikrTotals(
        totalDhikrAllGoals: BigInteger,
        directDhikrAllGoals: BigInteger,
        externalDhikrAllGoals: BigInteger
    ) {
        context.tasbihDataStore.edit { prefs ->
            prefs[Keys.TOTAL_DHIKR_ALL_GOALS_BIG] = totalDhikrAllGoals.max(BigInteger.ZERO).toString()
            prefs[Keys.DIRECT_DHIKR_ALL_GOALS_BIG] = directDhikrAllGoals.max(BigInteger.ZERO).toString()
            prefs[Keys.EXTERNAL_DHIKR_ALL_GOALS_BIG] = externalDhikrAllGoals.max(BigInteger.ZERO).toString()
        }
    }

    override suspend fun restoreSnapshot(snapshot: StoredTasbihState) {
        val safeCurrent = if (snapshot.currentCount >= BigInteger.ZERO) snapshot.currentCount else BigInteger.ZERO
        val safeTarget = if (snapshot.targetCount > BigInteger.ZERO) snapshot.targetCount else BigInteger.ONE
        val safeLifetime = if (snapshot.totalLifetimeCount >= BigInteger.ZERO) snapshot.totalLifetimeCount else BigInteger.ZERO
        context.tasbihDataStore.edit { prefs ->
            prefs[Keys.CURRENT_COUNT_BIG] = safeCurrent.toString()
            prefs[Keys.CURRENT_COUNT] = TasbihNumberUtils.toSafeIntClamped(safeCurrent, 0)
            prefs[Keys.TARGET_COUNT_BIG] = safeTarget.toString()
            prefs[Keys.TARGET_COUNT] = TasbihNumberUtils.toSafeIntClamped(safeTarget, 1)
            prefs[Keys.SELECTED_DHIKR] = snapshot.selectedDhikr
            val normalizedSpeed = PlaybackSpeedConfig.normalize(snapshot.playbackSpeedMultiplier)
            prefs[Keys.PLAYBACK_SPEED_MULTIPLIER] = normalizedSpeed
            prefs[Keys.PLAYBACK_SPEED] = normalizedSpeed.roundToInt().coerceIn(1, 3)
            prefs[Keys.CONTINUE_AFTER_TARGET] = snapshot.continueAfterTarget
            prefs[Keys.VIBRATION_ENABLED] = snapshot.isVibrationEnabled
            prefs[Keys.SOUND_ENABLED] = snapshot.isSoundEnabled
            prefs[Keys.TASBIH_SOUND_OPTION] = snapshot.tasbihSoundOption.id
            prefs[Keys.HEARTBEAT_ENABLED] = snapshot.isHeartbeatEnabled
            prefs[Keys.NIGHT_MODE_ENABLED] = snapshot.isNightModeEnabled
            prefs[Keys.HEART_SCALE] = snapshot.heartScale.coerceIn(
                HeartAppearanceDefaults.MIN_SCALE,
                HeartAppearanceDefaults.MAX_SCALE
            )
            prefs[Keys.HEART_POSITION] = snapshot.heartPosition.id
            prefs[Keys.DHIKR_VOICE_ENABLED] = snapshot.isDhikrVoiceEnabled
            prefs[Keys.ISTIGHFAR_CHANT_ENABLED] = snapshot.isIstighfarChantEnabled
            prefs[Keys.VOICE_PROMPT_ENABLED] = snapshot.isVoicePromptEnabled
            prefs[Keys.AUDIO_VOLUME] = snapshot.audioVolume.coerceIn(0f, 1f)
            prefs[Keys.HEALING_SPOTS_RAW] = snapshot.healingSpotsRaw
            prefs[Keys.TOTAL_LIFETIME_COUNT_BIG] = safeLifetime.toString()
            prefs[Keys.TOTAL_LIFETIME_COUNT] = TasbihNumberUtils.toSafeLongClamped(safeLifetime, 0L)
            prefs[Keys.GOOD_DEEDS_COUNT_BIG] = snapshot.goodDeedsCount.max(BigInteger.ZERO).toString()
            prefs[Keys.SINS_CALCULATION_MODE] = snapshot.sinsCalculationMode.id
            prefs[Keys.DEFINED_SINS_INITIAL_BALANCE_BIG] = snapshot.definedSinsInitialBalance.max(BigInteger.ZERO).toString()
            prefs[Keys.SINS_COUNT_BIG] = snapshot.sinsCount.max(BigInteger.ZERO).toString()
            prefs[Keys.OPEN_SINS_COUNTER_BIG] = snapshot.openSinsCounter.toString()
            prefs[Keys.CURRENT_GOAL_ISTIGHFAR_BIG] = snapshot.currentGoalIstighfarCount.max(BigInteger.ZERO).toString()
            prefs[Keys.TOTAL_ISTIGHFAR_ALL_GOALS_BIG] = snapshot.totalIstighfarAllGoals.max(BigInteger.ZERO).toString()
            prefs[Keys.DIRECT_ISTIGHFAR_ALL_GOALS_BIG] = snapshot.directIstighfarAllGoals.max(BigInteger.ZERO).toString()
            prefs[Keys.EXTERNAL_ISTIGHFAR_ALL_GOALS_BIG] = snapshot.externalIstighfarAllGoals.max(BigInteger.ZERO).toString()
            prefs[Keys.CURRENT_GOAL_SINS_DECREASED_BIG] = snapshot.currentGoalSinsDecreased.max(BigInteger.ZERO).toString()
            prefs[Keys.TOTAL_SINS_DECREASED_ALL_GOALS_BIG] = snapshot.totalSinsDecreasedAllGoals.max(BigInteger.ZERO).toString()
            prefs[Keys.GOAL_HISTORY_JSON] = snapshot.goalHistoryRaw
            if (snapshot.lastShownMeaningId.isNullOrBlank()) {
                prefs.remove(Keys.LAST_SHOWN_MEANING_ID)
            } else {
                prefs[Keys.LAST_SHOWN_MEANING_ID] = snapshot.lastShownMeaningId
            }
            prefs[Keys.LAST_SHOWN_MEANING_NUMBER] = snapshot.lastShownMeaningNumber.coerceAtLeast(0)
            prefs[Keys.LAST_SHOWN_MEANING_MILESTONE] = snapshot.lastShownMeaningMilestone.coerceAtLeast(0L)
            prefs[Keys.SHOWN_MEANING_IDS_JSON] = snapshot.shownMeaningIdsRaw
            if (snapshot.activeGoalId == null || snapshot.activeGoalId <= 0L) {
                prefs.remove(Keys.ACTIVE_GOAL_ID)
            } else {
                prefs[Keys.ACTIVE_GOAL_ID] = snapshot.activeGoalId
            }
            if (snapshot.awradDataRepairVersion > 0) {
                prefs[Keys.AWRAD_DATA_REPAIR_VERSION] = snapshot.awradDataRepairVersion
            }
            prefs[Keys.TOTAL_DHIKR_ALL_GOALS_BIG] = snapshot.totalDhikrAllGoals.max(BigInteger.ZERO).toString()
            prefs[Keys.DIRECT_DHIKR_ALL_GOALS_BIG] = snapshot.directDhikrAllGoals.max(BigInteger.ZERO).toString()
            prefs[Keys.EXTERNAL_DHIKR_ALL_GOALS_BIG] = snapshot.externalDhikrAllGoals.max(BigInteger.ZERO).toString()
        }
    }
}
