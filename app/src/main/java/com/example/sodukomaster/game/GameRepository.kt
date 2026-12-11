package com.example.sodukomaster.game

import android.content.Context
import android.content.SharedPreferences

data class SavedGameData(
    val puzzle: Array<IntArray>,
    val userValues: Array<IntArray>,
    val solution: Array<IntArray>,
    val difficulty: SudokuDifficulty,
    val elapsedSeconds: Long,
    val errorCount: Int,
    val hintsAvailable: Int,
    val correctGuessesCount: Int
)

class GameRepository(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("sudoku_prefs", Context.MODE_PRIVATE)

    fun hasSavedGame(): Boolean {
        return prefs.getBoolean("has_saved_game", false)
    }

    fun saveGame(data: SavedGameData) {
        val puzzleStr = data.puzzle.joinToString(";") { row -> row.joinToString(",") }
        val userValuesStr = data.userValues.joinToString(";") { row -> row.joinToString(",") }
        val solutionStr = data.solution.joinToString(";") { row -> row.joinToString(",") }

        prefs.edit()
            .putBoolean("has_saved_game", true)
            .putString("puzzle", puzzleStr)
            .putString("user_values", userValuesStr)
            .putString("solution", solutionStr)
            .putString("difficulty", data.difficulty.name)
            .putLong("elapsed_seconds", data.elapsedSeconds)
            .putInt("error_count", data.errorCount)
            .putInt("hints_available", data.hintsAvailable)
            .putInt("correct_guesses_count", data.correctGuessesCount)
            .apply()
    }

    fun loadGame(): SavedGameData? {
        if (!hasSavedGame()) return null

        try {
            val puzzleStr = prefs.getString("puzzle", null) ?: return null
            val userValuesStr = prefs.getString("user_values", null) ?: return null
            val solutionStr = prefs.getString("solution", null) ?: return null

            val puzzle = puzzleStr.split(";").map { row ->
                row.split(",").map { it.toInt() }.toIntArray()
            }.toTypedArray()

            val userValues = userValuesStr.split(";").map { row ->
                row.split(",").map { it.toInt() }.toIntArray()
            }.toTypedArray()

            val solution = solutionStr.split(";").map { row ->
                row.split(",").map { it.toInt() }.toIntArray()
            }.toTypedArray()

            val difficultyName = prefs.getString("difficulty", SudokuDifficulty.EASY.name)
            val difficulty = try {
                SudokuDifficulty.valueOf(difficultyName!!)
            } catch (e: Exception) {
                SudokuDifficulty.EASY
            }

            val elapsedSeconds = prefs.getLong("elapsed_seconds", 0L)
            val errorCount = prefs.getInt("error_count", 0)
            val hintsAvailable = prefs.getInt("hints_available", 0)
            val correctGuessesCount = prefs.getInt("correct_guesses_count", 0)

            return SavedGameData(
                puzzle = puzzle,
                userValues = userValues,
                solution = solution,
                difficulty = difficulty,
                elapsedSeconds = elapsedSeconds,
                errorCount = errorCount,
                hintsAvailable = hintsAvailable,
                correctGuessesCount = correctGuessesCount
            )
        } catch (e: Exception) {
            e.printStackTrace()
            return null
        }
    }

    fun clearSavedGame() {
        prefs.edit().putBoolean("has_saved_game", false).apply()
    }
}
