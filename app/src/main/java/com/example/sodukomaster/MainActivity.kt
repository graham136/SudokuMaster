package com.example.sodukomaster

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.example.sodukomaster.game.ThemeChoice
import com.example.sodukomaster.ui.DailyScreen
import com.example.sodukomaster.ui.DifficultySelectScreen
import com.example.sodukomaster.ui.LessonsScreen
import com.example.sodukomaster.ui.LoadingOverlay
import com.example.sodukomaster.ui.MainMenuScreen
import com.example.sodukomaster.ui.ScreenState
import com.example.sodukomaster.ui.SettingsScreen
import com.example.sodukomaster.ui.StatisticsScreen
import com.example.sodukomaster.ui.SudokuScreen
import com.example.sodukomaster.ui.SudokuViewModel
import com.example.sodukomaster.ui.theme.SodukoMasterTheme

class MainActivity : ComponentActivity() {

    private val viewModel: SudokuViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        setContent {
            val uiState by viewModel.uiState.collectAsState()
            val isDark = when (uiState.settings.theme) {
                ThemeChoice.SYSTEM -> isSystemInDarkTheme()
                ThemeChoice.LIGHT -> false
                ThemeChoice.DARK -> true
            }
            DisposableEffect(isDark) {
                styleSystemBars(isDark)
                onDispose { }
            }

            SodukoMasterTheme(darkTheme = isDark) {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    val modifier = Modifier.padding(innerPadding)

                    // On the main menu, Back keeps its normal behaviour and leaves the app.
                    BackHandler(enabled = uiState.currentScreen != ScreenState.MAIN_MENU) {
                        viewModel.navigateBack()
                    }

                    when (uiState.currentScreen) {
                        ScreenState.MAIN_MENU -> MainMenuScreen(
                            hasSavedGame = uiState.hasSavedGame,
                            onContinueGame = { viewModel.continueGame() },
                            onNewGame = { viewModel.navigateToDifficultySelect() },
                            onDaily = { viewModel.navigateToDaily() },
                            onStatistics = { viewModel.navigateToStatistics() },
                            onLessons = { viewModel.navigateToLessons() },
                            onSettings = { viewModel.navigateToSettings() },
                            onExit = { finish() },
                            modifier = modifier
                        )
                        ScreenState.DIFFICULTY_SELECT -> DifficultySelectScreen(
                            variant = uiState.selectedVariant,
                            mistakeLimit = uiState.settings.mistakeLimit,
                            onSelectVariant = { viewModel.selectVariant(it) },
                            onSelectDifficulty = { viewModel.startNewGame(it) },
                            onBack = { viewModel.navigateBack() },
                            modifier = modifier
                        )
                        ScreenState.GAME -> SudokuScreen(uiState, viewModel, modifier)
                        ScreenState.DAILY -> DailyScreen(
                            today = uiState.today,
                            progress = uiState.dailyProgress,
                            hasSavedGame = uiState.hasSavedDaily,
                            mistakeLimit = uiState.settings.mistakeLimit,
                            onPlay = { viewModel.playDaily() },
                            onBack = { viewModel.navigateBack() },
                            modifier = modifier
                        )
                        ScreenState.STATISTICS -> StatisticsScreen(
                            statistics = uiState.statistics,
                            onReset = { viewModel.resetStatistics() },
                            onBack = { viewModel.navigateBack() },
                            modifier = modifier
                        )
                        ScreenState.LESSONS -> LessonsScreen(
                            openLesson = uiState.openLesson,
                            onOpenLesson = { viewModel.openLesson(it) },
                            onBack = { viewModel.navigateBack() },
                            modifier = modifier
                        )
                        ScreenState.SETTINGS -> SettingsScreen(
                            settings = uiState.settings,
                            onChange = { viewModel.updateSettings(it) },
                            onBack = { viewModel.navigateBack() },
                            modifier = modifier
                        )
                    }

                    if (uiState.isGenerating) LoadingOverlay()
                }
            }
        }
    }

    /** Keeps the system bar icons readable against the app's own theme, whatever the phone's theme is. */
    private fun styleSystemBars(isDark: Boolean) {
        // The dark scrim is also used on Android versions that can't show dark icons.
        val darkScrim = Color.argb(0x80, 0x1b, 0x1b, 0x1b)
        enableEdgeToEdge(
            statusBarStyle = if (isDark) {
                SystemBarStyle.dark(Color.TRANSPARENT)
            } else {
                SystemBarStyle.light(Color.TRANSPARENT, darkScrim)
            },
            navigationBarStyle = if (isDark) {
                SystemBarStyle.dark(darkScrim)
            } else {
                SystemBarStyle.light(Color.argb(0xe6, 0xFF, 0xFF, 0xFF), darkScrim)
            }
        )
    }

    override fun onStart() {
        super.onStart()
        viewModel.onAppVisible()
    }

    override fun onStop() {
        viewModel.onAppHidden()
        super.onStop()
    }
}
