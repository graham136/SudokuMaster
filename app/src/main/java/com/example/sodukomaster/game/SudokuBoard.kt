package com.example.sodukomaster.game

class SudokuBoard(val grid: List<List<SudokuCell>>, val solution: Array<IntArray> = Array(9) { IntArray(9) }) {

    companion object {
        fun fromInitialGrid(initialGrid: Array<IntArray>, solutionGrid: Array<IntArray> = Array(9) { IntArray(9) }): SudokuBoard {
            val grid = List(9) { row ->
                List(9) { col ->
                    val value = initialGrid[row][col]
                    SudokuCell(
                        row = row,
                        col = col,
                        value = if (value == 0) null else value,
                        isGiven = value != 0
                    )
                }
            }
            return SudokuBoard(grid, solutionGrid)
        }
    }

    fun getNumberCount(number: Int): Int {
        var count = 0
        for (r in 0 until 9) {
            for (c in 0 until 9) {
                if (grid[r][c].value == number) {
                    count++
                }
            }
        }
        return count
    }

    fun copyWithUpdate(row: Int, col: Int, value: Int?): SudokuBoard {
        val newGrid = grid.mapIndexed { r, rowList ->
            if (r == row) {
                rowList.mapIndexed { c, cell ->
                    if (c == col && !cell.isGiven) {
                        cell.copy(value = value)
                    } else {
                        cell
                    }
                }
            } else {
                rowList
            }
        }
        return SudokuBoard(newGrid, solution)
    }

    fun isCompletedAndValid(): Boolean {
        // Check if all cells are filled
        for (r in 0 until 9) {
            for (c in 0 until 9) {
                if (grid[r][c].value == null) return false
            }
        }
        return isValid()
    }

    fun isValid(): Boolean {
        for (i in 0 until 9) {
            if (!isValidGroup(getRow(i))) return false
            if (!isValidGroup(getCol(i))) return false
            if (!isValidGroup(getBox(i))) return false
        }
        return true
    }

    private fun getRow(row: Int): List<SudokuCell> = grid[row]

    private fun getCol(col: Int): List<SudokuCell> = grid.map { it[col] }

    private fun getBox(boxIndex: Int): List<SudokuCell> {
        val startRow = (boxIndex / 3) * 3
        val startCol = (boxIndex % 3) * 3
        val box = mutableListOf<SudokuCell>()
        for (r in startRow until startRow + 3) {
            for (c in startCol until startCol + 3) {
                box.add(grid[r][c])
            }
        }
        return box
    }

    private fun isValidGroup(group: List<SudokuCell>): Boolean {
        val seen = mutableSetOf<Int>()
        for (cell in group) {
            val value = cell.value
            if (value != null) {
                if (seen.contains(value)) return false
                seen.add(value)
            }
        }
        return true
    }
}
