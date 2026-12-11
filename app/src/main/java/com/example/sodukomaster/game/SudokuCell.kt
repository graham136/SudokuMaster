package com.example.sodukomaster.game

data class SudokuCell(
    val row: Int,
    val col: Int,
    val value: Int? = null,
    val isGiven: Boolean = false
)
