package com.example.sodukomaster.game

/** Solving techniques, easiest first. [level] is used to grade puzzles. */
enum class Technique(val displayName: String, val level: Int) {
    HIDDEN_SINGLE("Hidden single", 1),
    NAKED_SINGLE("Naked single", 1),
    CAGE_SUM("Cage sums", 1),
    LOCKED_CANDIDATES("Locked candidates", 2),
    NAKED_PAIR("Naked pair", 2),
    HIDDEN_PAIR("Hidden pair", 2),
    NAKED_TRIPLE("Naked triple", 3),
    X_WING("X-Wing", 3),
    XY_WING("XY-Wing", 3),
    SWORDFISH("Swordfish", 3)
}

/** One deduction: it either places a digit or rules digits out. */
class LogicStep(
    val technique: Technique,
    /** The cells that prove the step. */
    val cells: List<Int>,
    val text: String,
    val placedCell: Int = -1,
    val placedDigit: Int = 0,
    /** Cell to mask of the digits that can be removed from it. */
    val eliminations: Map<Int, Int> = emptyMap()
) {
    val isPlacement: Boolean get() = placedCell >= 0
}

/** Solves the way a person would, one explainable step at a time. */
class LogicSolver(private val rules: SudokuRules, board: IntArray) {

    private val values = board.clone()
    private val candidates = IntArray(CELL_COUNT)

    val isSolved: Boolean get() = values.none { it == 0 }

    init {
        for (cell in 0 until CELL_COUNT) {
            if (values[cell] != 0) continue
            var mask = ALL_DIGITS
            for (peer in rules.peers[cell]) mask = mask and (1 shl values[peer]).inv()
            candidates[cell] = mask and ALL_DIGITS
        }
    }

    fun candidatesOf(cell: Int): Int = candidates[cell]

    fun nextStep(): LogicStep? = Technique.entries.firstNotNullOfOrNull { find(it) }

    fun nextElimination(): LogicStep? = Technique.entries
        .filter { it != Technique.HIDDEN_SINGLE && it != Technique.NAKED_SINGLE }
        .firstNotNullOfOrNull { find(it) }

    /** A step that fills [cell] right away, if there is one. */
    fun placementFor(cell: Int): LogicStep? = hiddenSingle(cell) ?: nakedSingle(cell)

    fun find(technique: Technique): LogicStep? = when (technique) {
        Technique.HIDDEN_SINGLE -> emptyCells().firstNotNullOfOrNull { hiddenSingle(it) }
        Technique.NAKED_SINGLE -> emptyCells().firstNotNullOfOrNull { nakedSingle(it) }
        Technique.CAGE_SUM -> cageSum()
        Technique.LOCKED_CANDIDATES -> lockedCandidates()
        Technique.NAKED_PAIR -> nakedSubset(2, technique)
        Technique.HIDDEN_PAIR -> hiddenPair()
        Technique.NAKED_TRIPLE -> nakedSubset(3, technique)
        Technique.X_WING -> fish(2, technique)
        Technique.XY_WING -> xyWing()
        Technique.SWORDFISH -> fish(3, technique)
    }

    fun apply(step: LogicStep) {
        if (step.isPlacement) {
            values[step.placedCell] = step.placedDigit
            candidates[step.placedCell] = 0
            for (peer in rules.peers[step.placedCell]) {
                candidates[peer] = candidates[peer] and (1 shl step.placedDigit).inv()
            }
        }
        for ((cell, mask) in step.eliminations) candidates[cell] = candidates[cell] and mask.inv()
    }

    /** The level of the hardest technique needed, or null if these techniques can't finish the puzzle. */
    fun grade(): Int? {
        var level = 0
        while (!isSolved) {
            val step = nextStep() ?: return null
            level = maxOf(level, step.technique.level)
            apply(step)
        }
        return level
    }

    private fun emptyCells() = (0 until CELL_COUNT).asSequence().filter { values[it] == 0 }

    private fun has(cell: Int, digit: Int) = candidates[cell] and (1 shl digit) != 0

    private fun symbols(mask: Int) = digitsIn(mask).map { rules.variant.symbol(it) }.joinWords()

