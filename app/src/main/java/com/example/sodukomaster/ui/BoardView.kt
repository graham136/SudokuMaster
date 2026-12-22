package com.example.sodukomaster.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import com.example.sodukomaster.game.SudokuBoard
import com.example.sodukomaster.game.SudokuCell
import com.example.sodukomaster.game.SudokuHint
import com.example.sodukomaster.game.SudokuVariant
import com.example.sodukomaster.game.digitsIn
import com.example.sodukomaster.ui.theme.BoardColors
import com.example.sodukomaster.ui.theme.LocalBoardColors

@Composable
fun BoardView(
    board: SudokuBoard,
    modifier: Modifier = Modifier,
    selectedCell: Int? = null,
    highlightedValue: Int? = null,
    highlightSame: Boolean = true,
    errorCell: Int? = null,
    hint: SudokuHint? = null,
    patternCells: Set<Int> = hint?.patternCells.orEmpty(),
    targetCells: Set<Int> = emptySet(),
    onCellClick: ((Int) -> Unit)? = null
) {
    val colors = LocalBoardColors.current
    val related = remember(board, highlightedValue, selectedCell) {
        relatedCells(board, highlightedValue, selectedCell)
    }

    BoxWithConstraints(
        modifier = modifier.drawWithContent {
            drawContent()
            drawCages(board, colors)
            if (board.rules.variant == SudokuVariant.DIAGONAL) {
                // Drawn as lines too, because highlighting can cover the shading.
                val color = colors.thickLine.copy(alpha = 0.3f)
                drawLine(color, Offset.Zero, Offset(size.width, size.height), 1.5.dp.toPx())
                drawLine(color, Offset(size.width, 0f), Offset(0f, size.height), 1.5.dp.toPx())
            }
            drawGrid(colors)
        }
    ) {
        // Sized from the board, not the phone's font setting, so numbers and notes always fit their cell.
        val cellSize = maxWidth / 9
        val density = LocalDensity.current
        val valueSize = with(density) { (cellSize * 0.58f).toSp() }
        val noteSize = with(density) { (cellSize * 0.28f).toSp() }

        Column(Modifier.fillMaxSize()) {
            for (r in 0 until 9) {
                Row(Modifier.weight(1f)) {
                    for (c in 0 until 9) {
                        val index = r * 9 + c
                        val cell = board.grid[r][c]
                        val isHinted = hint?.cell == index
                        val isError = errorCell == index
                        val isSame = highlightSame && highlightedValue != null && cell.value == highlightedValue
                        val background = when {
                            isError -> colors.error
                            isHinted || index in targetCells -> colors.hint
                            index == selectedCell -> colors.selected
                            index in patternCells -> colors.hintPattern
                            isSame -> colors.sameNumber
                            related[index] -> colors.related
                            board.rules.variant == SudokuVariant.DIAGONAL && (r == c || r + c == 8) -> colors.diagonal
                            else -> Color.Transparent
                        }
                        val textColor = when {
                            isError -> colors.onError
                            isHinted -> colors.onHint
                            cell.isGiven || index == selectedCell -> MaterialTheme.colorScheme.onSurface
                            else -> MaterialTheme.colorScheme.primary
                        }
                        val text = when {
                            isError -> "X"
                            isHinted -> board.rules.variant.symbol(hint.digit)
                            else -> cell.value?.let { board.rules.variant.symbol(it) }
                        }
                        val cage = board.rules.cageOf[index]
                        CellView(
                            cell = cell,
                            variant = board.rules.variant,
                            text = text,
                            isBold = cell.isGiven || isHinted || isError,
                            isSelected = index == selectedCell,
                            background = background,
                            textColor = textColor,
                            cageSum = if (cage >= 0) board.rules.cages[cage].takeIf { it.cells.first() == index }?.sum else null,
                            highlightedNote = highlightedValue.takeIf { highlightSame },
                            valueSize = valueSize,
                            noteSize = noteSize,
                            onClick = onCellClick,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

/** Cells that see the highlighted number, or the selected cell if no number is highlighted. */
private fun relatedCells(board: SudokuBoard, highlightedValue: Int?, selectedCell: Int?): BooleanArray {
    val related = BooleanArray(81)
    val sources = when {
        highlightedValue != null -> (0 until 81).filter { board.cell(it).value == highlightedValue }
        else -> listOfNotNull(selectedCell)
    }
    for (source in sources) {
        related[source] = true
        for (peer in board.rules.peers[source]) related[peer] = true
    }
    return related
}

@Composable
private fun CellView(
    cell: SudokuCell,
    variant: SudokuVariant,
    text: String?,
    isBold: Boolean,
    isSelected: Boolean,
    background: Color,
    textColor: Color,
    cageSum: Int?,
    highlightedNote: Int?,
    valueSize: TextUnit,
    noteSize: TextUnit,
    onClick: ((Int) -> Unit)?,
    modifier: Modifier = Modifier
) {
    val notes = digitsIn(cell.notes)
    val description = buildString {
        append("Row ${cell.row + 1}, column ${cell.col + 1}, ")
        append(
            when {
                text == "X" -> "wrong number"
                text != null -> text
                notes.isNotEmpty() -> "notes " + notes.joinToString(" ") { variant.symbol(it) }
                else -> "empty"
            }
        )
        if (cageSum != null) append(", cage total $cageSum")
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(background)
            .then(if (onClick != null) Modifier.clickable { onClick(cell.index) } else Modifier)
            .clearAndSetSemantics {
                contentDescription = description
                selected = isSelected
                if (onClick != null) {
                    onClick {
                        onClick(cell.index)
                        true
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        if (text != null) {
            CellText(text, valueSize, textColor, if (isBold) FontWeight.Bold else FontWeight.Normal)
        } else if (cell.notes != 0) {
            // Leave room for the total in the corner of a cage.
            Column(Modifier.fillMaxSize().padding(top = if (variant == SudokuVariant.KILLER) 6.dp else 1.dp, start = 1.dp, end = 1.dp, bottom = 1.dp)) {
                for (row in 0 until 3) {
                    Row(Modifier.weight(1f)) {
                        for (number in row * 3 + 1..row * 3 + 3) {
                            Box(Modifier.weight(1f).fillMaxSize(), contentAlignment = Alignment.Center) {
                                if (number in notes) {
                                    val isHighlighted = number == highlightedNote
                                    CellText(
                                        variant.symbol(number),
                                        noteSize,
                                        if (isHighlighted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        if (isHighlighted) FontWeight.Bold else FontWeight.Normal
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        if (cageSum != null) {
            Box(Modifier.align(Alignment.TopStart).padding(start = 3.dp, top = 2.dp)) {
                CellText(cageSum.toString(), noteSize * 0.95f, MaterialTheme.colorScheme.onSurface, FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun CellText(text: String, size: TextUnit, color: Color, weight: FontWeight) = Text(
    text = text,
    style = TextStyle(fontSize = size, lineHeight = size, fontWeight = weight, textAlign = TextAlign.Center),
    color = color,
    maxLines = 1,
    softWrap = false
)

private fun DrawScope.drawGrid(colors: BoardColors) {
    // Thin lines first, so that the thick ones stay unbroken.
    for (thick in listOf(false, true)) {
        for (i in 0..9) {
            if ((i % 3 == 0) != thick) continue
            val color = if (thick) colors.thickLine else colors.thinLine
            val width = if (thick) 2.dp.toPx() else 0.75.dp.toPx()
            val x = (size.width * i / 9).coerceIn(width / 2, size.width - width / 2)
            val y = (size.height * i / 9).coerceIn(width / 2, size.height - width / 2)
            drawLine(color, Offset(x, 0f), Offset(x, size.height), width)
            drawLine(color, Offset(0f, y), Offset(size.width, y), width)
        }
    }
}

private fun DrawScope.drawCages(board: SudokuBoard, colors: BoardColors) {
    val cageOf = board.rules.cageOf
    if (board.rules.cages.isEmpty()) return
    val cellSize = size.width / 9
    val inset = 2.5.dp.toPx()
    val dash = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 2.dp.toPx()))

    fun sameCage(row: Int, col: Int, cage: Int) = row in 0..8 && col in 0..8 && cageOf[row * 9 + col] == cage
    fun line(x1: Float, y1: Float, x2: Float, y2: Float) =
        drawLine(colors.cageLine, Offset(x1, y1), Offset(x2, y2), 1.dp.toPx(), pathEffect = dash)

    for (r in 0 until 9) {
        for (c in 0 until 9) {
            val cage = cageOf[r * 9 + c]
            if (cage < 0) continue
            // Sides run to the cell edge where the cage continues, and stop short at its corners.
            val left = c * cellSize + if (sameCage(r, c - 1, cage)) 0f else inset
            val right = (c + 1) * cellSize - if (sameCage(r, c + 1, cage)) 0f else inset
            val top = r * cellSize + if (sameCage(r - 1, c, cage)) 0f else inset
            val bottom = (r + 1) * cellSize - if (sameCage(r + 1, c, cage)) 0f else inset
            if (!sameCage(r - 1, c, cage)) line(left, top, right, top)
            if (!sameCage(r + 1, c, cage)) line(left, bottom, right, bottom)
            if (!sameCage(r, c - 1, cage)) line(left, top, left, bottom)
            if (!sameCage(r, c + 1, cage)) line(right, top, right, bottom)
        }
    }
}
