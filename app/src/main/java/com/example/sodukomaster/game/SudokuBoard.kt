package com.example.sodukomaster.game

/** An immutable board. Every change returns a new one, which is what makes undo and redo simple. */
class SudokuBoard(
    val grid: List<List<SudokuCell>>,
    val solution: Array<IntArray> = Array(9) { IntArray(9) },
    val rules: SudokuRules = SudokuRules()
) {

    companion object {
        fun fromInitialGrid(
            initialGrid: Array<IntArray>,
            solutionGrid: Array<IntArray> = Array(9) { IntArray(9) },
            rules: SudokuRules = SudokuRules()
        ): SudokuBoard {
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
            return SudokuBoard(grid, solutionGrid, rules)
        }
    }

    fun cell(index: Int): SudokuCell = grid[index / 9][index % 9]

    fun solutionAt(index: Int): Int = solution[index / 9][index % 9]

    fun toValues(): IntArray = IntArray(CELL_COUNT) { cell(it).value ?: 0 }

    fun getNumberCount(number: Int): Int = grid.sumOf { row -> row.count { it.value == number } }

    /** Places [value]. With [tidyNotes], also removes that note from every cell that can no longer hold it. */
    fun withValue(index: Int, value: Int, tidyNotes: Boolean): SudokuBoard {
        if (cell(index).isGiven) return this
        val peers = if (tidyNotes) rules.peers[index].toSet() else emptySet()
        return mapCells { cell ->
            when {
                cell.index == index -> cell.copy(value = value, notes = 0)
                cell.index in peers && cell.notes and (1 shl value) != 0 ->
                    cell.copy(notes = cell.notes and (1 shl value).inv())
                else -> cell
            }
        }
    }

    fun withNoteToggled(index: Int, number: Int): SudokuBoard {
        if (cell(index).value != null) return this
        return mapCells { if (it.index == index) it.copy(notes = it.notes xor (1 shl number)) else it }
    }

    /** Removes the player's number and notes from a cell. */
    fun withCellCleared(index: Int): SudokuBoard {
        val target = cell(index)
        if (target.isGiven || (target.value == null && target.notes == 0)) return this
        return mapCells { if (it.index == index) it.copy(value = null, notes = 0) else it }
    }

    private fun mapCells(change: (SudokuCell) -> SudokuCell) =
        SudokuBoard(grid.map { row -> row.map(change) }, solution, rules)

    fun isCompletedAndValid(): Boolean = grid.all { row -> row.all { it.value != null } } && isValid()

    fun isValid(): Boolean {
        val values = toValues()
        fun noRepeats(cells: List<Int>): Boolean {
            val filled = cells.map { values[it] }.filter { it != 0 }
            return filled.size == filled.distinct().size
        }
        return rules.units.all { noRepeats(it.cells.toList()) } && rules.cages.all { cage ->
            noRepeats(cage.cells) && (cage.cells.any { values[it] == 0 } || cage.cells.sumOf { values[it] } == cage.sum)
        }
    }
}
