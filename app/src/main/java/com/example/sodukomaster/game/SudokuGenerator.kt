package com.example.sodukomaster.game

import kotlin.random.Random

class GeneratedGame(
    val puzzle: Array<IntArray>,
    val solution: Array<IntArray>,
    val rules: SudokuRules
)

object SudokuGenerator {

    /** Limits how long one uniqueness check may take. A clue stays if the check can't finish. */
    private const val MAX_NODES = 400

    /**
     * Creates a puzzle with exactly one solution. Several are tried until one needs the techniques
     * that suit [difficulty]. The same [random] seed always gives the same puzzle.
     */
    fun generate(
        difficulty: SudokuDifficulty,
        variant: SudokuVariant = SudokuVariant.CLASSIC,
        random: Random = Random.Default
    ): GeneratedGame {
        val wantedLevels = when (difficulty) {
            SudokuDifficulty.EASY, SudokuDifficulty.NORMAL -> 1..1
            SudokuDifficulty.HARD -> 2..3
            SudokuDifficulty.EXPERT -> 3..3
        }
        var best: GeneratedGame? = null
        var bestScore = Int.MAX_VALUE
        repeat(if (variant == SudokuVariant.KILLER) 12 else 40) {
            val game = create(blanksFor(difficulty, variant), variant, random)
            val level = LogicSolver(game.rules, game.puzzle.flatten()).grade()
            val score = when {
                level == null -> 10
                level in wantedLevels -> 0
                else -> minOf(kotlin.math.abs(level - wantedLevels.first), kotlin.math.abs(level - wantedLevels.last))
            }
            if (score < bestScore) {
                best = game
                bestScore = score
            }
            if (score == 0) return game
        }
        return best!!
    }

    fun blanksFor(difficulty: SudokuDifficulty, variant: SudokuVariant): Int {
        val isKiller = variant == SudokuVariant.KILLER
        return when (difficulty) {
            SudokuDifficulty.EASY -> if (isKiller) 50 else 38
            SudokuDifficulty.NORMAL -> if (isKiller) 57 else 46
            SudokuDifficulty.HARD -> if (isKiller) 64 else 54
            SudokuDifficulty.EXPERT -> if (isKiller) 70 else 57
        }
    }

    private fun create(blanks: Int, variant: SudokuVariant, random: Random): GeneratedGame {
        val solution = SudokuSolver(SudokuRules(variant))
            .solve(IntArray(CELL_COUNT), limit = 1, random = random).firstSolution!!
        val rules = if (variant == SudokuVariant.KILLER) {
            SudokuRules(variant, createCages(solution, random))
        } else {
            SudokuRules(variant)
        }

        val puzzle = solution.clone()
        val solver = SudokuSolver(rules)
        var removed = 0
        for (cell in (0 until CELL_COUNT).shuffled(random)) {
            if (removed >= blanks) break
            puzzle[cell] = 0
            // Moves are checked against a single solution, so the puzzle must have only one.
            val result = solver.solve(puzzle, limit = 2, maxNodes = MAX_NODES)
            if (result.finished && result.count == 1) removed++ else puzzle[cell] = solution[cell]
        }
        return GeneratedGame(puzzle.toGrid(), solution.toGrid(), rules)
    }

    private fun createCages(solution: IntArray, random: Random): List<Cage> {
        val cageOf = IntArray(CELL_COUNT) { -1 }
        val cages = mutableListOf<MutableList<Int>>()

        fun canJoin(cell: Int, cage: List<Int>) = cage.none { solution[it] == solution[cell] }

        for (start in (0 until CELL_COUNT).shuffled(random)) {
            if (cageOf[start] >= 0) continue
            val cage = mutableListOf(start)
            cageOf[start] = cages.size
            val size = listOf(2, 2, 2, 3, 3, 3, 4, 4).random(random)
            while (cage.size < size) {
                val next = cage.flatMap { neighbours(it) }.distinct()
                    .filter { cageOf[it] < 0 && canJoin(it, cage) }
                    .randomOrNull(random) ?: break
                cage += next
                cageOf[next] = cages.size
            }
            cages += cage
        }

        // A one-cell cage gives its answer away, so join it to a neighbour where possible.
        for (cage in cages) {
            if (cage.size != 1) continue
            val cell = cage[0]
            val target = neighbours(cell).map { cageOf[it] }.distinct()
                .filter { it != cageOf[cell] && cages[it].size < 5 && canJoin(cell, cages[it]) }
                .randomOrNull(random) ?: continue
            cages[target] += cell
            cageOf[cell] = target
            cage.clear()
        }
        return cages.filter { it.isNotEmpty() }.map { cells -> Cage(cells.sorted(), cells.sumOf { solution[it] }) }
    }

    private fun neighbours(cell: Int): List<Int> = buildList {
        if (cell >= 9) add(cell - 9)
        if (cell < 72) add(cell + 9)
        if (cell % 9 > 0) add(cell - 1)
        if (cell % 9 < 8) add(cell + 1)
    }
}

fun Array<IntArray>.flatten(): IntArray = IntArray(CELL_COUNT) { this[it / 9][it % 9] }

fun IntArray.toGrid(): Array<IntArray> = Array(9) { r -> copyOfRange(r * 9, r * 9 + 9) }
