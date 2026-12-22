package com.example.sodukomaster.game

enum class SudokuVariant(val displayName: String, val description: String) {
    CLASSIC("Classic", "Fill every row, column and box with 1–9."),
    DIAGONAL("Diagonal", "Both long diagonals must also hold 1–9."),
    KILLER("Killer", "Numbers in each dashed cage add up to its total and never repeat."),
    LETTER("Letters", "Classic rules with the letters A–I.");

    /** What the player sees for [number] (1–9). */
    fun symbol(number: Int): String =
        if (this == LETTER) ('A' + (number - 1)).toString() else number.toString()
}
