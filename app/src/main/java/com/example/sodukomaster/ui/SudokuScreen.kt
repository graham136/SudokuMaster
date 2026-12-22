package com.example.sodukomaster.ui

import android.content.res.Configuration
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.example.sodukomaster.game.SudokuHint
import com.example.sodukomaster.game.SudokuVariant

@Composable
fun SudokuScreen(uiState: SudokuUiState, viewModel: SudokuViewModel, modifier: Modifier = Modifier) {
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE

    val board: @Composable (Modifier) -> Unit = { boardModifier ->
        BoardView(
            board = uiState.board,
            modifier = boardModifier,
            selectedCell = uiState.selectedCell,
            highlightedValue = uiState.highlightedValue,
            highlightSame = uiState.settings.highlightSame,
            errorCell = uiState.errorCell,
            hint = uiState.hint,
            onCellClick = { viewModel.selectCell(it) }
        )
    }

    if (isLandscape) {
        Row(
            modifier = modifier.fillMaxSize().padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.weight(1.2f).fillMaxHeight(), contentAlignment = Alignment.Center) {
                board(Modifier.fillMaxHeight().aspectRatio(1f))
            }
            Column(
                modifier = Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                GameHeader(uiState, viewModel::navigateToMainMenu)
                GameControls(uiState, viewModel)
            }
        }
    } else {
        Column(
            modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            GameHeader(uiState, viewModel::navigateToMainMenu)
            board(Modifier.fillMaxWidth().aspectRatio(1f))
            GameControls(uiState, viewModel)
        }
    }

    if (uiState.isGameWon) WonDialog(uiState, viewModel)
    if (uiState.isGameOver) GameOverDialog(uiState, viewModel)
}

