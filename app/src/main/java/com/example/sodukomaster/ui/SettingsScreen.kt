package com.example.sodukomaster.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.sodukomaster.game.GameSettings
import com.example.sodukomaster.game.MistakeLimit
import com.example.sodukomaster.game.ThemeChoice

@Composable
fun SettingsScreen(
    settings: GameSettings,
    onChange: (GameSettings) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    PageLayout("Settings", onBack, modifier) {
        ChoiceSetting("Theme", null, ThemeChoice.entries, settings.theme, { it.displayName }) {
            onChange(settings.copy(theme = it))
        }
        ChoiceSetting(
            "Errors allowed",
            "By difficulty allows 3 on Easy, 1 on Normal and none on Hard or Expert.",
            MistakeLimit.entries, settings.mistakeLimit, { it.displayName }
        ) { onChange(settings.copy(mistakeLimit = it)) }

        SwitchSetting("Show timer", "Your time is still recorded when the timer is hidden.", settings.showTimer) {
            onChange(settings.copy(showTimer = it))
        }
        SwitchSetting("Tidy notes", "Remove a number from nearby notes when you place it.", settings.tidyNotes) {
            onChange(settings.copy(tidyNotes = it))
        }
        SwitchSetting("Highlight same number", "Show every copy of the selected number.", settings.highlightSame) {
            onChange(settings.copy(highlightSame = it))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun <T> ChoiceSetting(
    title: String,
    description: String?,
    options: List<T>,
    selected: T,
    label: (T) -> String,
    onSelect: (T) -> Unit
) {
    Column {
        Text(title, style = MaterialTheme.typography.titleMedium)
        if (description != null) SettingDescription(description)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            options.forEach { option ->
                FilterChip(selected = option == selected, onClick = { onSelect(option) }, label = { Text(label(option)) })
            }
        }
    }
}

@Composable
private fun SwitchSetting(title: String, description: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(value = checked, role = Role.Switch, onValueChange = onChange)
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            SettingDescription(description)
        }
        Switch(checked = checked, onCheckedChange = null)
    }
}

@Composable
private fun SettingDescription(text: String) =
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
