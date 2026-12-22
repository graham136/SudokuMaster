package com.example.sodukomaster.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

@Composable
fun MainMenuScreen(
    hasSavedGame: Boolean,
    onContinueGame: () -> Unit,
    onNewGame: () -> Unit,
    onDaily: () -> Unit,
    onStatistics: () -> Unit,
    onLessons: () -> Unit,
    onSettings: () -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showNewGameDialog by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        AutoResizedText(
            text = "Sudoku Master",
            style = MaterialTheme.typography.displayMedium,
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(32.dp))

        if (hasSavedGame) MenuButton("Continue Game", isMain = true, onClick = onContinueGame)
        MenuButton("New Game", isMain = true) { if (hasSavedGame) showNewGameDialog = true else onNewGame() }
        MenuButton("Daily Challenge", isMain = true, onClick = onDaily)
        MenuButton("Statistics", onClick = onStatistics)
        MenuButton("Lessons", onClick = onLessons)
        MenuButton("Settings", onClick = onSettings)
        MenuButton("Exit", onClick = onExit)
    }

    if (showNewGameDialog) {
        AlertDialog(
            onDismissRequest = { showNewGameDialog = false },
            title = { Text("Start a new game?") },
            text = { Text("Your saved game will be replaced once you choose a difficulty.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showNewGameDialog = false
                        onNewGame()
                    }
                ) {
                    Text("Start New")
                }
            },
            dismissButton = {
                TextButton(onClick = { showNewGameDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun MenuButton(text: String, isMain: Boolean = false, onClick: () -> Unit) {
    val modifier = Modifier
        .padding(vertical = 6.dp)
        .width(240.dp)
        .height(52.dp)
    if (isMain) {
        Button(onClick, modifier) { Text(text, style = MaterialTheme.typography.titleMedium) }
    } else {
        OutlinedButton(onClick, modifier) { Text(text, style = MaterialTheme.typography.titleMedium) }
    }
}
