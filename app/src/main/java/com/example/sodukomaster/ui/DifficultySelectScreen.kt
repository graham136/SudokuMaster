package com.example.sodukomaster.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.sodukomaster.game.MistakeLimit
import com.example.sodukomaster.game.SudokuDifficulty
import com.example.sodukomaster.game.SudokuVariant

@Composable
fun DifficultySelectScreen(
    variant: SudokuVariant,
    mistakeLimit: MistakeLimit,
    onSelectVariant: (SudokuVariant) -> Unit,
    onSelectDifficulty: (SudokuDifficulty) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    PageLayout("New Game", onBack, modifier) {
        VariantChips(variant, onSelectVariant)
        Text(
            text = variant.description,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )

        SudokuDifficulty.entries.forEach { difficulty ->
            Button(onClick = { onSelectDifficulty(difficulty) }, modifier = Modifier.fillMaxWidth()) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(vertical = 8.dp)
                ) {
                    Text(difficulty.displayName, style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = describeDifficulty(difficulty, mistakeLimit),
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f)
                    )
                }
            }
        }
    }
}

fun describeDifficulty(difficulty: SudokuDifficulty, mistakeLimit: MistakeLimit): String =
    mistakeLimit.describe(difficulty) + if (difficulty.hintsEnabled) " • Hints enabled" else " • No hints"

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VariantChips(selected: SudokuVariant, onSelect: (SudokuVariant) -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        modifier = Modifier.fillMaxWidth()
    ) {
        SudokuVariant.entries.forEach { variant ->
            FilterChip(
                selected = variant == selected,
                onClick = { onSelect(variant) },
                label = { Text(variant.displayName) }
            )
        }
    }
}
