package com.example.sodukomaster.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.sodukomaster.game.GameRepository
import com.example.sodukomaster.game.SavedGameData
import com.example.sodukomaster.game.SudokuBoard
import com.example.sodukomaster.game.SudokuCell
import com.example.sodukomaster.game.SudokuDifficulty
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class ScreenState {
    MAIN_MENU,
    DIFFICULTY_SELECT,
    GAME
}

data class SudokuUiState(
    val currentScreen: ScreenState = ScreenState.MAIN_MENU,
    val board: SudokuBoard = SudokuBoard.fromInitialGrid(Array(9) { IntArray(9) }),
    val selectedCell: SudokuCell? = null,
    val highlightedValue: Int? = null,
    val difficulty: SudokuDifficulty = SudokuDifficulty.EASY,
    val errorCount: Int = 0,
    val elapsedSeconds: Long = 0L,
    val hintsAvailable: Int = 0,
    val correctGuessesCount: Int = 0,
    val hintedCell: SudokuCell? = null,
    val errorCell: SudokuCell? = null,
    val isGameWon: Boolean = false,
    val isGameOver: Boolean = false,
    val hasSavedGame: Boolean = false
)

class SudokuViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = GameRepository(application)
    private val _uiState = MutableStateFlow(SudokuUiState(hasSavedGame = repository.hasSavedGame()))
    val uiState: StateFlow<SudokuUiState> = _uiState.asStateFlow()

    private var timerJob: Job? = null

    init {
        checkSavedGame()
    }

    fun checkSavedGame() {
        _uiState.update { it.copy(hasSavedGame = repository.hasSavedGame()) }
    }

    fun navigateToDifficultySelect() {
        _uiState.update { it.copy(currentScreen = ScreenState.DIFFICULTY_SELECT) }
    }

    fun navigateToMainMenu() {
        stopTimer()
        _uiState.update {
            it.copy(
                currentScreen = ScreenState.MAIN_MENU,
                hasSavedGame = repository.hasSavedGame()
            )
        }
    }

    fun startNewGame(difficulty: SudokuDifficulty) {
        val puzzle = arrayOf(
            intArrayOf(5, 3, 0, 0, 7, 0, 0, 0, 0),
            intArrayOf(6, 0, 0, 1, 9, 5, 0, 0, 0),
            intArrayOf(0, 9, 8, 0, 0, 0, 0, 6, 0),
            intArrayOf(8, 0, 0, 0, 6, 0, 0, 0, 3),
            intArrayOf(4, 0, 0, 8, 0, 3, 0, 0, 1),
            intArrayOf(7, 0, 0, 0, 2, 0, 0, 0, 6),
            intArrayOf(0, 6, 0, 0, 0, 0, 2, 8, 0),
            intArrayOf(0, 0, 0, 4, 1, 9, 0, 0, 5),
            intArrayOf(0, 0, 0, 0, 8, 0, 0, 7, 9)
        )
        val solution = arrayOf(
            intArrayOf(5, 3, 4, 6, 7, 8, 9, 1, 2),
            intArrayOf(6, 7, 2, 1, 9, 5, 3, 4, 8),
            intArrayOf(1, 9, 8, 3, 4, 2, 5, 6, 7),
            intArrayOf(8, 5, 9, 7, 6, 1, 4, 2, 3),
            intArrayOf(4, 2, 6, 8, 5, 3, 7, 9, 1),
            intArrayOf(7, 1, 3, 9, 2, 4, 8, 5, 6),
            intArrayOf(9, 6, 1, 5, 3, 7, 2, 8, 4),
            intArrayOf(2, 8, 7, 4, 1, 9, 6, 3, 5),
            intArrayOf(3, 4, 5, 2, 8, 6, 1, 7, 9)
        )
        val initialBoard = SudokuBoard.fromInitialGrid(puzzle, solution)

        _uiState.update {
            it.copy(
                currentScreen = ScreenState.GAME,
                board = initialBoard,
                selectedCell = null,
                highlightedValue = null,
                difficulty = difficulty,
                errorCount = 0,
                elapsedSeconds = 0L,
                hintsAvailable = 0,
                correctGuessesCount = 0,
                hintedCell = null,
                errorCell = null,
                isGameWon = false,
                isGameOver = false
            )
        }
        startTimer()
        saveCurrentGame()
    }

    fun continueGame() {
        val savedData = repository.loadGame() ?: return
        val gridCells = List(9) { r ->
            List(9) { c ->
                val initVal = savedData.puzzle[r][c]
                val userVal = savedData.userValues[r][c]
                val finalVal = if (initVal != 0) initVal else if (userVal != 0) userVal else null
                SudokuCell(
                    row = r,
                    col = c,
                    value = finalVal,
                    isGiven = initVal != 0
                )
            }
        }
        val board = SudokuBoard(gridCells, savedData.solution)

        _uiState.update {
            it.copy(
                currentScreen = ScreenState.GAME,
                board = board,
                selectedCell = null,
                highlightedValue = null,
                difficulty = savedData.difficulty,
                elapsedSeconds = savedData.elapsedSeconds,
                errorCount = savedData.errorCount,
                hintsAvailable = savedData.hintsAvailable,
                correctGuessesCount = savedData.correctGuessesCount,
                errorCell = null,
                isGameWon = false,
                isGameOver = false
            )
        }
        startTimer()
    }

    fun selectCell(row: Int, col: Int) {
        val cell = _uiState.value.board.grid[row][col]
        val newHighlight = cell.value ?: _uiState.value.highlightedValue

        _uiState.update {
            it.copy(
                selectedCell = cell,
                highlightedValue = newHighlight
            )
        }
    }

    fun inputNumber(number: Int) {
        val selected = _uiState.value.selectedCell ?: return
        if (selected.isGiven || _uiState.value.isGameOver || _uiState.value.isGameWon) return

        val correctValue = _uiState.value.board.solution[selected.row][selected.col]
        val isCorrect = correctValue == number

        if (!isCorrect) {
            var newErrorCount = _uiState.value.errorCount + 1
            var isGameOver = false
            val maxAllowed = _uiState.value.difficulty.maxErrors
            if (maxAllowed == 0 || newErrorCount >= maxAllowed) {
                isGameOver = true
                stopTimer()
                repository.clearSavedGame()
            }

            val currentErrorCell = selected.copy(value = number)

            _uiState.update {
                it.copy(
                    errorCount = newErrorCount,
                    isGameOver = isGameOver,
                    errorCell = currentErrorCell
                )
            }

            viewModelScope.launch {
                delay(3000)
                _uiState.update {
                    if (it.errorCell == currentErrorCell) {
                        it.copy(errorCell = null)
                    } else {
                        it
                    }
                }
            }

            if (!isGameOver) {
                saveCurrentGame()
            }
            return
        }

        // If correct
        val newBoard = _uiState.value.board.copyWithUpdate(selected.row, selected.col, number)
        val isWon = newBoard.isCompletedAndValid()

        var newCorrectGuessesCount = _uiState.value.correctGuessesCount
        var newHintsAvailable = _uiState.value.hintsAvailable

        val previousValue = _uiState.value.board.grid[selected.row][selected.col].value
        if (previousValue != number) {
            newCorrectGuessesCount++
            if (_uiState.value.difficulty.hintsEnabled && newCorrectGuessesCount % 5 == 0) {
                newHintsAvailable++
            }
        }

        if (isWon) {
            stopTimer()
            repository.clearSavedGame()
        }

        val newSelectedCell = newBoard.grid[selected.row][selected.col]

        _uiState.update {
            it.copy(
                board = newBoard,
                selectedCell = newSelectedCell,
                highlightedValue = number,
                isGameWon = isWon,
                correctGuessesCount = newCorrectGuessesCount,
                hintsAvailable = newHintsAvailable
            )
        }

        if (!isWon) {
            saveCurrentGame()
        }
    }

    fun useHint() {
        if (!_uiState.value.difficulty.hintsEnabled) return
        if (_uiState.value.hintsAvailable <= 0 || _uiState.value.hintedCell != null) return
        if (_uiState.value.isGameOver || _uiState.value.isGameWon) return

        val emptyCells = mutableListOf<SudokuCell>()
        val currentBoard = _uiState.value.board
        for (r in 0 until 9) {
            for (c in 0 until 9) {
                if (currentBoard.grid[r][c].value == null) {
                    emptyCells.add(currentBoard.grid[r][c])
                }
            }
        }

        if (emptyCells.isEmpty()) return

        val randomCell = emptyCells.random()
        val correctValue = currentBoard.solution[randomCell.row][randomCell.col]
        val hintCell = randomCell.copy(value = correctValue)

        _uiState.update {
            it.copy(
                hintsAvailable = it.hintsAvailable - 1,
                hintedCell = hintCell
            )
        }

        viewModelScope.launch {
            delay(3000)
            _uiState.update {
                it.copy(hintedCell = null)
            }
        }
        saveCurrentGame()
    }

    fun clearCell() {
        val selected = _uiState.value.selectedCell ?: return
        if (selected.isGiven || _uiState.value.isGameOver || _uiState.value.isGameWon) return

        val newBoard = _uiState.value.board.copyWithUpdate(selected.row, selected.col, null)
        val newSelectedCell = newBoard.grid[selected.row][selected.col]

        _uiState.update {
            it.copy(
                board = newBoard,
                selectedCell = newSelectedCell
            )
        }
        saveCurrentGame()
    }

    private fun startTimer() {
        stopTimer()
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000)
                _uiState.update { it.copy(elapsedSeconds = it.elapsedSeconds + 1) }
                if (_uiState.value.elapsedSeconds % 5 == 0L) {
                    saveCurrentGame()
                }
            }
        }
    }

    private fun stopTimer() {
        timerJob?.cancel()
        timerJob = null
    }

    private fun saveCurrentGame() {
        val state = _uiState.value
        if (state.isGameWon || state.isGameOver) return

        val puzzle = Array(9) { r ->
            IntArray(9) { c ->
                if (state.board.grid[r][c].isGiven) state.board.grid[r][c].value ?: 0 else 0
            }
        }
        val userValues = Array(9) { r ->
            IntArray(9) { c ->
                if (!state.board.grid[r][c].isGiven) state.board.grid[r][c].value ?: 0 else 0
            }
        }

        val data = SavedGameData(
            puzzle = puzzle,
            userValues = userValues,
            solution = state.board.solution,
            difficulty = state.difficulty,
            elapsedSeconds = state.elapsedSeconds,
            errorCount = state.errorCount,
            hintsAvailable = state.hintsAvailable,
            correctGuessesCount = state.correctGuessesCount
        )
        repository.saveGame(data)
        _uiState.update { it.copy(hasSavedGame = true) }
    }
}
