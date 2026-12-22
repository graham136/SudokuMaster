package com.example.sodukomaster.game

import android.content.Context
import androidx.core.content.edit

/** Results for one variant at one difficulty. Daily challenges are tracked separately. */
data class GameStatistics(
    val won: Int = 0,
    val lost: Int = 0,
    val bestSeconds: Long? = null,
    val totalWonSeconds: Long = 0
) {
    val played: Int get() = won + lost
    val winPercent: Int get() = if (played == 0) 0 else won * 100 / played
    val averageSeconds: Long? get() = if (won == 0) null else totalWonSeconds / won

    fun withWin(seconds: Long) = copy(
        won = won + 1,
        bestSeconds = minOf(bestSeconds ?: seconds, seconds),
        totalWonSeconds = totalWonSeconds + seconds
    )

    fun withLoss() = copy(lost = lost + 1)

    fun encode(): String = "$won,$lost,${bestSeconds ?: -1},$totalWonSeconds"

    companion object {
        fun decode(text: String?): GameStatistics {
            val parts = text?.split(",")?.mapNotNull { it.toLongOrNull() }
            if (parts?.size != 4) return GameStatistics()
            return GameStatistics(parts[0].toInt(), parts[1].toInt(), parts[2].takeIf { it >= 0 }, parts[3])
        }
    }
}

typealias StatisticsKey = Pair<SudokuVariant, SudokuDifficulty>

class StatisticsRepository(context: Context) {
    private val prefs = context.getSharedPreferences("sudoku_statistics", Context.MODE_PRIVATE)

    fun load(): Map<StatisticsKey, GameStatistics> = SudokuVariant.entries.flatMap { variant ->
        SudokuDifficulty.entries.map { variant to it }
    }.associateWith { GameStatistics.decode(prefs.getString(name(it), null)) }

    fun save(key: StatisticsKey, statistics: GameStatistics) =
        prefs.edit { putString(name(key), statistics.encode()) }

    fun reset() = prefs.edit { clear() }

    private fun name(key: StatisticsKey) = "${key.first.name}_${key.second.name}"
}
