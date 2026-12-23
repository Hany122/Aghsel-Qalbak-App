package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.audio.AudioPlaybackOptions
import com.example.audio.TasbihFeedbackPlayer
import com.example.data.local.DhikrConfigEntity
import com.example.data.local.effectiveTargetBig
import com.example.data.repository.TasbihRepository
import com.example.domain.ActiveSheet
import com.example.domain.CompletionPhase
import com.example.domain.ExternalAdditionEvent
import com.example.domain.GoodDeedsConfig
import com.example.domain.HeartAppearanceDefaults
import com.example.domain.HeartImpactSpot
import com.example.domain.HeartPosition
import com.example.domain.HeartSpotDistributor
import com.example.domain.PlaybackSpeed
import com.example.domain.PlaybackSpeedConfig
import com.example.domain.StatsPeriod
import com.example.domain.TasbihNumberUtils
import com.example.domain.TasbihSoundOption
import com.example.domain.TasbihStatisticsCalculator
import com.example.domain.TasbihUiState
import java.util.UUID
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.math.BigInteger

class TasbihViewModel(
    private val repository: TasbihRepository,
    private val feedbackPlayer: TasbihFeedbackPlayer
) : ViewModel() {

    private val _uiState = MutableStateFlow(TasbihUiState())
    val uiState: StateFlow<TasbihUiState> = _uiState.asStateFlow()

    private var autoPlayJob: Job? = null
    private var autoPlayGeneration = 0L
    private var persistSpeedJob: Job? = null
    private var hasRecordedCurrentGoalCompletion = false
    private var nextSpotId = 1L
    private var nextExternalEventId = 1L
    private var nextExternalCelebrationTrigger = 1L
    private val submittedExternalOperationIds = LinkedHashSet<String>()

    init {
        restorePersistedState()
        observeRoomCollections()
        observeTtsStatus()
    }

    private fun restorePersistedState() {
        viewModelScope.launch {
            repository.ensureSeedAdhkar()
            val saved = repository.storedState.first()
            val parsedSpots = HeartImpactSpot.parseList(saved.healingSpotsRaw)
            val restoredSpots = if (parsedSpots.isNotEmpty()) {
                HeartSpotDistributor.recalibrateSpotsForTargetBig(parsedSpots, saved.targetCount)
            } else if (saved.currentCount > BigInteger.ZERO) {
                HeartSpotDistributor.rebuildForCountBig(saved.currentCount, saved.targetCount)
            } else {
                emptyList()
            }
            nextSpotId = (restoredSpots.maxOfOrNull { it.id } ?: 0L) + 1L
            hasRecordedCurrentGoalCompletion = saved.currentCount >= saved.targetCount

            _uiState.update { state ->
                val stats = TasbihStatisticsCalculator.compute(
                    totalLifetimeCount = TasbihNumberUtils.toSafeLongClamped(saved.totalLifetimeCount, 0L),
                    dailyLogs = state.dailyLogs,
                    completedWirds = state.completedWirds
                )
                state.copy(
                    currentCount = saved.currentCount,
                    targetCount = saved.targetCount,
                    selectedDhikr = saved.selectedDhikr,
                    selectedDhikrId = saved.selectedDhikrId,
                    playbackSpeed = saved.playbackSpeed,
                    playbackSpeedMultiplier = saved.playbackSpeedMultiplier,
                    continueAfterTarget = saved.continueAfterTarget,
                    isVibrationEnabled = saved.isVibrationEnabled,
                    isSoundEnabled = saved.isSoundEnabled,
                    tasbihSoundOption = saved.tasbihSoundOption,
                    isHeartbeatEnabled = saved.isHeartbeatEnabled,
                    isNightModeEnabled = saved.isNightModeEnabled,
                    heartScale = saved.heartScale,
                    heartPosition = saved.heartPosition,
                    isDhikrVoiceEnabled = saved.isDhikrVoiceEnabled,
                    isIstighfarChantEnabled = saved.isIstighfarChantEnabled,
                    isVoicePromptEnabled = saved.isVoicePromptEnabled,
                    audioVolume = saved.audioVolume,
                    customAudioUri = saved.customAudioUri,
                    customAudioName = saved.customAudioName,
                    healingSpots = restoredSpots,
                    totalLifetimeCount = saved.totalLifetimeCount,
                    goodDeedsCount = saved.goodDeedsCount,
                    sinsCount = saved.sinsCount,
                    statistics = stats,
                    isLoaded = true
                )
            }
        }
    }

    private fun observeRoomCollections() {
        viewModelScope.launch {
            repository.completedWirds.collect { wirds ->
                _uiState.update { state ->
                    state.copy(
                        completedWirds = wirds,
                        statistics = TasbihStatisticsCalculator.compute(
                            totalLifetimeCount = TasbihNumberUtils.toSafeLongClamped(state.totalLifetimeCount, 0L),
                            dailyLogs = state.dailyLogs,
                            completedWirds = wirds
                        )
                    )
                }
            }
        }
        viewModelScope.launch {
            repository.dailyLogs.collect { logs ->
                _uiState.update { state ->
                    state.copy(
                        dailyLogs = logs,
                        statistics = TasbihStatisticsCalculator.compute(
                            totalLifetimeCount = TasbihNumberUtils.toSafeLongClamped(state.totalLifetimeCount, 0L),
                            dailyLogs = logs,
                            completedWirds = state.completedWirds
                        )
                    )
                }
            }
        }
        viewModelScope.launch {
            repository.customAdhkar.collect { items ->
                _uiState.update { it.copy(customAdhkar = items) }
            }
        }
        viewModelScope.launch {
            repository.dhikrConfigs.collect { configs ->
                _uiState.update { state ->
                    val matchingId = state.selectedDhikrId
                        ?: configs.firstOrNull { it.text == state.selectedDhikr }?.id
                    state.copy(
                        dhikrItems = configs,
                        selectedDhikrId = matchingId
                    )
                }
            }
        }
        viewModelScope.launch {
            repository.externalDhikrLogs.collect { logs ->
                _uiState.update { it.copy(externalDhikrLogs = logs) }
            }
        }
    }

    private fun observeTtsStatus() {
        viewModelScope.launch {
            feedbackPlayer.ttsAvailable.collect { available ->
                _uiState.update { it.copy(ttsAvailable = available) }
            }
        }
    }

    private fun currentAudioOptions(state: TasbihUiState): AudioPlaybackOptions = AudioPlaybackOptions(
        vibrationEnabled = state.isVibrationEnabled,
        clickSoundEnabled = state.isSoundEnabled,
        dhikrVoiceEnabled = state.isDhikrVoiceEnabled,
        istighfarChantEnabled = state.isIstighfarChantEnabled,
        voicePromptEnabled = state.isVoicePromptEnabled,
        volume = state.audioVolume,
        customAudioUri = state.customAudioUri,
        soundOption = state.tasbihSoundOption
    )

    fun incrementManual() {
        incrementInternal(fromAutoPlay = false)
    }

    fun decrementManual() {
        val current = _uiState.value
        if (current.currentCount <= BigInteger.ZERO) return

        val updatedCount = (current.currentCount - BigInteger.ONE).coerceAtLeast(BigInteger.ZERO)
        val updatedLifetime = (current.totalLifetimeCount - BigInteger.ONE).coerceAtLeast(BigInteger.ZERO)
        val updatedSpots = if (updatedCount == BigInteger.ZERO) {
            emptyList()
        } else if (current.healingSpots.isNotEmpty()) {
            current.healingSpots.dropLast(1)
        } else {
            emptyList()
        }

        if (updatedCount < current.safeTarget) {
            hasRecordedCurrentGoalCompletion = false
        }

        _uiState.update { state ->
            state.copy(
                currentCount = updatedCount,
                totalLifetimeCount = updatedLifetime,
                healingSpots = updatedSpots,
                completionPhase = CompletionPhase.NORMAL,
                showCompletionDialog = false,
                statistics = TasbihStatisticsCalculator.compute(
                    totalLifetimeCount = TasbihNumberUtils.toSafeLongClamped(updatedLifetime, 0L),
                    dailyLogs = state.dailyLogs,
                    completedWirds = state.completedWirds
                )
            )
        }

        viewModelScope.launch {
            repository.saveCount(updatedCount, updatedLifetime)
            repository.saveHealingSpotsRaw(HeartImpactSpot.serializeList(updatedSpots))
            repository.incrementDhikrUsage(current.selectedDhikr, -1L)
        }
    }

    private fun incrementInternal(fromAutoPlay: Boolean) {
        var newCount = BigInteger.ZERO
        var newLifetime = BigInteger.ZERO
        var target = BigInteger.valueOf(100L)
        var dhikr = ""
        var reachedNow = false
        var options: AudioPlaybackOptions? = null
        var updatedSpots: List<HeartImpactSpot> = emptyList()
        var isIstighfarTick = false
        var updatedGoodDeeds = BigInteger.ZERO
        var updatedSins = BigInteger.ZERO

        // Pause further increments on the completed wird while the full celebration plays.
        if (_uiState.value.completionPhase == CompletionPhase.CELEBRATION) {
            return
        }

        _uiState.update { state ->
            newCount = state.currentCount + BigInteger.ONE
            newLifetime = state.totalLifetimeCount + BigInteger.ONE
            target = state.safeTarget
            dhikr = state.selectedDhikr
            options = currentAudioOptions(state)
            isIstighfarTick = TasbihStatisticsCalculator.isIstighfar(dhikr)

            val goodDeedsDelta = BigInteger.valueOf(GoodDeedsConfig.GOOD_DEEDS_PER_ISTIGHFAR)
            updatedGoodDeeds = if (isIstighfarTick) {
                state.goodDeedsCount.add(goodDeedsDelta)
            } else {
                state.goodDeedsCount
            }
            updatedSins = if (isIstighfarTick) {
                state.sinsCount.subtract(BigInteger.valueOf(GoodDeedsConfig.SINS_DECREASE_PER_ISTIGHFAR))
            } else {
                state.sinsCount
            }
            val nextGoodDeedsTick = if (isIstighfarTick) state.goodDeedsTick + 1L else state.goodDeedsTick
            val nextSinsTick = if (isIstighfarTick) state.sinsTick + 1L else state.sinsTick

            val shouldAddPermanentRegion = if (target <= TasbihNumberUtils.BIG_240) {
                state.healingSpots.size < 240
            } else {
                val scaledSpotProgress = newCount.multiply(TasbihNumberUtils.BIG_240).divide(target)
                state.healingSpots.isEmpty() ||
                    (state.healingSpots.size < 240 && scaledSpotProgress > BigInteger.valueOf(state.healingSpots.size.toLong()))
            }
            updatedSpots = if (shouldAddPermanentRegion) {
                val tapIdx = if (target <= TasbihNumberUtils.BIG_240) {
                    TasbihNumberUtils.toSafeIntClamped(newCount, 1)
                } else {
                    state.healingSpots.size + 1
                }
                val spot = HeartSpotDistributor.nextSpotBig(
                    id = nextSpotId++,
                    tapIndex = tapIdx,
                    targetCount = target,
                    existingSpots = state.healingSpots
                )
                state.healingSpots + spot
            } else {
                state.healingSpots
            }

            val crossedGoal = !hasRecordedCurrentGoalCompletion && newCount >= target
            if (crossedGoal) {
                hasRecordedCurrentGoalCompletion = true
                reachedNow = true
            }

            val nextPhase = when {
                reachedNow -> CompletionPhase.CELEBRATION
                else -> state.completionPhase
            }

            state.copy(
                currentCount = newCount,
                totalLifetimeCount = newLifetime,
                goodDeedsCount = updatedGoodDeeds,
                sinsCount = updatedSins,
                goodDeedsTick = nextGoodDeedsTick,
                sinsTick = nextSinsTick,
                healingSpots = updatedSpots,
                pulseTick = state.pulseTick + 1L,
                completionPhase = nextPhase,
                showCompletionDialog = nextPhase == CompletionPhase.COMPLETION_DIALOG,
                statistics = TasbihStatisticsCalculator.compute(
                    totalLifetimeCount = TasbihNumberUtils.toSafeLongClamped(newLifetime, 0L),
                    dailyLogs = state.dailyLogs,
                    completedWirds = state.completedWirds
                )
            )
        }

        val serializedSpots = HeartImpactSpot.serializeList(updatedSpots)
        viewModelScope.launch {
            repository.saveCount(newCount, newLifetime)
            if (isIstighfarTick) {
                repository.saveGoodDeedsAndSins(updatedGoodDeeds, updatedSins)
            }
            repository.saveHealingSpotsRaw(serializedSpots)
            repository.incrementDhikrUsage(dhikr, 1L)
            if (reachedNow) {
                repository.recordCompletedWird(
                    dhikrText = dhikr,
                    count = newCount,
                    targetCount = target
                )
            }
        }

        val audioOptions = options ?: return
        if (reachedNow) {
            feedbackPlayer.onGoalReached(dhikr, audioOptions)
            if (fromAutoPlay && !_uiState.value.continueAfterTarget) {
                stopAutoPlay()
            }
        } else {
            feedbackPlayer.onTick(
                dhikr,
                audioOptions,
                isAutoPlay = fromAutoPlay,
                count = TasbihNumberUtils.toSafeIntClamped(newCount, 0)
            )
        }
    }

    /**
     * Adds dhikr performed outside the app to the current counter without changing [targetCount]
     * and without triggering thousands of fake tap animations or bead drops.
     * Persists atomically with the external history log before updating the UI count.
     */
    fun addExternalDhikrCount(
        rawInput: String,
        operationId: String = UUID.randomUUID().toString(),
        timestampMillis: Long = System.currentTimeMillis()
    ): Boolean {
        val current = _uiState.value
        if (current.isAddingExternalCount) return false
        if (current.completionPhase == CompletionPhase.CELEBRATION) {
            _uiState.update {
                it.copy(externalAddError = "يُرجى الانتظار لحظة حتى ينتهي الاحتفال الحالي")
            }
            return false
        }

        val normalized = TasbihNumberUtils.normalizeDigits(rawInput).trim()
        if (normalized.isEmpty() || normalized.startsWith("-") || normalized.startsWith("\u2212")) {
            return false
        }
        val addedCount = TasbihNumberUtils.parsePositiveBigInteger(normalized) ?: return false
        val safeOpId = operationId.trim().ifEmpty { UUID.randomUUID().toString() }
        if (safeOpId in submittedExternalOperationIds) {
            return false
        }
        if (current.externalDhikrLogs.any { it.operationId == safeOpId }) {
            return false
        }

        val previousCount = current.currentCount
        val target = current.safeTarget
        val newCount = previousCount.add(addedCount)
        val newLifetime = current.totalLifetimeCount.add(addedCount)
        val dhikr = current.selectedDhikr
        val audioOptions = currentAudioOptions(current)
        val crossedGoal = !hasRecordedCurrentGoalCompletion && newCount >= target

        // Compute at most (240 - existing) spots directly — never loops thousands of times.
        val desiredSpotCount = if (newCount >= target) {
            240
        } else {
            val scaled = newCount.multiply(TasbihNumberUtils.BIG_240).divide(target)
            TasbihNumberUtils.toSafeIntClamped(scaled.coerceAtMost(TasbihNumberUtils.BIG_240), 0)
        }
        val updatedSpots = if (desiredSpotCount > current.healingSpots.size) {
            val mutable = current.healingSpots.toMutableList()
            val toAdd = desiredSpotCount - mutable.size
            for (i in 0 until toAdd) {
                val tapIdx = mutable.size + 1
                mutable.add(
                    HeartSpotDistributor.nextSpotBig(
                        id = nextSpotId++,
                        tapIndex = tapIdx,
                        targetCount = target,
                        existingSpots = mutable
                    )
                )
            }
            mutable.toList()
        } else {
            current.healingSpots
        }
        val serializedSpots = HeartImpactSpot.serializeList(updatedSpots)

        submittedExternalOperationIds.add(safeOpId)
        _uiState.update { it.copy(isAddingExternalCount = true, externalAddError = null) }

        viewModelScope.launch {
            val result = repository.recordExternalDhikrAddition(
                operationId = safeOpId,
                dhikrText = dhikr,
                addedCount = addedCount,
                previousCount = previousCount,
                newCount = newCount,
                newLifetimeCount = newLifetime,
                targetCount = target,
                healingSpotsRaw = serializedSpots,
                crossedGoal = crossedGoal,
                createdAtMillis = timestampMillis
            )

            result.fold(
                onSuccess = { inserted ->
                    if (!inserted) {
                        _uiState.update {
                            it.copy(
                                isAddingExternalCount = false,
                                activeSheet = null
                            )
                        }
                        return@launch
                    }

                    if (crossedGoal) {
                        hasRecordedCurrentGoalCompletion = true
                        stopAutoPlay()
                    }

                    val eventId = nextExternalEventId++
                    val celebrationTrigger = if (crossedGoal) {
                        nextExternalCelebrationTrigger++
                    } else {
                        _uiState.value.externalCelebrationTrigger
                    }

                    _uiState.update { state ->
                        val nextPhase = if (crossedGoal) {
                            CompletionPhase.CELEBRATION
                        } else {
                            state.completionPhase
                        }
                        state.copy(
                            currentCount = newCount,
                            totalLifetimeCount = newLifetime,
                            healingSpots = updatedSpots,
                            externalAdditionEvent = ExternalAdditionEvent(
                                id = eventId,
                                fromCount = previousCount,
                                toCount = newCount,
                                addedAmount = addedCount
                            ),
                            externalCelebrationTrigger = celebrationTrigger,
                            isAddingExternalCount = false,
                            externalAddError = null,
                            completionPhase = nextPhase,
                            showCompletionDialog = nextPhase == CompletionPhase.COMPLETION_DIALOG,
                            activeSheet = null,
                            statistics = TasbihStatisticsCalculator.compute(
                                totalLifetimeCount = TasbihNumberUtils.toSafeLongClamped(newLifetime, 0L),
                                dailyLogs = state.dailyLogs,
                                completedWirds = state.completedWirds
                            )
                        )
                    }

                    if (crossedGoal) {
                        feedbackPlayer.onGoalReached(dhikr, audioOptions)
                    }
                },
                onFailure = {
                    submittedExternalOperationIds.remove(safeOpId)
                    _uiState.update {
                        it.copy(
                            isAddingExternalCount = false,
                            externalAddError = "تعذّر حفظ الإضافة في السجل، لم يتغيّر العداد"
                        )
                    }
                }
            )
        }
        return true
    }

    fun clearExternalAddError() {
        _uiState.update { it.copy(externalAddError = null) }
    }

    fun toggleAutoPlay() {
        if (_uiState.value.isAutoPlaying) {
            stopAutoPlay()
        } else {
            startAutoPlay()
        }
    }

    fun startAutoPlay() {
        val current = _uiState.value
        if (current.completionPhase == CompletionPhase.CELEBRATION) {
            return
        }
        if (current.currentCount >= current.safeTarget && !current.continueAfterTarget) {
            _uiState.update {
                it.copy(
                    completionPhase = CompletionPhase.COMPLETION_DIALOG,
                    showCompletionDialog = true,
                    isAutoPlaying = false
                )
            }
            return
        }

        autoPlayJob?.cancel()
        val generation = ++autoPlayGeneration
        _uiState.update { it.copy(isAutoPlaying = true) }

        autoPlayJob = viewModelScope.launch {
            while (isActive && generation == autoPlayGeneration) {
                val interval = PlaybackSpeedConfig.intervalMs(_uiState.value.playbackSpeedMultiplier)
                delay(interval)
                if (!isActive || generation != autoPlayGeneration || !_uiState.value.isAutoPlaying) break

                val stateBeforeTick = _uiState.value
                if (stateBeforeTick.currentCount >= stateBeforeTick.safeTarget &&
                    !stateBeforeTick.continueAfterTarget
                ) {
                    stopAutoPlay()
                    break
                }
                incrementInternal(fromAutoPlay = true)
            }
        }
    }

    fun stopAutoPlay() {
        autoPlayGeneration++
        autoPlayJob?.cancel()
        autoPlayJob = null
        feedbackPlayer.stopAudio()
        _uiState.update { it.copy(isAutoPlaying = false) }
    }

    fun cyclePlaybackSpeed() {
        setPlaybackSpeedMultiplier(PlaybackSpeedConfig.nextCycle(_uiState.value.playbackSpeedMultiplier))
    }

    fun setPlaybackSpeed(speed: PlaybackSpeed) {
        setPlaybackSpeedMultiplier(speed.multiplier.toFloat())
    }

    fun setPlaybackSpeedMultiplier(multiplier: Float) {
        val normalized = PlaybackSpeedConfig.normalize(multiplier)
        val current = _uiState.value
        if (current.playbackSpeedMultiplier == normalized) return

        val wasPlaying = current.isAutoPlaying
        _uiState.update {
            it.copy(
                playbackSpeed = PlaybackSpeed.fromMultiplier(normalized),
                playbackSpeedMultiplier = normalized
            )
        }
        persistSpeedJob?.cancel()
        persistSpeedJob = viewModelScope.launch {
            repository.savePlaybackSpeedMultiplier(normalized)
        }
        if (wasPlaying) {
            startAutoPlay()
        }
    }

    /**
     * Called strictly when TransformingHeart's full goal celebration animation finishes naturally.
     * Guarded so repeated calls, recompositions, or resets during celebration never show a stale dialog.
     */
    fun onCelebrationFinished() {
        _uiState.update { state ->
            if (state.completionPhase == CompletionPhase.CELEBRATION) {
                state.copy(
                    completionPhase = CompletionPhase.COMPLETION_DIALOG,
                    showCompletionDialog = true
                )
            } else {
                state
            }
        }
    }

    fun startNewWird() {
        stopAutoPlay()
        hasRecordedCurrentGoalCompletion = false
        _uiState.update {
            it.copy(
                currentCount = BigInteger.ZERO,
                healingSpots = emptyList(),
                completionPhase = CompletionPhase.NORMAL,
                showCompletionDialog = false,
                activeSheet = null
            )
        }
        viewModelScope.launch {
            repository.resetCurrentCountOnly()
        }
    }

    fun continueAfterGoal() {
        _uiState.update {
            it.copy(
                continueAfterTarget = true,
                completionPhase = CompletionPhase.NORMAL,
                showCompletionDialog = false
            )
        }
        viewModelScope.launch { repository.saveContinueAfterTarget(true) }
    }

    fun dismissCompletionDialog() {
        _uiState.update {
            it.copy(
                completionPhase = CompletionPhase.NORMAL,
                showCompletionDialog = false
            )
        }
    }

    fun selectTarget(target: Int) {
        selectTargetBig(BigInteger.valueOf(target.coerceAtLeast(1).toLong()))
    }

    fun selectTargetBig(target: BigInteger) {
        val sanitized = if (target > BigInteger.ZERO) target else BigInteger.ONE
        val activeDhikr = _uiState.value.selectedDhikr
        _uiState.update { state ->
            hasRecordedCurrentGoalCompletion = state.currentCount >= sanitized
            val adjustedSpots = if (state.healingSpots.isNotEmpty()) {
                HeartSpotDistributor.recalibrateSpotsForTargetBig(state.healingSpots, sanitized)
            } else {
                state.healingSpots
            }
            state.copy(
                targetCount = sanitized,
                healingSpots = adjustedSpots,
                activeSheet = null
            )
        }
        viewModelScope.launch {
            repository.saveTarget(sanitized, activeDhikr)
            repository.saveHealingSpotsRaw(HeartImpactSpot.serializeList(_uiState.value.healingSpots))
        }
    }

    fun applyCustomTarget(rawInput: String): Boolean {
        val parsed = TasbihNumberUtils.parsePositiveBigInteger(rawInput) ?: return false
        selectTargetBig(parsed)
        return true
    }

    fun selectDhikrConfig(item: DhikrConfigEntity) {
        val target = item.effectiveTargetBig
        _uiState.update { state ->
            hasRecordedCurrentGoalCompletion = state.currentCount >= target
            state.copy(
                selectedDhikr = item.text,
                selectedDhikrId = item.id,
                targetCount = target,
                activeSheet = null
            )
        }
        viewModelScope.launch {
            repository.saveSelectedDhikr(item.text, item.id)
            repository.saveTarget(target, item.text)
        }
    }

    fun addCustomDhikr(rawText: String, rawTarget: String = ""): Boolean {
        val trimmed = rawText.trim()
        if (trimmed.isEmpty()) return false
        val target = if (rawTarget.isBlank()) {
            _uiState.value.safeTarget
        } else {
            TasbihNumberUtils.parsePositiveBigInteger(rawTarget) ?: return false
        }

        viewModelScope.launch {
            val newId = repository.addCustomDhikr(trimmed, target)
            _uiState.update { state ->
                hasRecordedCurrentGoalCompletion = state.currentCount >= target
                state.copy(
                    selectedDhikr = trimmed,
                    selectedDhikrId = newId,
                    targetCount = target,
                    activeSheet = null
                )
            }
            repository.saveSelectedDhikr(trimmed, newId)
            repository.saveTarget(target, trimmed)
        }
        return true
    }

    fun updateDhikrConfig(item: DhikrConfigEntity, newNameRaw: String, newTargetRaw: String): Boolean {
        val newName = newNameRaw.trim()
        val parsedTarget = TasbihNumberUtils.parsePositiveBigInteger(newTargetRaw)
        if (newName.isEmpty() || parsedTarget == null) {
            return false
        }
        val updated = item.copy(
            text = newName,
            targetCount = TasbihNumberUtils.toSafeIntClamped(parsedTarget, 1),
            targetCountText = parsedTarget.toString()
        )
        val isActiveItem = _uiState.value.selectedDhikrId == item.id ||
            _uiState.value.selectedDhikr == item.text

        _uiState.update { state ->
            if (isActiveItem) {
                hasRecordedCurrentGoalCompletion = state.currentCount >= parsedTarget
                val adjustedSpots = if (state.healingSpots.isNotEmpty()) {
                    HeartSpotDistributor.recalibrateSpotsForTargetBig(state.healingSpots, parsedTarget)
                } else {
                    state.healingSpots
                }
                state.copy(
                    selectedDhikr = newName,
                    targetCount = parsedTarget,
                    healingSpots = adjustedSpots,
                    activeSheet = ActiveSheet.DhikrPicker
                )
            } else {
                state.copy(activeSheet = ActiveSheet.DhikrPicker)
            }
        }

        viewModelScope.launch {
            repository.updateDhikrConfig(updated)
            if (isActiveItem) {
                repository.saveSelectedDhikr(newName, item.id)
                repository.saveTarget(parsedTarget, newName)
            }
        }
        return true
    }

    fun requestEditDhikr(item: DhikrConfigEntity) {
        _uiState.update { it.copy(activeSheet = ActiveSheet.EditDhikr(item)) }
    }

    fun requestDeleteCustomDhikr(item: DhikrConfigEntity) {
        if (!item.isCustom) return
        _uiState.update { it.copy(activeSheet = ActiveSheet.DeleteDhikrConfirm(item)) }
    }

    fun confirmDeleteCustomDhikr(item: DhikrConfigEntity) {
        if (!item.isCustom) return
        viewModelScope.launch {
            repository.deleteCustomDhikrConfig(item.id)
            val fallback = _uiState.value.dhikrItems.firstOrNull { !it.isCustom && it.id != item.id }
            if (_uiState.value.selectedDhikrId == item.id && fallback != null) {
                val fallbackTarget = fallback.effectiveTargetBig
                repository.saveSelectedDhikr(fallback.text, fallback.id)
                repository.saveTarget(fallbackTarget, fallback.text)
                _uiState.update {
                    it.copy(
                        selectedDhikr = fallback.text,
                        selectedDhikrId = fallback.id,
                        targetCount = fallbackTarget,
                        activeSheet = ActiveSheet.DhikrPicker
                    )
                }
            } else {
                _uiState.update { it.copy(activeSheet = ActiveSheet.DhikrPicker) }
            }
        }
    }

    fun selectStatsPeriod(period: StatsPeriod) {
        _uiState.update { it.copy(statsPeriod = period) }
    }

    fun requestClearHistory() {
        _uiState.update { it.copy(activeSheet = ActiveSheet.ClearHistoryConfirm) }
    }

    fun confirmClearHistory() {
        viewModelScope.launch {
            repository.clearAllHistory()
            _uiState.update { state ->
                state.copy(
                    completedWirds = emptyList(),
                    dailyLogs = emptyList(),
                    statistics = TasbihStatisticsCalculator.compute(
                        totalLifetimeCount = TasbihNumberUtils.toSafeLongClamped(state.totalLifetimeCount, 0L),
                        dailyLogs = emptyList(),
                        completedWirds = emptyList()
                    ),
                    activeSheet = ActiveSheet.History
                )
            }
        }
    }

    fun deleteWirdSession(id: Long) {
        viewModelScope.launch { repository.deleteWirdSession(id) }
    }

    suspend fun buildBackupJson(): String = repository.exportBackupJson()

    fun restoreBackupJson(json: String, successMsg: String, errorMsg: String) {
        viewModelScope.launch {
            val result = repository.importBackupJson(json)
            if (result.isSuccess) {
                restorePersistedState()
                _uiState.update { it.copy(statusMessage = successMsg) }
            } else {
                _uiState.update { it.copy(statusMessage = errorMsg) }
            }
        }
    }

    fun setStatusMessage(message: String?) {
        _uiState.update { it.copy(statusMessage = message) }
    }

    fun toggleVibration() {
        val updated = !_uiState.value.isVibrationEnabled
        _uiState.update { it.copy(isVibrationEnabled = updated) }
        viewModelScope.launch { repository.saveVibrationEnabled(updated) }
    }

    fun toggleSound() {
        val updated = !_uiState.value.isSoundEnabled
        _uiState.update { it.copy(isSoundEnabled = updated) }
        viewModelScope.launch { repository.saveSoundEnabled(updated) }
    }

    fun selectTasbihSoundOption(option: TasbihSoundOption) {
        _uiState.update { it.copy(tasbihSoundOption = option) }
        viewModelScope.launch { repository.saveTasbihSoundOption(option) }
    }

    fun previewTasbihSoundOption(option: TasbihSoundOption) {
        feedbackPlayer.playSoundEffectPreview(option, _uiState.value.audioVolume)
    }

    fun toggleHeartbeat() {
        val updated = !_uiState.value.isHeartbeatEnabled
        _uiState.update { it.copy(isHeartbeatEnabled = updated) }
        viewModelScope.launch { repository.saveHeartbeatEnabled(updated) }
    }

    fun toggleNightMode() {
        val updated = !_uiState.value.isNightModeEnabled
        _uiState.update { it.copy(isNightModeEnabled = updated) }
        viewModelScope.launch { repository.saveNightModeEnabled(updated) }
    }

    fun setHeartScale(scale: Float) {
        val clamped = scale.coerceIn(
            HeartAppearanceDefaults.MIN_SCALE,
            HeartAppearanceDefaults.MAX_SCALE
        )
        _uiState.update { it.copy(heartScale = clamped) }
        viewModelScope.launch { repository.saveHeartScale(clamped) }
    }

    fun resetHeartScale() {
        setHeartScale(HeartAppearanceDefaults.DEFAULT_SCALE)
    }

    fun setHeartPosition(position: HeartPosition) {
        _uiState.update { it.copy(heartPosition = position) }
        viewModelScope.launch { repository.saveHeartPosition(position) }
    }

    /**
     * Sets an optional symbolic starting sins balance (0 or positive integer)
     * without affecting the tasbih counter, target, or accumulated good deeds.
     */
    fun setSymbolicSinsBalance(rawInput: String): Boolean {
        val parsed = TasbihNumberUtils.parseNonNegativeBigInteger(rawInput) ?: return false
        _uiState.update { state ->
            state.copy(sinsCount = parsed)
        }
        viewModelScope.launch {
            repository.saveSinsCount(parsed)
        }
        return true
    }

    fun toggleDhikrVoice() {
        val updated = !_uiState.value.isDhikrVoiceEnabled
        _uiState.update { it.copy(isDhikrVoiceEnabled = updated) }
        viewModelScope.launch { repository.saveDhikrVoiceEnabled(updated) }
    }

    fun toggleIstighfarChant() {
        val updated = !_uiState.value.isIstighfarChantEnabled
        _uiState.update { it.copy(isIstighfarChantEnabled = updated) }
        viewModelScope.launch { repository.saveIstighfarChantEnabled(updated) }
    }

    fun toggleVoicePrompt() {
        val updated = !_uiState.value.isVoicePromptEnabled
        _uiState.update { it.copy(isVoicePromptEnabled = updated) }
        viewModelScope.launch { repository.saveVoicePromptEnabled(updated) }
    }

    fun setAudioVolume(volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        _uiState.update { it.copy(audioVolume = clamped) }
        viewModelScope.launch { repository.saveAudioVolume(clamped) }
    }

    fun setCustomAudioFile(uri: String?, displayName: String?) {
        _uiState.update { it.copy(customAudioUri = uri, customAudioName = displayName) }
        viewModelScope.launch { repository.saveCustomAudio(uri, displayName) }
    }

    fun previewCurrentAudio() {
        val state = _uiState.value
        if (state.isIstighfarChantEnabled && TasbihStatisticsCalculator.isIstighfar(state.selectedDhikr)) {
            feedbackPlayer.playIstighfarPreview(state.audioVolume)
        } else {
            feedbackPlayer.speakPrompt(state.selectedDhikr, state.audioVolume, state.customAudioUri)
        }
    }

    fun toggleContinueAfterTarget() {
        val updated = !_uiState.value.continueAfterTarget
        _uiState.update { it.copy(continueAfterTarget = updated) }
        viewModelScope.launch { repository.saveContinueAfterTarget(updated) }
    }

    fun requestResetConfirmation() {
        _uiState.update { it.copy(activeSheet = ActiveSheet.ResetConfirm) }
    }

    fun confirmResetCounter() {
        stopAutoPlay()
        hasRecordedCurrentGoalCompletion = false
        _uiState.update {
            it.copy(
                currentCount = BigInteger.ZERO,
                healingSpots = emptyList(),
                completionPhase = CompletionPhase.NORMAL,
                showCompletionDialog = false,
                activeSheet = null
            )
        }
        viewModelScope.launch {
            repository.resetCurrentCountOnly()
        }
    }

    fun openSheet(sheet: ActiveSheet) {
        _uiState.update {
            it.copy(
                activeSheet = sheet,
                statusMessage = null,
                externalAddError = null
            )
        }
    }

    fun closeSheet() {
        _uiState.update {
            it.copy(
                activeSheet = null,
                statusMessage = null,
                externalAddError = null
            )
        }
    }

    override fun onCleared() {
        stopAutoPlay()
        feedbackPlayer.release()
        super.onCleared()
    }
}

class TasbihViewModelFactory(
    private val repository: TasbihRepository,
    private val feedbackPlayer: TasbihFeedbackPlayer
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(TasbihViewModel::class.java)) {
            return TasbihViewModel(repository, feedbackPlayer) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
