package com.example.sodukomaster.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.sodukomaster.game.DailyChallenge
import com.example.sodukomaster.game.DailyProgress
import com.example.sodukomaster.game.MistakeLimit
import com.example.sodukomaster.game.Trophy
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

@Composable
fun DailyScreen(
    today: Long,
    progress: DailyProgress,
    hasSavedGame: Boolean,
    mistakeLimit: MistakeLimit,
    onPlay: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    PageLayout("Daily Challenge", onBack, modifier) {
        val difficulty = DailyChallenge.difficulty(today)
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(formatDay(today, "EEEE, d MMMM"), style = MaterialTheme.typography.titleMedium)
            Text(
                "${difficulty.displayName} • ${describeDifficulty(difficulty, mistakeLimit)}",
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center
            )
        }

        val todaySeconds = progress.completed[today]
        if (todaySeconds != null) {
            Text(
                "Completed in ${formatTime(todaySeconds)}. Come back tomorrow for the next one!",
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        } else {
            Button(onClick = onPlay, modifier = Modifier.fillMaxWidth()) {
                Text(if (hasSavedGame) "Continue Today's Puzzle" else "Play Today's Puzzle")
            }
        }

        Row(Modifier.fillMaxWidth()) {
            StatisticValue("Current streak", progress.currentStreak(today).toString(), Modifier.weight(1f))
            StatisticValue("Best streak", progress.bestStreak.toString(), Modifier.weight(1f))
            StatisticValue("Completed", progress.completed.size.toString(), Modifier.weight(1f))
        }

        MonthView(today, progress)

        Text("Trophies", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Trophy.entries.forEach { trophy ->
                val isEarned = progress.hasTrophy(trophy)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(if (isEarned) "🏆" else "○")
                    Text(
                        trophy.displayName + if (isEarned) " – earned" else "",
                        color = if (isEarned) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun MonthView(today: Long, progress: DailyProgress) {
    val month = DailyChallenge.monthOf(today)
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            formatDay(today, "MMMM yyyy"),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Row(Modifier.fillMaxWidth()) {
            for (name in listOf("M", "T", "W", "T", "F", "S", "S")) {
                Text(name, textAlign = TextAlign.Center, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
            }
        }
        // Weeks start on Monday, so blanks fill the days before the 1st and after the last.
        val days = List(DailyChallenge.weekday(month.first)) { null } + month.toList()
        for (week in days.chunked(7)) {
            Row(Modifier.fillMaxWidth()) {
                for (i in 0 until 7) DayView(week.getOrNull(i), month.first, today, progress, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun DayView(day: Long?, firstOfMonth: Long, today: Long, progress: DailyProgress, modifier: Modifier) {
    if (day == null) {
        Box(modifier)
        return
    }
    val isDone = day in progress.completed
    val scheme = MaterialTheme.colorScheme
    val number = (day - firstOfMonth + 1).toString()
    Box(
        modifier = modifier
            .aspectRatio(1f)
            .padding(3.dp)
            .then(if (isDone) Modifier.background(scheme.primary, CircleShape) else Modifier)
            .then(if (day == today) Modifier.border(2.dp, scheme.tertiary, CircleShape) else Modifier)
            .clearAndSetSemantics {
                contentDescription = "Day $number" + (if (day == today) ", today" else "") + if (isDone) ", completed" else ""
            },
        contentAlignment = Alignment.Center
    ) {
        Text(
            number,
            color = when {
                isDone -> scheme.onPrimary
                day > today -> scheme.onSurface.copy(alpha = 0.38f)
                else -> scheme.onSurface
            }
        )
    }
}

private fun formatDay(day: Long, pattern: String): String =
    SimpleDateFormat(pattern, Locale.getDefault())
        .apply { timeZone = TimeZone.getTimeZone("UTC") }
        .format(DailyChallenge.calendar(day).time)
