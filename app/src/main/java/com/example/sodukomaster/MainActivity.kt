package com.example.sodukomaster

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.example.sodukomaster.ui.DifficultySelectScreen
import com.example.sodukomaster.ui.MainMenuScreen
import com.example.sodukomaster.ui.ScreenState
import com.example.sodukomaster.ui.SudokuScreen
import com.example.sodukomaster.ui.SudokuViewModel
import com.example.sodukomaster.ui.theme.SodukoMasterTheme

class MainActivity : ComponentActivity() {

    private val viewModel: SudokuViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SodukoMasterTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    val uiState by viewModel.uiState.collectAsState()

                    when (uiState.currentScreen) {
                        ScreenState.MAIN_MENU -> {
                            MainMenuScreen(
                                hasSavedGame = uiState.hasSavedGame,
                                onContinueGame = { viewModel.continueGame() },
                                onNewGame = { viewModel.navigateToDifficultySelect() },
                                onExit = { finish() },
                                modifier = Modifier.padding(innerPadding)
                            )
                        }
                        ScreenState.DIFFICULTY_SELECT -> {
                            DifficultySelectScreen(
                                onSelectDifficulty = { difficulty ->
                                    viewModel.startNewGame(difficulty)
                                },
                                onBack = { viewModel.navigateToMainMenu() },
                                modifier = Modifier.padding(innerPadding)
                            )
                        }
                        ScreenState.GAME -> {
                            SudokuScreen(
                                onMenuClick = { viewModel.navigateToMainMenu() },
                                modifier = Modifier.padding(innerPadding),
                                viewModel = viewModel
                            )
                        }
                    }
                }
            }
        }
    }
}
