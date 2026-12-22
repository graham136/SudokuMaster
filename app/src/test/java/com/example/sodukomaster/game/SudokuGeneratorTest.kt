package com.example.sodukomaster.game

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class SudokuGeneratorTest {

    @Test
    fun classicPuzzles() = checkPuzzles(SudokuVariant.CLASSIC, count = 60)

    @Test
    fun diagonalPuzzles() = checkPuzzles(SudokuVariant.DIAGONAL, count = 40)

    @Test
    fun killerPuzzles() = checkPuzzles(SudokuVariant.KILLER, count = 25)

    @Test
    fun sameSeedGivesSamePuzzle() {
        val a = DailyChallenge.generate(20_000)
        val b = DailyChallenge.generate(20_000)
        val c = DailyChallenge.generate(20_007)
        assertArrayEquals(a.puzzle.flatten(), b.puzzle.flatten())
        assertTrue(!a.puzzle.flatten().contentEquals(c.puzzle.flatten()))
    }

    @Test
    fun solverFindsBothSolutionsOfAnAmbiguousBoard() {
        val board = solvedBoard()
        assertEquals(1, count(board))
        // In columns 1, 4 and 7, rows 1 and 2 hold 1-4-7 and 4-7-1, so the two rows can be swapped.
        for (c in listOf(0, 3, 6)) {
            board[c] = 0
            board[9 + c] = 0
        }
        assertEquals(2, count(board))
    }

    @Test
    fun solverStopsAtLimitAndRejectsConflicts() {
        assertEquals(2, SudokuSolver(SudokuRules()).solve(IntArray(81), limit = 2).count)
        val conflict = IntArray(81).also { it[0] = 5; it[8] = 5 }
        assertEquals(0, count(conflict))
    }

    private fun count(board: IntArray) = SudokuSolver(SudokuRules()).solve(board, limit = 100).count

    private fun solvedBoard() = IntArray(81) { (it / 9 * 3 + it / 27 + it % 9) % 9 + 1 }

    private fun checkPuzzles(variant: SudokuVariant, count: Int) {
        for (difficulty in SudokuDifficulty.entries) {
            var slowest = 0L
            var total = 0L
            var blankTotal = 0
            val levels = mutableMapOf<Int?, Int>()
            repeat(count) { seed ->
                val start = System.nanoTime()
                val game = SudokuGenerator.generate(difficulty, variant, Random(seed))
                val time = (System.nanoTime() - start) / 1_000_000
                slowest = maxOf(slowest, time)
                total += time

                val puzzle = game.puzzle.flatten()
                val solution = game.solution.flatten()
                assertTrue(SudokuBoard.fromInitialGrid(game.solution, rules = game.rules).isCompletedAndValid())
                assertTrue(puzzle.indices.all { puzzle[it] == 0 || puzzle[it] == solution[it] })
                assertEquals("$variant $difficulty", 1, bruteForceCount(puzzle, game.rules))
                if (variant == SudokuVariant.KILLER) {
                    assertEquals((0 until 81).toList(), game.rules.cages.flatMap { it.cells }.sorted())
                }
                blankTotal += puzzle.count { it == 0 }
                levels.merge(checkLogic(puzzle, solution, game.rules), 1, Int::plus)
            }
            println("$variant $difficulty: avg ${total / count} ms, max $slowest ms, blanks ${blankTotal / count}, levels $levels")
            // Easy and Normal must always be solvable with singles and cage sums.
            if (difficulty <= SudokuDifficulty.NORMAL) assertEquals("$variant $difficulty", setOf<Int?>(1), levels.keys)
        }
    }

    /** Checks every logical step against the solution and returns the puzzle's level. */
    private fun checkLogic(puzzle: IntArray, solution: IntArray, rules: SudokuRules): Int? {
        val solver = LogicSolver(rules, puzzle)
        var level = 0
        while (true) {
            val step = solver.nextStep() ?: return if (solver.isSolved) level else null
            if (step.isPlacement) assertEquals(step.text, solution[step.placedCell], step.placedDigit)
            for ((cell, mask) in step.eliminations) {
                assertTrue("${step.technique}: ${step.text}", mask and (1 shl solution[cell]) == 0)
            }
            level = maxOf(level, step.technique.level)
            solver.apply(step)
        }
    }

    /** Independent solver, so puzzles are not checked with the code that made them. Stops at 2. */
    private fun bruteForceCount(source: IntArray, rules: SudokuRules): Int {
        val board = source.clone()

        fun sees(a: Int, b: Int): Boolean {
            val (r1, c1) = a / 9 to a % 9
            val (r2, c2) = b / 9 to b % 9
            return r1 == r2 || c1 == c2 || (r1 / 3 == r2 / 3 && c1 / 3 == c2 / 3) ||
                (rules.variant == SudokuVariant.DIAGONAL && ((r1 == c1 && r2 == c2) || (r1 + c1 == 8 && r2 + c2 == 8))) ||
                rules.cages.any { a in it.cells && b in it.cells }
        }
        val seen = Array(81) { a -> (0 until 81).filter { it != a && sees(a, it) } }
        val cageOf = Array(81) { cell -> rules.cages.find { cell in it.cells } }

        fun options(cell: Int): List<Int> {
            val used = seen[cell].map { board[it] }.toSet()
            val cage = cageOf[cell]
            return (1..9).filter { n ->
                if (n in used) return@filter false
                if (cage == null) return@filter true
                val left = cage.sum - n - cage.cells.sumOf { board[it] }
                val open = cage.cells.count { board[it] == 0 } - 1
                // Only simple bounds here: the smallest and largest total the open cells could make.
                left >= open * (open + 1) / 2 && left <= open * (19 - open) / 2
            }
        }

        fun search(): Int {
            var best = -1
            var bestOptions = emptyList<Int>()
            for (cell in 0 until 81) {
                if (board[cell] != 0) continue
                val current = options(cell)
                if (best == -1 || current.size < bestOptions.size) {
                    best = cell
                    bestOptions = current
                    if (current.size <= 1) break
                }
            }
            if (best == -1) return 1
            var total = 0
            for (n in bestOptions) {
                board[best] = n
                total += search()
                if (total >= 2) break
            }
            board[best] = 0
            return total
        }
        return search()
    }
}
