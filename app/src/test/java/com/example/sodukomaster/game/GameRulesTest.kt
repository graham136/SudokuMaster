package com.example.sodukomaster.game

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.TimeZone
import kotlin.random.Random

class GameRulesTest {

    private fun newBoard(variant: SudokuVariant = SudokuVariant.CLASSIC, difficulty: SudokuDifficulty = SudokuDifficulty.EASY): SudokuBoard {
        val game = SudokuGenerator.generate(difficulty, variant, Random(7))
        return SudokuBoard.fromInitialGrid(game.puzzle, game.solution, game.rules)
    }

    @Test
    fun mistakeLimitsMatchTheirText() {
        val limit = MistakeLimit.BY_DIFFICULTY
        assertFalse(limit.isGameOver(3, SudokuDifficulty.EASY))
        assertTrue(limit.isGameOver(4, SudokuDifficulty.EASY))
        assertFalse(limit.isGameOver(1, SudokuDifficulty.NORMAL))
        assertTrue(limit.isGameOver(2, SudokuDifficulty.NORMAL))
        assertTrue(limit.isGameOver(1, SudokuDifficulty.HARD))
        assertTrue(limit.isGameOver(1, SudokuDifficulty.EXPERT))
        assertFalse(MistakeLimit.FIVE.isGameOver(5, SudokuDifficulty.HARD))
        assertTrue(MistakeLimit.FIVE.isGameOver(6, SudokuDifficulty.HARD))
        assertFalse(MistakeLimit.UNLIMITED.isGameOver(1000, SudokuDifficulty.HARD))
    }

    @Test
    fun placingANumberTidiesNotesOnlyWhereItCanNoLongerGo() {
        var board = SudokuBoard.fromInitialGrid(Array(9) { IntArray(9) })
        // Row, column and box neighbours of the top left cell, then one unrelated cell.
        for (cell in listOf(0, 8, 72, 10, 40)) board = board.withNoteToggled(cell, 5).withNoteToggled(cell, 6)
        val tidied = board.withValue(0, 5, tidyNotes = true)
        assertEquals(5, tidied.cell(0).value)
        assertEquals(0, tidied.cell(0).notes)
        for (cell in listOf(8, 72, 10)) assertEquals(listOf(6), digitsIn(tidied.cell(cell).notes))
        assertEquals(listOf(5, 6), digitsIn(tidied.cell(40).notes))
        assertEquals(listOf(5, 6), digitsIn(board.withValue(0, 5, tidyNotes = false).cell(8).notes))
    }

    @Test
    fun notesToggleAndClearWithoutTouchingGivens() {
        val board = newBoard()
        val empty = (0 until 81).first { board.cell(it).value == null }
        val given = (0 until 81).first { board.cell(it).isGiven }
        val noted = board.withNoteToggled(empty, 3)
        assertEquals(listOf(3), digitsIn(noted.cell(empty).notes))
        assertEquals(0, noted.withNoteToggled(empty, 3).cell(empty).notes)
        assertEquals(0, noted.withCellCleared(empty).cell(empty).notes)
        assertTrue(board.withCellCleared(given) === board)
        assertTrue(board.withNoteToggled(given, 3) === board)
        assertTrue(board.withValue(given, 3, true) === board)
    }

    @Test
    fun hintsAlwaysGiveTheAnswerAndUseTheChosenCell() {
        for (variant in SudokuVariant.entries) {
            for (difficulty in SudokuDifficulty.entries) {
                var board = newBoard(variant, difficulty)
                val empty = (0 until 81).filter { board.cell(it).value == null }
                for (cell in empty) {
                    val hint = SudokuHint.find(board, cell)!!
                    assertEquals(cell, hint.cell)
                    assertEquals(board.solutionAt(cell), hint.digit)
                }
                // Following hints with nothing selected solves the puzzle.
                repeat(empty.size) {
                    val hint = SudokuHint.find(board, null)!!
                    assertEquals(board.solutionAt(hint.cell), hint.digit)
                    board = board.withValue(hint.cell, hint.digit, true)
                }
                assertTrue(board.isCompletedAndValid())
                assertNull(SudokuHint.find(board, null))
            }
        }
    }

