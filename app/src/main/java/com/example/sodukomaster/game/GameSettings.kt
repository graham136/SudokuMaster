package com.example.sodukomaster.game

import android.content.Context
import androidx.core.content.edit

enum class ThemeChoice(val displayName: String) {
    SYSTEM("Same as phone"),
    LIGHT("Light"),
    DARK("Dark")
}

enum class MistakeLimit(val displayName: String) {
    BY_DIFFICULTY("By difficulty"),
    THREE("3"),
    FIVE("5"),
    TEN("10"),
    UNLIMITED("No limit");

    /** How many errors are allowed, or null for no limit. */
    fun allowedErrors(difficulty: SudokuDifficulty): Int? = when (this) {
        BY_DIFFICULTY -> difficulty.maxErrors
        THREE -> 3
        FIVE -> 5
        TEN -> 10
        UNLIMITED -> null
    }

    /** True once [errorCount] is more than the limit allows. */
    fun isGameOver(errorCount: Int, difficulty: SudokuDifficulty): Boolean {
        val allowed = allowedErrors(difficulty) ?: return false
        return errorCount > allowed
    }

    fun describe(difficulty: SudokuDifficulty): String = when (val allowed = allowedErrors(difficulty)) {
        null -> "No error limit"
        1 -> "1 error allowed"
        else -> "$allowed errors allowed"
    }
}

data class GameSettings(
    val theme: ThemeChoice = ThemeChoice.SYSTEM,
    val mistakeLimit: MistakeLimit = MistakeLimit.BY_DIFFICULTY,
    val showTimer: Boolean = true,
    val tidyNotes: Boolean = true,
    val highlightSame: Boolean = true
)

class SettingsRepository(context: Context) {
    private val prefs = context.getSharedPreferences("sudoku_settings", Context.MODE_PRIVATE)

    fun load(): GameSettings {
        val defaults = GameSettings()
        return GameSettings(
            theme = ThemeChoice.entries.find { it.name == prefs.getString("theme", null) } ?: defaults.theme,
            mistakeLimit = MistakeLimit.entries.find { it.name == prefs.getString("mistake_limit", null) }
                ?: defaults.mistakeLimit,
            showTimer = prefs.getBoolean("show_timer", defaults.showTimer),
            tidyNotes = prefs.getBoolean("tidy_notes", defaults.tidyNotes),
            highlightSame = prefs.getBoolean("highlight_same", defaults.highlightSame)
        )
    }

    fun save(settings: GameSettings) = prefs.edit {
        putString("theme", settings.theme.name)
        putString("mistake_limit", settings.mistakeLimit.name)
        putBoolean("show_timer", settings.showTimer)
        putBoolean("tidy_notes", settings.tidyNotes)
        putBoolean("highlight_same", settings.highlightSame)
    }
}
