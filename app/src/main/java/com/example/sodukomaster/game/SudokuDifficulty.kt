package com.example.sodukomaster.game

enum class SudokuDifficulty(
    val displayName: String,
    val maxErrors: Int,
    val hintsEnabled: Boolean
) {
    EASY("Easy", maxErrors = 3, hintsEnabled = true),
    NORMAL("Normal", maxErrors = 1, hintsEnabled = true),
    HARD("Hard", maxErrors = 0, hintsEnabled = false),
    EXPERT("Expert", maxErrors = 0, hintsEnabled = false)
}
