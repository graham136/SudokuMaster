package com.example.sodukomaster.game

/** A lesson. The example is a real position, so its explanation comes from the same code as hints. */
class Lesson(
    val title: String,
    val text: String,
    val technique: Technique? = null,
    private val rows: List<String> = emptyList(),
    private val rules: SudokuRules = SudokuRules()
) {
    val exampleStep: LogicStep? by lazy { technique?.let { LogicSolver(rules, exampleValues()).find(it) } }

    /** The example with pencil marks in the cells that matter. Null for lessons without an example. */
    val exampleBoard: SudokuBoard? by lazy {
        val step = exampleStep ?: return@lazy null
        val solver = LogicSolver(rules, exampleValues())
        val noted = if (step.isPlacement) emptySet() else step.cells.toSet() + step.eliminations.keys
        val board = SudokuBoard.fromInitialGrid(exampleValues().toGrid(), rules = rules)
        SudokuBoard(
            board.grid.map { row ->
                row.map { if (it.index in noted) it.copy(notes = solver.candidatesOf(it.index)) else it }
            },
            board.solution, rules
        )
    }

    fun exampleValues(): IntArray = IntArray(CELL_COUNT) { rows[it / 9][it % 9].digitToIntOrNull() ?: 0 }

    companion object {
        private const val EMPTY = "........."

        val all: List<Lesson> = listOf(
            Lesson(
                "How to play",
                "Fill the grid so that every row, column and 3×3 box holds each number from 1 to 9 once. " +
                    "Every puzzle here has exactly one solution, so you never have to guess.\n\n" +
                    "• Tap a cell, then a number.\n" +
                    "• Turn on Notes to pencil in the numbers a cell could be.\n" +
                    "• Hold a number to lock it, then tap cells to fill them. Tap the number again to unlock it.\n" +
                    "• Every 5 correct numbers earn a hint on Easy and Normal. " +
                    "Select an empty cell first to get a hint for that cell."
            ),
            Lesson(
                "Naked single",
                "Look at one cell and cross off every number already in its row, column and box. " +
                    "If only one is left, that is the answer.",
                Technique.NAKED_SINGLE,
                listOf("....4....", "....5....", EMPTY, "...7.....", "1.2....3.", ".....8...", EMPTY, EMPTY, "....6....")
            ),
            Lesson(
                "Hidden single",
                "Look at one number and one box, row or column. If the number fits in only one of its cells, " +
                    "it goes there, even if other numbers would fit that cell too.",
                Technique.HIDDEN_SINGLE,
                listOf("12.......", "....5....", ".......5.", EMPTY, EMPTY, EMPTY, EMPTY, EMPTY, EMPTY)
            ),
            Lesson(
                "Locked candidates",
                "Sometimes a number must go in one row of a box, though you don't know which cell. " +
                    "That still tells you it can't go anywhere else in that row. " +
                    "The same works with columns, and from a row back into a box.",
                Technique.LOCKED_CANDIDATES,
                listOf(EMPTY, "123......", "456......", EMPTY, EMPTY, EMPTY, EMPTY, EMPTY, EMPTY)
            ),
            Lesson(
                "Naked pair",
                "When two cells in a row, column or box can only hold the same two numbers, those numbers " +
                    "belong to those cells. Remove them from the other cells in that group.",
                Technique.NAKED_PAIR,
                listOf(EMPTY, "345......", "678......", EMPTY, "9........", EMPTY, EMPTY, ".9.......", EMPTY)
            ),
            Lesson(
                "Hidden pair",
                "When two numbers fit only in the same two cells of a group, they fill those cells. " +
                    "Any other notes in those two cells can go.",
                Technique.HIDDEN_PAIR,
                listOf("..9......", "...1...2.", "....2.1..", EMPTY, EMPTY, EMPTY, EMPTY, EMPTY, EMPTY)
            ),
            Lesson(
                "Naked triple",
                "Like a naked pair, but with three cells that share three numbers. " +
                    "Each cell may hold only some of the three.",
                Technique.NAKED_TRIPLE,
                listOf(EMPTY, "456......", "789......", EMPTY, EMPTY, EMPTY, EMPTY, EMPTY, EMPTY)
            ),
            Lesson(
                "X-Wing",
                "Find a number that fits in only two places in each of two rows, with both rows using the same " +
                    "two columns. The number must take opposite corners of that rectangle, " +
                    "so remove it from the rest of both columns. It also works with rows and columns swapped.",
                Technique.X_WING,
                listOf(EMPTY, "12.346.78", EMPTY, EMPTY, EMPTY, EMPTY, EMPTY, "21.437.86", EMPTY)
            ),
            Lesson(
                "XY-Wing",
                "Start from a cell with two possible numbers. Find two cells it sees that each share one of them " +
                    "and also share a third number with each other. One of those two must hold the third number.",
                Technique.XY_WING,
                listOf(".45...67.", ".3.8.....", "...2.9...", EMPTY, ".14...567", EMPTY, EMPTY, "8........", "9........")
            ),
            Lesson(
                "Swordfish",
                "An X-Wing with three rows and three columns. If a number fits only in the same three columns " +
                    "across three rows, remove it from the rest of those columns.",
                Technique.SWORDFISH,
                listOf(EMPTY, "12.34.67.", EMPTY, EMPTY, "34.67.12.", EMPTY, EMPTY, "67.12.34.", EMPTY)
            ),
            Lesson(
                "Diagonal Sudoku",
                "The two shaded diagonals must also hold 1 to 9 once each. Treat them like extra rows: " +
                    "every technique works on them. The centre cell is on both, so it is a good place to start."
            ),
            Lesson(
                "Killer Sudoku",
                "Each dashed cage shows what its cells add up to, and a number can't repeat in a cage. " +
                    "Small and large totals help most: two cells that make 3 must be 1 and 2, " +
                    "and two that make 17 must be 8 and 9.",
                Technique.CAGE_SUM,
                List(9) { EMPTY },
                SudokuRules(SudokuVariant.KILLER, listOf(Cage(listOf(0, 1), 3), Cage(listOf(40, 41), 17)))
            )
        )
    }
}
