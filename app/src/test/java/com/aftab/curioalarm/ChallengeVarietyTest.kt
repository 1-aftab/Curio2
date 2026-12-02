package com.aftab.curioalarm

import com.aftab.curioalarm.challenge.ChallengeEngine
import com.aftab.curioalarm.data.Difficulty
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ChallengeVarietyTest {

    @Test
    fun phrasesAreManyAndNotAShortLoop() {
        Difficulty.entries.forEach { difficulty ->
            val phrases = List(200) { ChallengeEngine.phraseFor(difficulty, emptySet(), Random(it + difficulty.ordinal * 1000)) }
            assertTrue(phrases.toSet().size >= 100)
            phrases.forEach { phrase ->
                assertTrue(phrase, phrase.matches(Regex("[a-z]+( [a-z]+)*")))
                val words = phrase.split(" ").size
                val bounds = when (difficulty) {
                    Difficulty.EASY -> 4..9
                    Difficulty.MEDIUM -> 8..18
                    Difficulty.HARD -> 14..24
                }
                assertTrue("$difficulty $words [$phrase]", words in bounds)
            }
        }
    }

    @Test
    fun aRecentPhraseDoesNotComeStraightBack() {
        val blocked = ChallengeEngine.phraseFor(Difficulty.MEDIUM, emptySet(), Random(7))
        val next = ChallengeEngine.phraseFor(Difficulty.MEDIUM, setOf(blocked), Random(7))
        assertNotEquals(blocked, next)
    }

    @Test
    fun mathAnswersMatchTheQuestionAndTheShapeChanges() {
        Difficulty.entries.forEach { difficulty ->
            val puzzles = List(80) { ChallengeEngine.mathFor(difficulty, emptySet(), Random(it + 50)) }
            val patterns = puzzles.map { it.question.replace(Regex("\\d+"), "#") }.toSet()
            assertTrue("$difficulty only $patterns", patterns.size >= 6)
            puzzles.forEach { puzzle ->
                assertTrue(puzzle.answer in 0..9_999)
                assertEquals(puzzle.question, eval(puzzle.question), puzzle.answer)
            }
        }
    }

    @Test
    fun aRecentMathQuestionDoesNotComeStraightBack() {
        val blocked = ChallengeEngine.mathFor(Difficulty.HARD, emptySet(), Random(4))
        val next = ChallengeEngine.mathFor(Difficulty.HARD, setOf(blocked.question), Random(4))
        assertNotEquals(blocked.question, next.question)
    }

    @Test
    fun memoryUsesMoreThanOneKindAndStaysOnThePad() {
        val puzzles = List(40) { ChallengeEngine.memoryFor(Difficulty.MEDIUM, emptySet(), Random(it), attempt = 0) }
        assertTrue(puzzles.map { it.caption }.toSet().size >= 3)
        assertTrue(puzzles.map { it.alphabet.joinToString() }.toSet().size >= 6)
        puzzles.forEach { puzzle ->
            assertTrue(puzzle.sequence.isNotEmpty())
            assertTrue(puzzle.sequence.all { it in puzzle.alphabet })
            assertTrue(puzzle.showMillis > 0)
        }
        val easy = List(20) { ChallengeEngine.memoryFor(Difficulty.EASY, emptySet(), Random(it), 0) }
        assertTrue(easy.none { it.reverse })
    }

    @Test
    fun aRecentMemorySequenceDoesNotComeStraightBack() {
        val first = ChallengeEngine.memoryFor(Difficulty.HARD, emptySet(), Random(3), 0)
        val key = first.sequence.joinToString("|") + if (first.reverse) "|rev" else ""
        val second = ChallengeEngine.memoryFor(Difficulty.HARD, setOf(key), Random(3), 0)
        val secondKey = second.sequence.joinToString("|") + if (second.reverse) "|rev" else ""
        assertNotEquals(key, secondKey)
    }

    private fun eval(raw: String): Int {
        Regex("^half of (\\d+)$").matchEntire(raw)?.let { return it.groupValues[1].toInt() / 2 }
        Regex("^(\\d+) more than (\\d+)$").matchEntire(raw)?.let {
            return it.groupValues[2].toInt() + it.groupValues[1].toInt()
        }
        Regex("^(\\d+) less than (\\d+)$").matchEntire(raw)?.let {
            return it.groupValues[2].toInt() - it.groupValues[1].toInt()
        }
        Regex("^(\\d+)% of (\\d+)$").matchEntire(raw)?.let {
            return it.groupValues[2].toInt() * it.groupValues[1].toInt() / 100
        }
        return Expr(raw.replace("−", "-").replace("×", "*").replace("÷", "/")).parse()
    }

    private class Expr(private val s: String) {
        private var i = 0

        fun parse(): Int {
            val value = expr()
            skip()
            if (i != s.length) error("trailing in [$s]")
            return value
        }

        private fun expr(): Int {
            var value = term()
            while (true) {
                skip()
                if (i >= s.length || (s[i] != '+' && s[i] != '-')) break
                val op = s[i++]
                val right = term()
                value = if (op == '+') value + right else value - right
            }
            return value
        }

        private fun term(): Int {
            var value = factor()
            while (true) {
                skip()
                if (i >= s.length || (s[i] != '*' && s[i] != '/')) break
                val op = s[i++]
                val right = factor()
                value = if (op == '*') value * right else value / right
            }
            return value
        }

        private fun factor(): Int {
            skip()
            if (i < s.length && s[i] == '(') {
                i++
                val value = expr()
                skip()
                check(i < s.length && s[i] == ')') { "missing ) in [$s]" }
                i++
                return value
            }
            val start = i
            while (i < s.length && s[i].isDigit()) i++
            check(start != i) { "expected number in [$s] at $i" }
            return s.substring(start, i).toInt()
        }

        private fun skip() {
            while (i < s.length && s[i] == ' ') i++
        }
    }
}
