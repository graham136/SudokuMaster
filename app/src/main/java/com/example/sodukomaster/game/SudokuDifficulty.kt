package com.example.sodukomaster.game

enum class SudokuDifficulty(
    val displayName: String,
    val subtitle: String,
    val maxErrors: Int,
    val hintsEnabled: Boolean
) {
    EASY(
        displayName = "Easy",
        subtitle = "3 errors allowed • Hints enabled",
        maxErrors = 3,
        hintsEnabled = true
    ),
    NORMAL(
        displayName = "Normal",
        subtitle = "1 error allowed • Hints enabled",
        maxErrors = 1,
        hintsEnabled = true
    ),
    HARD(
        displayName = "Hard",
        subtitle = "0 errors allowed • No hints",
        maxErrors = 0,
        hintsEnabled = false
    )
}
