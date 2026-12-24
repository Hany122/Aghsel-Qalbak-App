package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.audio.AudioPlaybackOptions
import com.example.audio.TasbihFeedbackPlayer
import com.example.data.local.DhikrConfigEntity
import com.example.data.local.WirdGoalEntity
import com.example.data.local.WirdGoalStatus
import com.example.data.local.effectiveAddedCountBig
import com.example.data.local.effectiveCurrentCountBig
import com.example.data.local.effectiveCurrentGoalIstighfarBig
import com.example.data.local.effectiveCurrentGoalSinsDecreasedBig
import com.example.data.local.effectiveStatus
import com.example.data.local.effectiveTargetBig
import com.example.data.repository.TasbihRepository
import com.example.domain.ActiveSheet
import com.example.domain.CompletionPhase
import com.example.domain.DeedsUpdateResult
import com.example.domain.DhikrDeedsCalculator
import com.example.domain.DhikrSource
import com.example.domain.ExternalAdditionEvent
import com.example.domain.GoodDeedsConfig
import com.example.domain.GoalDeedsSummary
import com.example.domain.HeartAppearanceDefaults
import com.example.domain.HeartImpactSpot
import com.example.domain.HeartPosition
import com.example.domain.HeartSpotDistributor
import com.example.domain.IstighfarMeaning
import com.example.domain.IstighfarMeaningsLibrary
import com.example.domain.PlaybackSpeed
import com.example.domain.PlaybackSpeedConfig
import com.example.domain.SinsCalculationMode
import com.example.domain.SoundDefaults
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
    private val processedDeedsOperationIds = LinkedHashSet<String>()
    private var nextSettingsScrollToSinsTrigger = 1L
    private var goalSwitchGeneration = 0L
    private var pendingNewGoalDhikr: String? = null

    private fun registerDeedsOperation(operationId: String): Boolean {
        val cleanId = operationId.trim()
        if (cleanId.isEmpty() || cleanId in processedDeedsOperationIds) {
            return false
        }
        processedDeedsOperationIds.add(cleanId)
        if (processedDeedsOperationIds.size > 512) {
            val iterator = processedDeedsOperationIds.iterator()
            if (iterator.hasNext()) {
                iterator.next()
                iterator.remove()
            }
        }
        return true
    }

    init {
        restorePersistedState()
        observeRoomCollections()
        observeTtsStatus()
    }

    private fun restorePersistedState() {
        viewModelScope.launch {
            repository.ensureSeedAdhkar()
            val saved = repository.storedState.first()
            val initialDailyLogs = repository.dailyLogs.first()
            val initialExternalLogs = repository.externalDhikrLogs.first()
            val parsedGoalHistory = GoalDeedsSummary.parseList(saved.goalHistoryRaw)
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

            // Reconcile cumulative Istighfar from unified actual sources (never from targetCount or overlapping sums).
            val historyIstighfarSum = parsedGoalHistory.fold(BigInteger.ZERO) { acc, item ->
                acc.add(item.istighfarCountBig)
            }
            val savedCurrentGoalIstighfar = saved.currentGoalIstighfarCount.max(BigInteger.ZERO)
            val historyPlusCurrentGoal = historyIstighfarSum.add(savedCurrentGoalIstighfar)
            val dailyIstighfarTotal = initialDailyLogs
                .filter { TasbihStatisticsCalculator.isIstighfar(it.dhikrText) }
                .fold(BigInteger.ZERO) { acc, log -> acc.add(BigInteger.valueOf(log.count.coerceAtLeast(0L))) }
            val externalIstighfarLogsTotal = initialExternalLogs
                .filter { TasbihStatisticsCalculator.isIstighfar(it.dhikrText) }
                .fold(BigInteger.ZERO) { acc, log -> acc.add(log.effectiveAddedCountBig) }
            val legacySingleGoalFloor = if (
                dailyIstighfarTotal == BigInteger.ZERO &&
                parsedGoalHistory.isEmpty() &&
                TasbihStatisticsCalculator.isIstighfar(saved.selectedDhikr)
            ) {
                saved.currentCount.max(BigInteger.ZERO)
            } else {
                BigInteger.ZERO
            }
            val reconciledTotalIstighfar = maxOf(
                saved.totalIstighfarAllGoals.max(BigInteger.ZERO),
                historyPlusCurrentGoal,
                dailyIstighfarTotal,
                externalIstighfarLogsTotal,
                legacySingleGoalFloor
            )
            val expectedGoodDeeds = reconciledTotalIstighfar.multiply(
                BigInteger.valueOf(GoodDeedsConfig.GOOD_DEEDS_PER_ISTIGHFAR)
            )
            val reconciledGoodDeeds = maxOf(saved.goodDeedsCount.max(BigInteger.ZERO), expectedGoodDeeds)
            val reconciledExternalIstighfar = maxOf(
                saved.externalIstighfarAllGoals.max(BigInteger.ZERO),
                externalIstighfarLogsTotal
            )
            val reconciledDirectIstighfar = maxOf(
                saved.directIstighfarAllGoals.max(BigInteger.ZERO),
                reconciledTotalIstighfar.subtract(reconciledExternalIstighfar).max(BigInteger.ZERO)
            )
            val reconciledCurrentGoalIstighfar = if (
                savedCurrentGoalIstighfar == BigInteger.ZERO &&
                parsedGoalHistory.isEmpty() &&
                TasbihStatisticsCalculator.isIstighfar(saved.selectedDhikr) &&
                saved.currentCount > BigInteger.ZERO
            ) {
                saved.currentCount.max(BigInteger.ZERO)
            } else {
                savedCurrentGoalIstighfar
            }
            // Unified single source of truth: in OPEN_DECREMENT mode, sinsIndicator = -eligibleIstighfarCount.
            // Repairs stale non-zero values (e.g., -76 with 3,087 Istighfars -> -3,087) without adding or doubling.
            val reconciledOpenSins = if (saved.sinsCalculationMode == SinsCalculationMode.OPEN_DECREMENT) {
                reconciledTotalIstighfar.negate()
            } else {
                saved.openSinsCounter
            }
            val reconciledTotalSinsDecreased = if (
                saved.sinsCalculationMode == SinsCalculationMode.OPEN_DECREMENT &&
                saved.totalSinsDecreasedAllGoals < reconciledTotalIstighfar
            ) {
                reconciledTotalIstighfar
            } else {
                saved.totalSinsDecreasedAllGoals.max(BigInteger.ZERO)
            }
            val reconciledMeaningMilestone = maxOf(
                saved.lastShownMeaningMilestone.coerceAtLeast(0L),
                IstighfarMeaningsLibrary.milestoneForCount(reconciledTotalIstighfar)
            )

            val deedsReconciled = reconciledTotalIstighfar != saved.totalIstighfarAllGoals ||
                reconciledGoodDeeds != saved.goodDeedsCount ||
                reconciledOpenSins != saved.openSinsCounter ||
                reconciledDirectIstighfar != saved.directIstighfarAllGoals ||
                reconciledExternalIstighfar != saved.externalIstighfarAllGoals ||
                reconciledCurrentGoalIstighfar != saved.currentGoalIstighfarCount ||
                reconciledTotalSinsDecreased != saved.totalSinsDecreasedAllGoals
            if (deedsReconciled) {
                runCatching {
                    repository.saveDeedsStats(
                        goodDeedsCount = reconciledGoodDeeds,
                        sinsCount = saved.sinsCount.max(BigInteger.ZERO),
                        openSinsCounter = reconciledOpenSins,
                        currentGoalIstighfarCount = reconciledCurrentGoalIstighfar,
                        totalIstighfarAllGoals = reconciledTotalIstighfar,
                        directIstighfarAllGoals = reconciledDirectIstighfar,
                        externalIstighfarAllGoals = reconciledExternalIstighfar,
                        currentGoalSinsDecreased = saved.currentGoalSinsDecreased.max(BigInteger.ZERO),
                        totalSinsDecreasedAllGoals = reconciledTotalSinsDecreased
                    )
                }
            }
            if (reconciledMeaningMilestone != saved.lastShownMeaningMilestone) {
                runCatching {
                    repository.saveMeaningsProgress(
                        lastShownMeaningId = saved.lastShownMeaningId,
                        lastShownMeaningNumber = saved.lastShownMeaningNumber.coerceAtLeast(0),
                        shownMeaningIdsRaw = saved.shownMeaningIdsRaw,
                        lastShownMeaningMilestone = reconciledMeaningMilestone
                    )
                }
            }

            // Safe one-time local restoration + legacy migration into awrad_goals (100% local, zero cloud).
            // Never fabricates counts, never doubles good deeds/sins, and never overwrites intentional resets after repair.
            val nowMillis = System.currentTimeMillis()
            val allDhikrConfigs = runCatching { repository.getAllDhikrConfigsOnce() }.getOrDefault(emptyList())
            val existingGoals = runCatching { repository.getAllGoalsOnce() }.getOrDefault(emptyList())
            val needsOneTimeRepair = saved.awradDataRepairVersion < AWRAD_DATA_REPAIR_VERSION

            val configTotalsByText = allDhikrConfigs.groupBy { it.text }.mapValues { (_, items) ->
                items.fold(BigInteger.ZERO) { acc, item ->
                    acc.add(BigInteger.valueOf(item.totalCount.coerceAtLeast(0L)))
                }
            }
            val configTargetsByText = allDhikrConfigs.associate { item ->
                item.text to item.effectiveTargetBig
            }
            val dailyTotalsByText = initialDailyLogs.groupBy { it.dhikrText }.mapValues { (_, items) ->
                items.fold(BigInteger.ZERO) { acc, log ->
                    acc.add(BigInteger.valueOf(log.count.coerceAtLeast(0L)))
                }
            }
            val externalTotalsByText = initialExternalLogs.groupBy { it.dhikrText }.mapValues { (_, items) ->
                items.fold(BigInteger.ZERO) { acc, log ->
                    acc.add(log.effectiveAddedCountBig)
                }
            }
            val hasArchivedIstighfarHistory = parsedGoalHistory.any {
                TasbihStatisticsCalculator.isIstighfar(it.dhikrText)
            }
            val unarchivedIstighfar = reconciledTotalIstighfar.subtract(historyIstighfarSum).max(BigInteger.ZERO)

            fun provenRecordedCount(dhikrText: String): BigInteger {
                val cfgTotal = configTotalsByText[dhikrText] ?: BigInteger.ZERO
                val dailyTotal = dailyTotalsByText[dhikrText] ?: BigInteger.ZERO
                val externalTotal = externalTotalsByText[dhikrText] ?: BigInteger.ZERO
                val baseRecorded = maxOf(cfgTotal, dailyTotal, externalTotal)
                return if (TasbihStatisticsCalculator.isIstighfar(dhikrText)) {
                    if (hasArchivedIstighfarHistory) {
                        unarchivedIstighfar
                    } else if (baseRecorded > BigInteger.ZERO) {
                        maxOf(baseRecorded, unarchivedIstighfar)
                    } else {
                        BigInteger.ZERO
                    }
                } else {
                    baseRecorded
                }
            }

            fun spotsForGoal(existingSpotsRaw: String, count: BigInteger, target: BigInteger): String {
                if (count <= BigInteger.ZERO) return ""
                val parsed = HeartImpactSpot.parseList(existingSpotsRaw)
                val adjusted = if (parsed.isNotEmpty()) {
                    HeartSpotDistributor.recalibrateSpotsForTargetBig(parsed, target)
                } else {
                    HeartSpotDistributor.rebuildForCountBig(count, target)
                }
                return HeartImpactSpot.serializeList(adjusted)
            }

            val resolvedGoals: List<WirdGoalEntity>
            val resolvedActiveGoalId: Long?
            val activeGoalEntity: WirdGoalEntity?
            var backedUpBeforeRepair = false

            suspend fun ensureLocalSafetyBackup() {
                if (!backedUpBeforeRepair) {
                    backedUpBeforeRepair = true
                    runCatching {
                        repository.createLocalSafetyBackupIfNeeded("pre_awrad_restore_v1")
                    }
                }
            }

            if (existingGoals.isEmpty()) {
                val selectedProven = if (needsOneTimeRepair) provenRecordedCount(saved.selectedDhikr) else BigInteger.ZERO
                val hasArchivedSelected = parsedGoalHistory.any { it.dhikrText == saved.selectedDhikr }
                val primaryCount = if (
                    needsOneTimeRepair &&
                    !hasArchivedSelected &&
                    selectedProven > BigInteger.ZERO &&
                    saved.currentCount != selectedProven
                ) {
                    ensureLocalSafetyBackup()
                    selectedProven
                } else {
                    saved.currentCount.max(BigInteger.ZERO)
                }
                val primaryTarget = if (
                    needsOneTimeRepair &&
                    configTargetsByText[saved.selectedDhikr] != null &&
                    saved.targetCount <= BigInteger.ZERO
                ) {
                    configTargetsByText.getValue(saved.selectedDhikr)
                } else {
                    saved.targetCount.max(BigInteger.ONE)
                }
                val initialStatus = if (primaryCount >= primaryTarget) {
                    WirdGoalStatus.COMPLETED
                } else {
                    WirdGoalStatus.ACTIVE
                }
                val primaryGoalIstighfar = if (TasbihStatisticsCalculator.isIstighfar(saved.selectedDhikr)) {
                    maxOf(reconciledCurrentGoalIstighfar, primaryCount)
                } else {
                    reconciledCurrentGoalIstighfar
                }
                val primarySpotsRaw = if (primaryCount == saved.currentCount) {
                    HeartImpactSpot.serializeList(restoredSpots)
                } else {
                    spotsForGoal(saved.healingSpotsRaw, primaryCount, primaryTarget)
                }
                val migratedGoal = WirdGoalEntity(
                    dhikrText = saved.selectedDhikr,
                    targetCountText = primaryTarget.toString(),
                    currentCountText = primaryCount.toString(),
                    description = "",
                    status = initialStatus.id,
                    healingSpotsRaw = primarySpotsRaw,
                    currentGoalIstighfarText = primaryGoalIstighfar.toString(),
                    currentGoalSinsDecreasedText = saved.currentGoalSinsDecreased.max(BigInteger.ZERO).toString(),
                    createdAtMillis = nowMillis,
                    updatedAtMillis = nowMillis
                )
                val createdGoals = mutableListOf<WirdGoalEntity>()
                val createdId = runCatching { repository.createGoal(migratedGoal) }.getOrDefault(0L)
                if (createdId > 0L) {
                    createdGoals.add(migratedGoal.copy(id = createdId))
                }

                // Also migrate any other dhikr with proven recorded counts into its own independent goal row.
                if (needsOneTimeRepair) {
                    val candidateDhikrs = (configTotalsByText.keys + dailyTotalsByText.keys + externalTotalsByText.keys)
                        .filter { it != saved.selectedDhikr }
                    for (dhikrText in candidateDhikrs) {
                        val proven = provenRecordedCount(dhikrText)
                        if (proven <= BigInteger.ZERO) continue
                        val target = (configTargetsByText[dhikrText] ?: BigInteger.valueOf(100L)).max(BigInteger.ONE)
                        ensureLocalSafetyBackup()
                        val status = if (proven >= target) WirdGoalStatus.COMPLETED else WirdGoalStatus.ACTIVE
                        val goalIstighfar = if (TasbihStatisticsCalculator.isIstighfar(dhikrText)) proven else BigInteger.ZERO
                        val otherGoal = WirdGoalEntity(
                            dhikrText = dhikrText,
                            targetCountText = target.toString(),
                            currentCountText = proven.toString(),
                            description = "",
                            status = status.id,
                            healingSpotsRaw = spotsForGoal("", proven, target),
                            currentGoalIstighfarText = goalIstighfar.toString(),
                            currentGoalSinsDecreasedText = "0",
                            createdAtMillis = nowMillis,
                            updatedAtMillis = nowMillis
                        )
                        val otherId = runCatching { repository.createGoal(otherGoal) }.getOrDefault(0L)
                        if (otherId > 0L) {
                            createdGoals.add(otherGoal.copy(id = otherId))
                        }
                    }
                    runCatching { repository.saveAwradDataRepairVersion(AWRAD_DATA_REPAIR_VERSION) }
                }

                if (createdGoals.isNotEmpty()) {
                    val activeGoal = createdGoals.first()
                    resolvedGoals = createdGoals
                    resolvedActiveGoalId = activeGoal.id
                    activeGoalEntity = activeGoal
                    runCatching { repository.saveActiveGoalId(activeGoal.id) }
                    if (activeGoal.effectiveCurrentCountBig != saved.currentCount) {
                        runCatching {
                            repository.saveCount(activeGoal.effectiveCurrentCountBig, saved.totalLifetimeCount)
                            repository.saveHealingSpotsRaw(activeGoal.healingSpotsRaw)
                        }
                    }
                } else {
                    resolvedGoals = emptyList()
                    resolvedActiveGoalId = null
                    activeGoalEntity = null
                }
            } else if (needsOneTimeRepair) {
                val mutableGoals = existingGoals.toMutableList()
                val countsByDhikr = existingGoals.groupingBy { it.dhikrText }.eachCount()
                var anyRepaired = false

                // Repair corrupted single-per-dhikr rows whose count diverges from proven local records.
                for (index in mutableGoals.indices) {
                    val goal = mutableGoals[index]
                    if ((countsByDhikr[goal.dhikrText] ?: 0) != 1) continue
                    val proven = provenRecordedCount(goal.dhikrText)
                    if (proven <= BigInteger.ZERO) continue
                    val currentGoalCount = goal.effectiveCurrentCountBig
                    val hasArchivedForThis = parsedGoalHistory.any { it.dhikrText == goal.dhikrText }
                    if (hasArchivedForThis) continue
                    val desiredTarget = goal.effectiveTargetBig.takeIf { it > BigInteger.ZERO }
                        ?: configTargetsByText[goal.dhikrText]
                        ?: BigInteger.ONE
                    if (currentGoalCount != proven || goal.effectiveTargetBig != desiredTarget) {
                        ensureLocalSafetyBackup()
                        anyRepaired = true
                        val status = if (proven >= desiredTarget) WirdGoalStatus.COMPLETED else WirdGoalStatus.ACTIVE
                        val repairedSpots = spotsForGoal(goal.healingSpotsRaw, proven, desiredTarget)
                        val repairedIstighfar = if (TasbihStatisticsCalculator.isIstighfar(goal.dhikrText)) {
                            proven
                        } else {
                            BigInteger.ZERO
                        }
                        val repaired = goal.copy(
                            targetCountText = desiredTarget.toString(),
                            currentCountText = proven.toString(),
                            healingSpotsRaw = repairedSpots,
                            currentGoalIstighfarText = repairedIstighfar.toString(),
                            status = status.id,
                            updatedAtMillis = nowMillis
                        )
                        mutableGoals[index] = repaired
                        runCatching {
                            repository.updateGoalTarget(goal.id, desiredTarget, status, nowMillis)
                            repository.updateGoalProgress(
                                goalId = goal.id,
                                currentCount = proven,
                                healingSpotsRaw = repairedSpots,
                                currentGoalIstighfarCount = repairedIstighfar,
                                currentGoalSinsDecreased = goal.effectiveCurrentGoalSinsDecreasedBig,
                                status = status,
                                updatedAtMillis = nowMillis
                            )
                        }
                    }
                }

                // Ensure every dhikr with proven local records has its own independent goal row.
                val existingTexts = mutableGoals.map { it.dhikrText }.toSet()
                val candidateDhikrs = (configTotalsByText.keys + dailyTotalsByText.keys + externalTotalsByText.keys)
                    .filter { it !in existingTexts }
                for (dhikrText in candidateDhikrs) {
                    val proven = provenRecordedCount(dhikrText)
                    if (proven <= BigInteger.ZERO) continue
                    val target = (configTargetsByText[dhikrText] ?: BigInteger.valueOf(100L)).max(BigInteger.ONE)
                    ensureLocalSafetyBackup()
                    anyRepaired = true
                    val status = if (proven >= target) WirdGoalStatus.COMPLETED else WirdGoalStatus.ACTIVE
                    val goalIstighfar = if (TasbihStatisticsCalculator.isIstighfar(dhikrText)) proven else BigInteger.ZERO
                    val newGoal = WirdGoalEntity(
                        dhikrText = dhikrText,
                        targetCountText = target.toString(),
                        currentCountText = proven.toString(),
                        description = "",
                        status = status.id,
                        healingSpotsRaw = spotsForGoal("", proven, target),
                        currentGoalIstighfarText = goalIstighfar.toString(),
                        currentGoalSinsDecreasedText = "0",
                        createdAtMillis = nowMillis,
                        updatedAtMillis = nowMillis
                    )
                    val createdId = runCatching { repository.createGoal(newGoal) }.getOrDefault(0L)
                    if (createdId > 0L) {
                        mutableGoals.add(newGoal.copy(id = createdId))
                    }
                }

                resolvedGoals = mutableGoals
                val matched = mutableGoals.firstOrNull { it.dhikrText == saved.selectedDhikr }
                    ?: mutableGoals.firstOrNull { it.id == saved.activeGoalId }
                    ?: mutableGoals.first()
                resolvedActiveGoalId = matched.id
                activeGoalEntity = matched
                if (saved.activeGoalId != matched.id) {
                    runCatching { repository.saveActiveGoalId(matched.id) }
                }
                if (anyRepaired) {
                    val matchedDhikrId = allDhikrConfigs.firstOrNull { it.text == matched.dhikrText }?.id
                        ?: saved.selectedDhikrId
                    runCatching {
                        repository.saveSelectedDhikr(matched.dhikrText, matchedDhikrId)
                        repository.saveTarget(matched.effectiveTargetBig, matched.dhikrText)
                        repository.saveCount(matched.effectiveCurrentCountBig, saved.totalLifetimeCount)
                        repository.saveHealingSpotsRaw(matched.healingSpotsRaw)
                    }
                }
                runCatching { repository.saveAwradDataRepairVersion(AWRAD_DATA_REPAIR_VERSION) }
            } else {
                resolvedGoals = existingGoals
                val matched = existingGoals.firstOrNull { it.id == saved.activeGoalId }
                    ?: existingGoals.firstOrNull { it.dhikrText == saved.selectedDhikr }
                    ?: existingGoals.first()
                resolvedActiveGoalId = matched.id
                activeGoalEntity = matched
                if (saved.activeGoalId != matched.id) {
                    runCatching { repository.saveActiveGoalId(matched.id) }
                }
            }

            // Reconcile universal cumulative dhikr totals across ALL dhikr types (no fabrication, no doubling).
            // Runs AFTER awrad_goals repair so corrupted rows (e.g. stale 4) never inflate totals.
            val configsAllDhikrSum = allDhikrConfigs.fold(BigInteger.ZERO) { acc, item ->
                acc.add(BigInteger.valueOf(item.totalCount.coerceAtLeast(0L)))
            }
            val goalsAllDhikrSum = resolvedGoals.fold(BigInteger.ZERO) { acc, g ->
                acc.add(g.effectiveCurrentCountBig)
            }
            val dailyAllDhikrSum = initialDailyLogs.fold(BigInteger.ZERO) { acc, log ->
                acc.add(BigInteger.valueOf(log.count.coerceAtLeast(0L)))
            }
            val externalAllDhikrSum = initialExternalLogs.fold(BigInteger.ZERO) { acc, log ->
                acc.add(log.effectiveAddedCountBig)
            }
            val goodDeedsImpliedDhikr = reconciledGoodDeeds
                .divide(BigInteger.valueOf(GoodDeedsConfig.GOOD_DEEDS_PER_DHIKR))
            val reconciledTotalDhikr = maxOf(
                saved.totalDhikrAllGoals.max(BigInteger.ZERO),
                reconciledTotalIstighfar,
                configsAllDhikrSum,
                dailyAllDhikrSum,
                externalAllDhikrSum,
                goalsAllDhikrSum,
                goodDeedsImpliedDhikr
            )
            val reconciledExternalDhikr = maxOf(
                saved.externalDhikrAllGoals.max(BigInteger.ZERO),
                reconciledExternalIstighfar,
                externalAllDhikrSum
            )
            val reconciledDirectDhikr = maxOf(
                saved.directDhikrAllGoals.max(BigInteger.ZERO),
                reconciledDirectIstighfar,
                reconciledTotalDhikr.subtract(reconciledExternalDhikr).max(BigInteger.ZERO)
            )
            val universalExpectedGoodDeeds = reconciledTotalDhikr.multiply(
                BigInteger.valueOf(GoodDeedsConfig.GOOD_DEEDS_PER_DHIKR)
            )
            val universalReconciledGoodDeeds = maxOf(reconciledGoodDeeds, universalExpectedGoodDeeds)
            val universalReconciledOpenSins = if (saved.sinsCalculationMode == SinsCalculationMode.OPEN_DECREMENT) {
                reconciledTotalDhikr.negate()
            } else {
                reconciledOpenSins
            }
            val universalReconciledTotalSinsDecreased = if (
                saved.sinsCalculationMode == SinsCalculationMode.OPEN_DECREMENT &&
                reconciledTotalSinsDecreased < reconciledTotalDhikr
            ) {
                reconciledTotalDhikr
            } else {
                reconciledTotalSinsDecreased
            }

            val universalChanged = reconciledTotalDhikr != saved.totalDhikrAllGoals ||
                reconciledDirectDhikr != saved.directDhikrAllGoals ||
                reconciledExternalDhikr != saved.externalDhikrAllGoals
            val universalDeedsChanged = universalReconciledGoodDeeds != reconciledGoodDeeds ||
                universalReconciledOpenSins != reconciledOpenSins ||
                universalReconciledTotalSinsDecreased != reconciledTotalSinsDecreased
            if (universalDeedsChanged) {
                runCatching {
                    repository.saveDeedsStats(
                        goodDeedsCount = universalReconciledGoodDeeds,
                        sinsCount = saved.sinsCount.max(BigInteger.ZERO),
                        openSinsCounter = universalReconciledOpenSins,
                        currentGoalIstighfarCount = reconciledCurrentGoalIstighfar,
                        totalIstighfarAllGoals = reconciledTotalIstighfar,
                        directIstighfarAllGoals = reconciledDirectIstighfar,
                        externalIstighfarAllGoals = reconciledExternalIstighfar,
                        currentGoalSinsDecreased = saved.currentGoalSinsDecreased.max(BigInteger.ZERO),
                        totalSinsDecreasedAllGoals = universalReconciledTotalSinsDecreased
                    )
                }
            }
            if (universalChanged) {
                runCatching {
                    repository.saveUniversalDhikrTotals(
                        totalDhikrAllGoals = reconciledTotalDhikr,
                        directDhikrAllGoals = reconciledDirectDhikr,
                        externalDhikrAllGoals = reconciledExternalDhikr
                    )
                }
            }

            val restoredDhikr = activeGoalEntity?.dhikrText ?: saved.selectedDhikr
            val restoredDhikrId = allDhikrConfigs.firstOrNull { it.text == restoredDhikr }?.id
                ?: saved.selectedDhikrId
            val restoredTarget = activeGoalEntity?.effectiveTargetBig ?: saved.targetCount
            val restoredCurrentCount = activeGoalEntity?.effectiveCurrentCountBig ?: saved.currentCount
            val restoredCurrentGoalIstighfar = activeGoalEntity?.effectiveCurrentGoalIstighfarBig
                ?: reconciledCurrentGoalIstighfar
            val restoredCurrentGoalSinsDecreased = activeGoalEntity?.effectiveCurrentGoalSinsDecreasedBig
                ?: saved.currentGoalSinsDecreased.max(BigInteger.ZERO)
            val finalSpots = if (activeGoalEntity != null) {
                val gSpots = HeartImpactSpot.parseList(activeGoalEntity.healingSpotsRaw)
                if (gSpots.isNotEmpty()) {
                    HeartSpotDistributor.recalibrateSpotsForTargetBig(gSpots, restoredTarget)
                } else if (restoredCurrentCount > BigInteger.ZERO) {
                    HeartSpotDistributor.rebuildForCountBig(restoredCurrentCount, restoredTarget)
                } else {
                    emptyList()
                }
            } else {
                restoredSpots
            }
            nextSpotId = (finalSpots.maxOfOrNull { it.id } ?: 0L) + 1L
            hasRecordedCurrentGoalCompletion = restoredCurrentCount >= restoredTarget

            _uiState.update { state ->
                val stats = TasbihStatisticsCalculator.compute(
                    totalLifetimeCount = TasbihNumberUtils.toSafeLongClamped(saved.totalLifetimeCount, 0L),
                    dailyLogs = if (state.dailyLogs.isNotEmpty()) state.dailyLogs else initialDailyLogs,
                    completedWirds = state.completedWirds
                )
                state.copy(
                    currentCount = restoredCurrentCount,
                    targetCount = restoredTarget,
                    selectedDhikr = restoredDhikr,
                    selectedDhikrId = restoredDhikrId,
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
                    healingSpots = finalSpots,
                    totalLifetimeCount = saved.totalLifetimeCount,
                    goodDeedsCount = universalReconciledGoodDeeds,
                    sinsCalculationMode = saved.sinsCalculationMode,
                    definedSinsInitialBalance = saved.definedSinsInitialBalance.max(BigInteger.ZERO),
                    sinsCount = saved.sinsCount.max(BigInteger.ZERO),
                    openSinsCounter = universalReconciledOpenSins,
                    currentGoalIstighfarCount = restoredCurrentGoalIstighfar,
                    totalIstighfarAllGoals = reconciledTotalIstighfar,
                    directIstighfarAllGoals = reconciledDirectIstighfar,
                    externalIstighfarAllGoals = reconciledExternalIstighfar,
                    totalDhikrAllGoals = reconciledTotalDhikr,
                    directDhikrAllGoals = reconciledDirectDhikr,
                    externalDhikrAllGoals = reconciledExternalDhikr,
                    currentGoalSinsDecreased = restoredCurrentGoalSinsDecreased,
                    totalSinsDecreasedAllGoals = universalReconciledTotalSinsDecreased,
                    goalHistory = parsedGoalHistory,
                    lastShownMeaningId = saved.lastShownMeaningId,
                    lastShownMeaningNumber = saved.lastShownMeaningNumber.coerceAtLeast(0),
                    lastShownMeaningMilestone = reconciledMeaningMilestone,
                    shownMeaningIds = IstighfarMeaningsLibrary.parseShownIds(saved.shownMeaningIdsRaw),
                    goals = resolvedGoals,
                    activeGoalId = resolvedActiveGoalId,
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
        viewModelScope.launch {
            repository.goals.collect { goalsList ->
                _uiState.update { state ->
                    if (goalsList.isEmpty() && state.goals.isNotEmpty()) {
                        state
                    } else {
                        state.copy(goals = goalsList)
                    }
                }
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

    fun incrementManual(operationId: String = UUID.randomUUID().toString()) {
        incrementInternal(fromAutoPlay = false, operationId = operationId)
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

        val serializedSpots = HeartImpactSpot.serializeList(updatedSpots)
        val activeGoalId = current.activeGoalId
        val updatedStatus = if (updatedCount >= current.safeTarget) WirdGoalStatus.COMPLETED else WirdGoalStatus.ACTIVE
        val nowMillis = System.currentTimeMillis()
        if (activeGoalId != null && activeGoalId > 0L) {
            _uiState.update { state ->
                state.copy(
                    goals = state.goals.map { g ->
                        if (g.id == activeGoalId) {
                            g.copy(
                                currentCountText = updatedCount.toString(),
                                healingSpotsRaw = serializedSpots,
                                status = updatedStatus.id,
                                updatedAtMillis = nowMillis
                            )
                        } else {
                            g
                        }
                    }
                )
            }
        }
        viewModelScope.launch {
            repository.saveCount(updatedCount, updatedLifetime)
            repository.saveHealingSpotsRaw(serializedSpots)
            if (activeGoalId != null && activeGoalId > 0L) {
                repository.updateGoalProgress(
                    goalId = activeGoalId,
                    currentCount = updatedCount,
                    healingSpotsRaw = serializedSpots,
                    currentGoalIstighfarCount = _uiState.value.currentGoalIstighfarCount,
                    currentGoalSinsDecreased = _uiState.value.currentGoalSinsDecreased,
                    status = updatedStatus,
                    updatedAtMillis = nowMillis
                )
            }
            repository.incrementDhikrUsage(current.selectedDhikr, -1L)
        }
    }

    private suspend fun persistDeedsUpdate(result: DeedsUpdateResult) {
        if (!result.hasDhikrUpdate && !result.isIstighfar) return
        repository.saveDeedsStats(
            goodDeedsCount = result.updatedGoodDeeds,
            sinsCount = result.updatedSins,
            openSinsCounter = result.updatedOpenSinsCounter,
            currentGoalIstighfarCount = result.updatedCurrentGoalIstighfar,
            totalIstighfarAllGoals = result.updatedTotalIstighfar,
            directIstighfarAllGoals = result.updatedDirectIstighfar,
            externalIstighfarAllGoals = result.updatedExternalIstighfar,
            currentGoalSinsDecreased = result.updatedCurrentGoalSinsDecreased,
            totalSinsDecreasedAllGoals = result.updatedTotalSinsDecreased
        )
        repository.saveUniversalDhikrTotals(
            totalDhikrAllGoals = result.updatedTotalDhikr,
            directDhikrAllGoals = result.updatedDirectDhikr,
            externalDhikrAllGoals = result.updatedExternalDhikr
        )
    }

    private fun selectNextMeaningToShowIfEligible(
        state: TasbihUiState,
        deedsResult: DeedsUpdateResult
    ): Pair<IstighfarMeaning, Long>? {
        if (!deedsResult.isIstighfar) return null
        if (state.activeMeaningPopup != null) return null
        return IstighfarMeaningsLibrary.meaningOnMilestoneCrossed(
            previousTotalIstighfar = state.totalIstighfarAllGoals,
            newTotalIstighfar = deedsResult.updatedTotalIstighfar,
            lastTriggeredMilestone = state.lastShownMeaningMilestone,
            shownMeaningIds = state.shownMeaningIds
        )
    }

    private suspend fun persistMeaningsProgressIfChanged(
        meaning: IstighfarMeaning?,
        updatedShownIds: Set<String>,
        updatedLastNumber: Int,
        updatedLastMilestone: Long
    ) {
        if (meaning == null) return
        repository.saveMeaningsProgress(
            lastShownMeaningId = meaning.id,
            lastShownMeaningNumber = updatedLastNumber,
            shownMeaningIdsRaw = IstighfarMeaningsLibrary.serializeShownIds(updatedShownIds),
            lastShownMeaningMilestone = updatedLastMilestone
        )
    }

    private fun incrementInternal(
        fromAutoPlay: Boolean,
        operationId: String = UUID.randomUUID().toString()
    ) {
        var newCount = BigInteger.ZERO
        var newLifetime = BigInteger.ZERO
        var target = BigInteger.valueOf(100L)
        var dhikr = ""
        var reachedNow = false
        var options: AudioPlaybackOptions? = null
        var updatedSpots: List<HeartImpactSpot> = emptyList()
        var deedsUpdate: DeedsUpdateResult? = null
        var triggeredMeaning: IstighfarMeaning? = null
        var updatedShownMeaningIds: Set<String> = emptySet()
        var updatedLastMeaningNumber = 0
        var updatedLastMeaningMilestone = 0L

        // Pause further increments on the completed wird while the full celebration plays.
        if (_uiState.value.completionPhase == CompletionPhase.CELEBRATION) {
            return
        }
        if (!registerDeedsOperation(operationId)) {
            return
        }

        _uiState.update { state ->
            newCount = state.currentCount + BigInteger.ONE
            newLifetime = state.totalLifetimeCount + BigInteger.ONE
            target = state.safeTarget
            dhikr = state.selectedDhikr
            options = currentAudioOptions(state)
            val result = DhikrDeedsCalculator.apply(
                state = state,
                dhikrText = dhikr,
                amount = BigInteger.ONE,
                source = DhikrSource.DIRECT
            )
            deedsUpdate = result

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

            val meaningTrigger = selectNextMeaningToShowIfEligible(state, result)
            val nextMeaning = meaningTrigger?.first
            triggeredMeaning = nextMeaning
            updatedShownMeaningIds = if (nextMeaning != null) {
                state.shownMeaningIds + nextMeaning.id
            } else {
                state.shownMeaningIds
            }
            updatedLastMeaningNumber = if (nextMeaning != null) {
                maxOf(state.lastShownMeaningNumber, nextMeaning.number)
            } else {
                state.lastShownMeaningNumber
            }
            updatedLastMeaningMilestone = if (meaningTrigger != null) {
                maxOf(state.lastShownMeaningMilestone, meaningTrigger.second)
            } else {
                state.lastShownMeaningMilestone
            }

            state.copy(
                currentCount = newCount,
                totalLifetimeCount = newLifetime,
                goodDeedsCount = result.updatedGoodDeeds,
                sinsCount = result.updatedSins,
                openSinsCounter = result.updatedOpenSinsCounter,
                currentGoalIstighfarCount = result.updatedCurrentGoalIstighfar,
                totalIstighfarAllGoals = result.updatedTotalIstighfar,
                directIstighfarAllGoals = result.updatedDirectIstighfar,
                externalIstighfarAllGoals = result.updatedExternalIstighfar,
                totalDhikrAllGoals = result.updatedTotalDhikr,
                directDhikrAllGoals = result.updatedDirectDhikr,
                externalDhikrAllGoals = result.updatedExternalDhikr,
                currentGoalSinsDecreased = result.updatedCurrentGoalSinsDecreased,
                totalSinsDecreasedAllGoals = result.updatedTotalSinsDecreased,
                goodDeedsTick = if (result.shouldTickGoodDeeds) state.goodDeedsTick + 1L else state.goodDeedsTick,
                sinsTick = if (result.shouldTickSins) state.sinsTick + 1L else state.sinsTick,
                lastShownMeaningId = nextMeaning?.id ?: state.lastShownMeaningId,
                lastShownMeaningNumber = updatedLastMeaningNumber,
                lastShownMeaningMilestone = updatedLastMeaningMilestone,
                shownMeaningIds = updatedShownMeaningIds,
                activeMeaningPopup = nextMeaning ?: state.activeMeaningPopup,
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
        val capturedDeeds = deedsUpdate
        val capturedMeaning = triggeredMeaning
        val capturedShownIds = updatedShownMeaningIds
        val capturedLastNumber = updatedLastMeaningNumber
        val capturedLastMilestone = updatedLastMeaningMilestone
        val activeGoalId = _uiState.value.activeGoalId
        val updatedGoalStatus = if (newCount >= target) WirdGoalStatus.COMPLETED else WirdGoalStatus.ACTIVE
        val nowMillis = System.currentTimeMillis()
        if (activeGoalId != null && activeGoalId > 0L) {
            _uiState.update { state ->
                state.copy(
                    goals = state.goals.map { g ->
                        if (g.id == activeGoalId) {
                            g.copy(
                                currentCountText = newCount.toString(),
                                healingSpotsRaw = serializedSpots,
                                currentGoalIstighfarText = (capturedDeeds?.updatedCurrentGoalIstighfar
                                    ?: state.currentGoalIstighfarCount).toString(),
                                currentGoalSinsDecreasedText = (capturedDeeds?.updatedCurrentGoalSinsDecreased
                                    ?: state.currentGoalSinsDecreased).toString(),
                                status = updatedGoalStatus.id,
                                updatedAtMillis = nowMillis
                            )
                        } else {
                            g
                        }
                    }
                )
            }
        }
        viewModelScope.launch {
            repository.saveCount(newCount, newLifetime)
            if (capturedDeeds != null) {
                persistDeedsUpdate(capturedDeeds)
            }
            persistMeaningsProgressIfChanged(
                capturedMeaning,
                capturedShownIds,
                capturedLastNumber,
                capturedLastMilestone
            )
            repository.saveHealingSpotsRaw(serializedSpots)
            if (activeGoalId != null && activeGoalId > 0L) {
                repository.updateGoalProgress(
                    goalId = activeGoalId,
                    currentCount = newCount,
                    healingSpotsRaw = serializedSpots,
                    currentGoalIstighfarCount = capturedDeeds?.updatedCurrentGoalIstighfar
                        ?: _uiState.value.currentGoalIstighfarCount,
                    currentGoalSinsDecreased = capturedDeeds?.updatedCurrentGoalSinsDecreased
                        ?: _uiState.value.currentGoalSinsDecreased,
                    status = updatedGoalStatus,
                    updatedAtMillis = nowMillis
                )
            }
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

        val activeGoalId = current.activeGoalId ?: 0L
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
                createdAtMillis = timestampMillis,
                goalId = activeGoalId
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

                    var externalDeedsUpdate: DeedsUpdateResult? = null
                    var externalTriggeredMeaning: IstighfarMeaning? = null
                    var externalShownIds: Set<String> = emptySet()
                    var externalLastMeaningNumber = 0
                    var externalLastMeaningMilestone = 0L
                    _uiState.update { state ->
                        val deedsResult = DhikrDeedsCalculator.apply(
                            state = state,
                            dhikrText = dhikr,
                            amount = addedCount,
                            source = DhikrSource.EXTERNAL
                        )
                        externalDeedsUpdate = deedsResult
                        val meaningTrigger = selectNextMeaningToShowIfEligible(state, deedsResult)
                        val nextMeaning = meaningTrigger?.first
                        externalTriggeredMeaning = nextMeaning
                        externalShownIds = if (nextMeaning != null) {
                            state.shownMeaningIds + nextMeaning.id
                        } else {
                            state.shownMeaningIds
                        }
                        externalLastMeaningNumber = if (nextMeaning != null) {
                            maxOf(state.lastShownMeaningNumber, nextMeaning.number)
                        } else {
                            state.lastShownMeaningNumber
                        }
                        externalLastMeaningMilestone = if (meaningTrigger != null) {
                            maxOf(state.lastShownMeaningMilestone, meaningTrigger.second)
                        } else {
                            state.lastShownMeaningMilestone
                        }
                        val nextPhase = if (crossedGoal) {
                            CompletionPhase.CELEBRATION
                        } else {
                            state.completionPhase
                        }
                        state.copy(
                            currentCount = newCount,
                            totalLifetimeCount = newLifetime,
                            goodDeedsCount = deedsResult.updatedGoodDeeds,
                            sinsCount = deedsResult.updatedSins,
                            openSinsCounter = deedsResult.updatedOpenSinsCounter,
                            currentGoalIstighfarCount = deedsResult.updatedCurrentGoalIstighfar,
                            totalIstighfarAllGoals = deedsResult.updatedTotalIstighfar,
                            directIstighfarAllGoals = deedsResult.updatedDirectIstighfar,
                            externalIstighfarAllGoals = deedsResult.updatedExternalIstighfar,
                            totalDhikrAllGoals = deedsResult.updatedTotalDhikr,
                            directDhikrAllGoals = deedsResult.updatedDirectDhikr,
                            externalDhikrAllGoals = deedsResult.updatedExternalDhikr,
                            currentGoalSinsDecreased = deedsResult.updatedCurrentGoalSinsDecreased,
                            totalSinsDecreasedAllGoals = deedsResult.updatedTotalSinsDecreased,
                            goodDeedsTick = if (deedsResult.shouldTickGoodDeeds) state.goodDeedsTick + 1L else state.goodDeedsTick,
                            sinsTick = if (deedsResult.shouldTickSins) state.sinsTick + 1L else state.sinsTick,
                            lastShownMeaningId = nextMeaning?.id ?: state.lastShownMeaningId,
                            lastShownMeaningNumber = externalLastMeaningNumber,
                            lastShownMeaningMilestone = externalLastMeaningMilestone,
                            shownMeaningIds = externalShownIds,
                            activeMeaningPopup = nextMeaning ?: state.activeMeaningPopup,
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

                    val updatedGoalStatus = if (newCount >= target) WirdGoalStatus.COMPLETED else WirdGoalStatus.ACTIVE
                    if (activeGoalId > 0L) {
                        _uiState.update { state ->
                            state.copy(
                                goals = state.goals.map { g ->
                                    if (g.id == activeGoalId) {
                                        g.copy(
                                            currentCountText = newCount.toString(),
                                            healingSpotsRaw = serializedSpots,
                                            currentGoalIstighfarText = (externalDeedsUpdate?.updatedCurrentGoalIstighfar
                                                ?: state.currentGoalIstighfarCount).toString(),
                                            currentGoalSinsDecreasedText = (externalDeedsUpdate?.updatedCurrentGoalSinsDecreased
                                                ?: state.currentGoalSinsDecreased).toString(),
                                            status = updatedGoalStatus.id,
                                            updatedAtMillis = timestampMillis
                                        )
                                    } else {
                                        g
                                    }
                                }
                            )
                        }
                        repository.updateGoalProgress(
                            goalId = activeGoalId,
                            currentCount = newCount,
                            healingSpotsRaw = serializedSpots,
                            currentGoalIstighfarCount = externalDeedsUpdate?.updatedCurrentGoalIstighfar
                                ?: _uiState.value.currentGoalIstighfarCount,
                            currentGoalSinsDecreased = externalDeedsUpdate?.updatedCurrentGoalSinsDecreased
                                ?: _uiState.value.currentGoalSinsDecreased,
                            status = updatedGoalStatus,
                            updatedAtMillis = timestampMillis
                        )
                    }

                    externalDeedsUpdate?.let { persistDeedsUpdate(it) }
                    persistMeaningsProgressIfChanged(
                        externalTriggeredMeaning,
                        externalShownIds,
                        externalLastMeaningNumber,
                        externalLastMeaningMilestone
                    )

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
        archiveActiveGoalAndReset()
    }

    /**
     * Archives the active goal's symbolic statistics when any progress was recorded,
     * resets the current goal counter & stats to zero, and strictly preserves all
     * cumulative totals (good deeds, total Istighfar, remaining sins balance, total decreases).
     */
    private fun archiveActiveGoalAndReset() {
        stopAutoPlay()
        hasRecordedCurrentGoalCompletion = false
        var serializedHistory: String? = null
        _uiState.update { state ->
            val hasGoalStats = state.currentGoalIstighfarCount > BigInteger.ZERO ||
                state.currentGoalSinsDecreased > BigInteger.ZERO
            val updatedHistory = if (hasGoalStats) {
                val summary = GoalDeedsSummary(
                    dhikrText = state.selectedDhikr,
                    targetCountText = state.safeTarget.toString(),
                    istighfarCountText = state.currentGoalIstighfarCount.toString(),
                    goodDeedsText = state.currentGoalGoodDeeds.toString(),
                    sinsDecreasedText = state.currentGoalSinsDecreased.toString(),
                    completedAtMillis = System.currentTimeMillis()
                )
                (listOf(summary) + state.goalHistory).take(GoalDeedsSummary.MAX_HISTORY_ITEMS)
            } else {
                state.goalHistory
            }
            if (hasGoalStats) {
                serializedHistory = GoalDeedsSummary.serializeList(updatedHistory)
            }
            state.copy(
                currentCount = BigInteger.ZERO,
                currentGoalIstighfarCount = BigInteger.ZERO,
                currentGoalSinsDecreased = BigInteger.ZERO,
                goalHistory = updatedHistory,
                healingSpots = emptyList(),
                completionPhase = CompletionPhase.NORMAL,
                showCompletionDialog = false,
                activeSheet = null
            )
        }
        val historyToPersist = serializedHistory
        val activeGoalId = _uiState.value.activeGoalId
        val nowMillis = System.currentTimeMillis()
        if (activeGoalId != null && activeGoalId > 0L) {
            _uiState.update { state ->
                state.copy(
                    goals = state.goals.map { g ->
                        if (g.id == activeGoalId) {
                            g.copy(
                                currentCountText = "0",
                                healingSpotsRaw = "",
                                currentGoalIstighfarText = "0",
                                currentGoalSinsDecreasedText = "0",
                                status = WirdGoalStatus.ACTIVE.id,
                                updatedAtMillis = nowMillis
                            )
                        } else {
                            g
                        }
                    }
                )
            }
        }
        viewModelScope.launch {
            if (historyToPersist != null) {
                repository.archiveGoalAndResetCurrentCount(historyToPersist)
            } else {
                repository.resetCurrentCountOnly()
            }
            if (activeGoalId != null && activeGoalId > 0L) {
                repository.updateGoalProgress(
                    goalId = activeGoalId,
                    currentCount = BigInteger.ZERO,
                    healingSpotsRaw = "",
                    currentGoalIstighfarCount = BigInteger.ZERO,
                    currentGoalSinsDecreased = BigInteger.ZERO,
                    status = WirdGoalStatus.ACTIVE,
                    updatedAtMillis = nowMillis
                )
            }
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
        val activeGoalId = _uiState.value.activeGoalId
        val nowMillis = System.currentTimeMillis()
        val updatedStatus = if (_uiState.value.currentCount >= sanitized) {
            WirdGoalStatus.COMPLETED
        } else {
            WirdGoalStatus.ACTIVE
        }
        val serializedSpots = HeartImpactSpot.serializeList(_uiState.value.healingSpots)
        if (activeGoalId != null && activeGoalId > 0L) {
            _uiState.update { state ->
                state.copy(
                    goals = state.goals.map { g ->
                        if (g.id == activeGoalId) {
                            g.copy(
                                targetCountText = sanitized.toString(),
                                status = updatedStatus.id,
                                updatedAtMillis = nowMillis
                            )
                        } else {
                            g
                        }
                    }
                )
            }
        }
        viewModelScope.launch {
            repository.saveTarget(sanitized, activeDhikr)
            repository.saveHealingSpotsRaw(serializedSpots)
            if (activeGoalId != null && activeGoalId > 0L) {
                repository.updateGoalTarget(
                    goalId = activeGoalId,
                    targetCount = sanitized,
                    status = updatedStatus,
                    updatedAtMillis = nowMillis
                )
            }
        }
    }

    fun applyCustomTarget(rawInput: String): Boolean {
        val parsed = TasbihNumberUtils.parsePositiveBigInteger(rawInput) ?: return false
        selectTargetBig(parsed)
        return true
    }

    fun selectDhikrConfig(item: DhikrConfigEntity) {
        stopAutoPlay()
        val current = _uiState.value
        val target = item.effectiveTargetBig
        val existingGoal = current.goals.firstOrNull { it.dhikrText == item.text }

        if (existingGoal != null) {
            if (current.activeGoalId == existingGoal.id) {
                if (existingGoal.effectiveTargetBig != target) {
                    selectTargetBig(target)
                }
                _uiState.update { state ->
                    state.copy(
                        selectedDhikr = item.text,
                        selectedDhikrId = item.id,
                        activeSheet = null
                    )
                }
                viewModelScope.launch {
                    repository.saveSelectedDhikr(item.text, item.id)
                }
                return
            }
            // Switch cleanly to this dhikr's own independent goal (never overwriting outgoing goal).
            activateGoal(existingGoal.id, preferredDhikrId = item.id)
            return
        }

        // First time selecting this dhikr: save outgoing goal and open a fresh independent goal row.
        switchToNewIndependentGoal(
            dhikrText = item.text,
            dhikrId = item.id,
            target = target,
            closeSheet = true
        )
    }

    private fun switchToNewIndependentGoal(
        dhikrText: String,
        dhikrId: Long?,
        target: BigInteger,
        description: String = "",
        closeSheet: Boolean = true,
        nextSheet: ActiveSheet? = null
    ) {
        stopAutoPlay()
        val current = _uiState.value
        val outgoingGoalId = current.activeGoalId
        val outgoingCount = current.currentCount
        val outgoingSpotsRaw = HeartImpactSpot.serializeList(current.healingSpots)
        val outgoingIstighfar = current.currentGoalIstighfarCount
        val outgoingSinsDec = current.currentGoalSinsDecreased
        val outgoingStatus = current.activeGoal?.effectiveStatus?.let { st ->
            if (st == WirdGoalStatus.PAUSED) WirdGoalStatus.PAUSED
            else if (outgoingCount >= current.safeTarget) WirdGoalStatus.COMPLETED
            else WirdGoalStatus.ACTIVE
        } ?: WirdGoalStatus.ACTIVE
        val nowMillis = System.currentTimeMillis()
        val switchGen = ++goalSwitchGeneration
        pendingNewGoalDhikr = dhikrText
        nextSpotId = 1L
        hasRecordedCurrentGoalCompletion = false

        _uiState.update { state ->
            val updatedGoals = if (outgoingGoalId != null && outgoingGoalId > 0L) {
                state.goals.map { g ->
                    if (g.id == outgoingGoalId) {
                        g.copy(
                            currentCountText = outgoingCount.toString(),
                            healingSpotsRaw = outgoingSpotsRaw,
                            currentGoalIstighfarText = outgoingIstighfar.toString(),
                            currentGoalSinsDecreasedText = outgoingSinsDec.toString(),
                            status = outgoingStatus.id,
                            updatedAtMillis = nowMillis
                        )
                    } else {
                        g
                    }
                }
            } else {
                state.goals
            }
            state.copy(
                activeGoalId = null,
                selectedDhikr = dhikrText,
                selectedDhikrId = dhikrId,
                targetCount = target,
                currentCount = BigInteger.ZERO,
                healingSpots = emptyList(),
                currentGoalIstighfarCount = BigInteger.ZERO,
                currentGoalSinsDecreased = BigInteger.ZERO,
                completionPhase = CompletionPhase.NORMAL,
                showCompletionDialog = false,
                goals = updatedGoals,
                activeSheet = if (closeSheet) null else nextSheet
            )
        }

        viewModelScope.launch {
            if (outgoingGoalId != null && outgoingGoalId > 0L) {
                repository.updateGoalProgress(
                    goalId = outgoingGoalId,
                    currentCount = outgoingCount,
                    healingSpotsRaw = outgoingSpotsRaw,
                    currentGoalIstighfarCount = outgoingIstighfar,
                    currentGoalSinsDecreased = outgoingSinsDec,
                    status = outgoingStatus,
                    updatedAtMillis = nowMillis
                )
            }
            val isLatestSwitch = goalSwitchGeneration == switchGen
            val capturedCount = if (isLatestSwitch) _uiState.value.currentCount else BigInteger.ZERO
            val capturedSpots = if (isLatestSwitch) HeartImpactSpot.serializeList(_uiState.value.healingSpots) else ""
            val capturedIstighfar = if (isLatestSwitch) _uiState.value.currentGoalIstighfarCount else BigInteger.ZERO
            val capturedSinsDec = if (isLatestSwitch) _uiState.value.currentGoalSinsDecreased else BigInteger.ZERO
            val capturedStatus = if (capturedCount >= target) WirdGoalStatus.COMPLETED else WirdGoalStatus.ACTIVE

            val newGoal = WirdGoalEntity(
                dhikrText = dhikrText,
                targetCountText = target.toString(),
                currentCountText = capturedCount.toString(),
                description = description.trim(),
                status = capturedStatus.id,
                healingSpotsRaw = capturedSpots,
                currentGoalIstighfarText = capturedIstighfar.toString(),
                currentGoalSinsDecreasedText = capturedSinsDec.toString(),
                createdAtMillis = nowMillis,
                updatedAtMillis = nowMillis
            )
            val insertedId = runCatching { repository.createGoal(newGoal) }.getOrDefault(0L)
            if (insertedId > 0L) {
                val savedGoal = newGoal.copy(id = insertedId)
                _uiState.update { state ->
                    val listWithNew = if (state.goals.any { it.id == insertedId }) {
                        state.goals
                    } else {
                        state.goals + savedGoal
                    }
                    if (goalSwitchGeneration == switchGen) {
                        pendingNewGoalDhikr = null
                        state.copy(
                            activeGoalId = insertedId,
                            goals = listWithNew
                        )
                    } else {
                        state.copy(goals = listWithNew)
                    }
                }
                if (goalSwitchGeneration == switchGen) {
                    repository.saveActiveGoalId(insertedId)
                    repository.saveSelectedDhikr(dhikrText, dhikrId)
                    repository.saveTarget(target, dhikrText)
                    repository.saveCount(capturedCount, _uiState.value.totalLifetimeCount)
                    repository.saveHealingSpotsRaw(capturedSpots)
                }
            }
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
            val existingGoal = _uiState.value.goals.firstOrNull { it.dhikrText == trimmed }
            if (existingGoal != null) {
                activateGoal(existingGoal.id, preferredDhikrId = newId)
            } else {
                switchToNewIndependentGoal(
                    dhikrText = trimmed,
                    dhikrId = newId,
                    target = target,
                    closeSheet = true
                )
            }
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
        val activeGoalId = _uiState.value.activeGoalId
        val nowMillis = System.currentTimeMillis()
        val updatedStatus = if (_uiState.value.currentCount >= parsedTarget) {
            WirdGoalStatus.COMPLETED
        } else {
            WirdGoalStatus.ACTIVE
        }

        _uiState.update { state ->
            if (isActiveItem) {
                hasRecordedCurrentGoalCompletion = state.currentCount >= parsedTarget
                val adjustedSpots = if (state.healingSpots.isNotEmpty()) {
                    HeartSpotDistributor.recalibrateSpotsForTargetBig(state.healingSpots, parsedTarget)
                } else {
                    state.healingSpots
                }
                val updatedGoals = if (activeGoalId != null && activeGoalId > 0L) {
                    state.goals.map { g ->
                        if (g.id == activeGoalId) {
                            g.copy(
                                dhikrText = newName,
                                targetCountText = parsedTarget.toString(),
                                status = updatedStatus.id,
                                updatedAtMillis = nowMillis
                            )
                        } else {
                            g
                        }
                    }
                } else {
                    state.goals
                }
                state.copy(
                    selectedDhikr = newName,
                    targetCount = parsedTarget,
                    healingSpots = adjustedSpots,
                    goals = updatedGoals,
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
                if (activeGoalId != null && activeGoalId > 0L) {
                    repository.updateGoalDhikrAndTarget(
                        goalId = activeGoalId,
                        dhikrText = newName,
                        targetCount = parsedTarget,
                        status = updatedStatus,
                        updatedAtMillis = nowMillis
                    )
                }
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
            val wasActive = _uiState.value.selectedDhikrId == item.id ||
                _uiState.value.selectedDhikr == item.text
            if (wasActive && fallback != null) {
                val existingFallbackGoal = _uiState.value.goals.firstOrNull { it.dhikrText == fallback.text }
                if (existingFallbackGoal != null) {
                    activateGoal(
                        goalId = existingFallbackGoal.id,
                        preferredDhikrId = fallback.id,
                        nextSheet = ActiveSheet.DhikrPicker
                    )
                } else {
                    switchToNewIndependentGoal(
                        dhikrText = fallback.text,
                        dhikrId = fallback.id,
                        target = fallback.effectiveTargetBig,
                        closeSheet = false,
                        nextSheet = ActiveSheet.DhikrPicker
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
     * Switches between [SinsCalculationMode.DEFINED_BALANCE] and
     * [SinsCalculationMode.OPEN_DECREMENT] without resetting either mode's
     * saved value, re-applying previous istighfars, or mutating good deeds.
     */
    fun setSinsCalculationMode(mode: SinsCalculationMode) {
        if (_uiState.value.sinsCalculationMode == mode) return
        val current = _uiState.value
        val effectiveTotalDhikr = maxOf(
            current.totalDhikrAllGoals.max(BigInteger.ZERO),
            current.totalIstighfarAllGoals.max(BigInteger.ZERO)
        )
        val syncedOpenSins = if (mode == SinsCalculationMode.OPEN_DECREMENT) {
            effectiveTotalDhikr.negate()
        } else {
            current.openSinsCounter
        }
        val syncedTotalDecreased = if (mode == SinsCalculationMode.OPEN_DECREMENT) {
            maxOf(current.totalSinsDecreasedAllGoals, effectiveTotalDhikr)
        } else {
            current.totalSinsDecreasedAllGoals
        }
        _uiState.update { state ->
            state.copy(
                sinsCalculationMode = mode,
                openSinsCounter = syncedOpenSins,
                totalSinsDecreasedAllGoals = syncedTotalDecreased
            )
        }
        viewModelScope.launch {
            repository.saveSinsCalculationMode(mode)
            if (mode == SinsCalculationMode.OPEN_DECREMENT) {
                val s = _uiState.value
                repository.saveDeedsStats(
                    goodDeedsCount = s.goodDeedsCount,
                    sinsCount = s.sinsCount.max(BigInteger.ZERO),
                    openSinsCounter = syncedOpenSins,
                    currentGoalIstighfarCount = s.currentGoalIstighfarCount,
                    totalIstighfarAllGoals = s.totalIstighfarAllGoals,
                    directIstighfarAllGoals = s.directIstighfarAllGoals,
                    externalIstighfarAllGoals = s.externalIstighfarAllGoals,
                    currentGoalSinsDecreased = s.currentGoalSinsDecreased,
                    totalSinsDecreasedAllGoals = syncedTotalDecreased
                )
            }
        }
    }

    /**
     * Sets the optional symbolic initial balance for [SinsCalculationMode.DEFINED_BALANCE]
     * (0 or positive integer) without affecting open decrement state, tasbih counter,
     * target, or accumulated good deeds.
     */
    fun setSymbolicSinsBalance(rawInput: String): Boolean {
        val parsed = TasbihNumberUtils.parseNonNegativeBigInteger(rawInput) ?: return false
        _uiState.update { state ->
            state.copy(
                definedSinsInitialBalance = parsed,
                sinsCount = parsed
            )
        }
        viewModelScope.launch {
            repository.saveDefinedSinsBalance(
                initialBalance = parsed,
                remainingBalance = parsed
            )
        }
        return true
    }

    /**
     * Opens the Settings sheet and signals it to scroll directly to the sins settings card.
     */
    fun openSinsSettings() {
        val trigger = nextSettingsScrollToSinsTrigger++
        _uiState.update { state ->
            state.copy(
                activeSheet = ActiveSheet.Settings,
                settingsScrollToSinsTrigger = trigger,
                statusMessage = null,
                externalAddError = null
            )
        }
    }

    fun dismissMeaningPopup() {
        _uiState.update { it.copy(activeMeaningPopup = null) }
    }

    fun openMeaningsLibrary() {
        _uiState.update {
            it.copy(
                activeSheet = ActiveSheet.MeaningsLibrary,
                statusMessage = null,
                externalAddError = null
            )
        }
    }

    fun openAwradManager() {
        _uiState.update {
            it.copy(
                activeSheet = ActiveSheet.AwradManager,
                statusMessage = null,
                externalAddError = null
            )
        }
    }

    fun openCreateGoal() {
        _uiState.update {
            it.copy(
                activeSheet = ActiveSheet.CreateGoal,
                statusMessage = null,
                externalAddError = null
            )
        }
    }

    fun openGoalDetails(goalId: Long) {
        _uiState.update {
            it.copy(
                activeSheet = ActiveSheet.GoalDetails(goalId),
                statusMessage = null,
                externalAddError = null
            )
        }
    }

    /**
     * Creates a new persistent independent goal inside «أورادي» without affecting existing goals.
     * By default [activateImmediately] is false so the current active goal stays untouched unless confirmed.
     */
    fun createGoal(
        dhikrText: String,
        rawTarget: String,
        description: String = "",
        activateImmediately: Boolean = false
    ): Boolean {
        val cleanDhikr = dhikrText.trim()
        if (cleanDhikr.isEmpty()) return false
        val target = TasbihNumberUtils.parsePositiveBigInteger(rawTarget) ?: return false
        val cleanDesc = description.trim()
        val nowMillis = System.currentTimeMillis()
        val newGoal = WirdGoalEntity(
            dhikrText = cleanDhikr,
            targetCountText = target.toString(),
            currentCountText = "0",
            description = cleanDesc,
            status = WirdGoalStatus.ACTIVE.id,
            healingSpotsRaw = "",
            currentGoalIstighfarText = "0",
            currentGoalSinsDecreasedText = "0",
            createdAtMillis = nowMillis,
            updatedAtMillis = nowMillis
        )
        viewModelScope.launch {
            val insertedId = repository.createGoal(newGoal)
            if (insertedId > 0L) {
                val created = newGoal.copy(id = insertedId)
                _uiState.update { state ->
                    val updatedList = if (state.goals.any { it.id == insertedId }) {
                        state.goals
                    } else {
                        state.goals + created
                    }
                    state.copy(
                        goals = updatedList,
                        activeSheet = if (activateImmediately) null else ActiveSheet.AwradManager
                    )
                }
                if (activateImmediately) {
                    activateGoal(insertedId)
                }
            }
        }
        return true
    }

    /**
     * Safely switches the active Home screen to [goalId]:
     * - Stops auto-play safely so the previous timer never ticks into the new goal.
     * - Saves the outgoing active goal's exact progress.
     * - Restores the selected goal's independent counter, target, spots, and per-goal stats.
     * - Preserves playback speed multiplier, cumulative Istighfar, good deeds, and sins totals untouched.
     */
    fun activateGoal(
        goalId: Long,
        preferredDhikrId: Long? = null,
        nextSheet: ActiveSheet? = null
    ) {
        stopAutoPlay()
        val current = _uiState.value
        val targetGoal = current.goals.firstOrNull { it.id == goalId } ?: return
        val outgoingGoalId = current.activeGoalId
        val outgoingCount = current.currentCount
        val outgoingSpotsRaw = HeartImpactSpot.serializeList(current.healingSpots)
        val outgoingIstighfar = current.currentGoalIstighfarCount
        val outgoingSinsDec = current.currentGoalSinsDecreased
        val outgoingStatus = current.activeGoal?.effectiveStatus?.let { st ->
            if (st == WirdGoalStatus.PAUSED) WirdGoalStatus.PAUSED
            else if (outgoingCount >= current.safeTarget) WirdGoalStatus.COMPLETED
            else WirdGoalStatus.ACTIVE
        } ?: WirdGoalStatus.ACTIVE
        val nowMillis = System.currentTimeMillis()
        goalSwitchGeneration++
        pendingNewGoalDhikr = null

        val incomingCount = targetGoal.effectiveCurrentCountBig
        val incomingTarget = targetGoal.effectiveTargetBig
        val incomingIstighfar = targetGoal.effectiveCurrentGoalIstighfarBig
        val incomingSinsDec = targetGoal.effectiveCurrentGoalSinsDecreasedBig
        val incomingDhikrId = preferredDhikrId
            ?: current.dhikrItems.firstOrNull { it.text == targetGoal.dhikrText }?.id
        val incomingSpots = HeartImpactSpot.parseList(targetGoal.healingSpotsRaw).let { parsed ->
            if (parsed.isNotEmpty()) {
                HeartSpotDistributor.recalibrateSpotsForTargetBig(parsed, incomingTarget)
            } else if (incomingCount > BigInteger.ZERO) {
                HeartSpotDistributor.rebuildForCountBig(incomingCount, incomingTarget)
            } else {
                emptyList()
            }
        }
        val incomingStatus = if (incomingCount >= incomingTarget) {
            WirdGoalStatus.COMPLETED
        } else {
            WirdGoalStatus.ACTIVE
        }
        nextSpotId = (incomingSpots.maxOfOrNull { it.id } ?: 0L) + 1L
        hasRecordedCurrentGoalCompletion = incomingCount >= incomingTarget

        _uiState.update { state ->
            val updatedGoals = state.goals.map { g ->
                when (g.id) {
                    outgoingGoalId -> if (outgoingGoalId != goalId) {
                        g.copy(
                            currentCountText = outgoingCount.toString(),
                            healingSpotsRaw = outgoingSpotsRaw,
                            currentGoalIstighfarText = outgoingIstighfar.toString(),
                            currentGoalSinsDecreasedText = outgoingSinsDec.toString(),
                            status = outgoingStatus.id,
                            updatedAtMillis = nowMillis
                        )
                    } else {
                        g.copy(status = incomingStatus.id, updatedAtMillis = nowMillis)
                    }
                    goalId -> g.copy(status = incomingStatus.id, updatedAtMillis = nowMillis)
                    else -> g
                }
            }
            state.copy(
                activeGoalId = goalId,
                selectedDhikr = targetGoal.dhikrText,
                selectedDhikrId = incomingDhikrId,
                targetCount = incomingTarget,
                currentCount = incomingCount,
                healingSpots = incomingSpots,
                currentGoalIstighfarCount = incomingIstighfar,
                currentGoalSinsDecreased = incomingSinsDec,
                completionPhase = CompletionPhase.NORMAL,
                showCompletionDialog = false,
                goals = updatedGoals,
                activeSheet = nextSheet
            )
        }

        viewModelScope.launch {
            if (outgoingGoalId != null && outgoingGoalId > 0L && outgoingGoalId != goalId) {
                repository.updateGoalProgress(
                    goalId = outgoingGoalId,
                    currentCount = outgoingCount,
                    healingSpotsRaw = outgoingSpotsRaw,
                    currentGoalIstighfarCount = outgoingIstighfar,
                    currentGoalSinsDecreased = outgoingSinsDec,
                    status = outgoingStatus,
                    updatedAtMillis = nowMillis
                )
            }
            repository.updateGoalStatus(goalId, incomingStatus, nowMillis)
            repository.saveActiveGoalId(goalId)
            repository.saveSelectedDhikr(targetGoal.dhikrText, incomingDhikrId)
            repository.saveTarget(incomingTarget, targetGoal.dhikrText)
            repository.saveCount(incomingCount, _uiState.value.totalLifetimeCount)
            repository.saveHealingSpotsRaw(HeartImpactSpot.serializeList(incomingSpots))
        }
    }

    /**
     * Updates a goal's target without resetting its completed count.
     * Works for both active and inactive goals (e.g., expanding a completed goal).
     */
    fun updateGoalTarget(goalId: Long, rawTarget: String): Boolean {
        val parsed = TasbihNumberUtils.parsePositiveBigInteger(rawTarget) ?: return false
        val current = _uiState.value
        val goal = current.goals.firstOrNull { it.id == goalId } ?: return false
        if (current.activeGoalId == goalId) {
            selectTargetBig(parsed)
            return true
        }
        val newStatus = when {
            goal.status == WirdGoalStatus.PAUSED.id -> WirdGoalStatus.PAUSED
            goal.effectiveCurrentCountBig >= parsed -> WirdGoalStatus.COMPLETED
            else -> WirdGoalStatus.ACTIVE
        }
        val nowMillis = System.currentTimeMillis()
        _uiState.update { state ->
            state.copy(
                goals = state.goals.map { g ->
                    if (g.id == goalId) {
                        g.copy(
                            targetCountText = parsed.toString(),
                            status = newStatus.id,
                            updatedAtMillis = nowMillis
                        )
                    } else {
                        g
                    }
                }
            )
        }
        viewModelScope.launch {
            repository.updateGoalTarget(goalId, parsed, newStatus, nowMillis)
        }
        return true
    }

    fun toggleGoalPaused(goalId: Long) {
        val current = _uiState.value
        val goal = current.goals.firstOrNull { it.id == goalId } ?: return
        val newStatus = if (goal.status == WirdGoalStatus.PAUSED.id) {
            if (goal.effectiveCurrentCountBig >= goal.effectiveTargetBig) {
                WirdGoalStatus.COMPLETED
            } else {
                WirdGoalStatus.ACTIVE
            }
        } else {
            if (current.activeGoalId == goalId) {
                stopAutoPlay()
            }
            WirdGoalStatus.PAUSED
        }
        val nowMillis = System.currentTimeMillis()
        _uiState.update { state ->
            state.copy(
                goals = state.goals.map { g ->
                    if (g.id == goalId) g.copy(status = newStatus.id, updatedAtMillis = nowMillis) else g
                }
            )
        }
        viewModelScope.launch {
            repository.updateGoalStatus(goalId, newStatus, nowMillis)
        }
    }

    fun deleteGoal(goalId: Long) {
        val current = _uiState.value
        if (current.goals.size <= 1) return
        val wasActive = current.activeGoalId == goalId
        val fallback = if (wasActive) current.goals.firstOrNull { it.id != goalId } else null
        if (fallback != null) {
            activateGoal(fallback.id)
        }
        _uiState.update { state ->
            state.copy(
                goals = state.goals.filterNot { it.id == goalId },
                activeSheet = ActiveSheet.AwradManager
            )
        }
        viewModelScope.launch {
            repository.deleteGoal(goalId)
        }
    }

    fun restoreDefaultSoundSettings() {
        _uiState.update {
            it.copy(
                isSoundEnabled = SoundDefaults.DEFAULT_SOUND_ENABLED,
                tasbihSoundOption = SoundDefaults.DEFAULT_SOUND_OPTION,
                audioVolume = SoundDefaults.DEFAULT_AUDIO_VOLUME
            )
        }
        viewModelScope.launch {
            repository.saveSoundEnabled(SoundDefaults.DEFAULT_SOUND_ENABLED)
            repository.saveTasbihSoundOption(SoundDefaults.DEFAULT_SOUND_OPTION)
            repository.saveAudioVolume(SoundDefaults.DEFAULT_AUDIO_VOLUME)
        }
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
        archiveActiveGoalAndReset()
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

    companion object {
        const val AWRAD_DATA_REPAIR_VERSION = 1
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
