package com.example.sodukomaster.ui

import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import com.example.sodukomaster.game.Lesson

@Composable
fun LessonsScreen(
    openLesson: Int?,
    onOpenLesson: (Int) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Keyed so that each lesson opens at the top instead of keeping the last scroll position.
    key(openLesson) {
        if (openLesson == null) {
            PageLayout("Lessons", onBack, modifier) {
                Lesson.all.forEachIndexed { index, lesson ->
                    OutlinedButton(onClick = { onOpenLesson(index) }, modifier = Modifier.fillMaxWidth()) {
                        Text(lesson.title)
                    }
                }
            }
        } else {
            LessonPage(Lesson.all[openLesson], onBack, modifier)
        }
    }
}

@Composable
private fun LessonPage(lesson: Lesson, onBack: () -> Unit, modifier: Modifier) {
    PageLayout(lesson.title, onBack, modifier) {
        Text(lesson.text, style = MaterialTheme.typography.bodyLarge)

        val step = lesson.exampleStep
        val board = lesson.exampleBoard
        if (step != null && board != null) {
            Text("Example", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            BoardView(
                board = board,
                patternCells = if (step.isPlacement) step.cells.toSet() else step.eliminations.keys,
                targetCells = if (step.isPlacement) setOf(step.placedCell) else step.cells.toSet(),
                modifier = Modifier.fillMaxWidth().aspectRatio(1f)
            )
            Text(step.text, style = MaterialTheme.typography.bodyLarge)
            if (!step.isPlacement) {
                Text(
                    "The strong green cells prove it. The faint green cells lose those notes.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
