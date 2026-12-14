package com.example.sodukomaster.game

data class GeneratedGame(
    val puzzle: Array<IntArray>,
    val solution: Array<IntArray>
)

object SudokuGenerator {

    fun generate(difficulty: SudokuDifficulty): GeneratedGame {
        val solution = Array(9) { IntArray(9) }
        fillBoard(solution)

        val puzzle = Array(9) { r -> solution[r].clone() }

        val cellsToRemove = when (difficulty) {
            SudokuDifficulty.EASY -> 38
            SudokuDifficulty.NORMAL -> 46
            SudokuDifficulty.HARD -> 54
        }

        val positions = mutableListOf<Pair<Int, Int>>()
        for (r in 0 until 9) {
            for (c in 0 until 9) {
                positions.add(Pair(r, c))
            }
        }
        positions.shuffle()

        var removed = 0
        for (pos in positions) {
            if (removed >= cellsToRemove) break
            puzzle[pos.first][pos.second] = 0
            removed++
        }

        return GeneratedGame(puzzle, solution)
    }

    private fun fillBoard(board: Array<IntArray>): Boolean {
        for (r in 0 until 9) {
            for (c in 0 until 9) {
                if (board[r][c] == 0) {
                    val numbers = (1..9).shuffled()
                    for (num in numbers) {
                        if (isValidPlacement(board, r, c, num)) {
                            board[r][c] = num
                            if (fillBoard(board)) return true
                            board[r][c] = 0
                        }
                    }
                    return false
                }
            }
        }
        return true
    }

    private fun isValidPlacement(board: Array<IntArray>, row: Int, col: Int, num: Int): Boolean {
        for (i in 0 until 9) {
            if (board[row][i] == num) return false
            if (board[i][col] == num) return false
            val boxRow = (row / 3) * 3 + i / 3
            val boxCol = (col / 3) * 3 + i % 3
            if (board[boxRow][boxCol] == num) return false
        }
        return true
    }
}