    private fun List<String>.joinWords(): String =
        if (size < 2) joinToString() else dropLast(1).joinToString(", ") + " and " + last()

    /** Keeps only removals that change something. Returns null if there are none. */
    private fun removals(cells: Iterable<Int>, mask: Int): Map<Int, Int>? = cells
        .filter { candidates[it] and mask != 0 }
        .associateWith { candidates[it] and mask }
        .ifEmpty { null }

    private fun nakedSingle(cell: Int): LogicStep? {
        if (candidates[cell].countOneBits() != 1) return null
        val digit = digitsIn(candidates[cell]).first()
        return LogicStep(
            Technique.NAKED_SINGLE, listOf(cell),
            "${rules.variant.symbol(digit)} is the only one that still fits ${cellName(cell)}.",
            placedCell = cell, placedDigit = digit
        )
    }

    private fun hiddenSingle(cell: Int): LogicStep? {
        // Boxes are the easiest to see, so look there before rows and columns.
        for (u in rules.unitsOf[cell].sortedBy { if (it in 18..26) 0 else 1 }) {
            val unit = rules.units[u]
            for (digit in digitsIn(candidates[cell])) {
                if (unit.cells.none { it != cell && has(it, digit) }) {
                    return LogicStep(
                        Technique.HIDDEN_SINGLE, unit.cells.toList(),
                        "In ${unit.name}, ${rules.variant.symbol(digit)} can only go in ${cellName(cell)}.",
                        placedCell = cell, placedDigit = digit
                    )
                }
            }
        }
        return null
    }

    private fun cageSum(): LogicStep? {
        for (cage in rules.cages) {
            val open = cage.cells.filter { values[it] == 0 }
            if (open.isEmpty()) continue
            val filled = cage.cells.filter { values[it] != 0 }
            val used = filled.fold(0) { mask, cell -> mask or (1 shl values[cell]) }
            val sumLeft = cage.sum - filled.sumOf { values[it] }
            val available = open.fold(0) { mask, cell -> mask or candidates[cell] }
            var possible = 0
            for (combination in CageSums.combinations(open.size, sumLeft)) {
                if (combination and used == 0 && combination and available == combination &&
                    open.all { candidates[it] and combination != 0 }
                ) {
                    possible = possible or combination
                }
            }
            val removed = removals(open, possible.inv() and ALL_DIGITS) ?: continue
            val need = if (open.size == 1) "The last cell" else "The ${open.size} empty cells"
            return LogicStep(
                Technique.CAGE_SUM, open,
                "$need in the cage totalling ${cage.sum} must add up to $sumLeft, " +
                    "so only ${symbols(possible)} can go there.",
                eliminations = removed
            )
        }
        return null
    }

    private fun lockedCandidates(): LogicStep? {
        for ((index, unit) in rules.units.withIndex()) {
            for (digit in 1..9) {
                val spots = unit.cells.filter { has(it, digit) }
                if (spots.size !in 2..3) continue
                for (other in rules.unitsOf[spots[0]]) {
                    if (other == index || spots.any { other !in rules.unitsOf[it] }) continue
                    val target = rules.units[other]
                    val removed = removals(target.cells.filter { it !in unit.cells }, 1 shl digit) ?: continue
                    val symbol = rules.variant.symbol(digit)
                    return LogicStep(
                        Technique.LOCKED_CANDIDATES, spots,
                        "In ${unit.name}, $symbol can only go in cells that are also in ${target.name}, " +
                            "so $symbol can't go anywhere else in ${target.name}.",
                        eliminations = removed
                    )
                }
            }
        }
        return null
    }

    private fun nakedSubset(size: Int, technique: Technique): LogicStep? {
        for (unit in rules.units) {
            val options = unit.cells.filter { candidates[it].countOneBits() in 1..size }
            for (cells in combinations(options, size)) {
                val mask = cells.fold(0) { acc, cell -> acc or candidates[cell] }
                if (mask.countOneBits() != size) continue
                val removed = removals(unit.cells.filter { it !in cells }, mask) ?: continue
                return LogicStep(
                    technique, cells,
                    "In ${unit.name}, $size cells can only hold ${symbols(mask)}, " +
                        "so those can't go anywhere else in ${unit.name}.",
                    eliminations = removed
                )
            }
        }
        return null
    }

