package com.example.sodukomaster.ui

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.sodukomaster.game.SudokuBoard
import com.example.sodukomaster.game.SudokuCell

@Composable
fun SudokuScreen(
    onMenuClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SudokuViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    if (isLandscape) {
        Row(
            modifier = modifier
                .fillMaxSize()
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left Column: Sudoku Grid scaled to available vertical height
            Box(
                modifier = Modifier
                    .weight(1.2f)
                    .fillMaxHeight(),
                contentAlignment = Alignment.Center
            ) {
                SudokuBoardView(
                    board = uiState.board,
                    selectedCell = uiState.selectedCell,
                    highlightedValue = uiState.highlightedValue,
                    hintedCell = uiState.hintedCell,
                    errorCell = uiState.errorCell,
                    onCellClick = { row, col -> viewModel.selectCell(row, col) },
                    modifier = Modifier
                        .fillMaxHeight()
                        .aspectRatio(1f)
                )
            }

            // Right Column: Header & NumberPad
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(onClick = onMenuClick) {
                        Text("Menu")
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = uiState.difficulty.displayName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        val maxErrText = if (uiState.difficulty.maxErrors == 0) "0" else uiState.difficulty.maxErrors.toString()
                        Text(
                            text = "Errors: ${uiState.errorCount} / $maxErrText",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (uiState.errorCount > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Text(
                        text = formatTime(uiState.elapsedSeconds),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                NumberPad(
                    board = uiState.board,
                    hintsAvailable = uiState.hintsAvailable,
                    hintsEnabled = uiState.difficulty.hintsEnabled,
                    onNumberClick = { viewModel.inputNumber(it) },
                    onClearClick = { viewModel.clearCell() },
                    onHintClick = { viewModel.useHint() }
                )
            }
        }
    } else {
        // Portrait Layout
        Column(
            modifier = modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(onClick = onMenuClick) {
                    Text("Menu")
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = uiState.difficulty.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    val maxErrText = if (uiState.difficulty.maxErrors == 0) "0" else uiState.difficulty.maxErrors.toString()
                    Text(
                        text = "Errors: ${uiState.errorCount} / $maxErrText",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (uiState.errorCount > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                    )
                }

                Text(
                    text = formatTime(uiState.elapsedSeconds),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            SudokuBoardView(
                board = uiState.board,
                selectedCell = uiState.selectedCell,
                highlightedValue = uiState.highlightedValue,
                hintedCell = uiState.hintedCell,
                errorCell = uiState.errorCell,
                onCellClick = { row, col -> viewModel.selectCell(row, col) },
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
            )

            Spacer(modifier = Modifier.height(16.dp))

            NumberPad(
                board = uiState.board,
                hintsAvailable = uiState.hintsAvailable,
                hintsEnabled = uiState.difficulty.hintsEnabled,
                onNumberClick = { viewModel.inputNumber(it) },
                onClearClick = { viewModel.clearCell() },
                onHintClick = { viewModel.useHint() }
            )
        }
    }

    // Victory Dialog
    if (uiState.isGameWon) {
        AlertDialog(
            onDismissRequest = { },
            title = { Text("Well done!") },
            text = { Text("You successfully completed the Sudoku puzzle in ${formatTime(uiState.elapsedSeconds)}!") },
            confirmButton = {
                TextButton(onClick = { viewModel.navigateToDifficultySelect() }) {
                    Text("Play Again")
                }
            },
            dismissButton = {
                TextButton(onClick = onMenuClick) {
                    Text("Main Menu")
                }
            }
        )
    }

    // Game Over Dialog
    if (uiState.isGameOver) {
        AlertDialog(
            onDismissRequest = { },
            title = { Text("Game Over") },
            text = { Text("You reached the error limit for ${uiState.difficulty.displayName} mode.") },
            confirmButton = {
                TextButton(onClick = { viewModel.startNewGame(uiState.difficulty) }) {
                    Text("Try Again")
                }
            },
            dismissButton = {
                TextButton(onClick = onMenuClick) {
                    Text("Main Menu")
                }
            }
        )
    }
}

private fun formatTime(seconds: Long): String {
    val m = seconds / 60
    val s = seconds % 60
    return String.format("%02d:%02d", m, s)
}

@Composable
fun SudokuBoardView(
    board: SudokuBoard,
    selectedCell: SudokuCell?,
    highlightedValue: Int?,
    hintedCell: SudokuCell?,
    errorCell: SudokuCell?,
    onCellClick: (Int, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .border(2.dp, Color.Black)
    ) {
        for (i in 0 until 3) {
            Row(modifier = Modifier.weight(1f)) {
                for (j in 0 until 3) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .border(1.dp, Color.Black)
                    ) {
                        SudokuSubGridView(
                            board = board,
                            startRow = i * 3,
                            startCol = j * 3,
                            selectedCell = selectedCell,
                            highlightedValue = highlightedValue,
                            hintedCell = hintedCell,
                            errorCell = errorCell,
                            onCellClick = onCellClick
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SudokuSubGridView(
    board: SudokuBoard,
    startRow: Int,
    startCol: Int,
    selectedCell: SudokuCell?,
    highlightedValue: Int?,
    hintedCell: SudokuCell?,
    errorCell: SudokuCell?,
    onCellClick: (Int, Int) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        for (i in 0 until 3) {
            val r = startRow + i
            Row(modifier = Modifier.weight(1f)) {
                for (j in 0 until 3) {
                    val c = startCol + j
                    val cell = board.grid[r][c]

                    val isSelected = selectedCell != null && selectedCell.row == r && selectedCell.col == c
                    val isHinted = hintedCell != null && hintedCell.row == r && hintedCell.col == c
                    val isError = errorCell != null && errorCell.row == r && errorCell.col == c

                    val isRelated = if (highlightedValue != null) {
                        var sharesGroup = false
                        for (br in 0 until 9) {
                            for (bc in 0 until 9) {
                                val boardCell = board.grid[br][bc]
                                if (boardCell.value == highlightedValue) {
                                    if (boardCell.row == r || boardCell.col == c ||
                                        (boardCell.row / 3 == r / 3 && boardCell.col / 3 == c / 3)) {
                                        sharesGroup = true
                                        break
                                    }
                                }
                            }
                            if (sharesGroup) break
                        }
                        sharesGroup
                    } else {
                        selectedCell != null &&
                                (selectedCell.row == r || selectedCell.col == c ||
                                 (selectedCell.row / 3 == r / 3 && selectedCell.col / 3 == c / 3))
                    }

                    val backgroundColor = when {
                        isError -> Color(0xFFFFCDD2) // Light Red for error
                        isHinted -> Color(0xFFC8E6C9)
                        isSelected -> MaterialTheme.colorScheme.primaryContainer
                        isRelated -> MaterialTheme.colorScheme.surfaceVariant
                        else -> Color.Transparent
                    }

                    val textColor = when {
                        isError -> Color.Red
                        isHinted -> Color(0xFF2E7D32)
                        cell.isGiven -> MaterialTheme.colorScheme.onSurface
                        else -> MaterialTheme.colorScheme.primary
                    }

                    val displayValue = when {
                        isError -> "X"
                        isHinted -> hintedCell?.value?.toString()
                        else -> cell.value?.toString()
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                            .border(0.5.dp, Color.LightGray)
                            .background(backgroundColor)
                            .clickable { onCellClick(r, c) },
                        contentAlignment = Alignment.Center
                    ) {
                        if (displayValue != null) {
                            Text(
                                text = displayValue,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = if (cell.isGiven || isHinted || isError) FontWeight.Bold else FontWeight.Normal,
                                color = textColor,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun NumberPad(
    board: SudokuBoard,
    hintsAvailable: Int,
    hintsEnabled: Boolean,
    onNumberClick: (Int) -> Unit,
    onClearClick: () -> Unit,
    onHintClick: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            for (i in 1..5) {
                val isNumDisabled = board.getNumberCount(i) >= 9
                Button(
                    onClick = { onNumberClick(i) },
                    enabled = !isNumDisabled,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(i.toString())
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            for (i in 6..9) {
                val isNumDisabled = board.getNumberCount(i) >= 9
                Button(
                    onClick = { onNumberClick(i) },
                    enabled = !isNumDisabled,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(i.toString())
                }
            }
            Button(
                onClick = onClearClick,
                modifier = Modifier.weight(1f)
            ) {
                Text("C")
            }
        }
        if (hintsEnabled) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center
            ) {
                Button(
                    onClick = onHintClick,
                    enabled = hintsAvailable > 0,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Hint ($hintsAvailable)")
                }
            }
        }
    }
}
