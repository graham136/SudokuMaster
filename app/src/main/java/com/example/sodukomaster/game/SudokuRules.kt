package com.example.sodukomaster.game

/** Cells are numbered 0–80, left to right and top to bottom. Digit sets are bit masks using bits 1–9. */
const val CELL_COUNT = 81
const val ALL_DIGITS = 0b1111111110

fun digitsIn(mask: Int): List<Int> = (1..9).filter { mask and (1 shl it) != 0 }

/** A row, column, box or diagonal: nine cells holding each digit once. */
class SudokuUnit(val name: String, val cells: IntArray)

/** A Killer cage: its digits add up to [sum] and never repeat. */
data class Cage(val cells: List<Int>, val sum: Int)

/** The constraints of one puzzle. */
class SudokuRules(
    val variant: SudokuVariant = SudokuVariant.CLASSIC,
    val cages: List<Cage> = emptyList()
) {
    val units: List<SudokuUnit> = buildList {
        for (r in 0 until 9) add(SudokuUnit("row ${r + 1}", IntArray(9) { r * 9 + it }))
        for (c in 0 until 9) add(SudokuUnit("column ${c + 1}", IntArray(9) { it * 9 + c }))
        for (b in 0 until 9) {
            val first = (b / 3) * 27 + (b % 3) * 3
            add(SudokuUnit("box ${b + 1}", IntArray(9) { first + (it / 3) * 9 + it % 3 }))
        }
        if (variant == SudokuVariant.DIAGONAL) {
            add(SudokuUnit("the falling diagonal", IntArray(9) { it * 10 }))
            add(SudokuUnit("the rising diagonal", IntArray(9) { (it + 1) * 8 }))
        }
    }

    /** Indices into [units] for each cell. */
    val unitsOf: Array<IntArray> = Array(CELL_COUNT) { cell ->
        units.indices.filter { cell in units[it].cells }.toIntArray()
    }

    /** Index into [cages] for each cell, or -1. */
    val cageOf: IntArray = IntArray(CELL_COUNT) { cell -> cages.indexOfFirst { cell in it.cells } }

    /** Cells that may not hold the same digit as a given cell. */
    val peers: Array<IntArray> = Array(CELL_COUNT) { cell ->
        val result = sortedSetOf<Int>()
        for (u in unitsOf[cell]) result.addAll(units[u].cells.asIterable())
        if (cageOf[cell] >= 0) result.addAll(cages[cageOf[cell]].cells)
        result.remove(cell)
        result.toIntArray()
    }

    fun arePeers(a: Int, b: Int): Boolean = peers[a].binarySearch(b) >= 0
}

/** Every set of distinct digits, grouped by how many digits it has and what they add up to. */
object CageSums {
    private val table: Array<Array<IntArray>> = Array(10) { size ->
        Array(46) { sum ->
            (0..ALL_DIGITS step 2)
                .filter { it.countOneBits() == size && digitsIn(it).sum() == sum }
                .toIntArray()
        }
    }

    fun combinations(size: Int, sum: Int): IntArray =
        if (size in 0..9 && sum in 0..45) table[size][sum] else IntArray(0)

    /** Digits that can still appear in a cage needing [size] more digits that add up to [sum]. */
    fun possibleDigits(size: Int, sum: Int, used: Int): Int {
        var mask = 0
        for (combination in combinations(size, sum)) {
            if (combination and used == 0) mask = mask or combination
        }
        return mask
    }
}
