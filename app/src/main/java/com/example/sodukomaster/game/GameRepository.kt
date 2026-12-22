package com.example.sodukomaster.game

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit

class SavedGameData(
    val board: SudokuBoard,
    val difficulty: SudokuDifficulty,
    val elapsedSeconds: Long,
    val errorCount: Int,
    val hintsAvailable: Int,
    val correctGuessesCount: Int,
    /** The day of a daily challenge, or null for a normal game. */
    val dailyDay: Long? = null
)

/** Stores one unfinished game. The daily challenge uses its own [name], so it never replaces a normal game. */
class GameRepository(context: Context, name: String = "sudoku_prefs") {
    private val prefs: SharedPreferences = context.getSharedPreferences(name, Context.MODE_PRIVATE)

    fun hasSavedGame(): Boolean = prefs.getBoolean("has_saved_game", false)

    fun saveGame(data: SavedGameData) {
        val board = data.board
        prefs.edit {
            putBoolean("has_saved_game", true)
            putString("puzzle", GameFormat.encodeGrid(board) { if (it.isGiven) it.value ?: 0 else 0 })
            putString("user_values", GameFormat.encodeGrid(board) { if (it.isGiven) 0 else it.value ?: 0 })
            putString("notes", GameFormat.encodeGrid(board) { it.notes })
            putString("solution", board.solution.joinToString(";") { it.joinToString(",") })
            putString("variant", board.rules.variant.name)
            putString("cages", GameFormat.encodeCages(board.rules.cages))
            putString("difficulty", data.difficulty.name)
            putLong("elapsed_seconds", data.elapsedSeconds)
            putInt("error_count", data.errorCount)
            putInt("hints_available", data.hintsAvailable)
            putInt("correct_guesses_count", data.correctGuessesCount)
            putLong("daily_day", data.dailyDay ?: NO_DAY)
        }
    }

    /** Also reads games saved before notes and variants existed. */
    fun loadGame(): SavedGameData? {
        if (!hasSavedGame()) return null
        return try {
            SavedGameData(
                board = GameFormat.decodeBoard(
                    puzzle = prefs.getString("puzzle", null) ?: return null,
                    userValues = prefs.getString("user_values", null) ?: return null,
                    solution = prefs.getString("solution", null) ?: return null,
                    notes = prefs.getString("notes", null),
                    variant = prefs.getString("variant", null),
                    cages = prefs.getString("cages", null)
                ),
                difficulty = SudokuDifficulty.entries.find { it.name == prefs.getString("difficulty", null) }
                    ?: SudokuDifficulty.EASY,
                elapsedSeconds = prefs.getLong("elapsed_seconds", 0L),
                errorCount = prefs.getInt("error_count", 0),
                hintsAvailable = prefs.getInt("hints_available", 0),
                correctGuessesCount = prefs.getInt("correct_guesses_count", 0),
                dailyDay = prefs.getLong("daily_day", NO_DAY).takeIf { it != NO_DAY }
            )
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    fun clearSavedGame() = prefs.edit { putBoolean("has_saved_game", false) }

    private companion object {
        const val NO_DAY = -1L
    }
}

/** Converts boards to and from the text kept in a saved game. */
object GameFormat {
    fun encodeGrid(board: SudokuBoard, value: (SudokuCell) -> Int): String =
        board.grid.joinToString(";") { row -> row.joinToString(",") { value(it).toString() } }

    fun encodeCages(cages: List<Cage>): String =
        cages.joinToString(";") { "${it.sum}:${it.cells.joinToString(",")}" }

    fun decodeBoard(
        puzzle: String,
        userValues: String,
        solution: String,
        notes: String?,
        variant: String?,
        cages: String?
    ): SudokuBoard {
        val givens = decodeGrid(puzzle)
        val entered = decodeGrid(userValues)
        val marks = notes?.let { decodeGrid(it) }
        val rules = SudokuRules(
            SudokuVariant.entries.find { it.name == variant } ?: SudokuVariant.CLASSIC,
            decodeCages(cages.orEmpty())
        )
        val grid = List(9) { r ->
            List(9) { c ->
                val isGiven = givens[r][c] != 0
                val value = if (isGiven) givens[r][c] else entered[r][c]
                SudokuCell(r, c, value.takeIf { it != 0 }, isGiven, marks?.get(r)?.get(c) ?: 0)
            }
        }
        return SudokuBoard(grid, decodeGrid(solution), rules)
    }

    private fun decodeGrid(text: String): Array<IntArray> {
        val rows = text.split(";").map { row -> row.split(",").map { it.toInt() }.toIntArray() }
        require(rows.size == 9 && rows.all { it.size == 9 }) { "Not a 9x9 grid" }
        return rows.toTypedArray()
    }

    private fun decodeCages(text: String): List<Cage> = text.split(";").filter { it.isNotEmpty() }.map { cage ->
        val (sum, cells) = cage.split(":")
        Cage(cells.split(",").map { it.toInt() }, sum.toInt())
    }
}
