package com.example.sodukomaster.game

data class SudokuCell(
    val row: Int,
    val col: Int,
    val value: Int? = null,
    val isGiven: Boolean = false,
    /** Pencil marks as a bit mask using bits 1–9. */
    val notes: Int = 0
) {
    val index: Int get() = row * 9 + col
}
