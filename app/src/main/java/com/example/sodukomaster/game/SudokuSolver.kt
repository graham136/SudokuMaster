package com.example.sodukomaster.game

import kotlin.random.Random

/** Finds solutions by trial and error. Used to create puzzles and to prove they have one solution. */
class SudokuSolver(private val rules: SudokuRules) {

    /** [finished] is false when the search gave up before it could be sure of [count]. */
    class Result(val count: Int, val finished: Boolean, val firstSolution: IntArray?)

    fun solve(
        board: IntArray,
        limit: Int,
        random: Random? = null,
        maxNodes: Int = Int.MAX_VALUE
    ): Result {
        val search = Search(limit, random, maxNodes)
        for (cell in 0 until CELL_COUNT) {
            val digit = board[cell]
            if (digit == 0) continue
            if (search.candidates(cell) and (1 shl digit) == 0) return Result(0, true, null)
            search.place(cell, digit)
        }
        search.run()
        return Result(search.found, !search.gaveUp, search.solution)
    }

    private inner class Search(val limit: Int, val random: Random?, val maxNodes: Int) {
        val values = IntArray(CELL_COUNT)
        val unitUsed = IntArray(rules.units.size)
        val cageUsed = IntArray(rules.cages.size)
        val cageSumLeft = IntArray(rules.cages.size) { rules.cages[it].sum }
        val cageCellsLeft = IntArray(rules.cages.size) { rules.cages[it].cells.size }
        var found = 0
        var nodes = 0
        var gaveUp = false
        var solution: IntArray? = null

        fun candidates(cell: Int): Int {
            var mask = ALL_DIGITS
            for (u in rules.unitsOf[cell]) mask = mask and unitUsed[u].inv()
            val cage = rules.cageOf[cell]
            if (cage >= 0 && mask != 0) {
                mask = mask and
                    CageSums.possibleDigits(cageCellsLeft[cage], cageSumLeft[cage], cageUsed[cage])
            }
            return mask
        }

        fun place(cell: Int, digit: Int) = change(cell, digit, 1)

        private fun change(cell: Int, digit: Int, direction: Int) {
            val bit = 1 shl digit
            values[cell] = if (direction > 0) digit else 0
            for (u in rules.unitsOf[cell]) unitUsed[u] = unitUsed[u] xor bit
            val cage = rules.cageOf[cell]
            if (cage >= 0) {
                cageUsed[cage] = cageUsed[cage] xor bit
                cageSumLeft[cage] -= digit * direction
                cageCellsLeft[cage] -= direction
            }
        }

        fun run() {
            if (++nodes > maxNodes) {
                gaveUp = true
                return
            }
            // Branch on the empty cell with the fewest candidates to keep the search small.
            var bestCell = -1
            var bestMask = 0
            var bestCount = 10
            for (cell in 0 until CELL_COUNT) {
                if (values[cell] != 0) continue
                val mask = candidates(cell)
                val count = mask.countOneBits()
                if (count < bestCount) {
                    bestCell = cell
                    bestMask = mask
                    bestCount = count
                    if (count <= 1) break
                }
            }
            if (bestCell == -1) {
                found++
                if (solution == null) solution = values.clone()
                return
            }
            val digits = digitsIn(bestMask)
            for (digit in if (random != null) digits.shuffled(random) else digits) {
                change(bestCell, digit, 1)
                run()
                change(bestCell, digit, -1)
                if (found >= limit || gaveUp) return
            }
        }
    }
}
