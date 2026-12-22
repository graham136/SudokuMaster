package com.example.sodukomaster.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.sodukomaster.game.DailyChallenge
import com.example.sodukomaster.game.DailyProgress
import com.example.sodukomaster.game.DailyRepository
import com.example.sodukomaster.game.GameRepository
import com.example.sodukomaster.game.GameSettings
import com.example.sodukomaster.game.GameStatistics
import com.example.sodukomaster.game.GeneratedGame
import com.example.sodukomaster.game.SavedGameData
import com.example.sodukomaster.game.SettingsRepository
import com.example.sodukomaster.game.StatisticsKey
import com.example.sodukomaster.game.StatisticsRepository
import com.example.sodukomaster.game.SudokuBoard
import com.example.sodukomaster.game.SudokuDifficulty
import com.example.sodukomaster.game.SudokuGenerator
import com.example.sodukomaster.game.SudokuHint
import com.example.sodukomaster.game.SudokuVariant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class ScreenState {
    MAIN_MENU,
    DIFFICULTY_SELECT,
    GAME,
    DAILY,
    STATISTICS,
    LESSONS,
    SETTINGS
}

data class SudokuUiState(
    val currentScreen: ScreenState = ScreenState.MAIN_MENU,
    val settings: GameSettings = GameSettings(),
    val hasSavedGame: Boolean = false,
    val isGenerating: Boolean = false,

    // The current game
    val board: SudokuBoard = SudokuBoard.fromInitialGrid(Array(9) { IntArray(9) }),
    val difficulty: SudokuDifficulty = SudokuDifficulty.EASY,
    val dailyDay: Long? = null,
    val selectedCell: Int? = null,
    val highlightedValue: Int? = null,
    val lockedNumber: Int? = null,
    val notesMode: Boolean = false,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val errorCount: Int = 0,
    val errorCell: Int? = null,
    val elapsedSeconds: Long = 0L,
    val hintsAvailable: Int = 0,
    val correctGuessesCount: Int = 0,
    val hint: SudokuHint? = null,
    val isGameWon: Boolean = false,
    val isNewBest: Boolean = false,
    val isGameOver: Boolean = false,

    // Other screens
    val selectedVariant: SudokuVariant = SudokuVariant.CLASSIC,
    val statistics: Map<StatisticsKey, GameStatistics> = emptyMap(),
    val today: Long = 0L,
    val dailyProgress: DailyProgress = DailyProgress(),
    val hasSavedDaily: Boolean = false,
    val openLesson: Int? = null
) {
    val isPlaying: Boolean get() = currentScreen == ScreenState.GAME && !isGameWon && !isGameOver
}

class SudokuViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = GameRepository(application)
    private val dailyGameRepository = GameRepository(application, "sudoku_daily_game")
    private val settingsRepository = SettingsRepository(application)
    private val statisticsRepository = StatisticsRepository(application)
    private val dailyRepository = DailyRepository(application)

    private val _uiState = MutableStateFlow(
        SudokuUiState(settings = settingsRepository.load(), hasSavedGame = repository.hasSavedGame())
    )
    val uiState: StateFlow<SudokuUiState> = _uiState.asStateFlow()

    private var timerJob: Job? = null
    private var generateJob: Job? = null
    private var errorJob: Job? = null
    private var isAppVisible = false

    private val undoStack = ArrayDeque<SudokuBoard>()
    private val redoStack = ArrayDeque<SudokuBoard>()

    // ---- Moving between screens ----

    fun navigateToMainMenu() {
        pauseTimer()
        generateJob?.cancel()
        _uiState.update {
            it.copy(
                currentScreen = ScreenState.MAIN_MENU,
                isGenerating = false,
                openLesson = null,
                hasSavedGame = repository.hasSavedGame()
            )
        }
    }

    fun navigateToDifficultySelect() = _uiState.update { it.copy(currentScreen = ScreenState.DIFFICULTY_SELECT) }

    fun navigateToSettings() = _uiState.update { it.copy(currentScreen = ScreenState.SETTINGS) }

    fun navigateToLessons() = _uiState.update { it.copy(currentScreen = ScreenState.LESSONS, openLesson = null) }

    fun navigateToStatistics() =
        _uiState.update { it.copy(currentScreen = ScreenState.STATISTICS, statistics = statisticsRepository.load()) }

    fun navigateToDaily() {
        val today = DailyChallenge.today()
        _uiState.update {
            it.copy(
                currentScreen = ScreenState.DAILY,
                today = today,
                dailyProgress = dailyRepository.load(),
                hasSavedDaily = dailyGameRepository.loadGame()?.dailyDay == today
            )
        }
    }

    fun openLesson(index: Int) = _uiState.update { it.copy(openLesson = index) }

    /** Handles the system Back button on every screen except the main menu. */
    fun navigateBack() {
        val state = _uiState.value
        if (state.currentScreen == ScreenState.LESSONS && state.openLesson != null) {
            _uiState.update { it.copy(openLesson = null) }
        } else {
            navigateToMainMenu()
        }
    }

    // ---- Settings and statistics ----

    fun updateSettings(settings: GameSettings) {
        settingsRepository.save(settings)
        _uiState.update { it.copy(settings = settings) }
    }

    fun resetStatistics() {
        statisticsRepository.reset()
        _uiState.update { it.copy(statistics = statisticsRepository.load()) }
    }

    fun selectVariant(variant: SudokuVariant) = _uiState.update { it.copy(selectedVariant = variant) }

    // ---- Starting games ----

    fun startNewGame(difficulty: SudokuDifficulty, variant: SudokuVariant = _uiState.value.selectedVariant) =
        createGame(difficulty, dailyDay = null) { SudokuGenerator.generate(difficulty, variant) }

    /** Continues today's challenge if it was started, otherwise creates it. */
    fun playDaily() {
        val today = DailyChallenge.today()
        val saved = dailyGameRepository.loadGame()
        if (saved?.dailyDay == today) showGame(saved) else startDaily(today)
    }

    private fun startDaily(day: Long) =
        createGame(DailyChallenge.difficulty(day), day) { DailyChallenge.generate(day) }

    fun tryAgain() {
        val state = _uiState.value
        if (state.dailyDay != null) startDaily(state.dailyDay) else startNewGame(state.difficulty, state.board.rules.variant)
    }

    fun continueGame() {
        repository.loadGame()?.let { showGame(it) }
    }

    private fun createGame(difficulty: SudokuDifficulty, dailyDay: Long?, generate: () -> GeneratedGame) {
        if (_uiState.value.isGenerating) return
        _uiState.update { it.copy(isGenerating = true) }
        generateJob = viewModelScope.launch {
            val game = withContext(Dispatchers.Default) { generate() }
            showGame(
                SavedGameData(
                    board = SudokuBoard.fromInitialGrid(game.puzzle, game.solution, game.rules),
                    difficulty = difficulty,
                    elapsedSeconds = 0L,
                    errorCount = 0,
                    hintsAvailable = 0,
                    correctGuessesCount = 0,
                    dailyDay = dailyDay
                )
            )
            saveCurrentGame()
        }
    }

    private fun showGame(data: SavedGameData) {
        undoStack.clear()
        redoStack.clear()
        _uiState.update {
            it.copy(
                currentScreen = ScreenState.GAME,
                isGenerating = false,
                board = data.board,
                difficulty = data.difficulty,
                dailyDay = data.dailyDay,
                selectedCell = null,
                highlightedValue = null,
                lockedNumber = null,
                notesMode = false,
                canUndo = false,
                canRedo = false,
                errorCount = data.errorCount,
                errorCell = null,
                elapsedSeconds = data.elapsedSeconds,
                hintsAvailable = data.hintsAvailable,
                correctGuessesCount = data.correctGuessesCount,
                hint = null,
                isGameWon = false,
                isNewBest = false,
                isGameOver = false
            )
        }
        resumeTimer()
    }

    // ---- Playing ----

    fun selectCell(index: Int) {
        val state = _uiState.value
        val value = state.board.cell(index).value
        _uiState.update { it.copy(selectedCell = index, highlightedValue = value ?: it.highlightedValue) }
        if (value == null && state.lockedNumber != null) enterNumber(state.lockedNumber)
    }

    fun onNumberClick(number: Int) {
        val locked = _uiState.value.lockedNumber
        when {
            locked == null -> enterNumber(number)
            locked == number -> _uiState.update { it.copy(lockedNumber = null) }
            else -> lockNumber(number)
        }
    }

    fun onNumberLongClick(number: Int) {
        if (_uiState.value.lockedNumber == number) onNumberClick(number) else lockNumber(number)
    }

    private fun lockNumber(number: Int) =
        _uiState.update { it.copy(lockedNumber = number, highlightedValue = number) }

    fun toggleNotesMode() = _uiState.update { it.copy(notesMode = !it.notesMode) }

    private fun enterNumber(number: Int) {
        val state = _uiState.value
        val index = state.selectedCell ?: return
        if (!state.isPlaying || state.board.cell(index).isGiven) return

        when {
            state.notesMode -> changeBoard(state.board.withNoteToggled(index, number))
            state.board.solutionAt(index) != number -> recordError(index)
            state.board.cell(index).value != number -> placeCorrectNumber(index, number)
        }
    }

    private fun recordError(index: Int) {
        val state = _uiState.value
        val errorCount = state.errorCount + 1
        val isGameOver = state.settings.mistakeLimit.isGameOver(errorCount, state.difficulty)
        _uiState.update { it.copy(errorCount = errorCount, errorCell = index, isGameOver = isGameOver) }

        errorJob?.cancel()
        errorJob = viewModelScope.launch {
            delay(3000)
            _uiState.update { it.copy(errorCell = null) }
        }

        if (isGameOver) {
            stopTimer()
            currentRepository().clearSavedGame()
            if (state.dailyDay == null) recordStatistics { it.withLoss() }
        } else {
            saveCurrentGame()
        }
    }

    private fun placeCorrectNumber(index: Int, number: Int) {
        val state = _uiState.value
        val board = state.board.withValue(index, number, state.settings.tidyNotes)
        val correctGuesses = state.correctGuessesCount + 1
        val earnsHint = state.difficulty.hintsEnabled && correctGuesses % 5 == 0
        val isWon = board.isCompletedAndValid()

        _uiState.update {
            it.copy(
                highlightedValue = number,
                correctGuessesCount = correctGuesses,
                hintsAvailable = if (earnsHint) it.hintsAvailable + 1 else it.hintsAvailable,
                errorCell = null,
                // Once all nine are placed there is nothing left to fill with a locked number.
                lockedNumber = it.lockedNumber.takeIf { locked -> locked != number || board.getNumberCount(number) < 9 },
                isGameWon = isWon
            )
        }
        changeBoard(board)
        if (isWon) recordWin()
    }

    private fun recordWin() {
        stopTimer()
        currentRepository().clearSavedGame()
        val state = _uiState.value
        if (state.dailyDay != null) {
            dailyRepository.save(dailyRepository.load().withCompleted(state.dailyDay, state.elapsedSeconds))
        } else {
            val previousBest = recordStatistics { it.withWin(state.elapsedSeconds) }.bestSeconds
            val isNewBest = previousBest != null && state.elapsedSeconds < previousBest
            _uiState.update { it.copy(isNewBest = isNewBest) }
        }
    }

    /** Returns the statistics from before the change. */
    private fun recordStatistics(change: (GameStatistics) -> GameStatistics): GameStatistics {
        val state = _uiState.value
        val key = state.board.rules.variant to state.difficulty
        val previous = statisticsRepository.load().getValue(key)
        statisticsRepository.save(key, change(previous))
        return previous
    }

    fun clearCell() {
        val state = _uiState.value
        val index = state.selectedCell ?: return
        if (state.isPlaying) changeBoard(state.board.withCellCleared(index))
    }

    fun undo() = stepHistory(undoStack, redoStack)

    fun redo() = stepHistory(redoStack, undoStack)

    private fun stepHistory(from: ArrayDeque<SudokuBoard>, to: ArrayDeque<SudokuBoard>) {
        if (!_uiState.value.isPlaying || from.isEmpty()) return
        to.addLast(_uiState.value.board)
        showBoard(from.removeLast())
    }

    private fun changeBoard(board: SudokuBoard) {
        if (board === _uiState.value.board) return
        undoStack.addLast(_uiState.value.board)
        redoStack.clear()
        showBoard(board)
    }

    private fun showBoard(board: SudokuBoard) {
        _uiState.update {
            it.copy(
                board = board,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
                hint = it.hint?.takeIf { hint -> board.cell(hint.cell).value == null }
            )
        }
        saveCurrentGame()
    }

    fun useHint() {
        val state = _uiState.value
        if (!state.isPlaying || !state.difficulty.hintsEnabled) return
        if (state.hintsAvailable <= 0 || state.hint != null) return
        val hint = SudokuHint.find(state.board, state.selectedCell) ?: return
        // Select the hinted cell so that the number can be entered straight away.
        _uiState.update { it.copy(hint = hint, hintsAvailable = it.hintsAvailable - 1, selectedCell = hint.cell) }
        saveCurrentGame()
    }

    fun dismissHint() = _uiState.update { it.copy(hint = null) }

    // ---- Timer and saving ----

    fun onAppVisible() {
        isAppVisible = true
        resumeTimer()
        // The date may have changed while the app was away.
        if (_uiState.value.currentScreen == ScreenState.DAILY) navigateToDaily()
    }

    fun onAppHidden() {
        isAppVisible = false
        pauseTimer()
    }

    /** Stops the clock and saves the game. Does nothing unless a game is being timed. */
    private fun pauseTimer() {
        if (timerJob == null) return
        stopTimer()
        saveCurrentGame()
    }

    private fun resumeTimer() {
        if (timerJob != null || !isAppVisible || !_uiState.value.isPlaying) return
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000)
                _uiState.update { it.copy(elapsedSeconds = it.elapsedSeconds + 1) }
                if (_uiState.value.elapsedSeconds % 5 == 0L) saveCurrentGame()
            }
        }
    }

    private fun stopTimer() {
        timerJob?.cancel()
        timerJob = null
    }

    private fun currentRepository() =
        if (_uiState.value.dailyDay != null) dailyGameRepository else repository

    private fun saveCurrentGame() {
        val state = _uiState.value
        if (state.isGameWon || state.isGameOver) return
        currentRepository().saveGame(
            SavedGameData(
                board = state.board,
                difficulty = state.difficulty,
                elapsedSeconds = state.elapsedSeconds,
                errorCount = state.errorCount,
                hintsAvailable = state.hintsAvailable,
                correctGuessesCount = state.correctGuessesCount,
                dailyDay = state.dailyDay
            )
        )
    }
}
