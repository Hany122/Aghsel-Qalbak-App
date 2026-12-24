package com.example

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.OpenableColumns
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.example.audio.AndroidTasbihFeedbackPlayer
import com.example.data.local.DataStoreTasbihPreferences
import com.example.data.local.TasbihDatabase
import com.example.data.repository.DefaultTasbihRepository
import com.example.domain.TasbihNumberUtils
import com.example.ui.components.BrandSplashScreen
import com.example.ui.screens.MainTasbihScreen
import com.example.ui.theme.WashHeartTheme
import com.example.viewmodel.TasbihViewModel
import com.example.viewmodel.TasbihViewModelFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.math.BigInteger

class MainActivity : ComponentActivity() {

    private val viewModel: TasbihViewModel by viewModels {
        val db = TasbihDatabase.getInstance(applicationContext)
        val prefs = DataStoreTasbihPreferences(applicationContext)
        val repository = DefaultTasbihRepository(
            preferences = prefs,
            dao = db.tasbihDao(),
            localBackupWriter = { key, json ->
                val dir = java.io.File(applicationContext.filesDir, "safety_backups").apply { mkdirs() }
                val file = java.io.File(dir, "$key.json")
                if (!file.exists()) {
                    file.writeText(json, Charsets.UTF_8)
                    true
                } else {
                    false
                }
            }
        )
        val feedback = AndroidTasbihFeedbackPlayer(applicationContext)
        TasbihViewModelFactory(repository, feedback)
    }

    private val isAppInForeground = mutableStateOf(true)
    private val showBrandSplash = mutableStateOf(true)
    private var hasInitializedViewModel = false

