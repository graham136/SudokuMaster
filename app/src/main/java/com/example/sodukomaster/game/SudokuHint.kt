package com.example.sodukomaster.game

/** A hint that gives the [digit] for [cell] and explains how to find it. */
class SudokuHint(val cell: Int, val digit: Int, val title: String, val text: String, val patternCells: Set<Int>) {

    companion object {
        private const val MAX_STEPS_FOR_CHOSEN_CELL = 3

        /** Explains [chosenCell] if it is empty, otherwise the easiest next step. Null if the board is full. */
        fun find(board: SudokuBoard, chosenCell: Int?): SudokuHint? {
            val values = board.toValues()
            if (values.none { it == 0 }) return null
            val target = chosenCell?.takeIf { values[it] == 0 }
            val solver = LogicSolver(board.rules, values)
            val steps = mutableListOf<LogicStep>()

            while (true) {
                val step = if (target != null) {
                    solver.placementFor(target)
                        ?: if (steps.size < MAX_STEPS_FOR_CHOSEN_CELL) solver.nextElimination() else null
                } else {
                    solver.nextStep()
                }
                if (step == null) break
                steps += step
                if (step.isPlacement) {
                    // Never show a hint that disagrees with the answer the game checks against.
                    if (step.placedDigit != board.solutionAt(step.placedCell)) break
                    return explained(steps)
                }
                solver.apply(step)
            }

            val cell = target ?: values.indices.filter { values[it] == 0 }
                .minBy { solver.candidatesOf(it).countOneBits() }
            val digit = board.solutionAt(cell)
            return SudokuHint(
                cell, digit, "Answer",
                "There is no short explanation for this cell yet. " +
                    "It is ${board.rules.variant.symbol(digit)}.",
                emptySet()
            )
        }

        private fun explained(steps: List<LogicStep>): SudokuHint {
            val last = steps.last()
            return SudokuHint(
                last.placedCell, last.placedDigit,
                steps.map { it.technique.displayName }.distinct().joinToString(", then "),
                steps.joinToString("\n") { it.text },
                steps.flatMap { it.cells }.toSet()
            )
        }
    }
}
