package com.aftab.curioalarm.challenge

import android.content.Context
import com.aftab.curioalarm.data.ChallengeType
import com.aftab.curioalarm.data.Difficulty
import kotlin.random.Random

sealed interface Puzzle {
    data class Math(val question: String, val answer: Int) : Puzzle
    data class Memory(
        val sequence: List<String>,
        val alphabet: List<String>,
        val showMillis: Long,
        val attempt: Int,
        val reverse: Boolean = false,
        val caption: String = "Shapes"
    ) : Puzzle
    data class Phrase(val text: String) : Puzzle
}

object ChallengeEngine {

    private const val PREFS = "curio_challenge"

    /** One enabled type = that type; several = random choice per occurrence. */
    fun pick(types: Set<ChallengeType>): ChallengeType =
        types.ifEmpty { setOf(ChallengeType.MATH) }.toList().random()

    fun generate(context: Context, type: ChallengeType, difficulty: Difficulty, attempt: Int): Puzzle {
        val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return when (type) {
            ChallengeType.MATH -> {
                val puzzle = mathFor(difficulty, readRecent(prefs, "recent_math"))
                writeRecent(prefs, "recent_math", puzzle.question, 120)
                puzzle
            }
            ChallengeType.MEMORY -> {
                val puzzle = memoryFor(difficulty, readRecent(prefs, "recent_memory"), attempt = attempt)
                writeRecent(prefs, "recent_memory", memoryKey(puzzle), 80)
                puzzle
            }
            ChallengeType.PHRASE -> {
                val text = phraseFor(difficulty, readRecent(prefs, "recent_phrases"))
                writeRecent(prefs, "recent_phrases", text, 200)
                Puzzle.Phrase(text)
            }
        }
    }

    fun phraseFor(difficulty: Difficulty, recent: Set<String> = emptySet(), random: Random = Random.Default): String =
        ChallengeVariety.phrase(difficulty, recent, random)

    fun mathFor(difficulty: Difficulty, recent: Set<String> = emptySet(), random: Random = Random.Default): Puzzle.Math =
        ChallengeVariety.math(difficulty, recent, random)

    fun memoryFor(
        difficulty: Difficulty,
        recent: Set<String> = emptySet(),
        random: Random = Random.Default,
        attempt: Int = 0
    ): Puzzle.Memory = ChallengeVariety.memory(difficulty, recent, random, attempt)

    fun normalize(s: String): String = s.trim().replace(Regex("\\s+"), " ").lowercase()

    private fun memoryKey(puzzle: Puzzle.Memory): String =
        puzzle.sequence.joinToString("|") + if (puzzle.reverse) "|rev" else ""

    private fun readRecent(prefs: android.content.SharedPreferences, key: String): Set<String> =
        prefs.getString(key, null).orEmpty().split('\u001f').filter { it.isNotEmpty() }.toSet()

    private fun writeRecent(prefs: android.content.SharedPreferences, key: String, value: String, max: Int) {
        val prev = prefs.getString(key, null).orEmpty().split('\u001f').filter { it.isNotEmpty() }
        val next = (listOf(value) + prev.filter { it != value }).take(max)
        prefs.edit().putString(key, next.joinToString("\u001f")).apply()
    }
}