    private val pickAudioLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: SecurityException) {
            }
            val displayName = resolveAudioDisplayName(uri)
            viewModel.setCustomAudioFile(uri.toString(), displayName)
        }
    }

    private val exportBackupLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null) {
            lifecycleScope.launch {
                try {
                    val json = viewModel.buildBackupJson()
                    withContext(Dispatchers.IO) {
                        contentResolver.openOutputStream(uri)?.use { stream ->
                            stream.write(json.toByteArray(Charsets.UTF_8))
                        }
                    }
                    viewModel.setStatusMessage(getString(R.string.msg_backup_exported))
                } catch (_: Exception) {
                    viewModel.setStatusMessage(getString(R.string.msg_backup_error))
                }
            }
        }
    }

    private val importBackupLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            lifecycleScope.launch {
                try {
                    val json = withContext(Dispatchers.IO) {
                        contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                            it.readText()
                        } ?: ""
                    }
                    if (json.isBlank()) {
                        viewModel.setStatusMessage(getString(R.string.msg_backup_error))
                    } else {
                        viewModel.restoreBackupJson(
                            json = json,
                            successMsg = getString(R.string.msg_backup_imported),
                            errorMsg = getString(R.string.msg_backup_error)
                        )
                    }
                } catch (_: Exception) {
                    viewModel.setStatusMessage(getString(R.string.msg_backup_error))
                }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        showBrandSplash.value = savedInstanceState?.getBoolean(KEY_SHOW_SPLASH, false) ?: true
        enableEdgeToEdge()
        configureImmersiveBars()
        configureSystemSplashTransition()

        setContent {
            WashHeartTheme(forceRtl = true) {
                var shouldMountMainScreen by remember { mutableStateOf(!showBrandSplash.value) }
                var isAppReadyForSplash by remember { mutableStateOf(false) }

                LaunchedEffect(Unit) {
                    if (!shouldMountMainScreen) {
                        // Let BrandSplashScreen draw its first frame and calm reveal immediately
                        // without main-thread contention from Room, DataStore, TTS, or heart map build.
                        withFrameNanos { }
                        delay(950L)
                        shouldMountMainScreen = true
                    }
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    if (shouldMountMainScreen) {
                        hasInitializedViewModel = true
                        val uiState by viewModel.uiState.collectAsStateWithLifecycle()
                        LaunchedEffect(uiState.isLoaded) {
                            isAppReadyForSplash = uiState.isLoaded
                        }

                        MainTasbihScreen(
                            uiState = uiState,
                            isEffectsActive = isAppInForeground.value && !showBrandSplash.value,
                            onIncrement = { viewModel.incrementManual() },
                            onDecrement = viewModel::decrementManual,
                            onToggleAutoPlay = viewModel::toggleAutoPlay,
                            onCycleSpeed = viewModel::cyclePlaybackSpeed,
                            onSelectSpeed = viewModel::setPlaybackSpeed,
                            onSelectSpeedMultiplier = viewModel::setPlaybackSpeedMultiplier,
                            onSelectDhikrItem = viewModel::selectDhikrConfig,
                            onAddCustomDhikr = viewModel::addCustomDhikr,
                            onRequestEditDhikr = viewModel::requestEditDhikr,
                            onUpdateDhikrConfig = viewModel::updateDhikrConfig,
                            onRequestDeleteDhikr = viewModel::requestDeleteCustomDhikr,
                            onConfirmDeleteDhikr = viewModel::confirmDeleteCustomDhikr,
                            onSelectTarget = viewModel::selectTarget,
                            onApplyCustomTarget = viewModel::applyCustomTarget,
                            onToggleVibration = viewModel::toggleVibration,
                            onToggleSound = viewModel::toggleSound,
                            onSelectTasbihSoundOption = viewModel::selectTasbihSoundOption,
                            onPreviewTasbihSoundOption = viewModel::previewTasbihSoundOption,
                            onToggleHeartbeat = viewModel::toggleHeartbeat,
                            onToggleNightMode = viewModel::toggleNightMode,
                            onChangeHeartScale = viewModel::setHeartScale,
                            onResetHeartScale = viewModel::resetHeartScale,
                            onSelectHeartPosition = viewModel::setHeartPosition,
                            onSetSinsCalculationMode = viewModel::setSinsCalculationMode,
                            onSetSymbolicSinsBalance = viewModel::setSymbolicSinsBalance,
                            onOpenSinsSettings = viewModel::openSinsSettings,
                            onToggleContinueAfterTarget = viewModel::toggleContinueAfterTarget,
                            onToggleDhikrVoice = viewModel::toggleDhikrVoice,
                            onToggleIstighfarChant = viewModel::toggleIstighfarChant,
                            onToggleVoicePrompt = viewModel::toggleVoicePrompt,
                            onChangeVolume = viewModel::setAudioVolume,
                            onPickCustomAudio = { pickAudioLauncher.launch(arrayOf("audio/*")) },
                            onClearCustomAudio = { viewModel.setCustomAudioFile(null, null) },
                            onPreviewAudio = viewModel::previewCurrentAudio,
                            onSelectStatsPeriod = viewModel::selectStatsPeriod,
                            onExportBackup = {
                                exportBackupLauncher.launch("wash_heart_backup.json")
                            },
                            onImportBackup = {
                                importBackupLauncher.launch(arrayOf("application/json", "text/*"))
                            },
                            onRequestClearHistory = viewModel::requestClearHistory,
                            onConfirmClearHistory = viewModel::confirmClearHistory,
                            onOpenSheet = viewModel::openSheet,
                            onCloseSheet = viewModel::closeSheet,
                            onRequestReset = viewModel::requestResetConfirmation,
                            onConfirmReset = viewModel::confirmResetCounter,
                            onStartNewWird = viewModel::startNewWird,
                            onContinueAfterGoal = viewModel::continueAfterGoal,
                            onDismissCompletion = viewModel::dismissCompletionDialog,
                            onDeleteWirdSession = viewModel::deleteWirdSession,
                            onShareAchievement = {
                                shareAchievement(uiState.selectedDhikr, uiState.currentCount)
                            },
                            onCelebrationFinished = viewModel::onCelebrationFinished,
                            onAddExternalDhikr = { rawInput, operationId ->
                                viewModel.addExternalDhikrCount(rawInput = rawInput, operationId = operationId)
                            },
                            onClearExternalAddError = viewModel::clearExternalAddError,
                            onDismissMeaningPopup = viewModel::dismissMeaningPopup,
                            onCreateGoal = viewModel::createGoal,
                            onActivateGoal = viewModel::activateGoal,
                            onUpdateGoalTarget = viewModel::updateGoalTarget,
                            onToggleGoalPaused = viewModel::toggleGoalPaused,
                            onDeleteGoal = viewModel::deleteGoal,
                            onRestoreDefaultSound = viewModel::restoreDefaultSoundSettings
                        )
                    }

                    if (showBrandSplash.value) {
                        BrandSplashScreen(
                            isAppReady = isAppReadyForSplash,
                            onFinished = { showBrandSplash.value = false }
                        )
                    }
                }
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putBoolean(KEY_SHOW_SPLASH, showBrandSplash.value)
        super.onSaveInstanceState(outState)
    }

    private fun configureSystemSplashTransition() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            splashScreen.setOnExitAnimationListener { splashScreenView ->
                // System splash matches BrandSplashScreen's exact #0B1020 canvas with a blank icon,
                // so removing it immediately reveals the full custom splash with zero flash or delay.
                splashScreenView.remove()
            }
        }
    }

    private companion object {
        const val KEY_SHOW_SPLASH = "key_show_brand_splash"
    }

    override fun onResume() {
        super.onResume()
        isAppInForeground.value = true
    }

    override fun onPause() {
        isAppInForeground.value = false
        if (hasInitializedViewModel) {
            viewModel.stopAutoPlay()
        }
        super.onPause()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            configureImmersiveBars()
        }
    }

    private fun resolveAudioDisplayName(uri: Uri): String {
        return try {
            contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) cursor.getString(idx) else null
                } else null
            } ?: uri.lastPathSegment ?: "تسجيل صوتي"
        } catch (_: Exception) {
            "تسجيل صوتي"
        }
    }

    private fun configureImmersiveBars() {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.isAppearanceLightStatusBars = false
        controller.isAppearanceLightNavigationBars = false
        controller.hide(WindowInsetsCompat.Type.systemBars())
    }

    private fun shareAchievement(dhikr: String, count: BigInteger) {
        val formattedCount = TasbihNumberUtils.formatWithGrouping(count)
        val shareText = getString(R.string.share_text_template, dhikr, formattedCount)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
        startActivity(Intent.createChooser(intent, getString(R.string.action_share_achievement)))
    }
}
