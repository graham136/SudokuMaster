package com.example.sodukomaster.game

import android.content.Context
import androidx.core.content.edit
import java.util.Calendar
import java.util.TimeZone
import kotlin.random.Random

enum class Trophy(val displayName: String, val daysNeeded: Int, val needsStreak: Boolean) {
    FIRST("First daily", 1, false),
    STREAK_3("3-day streak", 3, true),
    STREAK_7("7-day streak", 7, true),
    TOTAL_10("10 dailies", 10, false),
    STREAK_30("30-day streak", 30, true),
    TOTAL_50("50 dailies", 50, false),
    TOTAL_100("100 dailies", 100, false)
}

/** Completed daily challenges: day number (days since 1970) to seconds taken. */
class DailyProgress(val completed: Map<Long, Long> = emptyMap()) {

    /** Still counts yesterday's streak until today is over. */
    fun currentStreak(today: Long): Int {
        var day = if (today in completed) today else today - 1
        var streak = 0
        while (day in completed) {
            streak++
            day--
        }
        return streak
    }

    val bestStreak: Int
        get() {
            var best = 0
            var run = 0
            var previous = Long.MIN_VALUE
            for (day in completed.keys.sorted()) {
                run = if (day - 1 == previous) run + 1 else 1
                best = maxOf(best, run)
                previous = day
            }
            return best
        }

    fun hasTrophy(trophy: Trophy): Boolean =
        (if (trophy.needsStreak) bestStreak else completed.size) >= trophy.daysNeeded

    fun withCompleted(day: Long, seconds: Long) = DailyProgress(completed + (day to seconds))

    fun encode(): String = completed.entries.joinToString(",") { "${it.key}:${it.value}" }

    companion object {
        fun decode(text: String?): DailyProgress = DailyProgress(
            text.orEmpty().split(",").mapNotNull { entry ->
                val parts = entry.split(":").mapNotNull { it.toLongOrNull() }
                if (parts.size == 2) parts[0] to parts[1] else null
            }.toMap()
        )
    }
}

object DailyChallenge {
    private const val MILLIS_PER_DAY = 86_400_000L

    /** The local date as days since 1970. */
    fun today(now: Long = System.currentTimeMillis(), zone: TimeZone = TimeZone.getDefault()): Long =
        (now + zone.getOffset(now)).floorDiv(MILLIS_PER_DAY)

    /** 0 is Monday. */
    fun weekday(day: Long): Int = (day + 3).mod(7)

    /** Gets harder through the week. */
    fun difficulty(day: Long): SudokuDifficulty = when (weekday(day)) {
        0, 1 -> SudokuDifficulty.EASY
        2, 3 -> SudokuDifficulty.NORMAL
        4, 5 -> SudokuDifficulty.HARD
        else -> SudokuDifficulty.EXPERT
    }

    /** Everyone with the same app version gets the same puzzle on the same day. */
    fun generate(day: Long): GeneratedGame =
        SudokuGenerator.generate(difficulty(day), SudokuVariant.CLASSIC, Random(day))

    /** A calendar set to [day]. It uses UTC so that no time zone can shift the date. */
    fun calendar(day: Long): Calendar = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        timeInMillis = day * MILLIS_PER_DAY
    }

    /** The days of the month containing [day]. */
    fun monthOf(day: Long): LongRange {
        val calendar = calendar(day)
        val first = day - calendar.get(Calendar.DAY_OF_MONTH) + 1
        return first until first + calendar.getActualMaximum(Calendar.DAY_OF_MONTH)
    }
}

class DailyRepository(context: Context) {
    private val prefs = context.getSharedPreferences("sudoku_daily", Context.MODE_PRIVATE)

    fun load(): DailyProgress = DailyProgress.decode(prefs.getString("completed", null))

    fun save(progress: DailyProgress) = prefs.edit { putString("completed", progress.encode()) }
}