    private fun hiddenPair(): LogicStep? {
        for (unit in rules.units) {
            val spots = (1..9).associateWith { digit -> unit.cells.filter { has(it, digit) } }
                .filterValues { it.size == 2 }
            for ((a, b) in combinations(spots.keys.toList(), 2)) {
                val cells = spots.getValue(a)
                if (cells != spots.getValue(b)) continue
                val pair = (1 shl a) or (1 shl b)
                val removed = removals(cells, pair.inv() and ALL_DIGITS) ?: continue
                return LogicStep(
                    Technique.HIDDEN_PAIR, cells,
                    "In ${unit.name}, ${symbols(pair)} can only go in the same two cells, " +
                        "so nothing else can go in those cells.",
                    eliminations = removed
                )
            }
        }
        return null
    }

    /** X-Wing ([size] 2) and Swordfish ([size] 3). */
    private fun fish(size: Int, technique: Technique): LogicStep? {
        for (digit in 1..9) {
            for (byRow in listOf(true, false)) {
                fun cellAt(line: Int, position: Int) = if (byRow) line * 9 + position else position * 9 + line
                val positions = IntArray(9) { line ->
                    (0 until 9).fold(0) { acc, p -> if (has(cellAt(line, p), digit)) acc or (1 shl p) else acc }
                }
                val lines = (0 until 9).filter { positions[it].countOneBits() in 2..size }
                for (chosen in combinations(lines, size)) {
                    val cover = chosen.fold(0) { acc, line -> acc or positions[line] }
                    if (cover.countOneBits() != size) continue
                    val covered = (0 until 9).filter { cover and (1 shl it) != 0 }
                    val targets = covered.flatMap { p -> (0 until 9).filter { it !in chosen }.map { cellAt(it, p) } }
                    val removed = removals(targets, 1 shl digit) ?: continue
                    val base = if (byRow) "rows" else "columns"
                    val across = if (byRow) "columns" else "rows"
                    val symbol = rules.variant.symbol(digit)
                    val coveredNames = covered.map { "${it + 1}" }.joinWords()
                    return LogicStep(
                        technique,
                        chosen.flatMap { line -> covered.map { cellAt(line, it) } }.filter { has(it, digit) },
                        "In $base ${chosen.map { "${it + 1}" }.joinWords()}, $symbol can only go in " +
                            "$across $coveredNames, so $symbol can't go anywhere else in those $across.",
                        eliminations = removed
                    )
                }
            }
        }
        return null
    }

    private fun xyWing(): LogicStep? {
        for (pivot in emptyCells()) {
            if (candidates[pivot].countOneBits() != 2) continue
            val wings = rules.peers[pivot].filter {
                candidates[it].countOneBits() == 2 &&
                    (candidates[it] and candidates[pivot]).countOneBits() == 1
            }
            for ((a, b) in combinations(wings, 2)) {
                val shared = candidates[a] and candidates[b]
                if (shared.countOneBits() != 1 || shared and candidates[pivot] != 0) continue
                if (candidates[a] or candidates[b] != candidates[pivot] or shared) continue
                val removed = removals(rules.peers[a].filter { it != pivot && rules.arePeers(it, b) }, shared) ?: continue
                val symbol = symbols(shared)
                return LogicStep(
                    Technique.XY_WING, listOf(pivot, a, b),
                    "Whichever of ${symbols(candidates[pivot])} goes in ${cellName(pivot)}, $symbol must go in " +
                        "${cellName(a)} or ${cellName(b)}. Any cell that sees both can't be $symbol.",
                    eliminations = removed
                )
            }
        }
        return null
    }

    companion object {
        fun cellName(cell: Int) = "row ${cell / 9 + 1}, column ${cell % 9 + 1}"

        private fun <T> combinations(items: List<T>, size: Int): Sequence<List<T>> = sequence {
            if (size == 0) {
                yield(emptyList())
            } else {
                for (i in items.indices) {
                    for (rest in combinations(items.subList(i + 1, items.size), size - 1)) {
                        yield(listOf(items[i]) + rest)
                    }
                }
            }
        }
    }
}