    @Test
    fun everyLessonExampleShowsItsTechnique() {
        for (lesson in Lesson.all) {
            val technique = lesson.technique ?: continue
            val step = lesson.exampleStep
            assertNotNull(lesson.title, step)
            assertEquals(technique, step!!.technique)
            assertTrue(lesson.title, lesson.exampleBoard!!.isValid())
            assertTrue(lesson.title, step.cells.all { lesson.exampleBoard!!.cell(it).let { c -> c.value != null || step.isPlacement || c.notes != 0 } })
            println("${lesson.title}: ${step.text}")
        }
        val taught = Lesson.all.mapNotNull { it.technique }.toSet()
        assertEquals(Technique.entries.toSet(), taught)
    }

    @Test
    fun savedBoardsSurviveARoundTrip() {
        for (variant in SudokuVariant.entries) {
            var board = newBoard(variant)
            val (a, b) = (0 until 81).filter { board.cell(it).value == null }
            board = board.withValue(a, board.solutionAt(a), true).withNoteToggled(b, 1).withNoteToggled(b, 9)
            val loaded = GameFormat.decodeBoard(
                GameFormat.encodeGrid(board) { if (it.isGiven) it.value ?: 0 else 0 },
                GameFormat.encodeGrid(board) { if (it.isGiven) 0 else it.value ?: 0 },
                board.solution.joinToString(";") { it.joinToString(",") },
                GameFormat.encodeGrid(board) { it.notes },
                variant.name,
                GameFormat.encodeCages(board.rules.cages)
            )
            assertEquals(board.grid, loaded.grid)
            assertEquals(board.rules.cages, loaded.rules.cages)
            assertEquals(variant, loaded.rules.variant)
            assertArrayEquals(board.solution.flatten(), loaded.solution.flatten())
        }
    }

    @Test
    fun oldSavesWithoutNotesOrVariantStillLoad() {
        val zeros = List(9) { List(9) { 0 }.joinToString(",") }.joinToString(";")
        val board = GameFormat.decodeBoard(zeros, zeros, zeros, null, null, null)
        assertEquals(SudokuVariant.CLASSIC, board.rules.variant)
        assertEquals(0, board.cell(0).notes)
    }

    @Test
    fun statisticsTrackResults() {
        val stats = GameStatistics().withWin(100).withWin(60).withLoss().withWin(80)
        assertEquals(4, stats.played)
        assertEquals(75, stats.winPercent)
        assertEquals(60L, stats.bestSeconds)
        assertEquals(80L, stats.averageSeconds)
        assertEquals(stats, GameStatistics.decode(stats.encode()))
        assertEquals(GameStatistics(), GameStatistics.decode(GameStatistics().encode()))
        assertEquals(GameStatistics(), GameStatistics.decode("broken"))
    }

    @Test
    fun dailyStreaksAndTrophies() {
        val progress = DailyProgress(listOf(10L, 11L, 12L, 20L, 21L).associateWith { 90L })
        assertEquals(2, progress.currentStreak(21))
        assertEquals(2, progress.currentStreak(22))
        assertEquals(0, progress.currentStreak(23))
        assertEquals(3, progress.bestStreak)
        assertTrue(progress.hasTrophy(Trophy.STREAK_3))
        assertFalse(progress.hasTrophy(Trophy.STREAK_7))
        assertEquals(progress.completed, DailyProgress.decode(progress.encode()).completed)
        assertEquals(0, DailyProgress.decode(null).currentStreak(5))
    }

    @Test
    fun dailyDatesFollowTheLocalDay() {
        // 2026-12-22 23:30 UTC, which is already Wednesday the 23rd in Johannesburg.
        val now = 1_797_982_200_000L
        val utc = DailyChallenge.today(now, TimeZone.getTimeZone("UTC"))
        assertEquals(utc + 1, DailyChallenge.today(now, TimeZone.getTimeZone("Africa/Johannesburg")))
        assertEquals(1, DailyChallenge.weekday(utc))
        val month = DailyChallenge.monthOf(utc)
        assertEquals(31, month.count())
        assertEquals(21L, utc - month.first)
    }
}