@Composable
private fun GameHeader(uiState: SudokuUiState, onMenuClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        OutlinedButton(onClick = onMenuClick) { Text("Menu") }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            val variant = uiState.board.rules.variant
            val title = when {
                uiState.dailyDay != null -> "Daily • ${uiState.difficulty.displayName}"
                variant != SudokuVariant.CLASSIC -> "${variant.displayName} • ${uiState.difficulty.displayName}"
                else -> uiState.difficulty.displayName
            }
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            val allowed = uiState.settings.mistakeLimit.allowedErrors(uiState.difficulty)
            Text(
                text = "Errors: ${uiState.errorCount}" + if (allowed != null) " / $allowed" else "",
                style = MaterialTheme.typography.bodySmall,
                color = if (uiState.errorCount > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
            )
        }

        Text(
            text = if (uiState.settings.showTimer) formatTime(uiState.elapsedSeconds) else "",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
private fun GameControls(uiState: SudokuUiState, viewModel: SudokuViewModel) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        uiState.hint?.let { HintCard(it, viewModel::dismissHint) }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ToolButton("Undo", uiState.canUndo, viewModel::undo)
            ToolButton("Redo", uiState.canRedo, viewModel::redo)
            if (uiState.notesMode) {
                Button(
                    onClick = viewModel::toggleNotesMode,
                    contentPadding = PaddingValues(4.dp),
                    modifier = Modifier.weight(1.2f).semantics { stateDescription = "On" }
                ) { Text("Notes on", maxLines = 1) }
            } else {
                OutlinedButton(
                    onClick = viewModel::toggleNotesMode,
                    contentPadding = PaddingValues(4.dp),
                    modifier = Modifier.weight(1.2f).semantics { stateDescription = "Off" }
                ) { Text("Notes", maxLines = 1) }
            }
            if (uiState.difficulty.hintsEnabled) {
                ToolButton("Hint (${uiState.hintsAvailable})", uiState.hintsAvailable > 0 && uiState.hint == null, viewModel::useHint)
            }
        }

        for (numbers in listOf(1..5, 6..9)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (number in numbers) {
                    NumberButton(
                        symbol = uiState.board.rules.variant.symbol(number),
                        enabled = uiState.board.getNumberCount(number) < 9,
                        isLocked = uiState.lockedNumber == number,
                        isNote = uiState.notesMode,
                        onClick = { viewModel.onNumberClick(number) },
                        onLongClick = { viewModel.onNumberLongClick(number) }
                    )
                }
                if (numbers.last == 9) {
                    OutlinedButton(
                        onClick = viewModel::clearCell,
                        contentPadding = PaddingValues(4.dp),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) { Text("Erase", maxLines = 1) }
                }
            }
        }

        val locked = uiState.lockedNumber
        Text(
            text = if (locked != null) {
                "${uiState.board.rules.variant.symbol(locked)} is locked. Tap cells to fill them, or tap it again to unlock."
            } else {
                "Hold a number to lock it and fill several cells."
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun RowScope.ToolButton(text: String, enabled: Boolean, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        contentPadding = PaddingValues(4.dp),
        modifier = Modifier.weight(1f)
    ) { Text(text, maxLines = 1) }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun RowScope.NumberButton(
    symbol: String,
    enabled: Boolean,
    isLocked: Boolean,
    isNote: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        shape = CircleShape,
        color = when {
            !enabled -> scheme.onSurface.copy(alpha = 0.12f)
            isLocked -> scheme.tertiary
            isNote -> scheme.secondaryContainer
            else -> scheme.primary
        },
        contentColor = when {
            !enabled -> scheme.onSurface.copy(alpha = 0.38f)
            isLocked -> scheme.onTertiary
            isNote -> scheme.onSecondaryContainer
            else -> scheme.onPrimary
        },
        modifier = Modifier
            .weight(1f)
            .height(48.dp)
            .clip(CircleShape)
            .combinedClickable(
                enabled = enabled,
                role = Role.Button,
                onLongClickLabel = "Lock number",
                onLongClick = onLongClick,
                onClick = onClick
            )
            .semantics {
                contentDescription = "Enter $symbol"
                if (isLocked) stateDescription = "Locked"
            }
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(symbol, style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Composable
private fun HintCard(hint: SudokuHint, onDismiss: () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().padding(start = 16.dp, top = 12.dp, end = 8.dp)) {
            Text("Hint: ${hint.title}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            Text(hint.text, style = MaterialTheme.typography.bodyMedium)
            TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.End)) { Text("Got it") }
        }
    }
}

// Back leaves a finished game, but a stray tap outside the dialog does not.
private val finishedDialogProperties = DialogProperties(dismissOnClickOutside = false)

@Composable
private fun WonDialog(uiState: SudokuUiState, viewModel: SudokuViewModel) {
    AlertDialog(
        onDismissRequest = viewModel::navigateToMainMenu,
        properties = finishedDialogProperties,
        title = { Text("Well done!") },
        text = {
            val time = "You completed the puzzle in ${formatTime(uiState.elapsedSeconds)}!"
            Text(if (uiState.isNewBest) "$time\nThat's your best time yet." else time)
        },
        confirmButton = {
            if (uiState.dailyDay != null) {
                TextButton(onClick = viewModel::navigateToDaily) { Text("Daily Challenge") }
            } else {
                TextButton(onClick = viewModel::navigateToDifficultySelect) { Text("Play Again") }
            }
        },
        dismissButton = { TextButton(onClick = viewModel::navigateToMainMenu) { Text("Main Menu") } }
    )
}

@Composable
private fun GameOverDialog(uiState: SudokuUiState, viewModel: SudokuViewModel) {
    AlertDialog(
        onDismissRequest = viewModel::navigateToMainMenu,
        properties = finishedDialogProperties,
        title = { Text("Game Over") },
        text = { Text("You made more errors than this game allows.") },
        confirmButton = { TextButton(onClick = viewModel::tryAgain) { Text("Try Again") } },
        dismissButton = { TextButton(onClick = viewModel::navigateToMainMenu) { Text("Main Menu") } }
    )
}
