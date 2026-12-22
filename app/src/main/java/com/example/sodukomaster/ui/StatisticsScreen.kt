package com.example.sodukomaster.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.sodukomaster.game.GameStatistics
import com.example.sodukomaster.game.StatisticsKey
import com.example.sodukomaster.game.SudokuDifficulty
import com.example.sodukomaster.game.SudokuVariant

@Composable
fun StatisticsScreen(
    statistics: Map<StatisticsKey, GameStatistics>,
    onReset: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var variant by rememberSaveable { mutableStateOf(SudokuVariant.CLASSIC) }
    var showResetDialog by rememberSaveable { mutableStateOf(false) }

    PageLayout("Statistics", onBack, modifier) {
        VariantChips(variant) { variant = it }
        SudokuDifficulty.entries.forEach { difficulty ->
            StatisticsCard(difficulty.displayName, statistics[variant to difficulty] ?: GameStatistics())
        }
        Text(
            "Unfinished games are not counted. Daily challenges have their own screen.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        TextButton(
            onClick = { showResetDialog = true },
            enabled = statistics.values.any { it.played > 0 },
            modifier = Modifier.align(Alignment.CenterHorizontally)
        ) { Text("Reset statistics") }
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text("Reset statistics?") },
            text = { Text("This clears the results for every game type. It can't be undone.") },
            confirmButton = {
                TextButton(onClick = {
                    showResetDialog = false
                    onReset()
                }) { Text("Reset") }
            },
            dismissButton = { TextButton(onClick = { showResetDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun StatisticsCard(title: String, statistics: GameStatistics) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth()) {
                val values = listOf(
                    "Won" to "${statistics.won} of ${statistics.played}",
                    "Win rate" to if (statistics.played == 0) "–" else "${statistics.winPercent}%",
                    "Best" to (statistics.bestSeconds?.let { formatTime(it) } ?: "–"),
                    "Average" to (statistics.averageSeconds?.let { formatTime(it) } ?: "–")
                )
                values.forEach { (label, value) -> StatisticValue(label, value, Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
fun StatisticValue(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
