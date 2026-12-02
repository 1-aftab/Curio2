package com.aftab.curioalarm.challenge

import com.aftab.curioalarm.data.Difficulty
import kotlin.random.Random

/**
 * Phrases, math, and memory are built, not picked from a handful of cards.
 * A fixed list of six is memorizable in a week. This space is not.
 */
internal object ChallengeVariety {

    private const val MINUS = "−"
    private const val TIMES = "×"
    private const val DIV = "÷"

    private val adjectives = listOf(
        "quiet", "bright", "cold", "warm", "silver", "narrow", "empty", "heavy",
        "gentle", "sudden", "distant", "rusty", "late", "early", "slow", "sharp",
        "soft", "loud", "dark", "pale", "wet", "dry", "red", "blue", "green",
        "small", "wide", "still", "busy", "plain", "bitter", "sweet", "rough",
        "smooth", "thin", "thick", "odd", "neat", "wild", "calm"
    )
    private val nouns = listOf(
        "window", "kettle", "street", "notebook", "jacket", "river", "station",
        "mirror", "garden", "hallway", "pocket", "ladder", "bicycle", "kitchen",
        "curtain", "sidewalk", "mailbox", "candle", "blanket", "radio", "suitcase",
        "bridge", "market", "pillow", "doorway", "clock", "cup", "table", "shoes",
        "rain", "lamp", "book", "road", "desk", "tree", "coin", "map", "boat",
        "moon", "hill", "lake", "leaf", "rock", "bell", "rope", "bowl", "sock"
    )
    private val verbs = listOf(
        "open", "close", "carry", "count", "follow", "leave", "watch", "fold",
        "rinse", "lift", "move", "check", "hold", "find", "bring", "set",
        "turn", "wipe", "stack", "cover"
    )
    private val places = listOf(
        "kitchen", "hallway", "garden", "station", "sidewalk", "doorway",
        "bridge", "market", "window", "desk", "porch", "stairs", "corner",
        "driveway", "bedroom", "counter"
    )
    private val adverbs = listOf(
        "slowly", "quietly", "early", "again", "today", "outside", "upstairs",
        "nearby", "twice", "first", "later", "alone"
    )

    private val banks = mapOf(
        "adj" to adjectives,
        "noun" to nouns,
        "verb" to verbs,
        "place" to places,
        "adverb" to adverbs
    )

    private val easyTemplates = listOf(
        "the {adj} {noun} is {adj}",
        "open the {adj} {noun}",
        "{verb} the {noun} {adverb}",
        "a {adj} {noun} by the {place}",
        "count the {noun} in the {place}",
        "{verb} the {noun} then {verb} the {noun}",
        "the {place} has a {adj} {noun}",
        "keep the {noun} {adverb}"
    )
    private val mediumTemplates = listOf(
        "before you leave the {place} {verb} the {adj} {noun}",
        "a {adj} {noun} and a {adj} {noun} sit near the {place}",
        "walk past the {noun} then {verb} the {adj} {noun} {adverb}",
        "the {place} is {adj} and the {noun} is still {adj}",
        "remember the {adj} {noun} beside the {adj} {place} today",
        "{verb} the {noun} {adverb} and then check the {adj} {place}",
        "the {adj} {noun} stays on the {place} until you {verb}",
        "count every {noun} then {verb} the {adj} {noun} {adverb}"
    )
    private val hardTemplates = listOf(
        "the {adj} {noun} stays on the {place} until you {verb} the {adj} {noun} and {verb} the {noun}",
        "if the {noun} is {adj} then {verb} the {adj} {noun} before you leave the {place} today",
        "count every {noun} in the {place} then write the {adj} {noun} beside the {adj} {noun}",
        "a {adj} morning starts when the {noun} is {adj} and the {place} is finally {adj} again",
        "{verb} the {adj} {noun} {adverb} then carry the {noun} to the {place} and {verb} the {noun}",
        "stand by the {place} and {verb} the {adj} {noun} before the {noun} gets {adj} and the {place} gets {adj}",
        "after you {verb} the {adj} {noun} in the {place} you still need to {verb} the {noun} and check the {adj} {noun}",
        "the {place} was {adj} until the {noun} moved and the {adj} {noun} needed the {noun} from the {place}"
    )

    private val easyWritten = listOf(
        "stand up and stretch now",
        "the kettle is already warm",
        "open the curtains slowly",
        "today starts with cold water",
        "find your shoes and stand",
        "the street is still quiet",
        "rinse the cup then leave",
        "a fresh page is waiting",
        "put both feet on the floor",
        "the lamp is still off",
        "name the day out loud",
        "the door needs a push"
    )
    private val mediumWritten = listOf(
        "walk to the window and name three things you can see outside",
        "the morning does not start until you are standing and looking around",
        "fill a glass with water and drink it before you touch the phone",
        "say the full date then the first thing you have to do today",
        "the room is still dark and the day will not wait for a second try",
        "count backward from twenty while you sit up and open your eyes",
        "your shoes are by the door and the street is already moving without you",
        "read this once more and type it only after every word is clear",
        "a quiet house is not a reason to roll over and close your eyes again",
        "the alarm is still here because typing a memorized line is not waking up"
    )
    private val hardWritten = listOf(
        "discipline is choosing what you want most over what you want in the next five minutes",
        "a steady morning is built by doing the small hard thing before the easy one wins",
        "somewhere a kettle is already humming while the street outside starts to fill with people",
        "curiosity keeps the mind young long after the alarm has stopped and the room is bright",
        "every sunrise hands you an unwritten page and you cannot fill it from under a blanket",
        "the best ideas arrive when you are fully awake and walking and not bargaining for one more minute",
        "if you can type this from memory without reading it then it failed and you are still half asleep",
        "stand up name the weekday and the month and only then decide that the morning has started"
    )

    private val symbolPalettes = listOf(
        listOf("▲", "●", "■", "◆", "★", "✚"),
        listOf("↑", "↓", "←", "→", "↗", "↘"),
        listOf("○", "□", "△", "▽", "☆", "✕"),
        listOf("♠", "♥", "♣", "♦", "★", "●"),
        listOf("◇", "◆", "○", "●", "□", "■")
    )
    private val memoryWords = listOf(
        "rain", "door", "lamp", "book", "road", "milk", "shoe", "desk", "tree", "bird",
        "coin", "key", "cup", "map", "boat", "fish", "moon", "star", "hill", "lake",
        "wind", "snow", "sand", "leaf", "rock", "bell", "rope", "tent", "fork", "bowl",
        "sock", "hat", "bag", "pen", "cat", "dog", "sun", "tea", "jam", "box"
    )

    fun phrase(difficulty: Difficulty, recent: Set<String>, random: Random): String =
        fresh(recent, { it }) { buildPhrase(difficulty, random) }

    fun math(difficulty: Difficulty, recent: Set<String>, random: Random): Puzzle.Math =
        fresh(recent, { it.question }) { buildMath(difficulty, random) }

    fun memory(difficulty: Difficulty, recent: Set<String>, random: Random, attempt: Int): Puzzle.Memory =
        fresh(recent, { memoryKey(it) }) { buildMemory(difficulty, random, attempt) }

    private fun buildPhrase(difficulty: Difficulty, random: Random): String {
        val written = when (difficulty) {
            Difficulty.EASY -> easyWritten
            Difficulty.MEDIUM -> mediumWritten
            Difficulty.HARD -> hardWritten
        }
        val templates = when (difficulty) {
            Difficulty.EASY -> easyTemplates
            Difficulty.MEDIUM -> mediumTemplates
            Difficulty.HARD -> hardTemplates
        }
        return if (random.nextInt(5) == 0) written.random(random) else fill(templates.random(random), random)
    }

    private fun fill(template: String, random: Random): String {
        val used = mutableSetOf<String>()
        return Regex("\\{([a-z]+)\\}").replace(template) { match ->
            val bank = banks.getValue(match.groupValues[1])
            val choices = bank.filter { it !in used }.ifEmpty { bank }
            val pick = choices.random(random)
            used += pick
            pick
        }
    }

    private fun buildMath(difficulty: Difficulty, random: Random): Puzzle.Math {
        val builders = when (difficulty) {
            Difficulty.EASY -> easyMath
            Difficulty.MEDIUM -> mediumMath
            Difficulty.HARD -> hardMath
        }
        return builders.random(random).invoke(random)
    }

    private val easyMath = listOf<(Random) -> Puzzle.Math>(
        { r -> val a = r.nextInt(12, 90); val b = r.nextInt(11, 80); Puzzle.Math("$a + $b", a + b) },
        { r -> val a = r.nextInt(40, 120); val b = r.nextInt(11, a); Puzzle.Math("$a $MINUS $b", a - b) },
        { r ->
            val a = r.nextInt(8, 40); val b = r.nextInt(8, 40); val c = r.nextInt(6, 30)
            Puzzle.Math("$a + $b + $c", a + b + c)
        },
        { r ->
            val a = r.nextInt(20, 70); val b = r.nextInt(10, 40); val c = r.nextInt(5, b)
            Puzzle.Math("$a + $b $MINUS $c", a + b - c)
        },
        { r -> val a = r.nextInt(3, 10); val b = r.nextInt(3, 10); Puzzle.Math("$a $TIMES $b", a * b) },
        { r -> val n = r.nextInt(12, 60) * 2; Puzzle.Math("half of $n", n / 2) },
        { r ->
            val extra = r.nextInt(6, 40); val base = r.nextInt(8, 70)
            Puzzle.Math("$extra more than $base", base + extra)
        },
        { r ->
            val less = r.nextInt(6, 30); val base = r.nextInt(less + 8, less + 70)
            Puzzle.Math("$less less than $base", base - less)
        }
    )

    private val mediumMath = listOf<(Random) -> Puzzle.Math>(
        { r -> val a = r.nextInt(6, 14); val b = r.nextInt(6, 16); Puzzle.Math("$a $TIMES $b", a * b) },
        { r ->
            val divisor = r.nextInt(3, 13); val quotient = r.nextInt(6, 30)
            Puzzle.Math("${divisor * quotient} $DIV $divisor", quotient)
        },
        { r ->
            val a = r.nextInt(8, 24); val b = r.nextInt(6, 18); val c = r.nextInt(2, 8)
            Puzzle.Math("($a + $b) $TIMES $c", (a + b) * c)
        },
        { r ->
            val b = r.nextInt(4, 16); val a = r.nextInt(b + 4, b + 28); val c = r.nextInt(2, 8)
            Puzzle.Math("($a $MINUS $b) $TIMES $c", (a - b) * c)
        },
        { r ->
            val a = r.nextInt(4, 12); val b = r.nextInt(4, 13); val c = r.nextInt(6, 40)
            Puzzle.Math("($a $TIMES $b) + $c", a * b + c)
        },
        { r ->
            val a = r.nextInt(6, 13); val b = r.nextInt(6, 13); val c = r.nextInt(4, a * b)
            Puzzle.Math("($a $TIMES $b) $MINUS $c", a * b - c)
        },
        { r ->
            val a = r.nextInt(3, 9); val b = r.nextInt(3, 9)
            val c = r.nextInt(3, 9); val d = r.nextInt(3, 9)
            Puzzle.Math("($a $TIMES $b) + ($c $TIMES $d)", a * b + c * d)
        },
        { r -> percent(r, 20, 80) },
        { r ->
            val a = r.nextInt(4, 12); val b = r.nextInt(3, 10); val c = r.nextInt(3, 9); val d = r.nextInt(2, 6)
            Puzzle.Math("($a + $b + $c) $TIMES $d", (a + b + c) * d)
        }
    )

    private val hardMath = listOf<(Random) -> Puzzle.Math>(
        { r ->
            val a = r.nextInt(8, 16); val b = r.nextInt(8, 16)
            val c = r.nextInt(3, 8); val d = r.nextInt(3, 8)
            Puzzle.Math("($a $TIMES $b) $MINUS ($c $TIMES $d)", a * b - c * d)
        },
        { r ->
            val a = r.nextInt(12, 36); val b = r.nextInt(8, 28); val c = r.nextInt(3, 8)
            val product = (a + b) * c
            val d = r.nextInt(8, product.coerceAtMost(90).coerceAtLeast(9))
            Puzzle.Math("(($a + $b) $TIMES $c) $MINUS $d", product - d)
        },
        { r ->
            val b = r.nextInt(6, 18); val a = r.nextInt(b + 6, b + 30)
            val c = r.nextInt(3, 10); val d = r.nextInt(3, 12)
            Puzzle.Math("($a $MINUS $b) $TIMES ($c + $d)", (a - b) * (c + d))
        },
        { r ->
            val divisor = r.nextInt(4, 12)
            val quotient = r.nextInt(8, 36)
            val left = divisor * quotient
            Puzzle.Math("$left $DIV $divisor", quotient)
        },
        { r ->
            val a = r.nextInt(5, 12); val b = r.nextInt(5, 12)
            val c = r.nextInt(3, 8); val d = r.nextInt(3, 8)
            val e = r.nextInt(4, 30)
            Puzzle.Math("(($a $TIMES $b) + ($c $TIMES $d)) $MINUS $e", a * b + c * d - e)
        },
        { r ->
            val a = r.nextInt(6, 16); val b = r.nextInt(4, 12); val c = r.nextInt(3, 10)
            val d = r.nextInt(2, 6)
            val product = (a + b + c) * d
            val e = r.nextInt(3, product.coerceAtMost(40).coerceAtLeast(4))
            Puzzle.Math("(($a + $b + $c) $TIMES $d) $MINUS $e", product - e)
        },
        { r -> percent(r, 40, 160) },
        { r ->
            val a = r.nextInt(7, 15); val b = r.nextInt(6, 14); val c = r.nextInt(11, 50)
            Puzzle.Math("($a $TIMES $b) + $c", a * b + c)
        }
    )

    private fun percent(random: Random, low: Int, high: Int): Puzzle.Math {
        val percent = listOf(10, 20, 25, 50).random(random)
        val base = when (percent) {
            10 -> random.nextInt(low.coerceAtLeast(2), high) / 10 * 10
            20 -> random.nextInt(low, high) / 5 * 5
            25 -> random.nextInt(low, high) / 4 * 4
            else -> random.nextInt(low, high) / 2 * 2
        }.coerceAtLeast(percent)
        return Puzzle.Math("$percent% of $base", base * percent / 100)
    }

    private fun buildMemory(difficulty: Difficulty, random: Random, attempt: Int): Puzzle.Memory {
        val kind = random.nextInt(4)
        val words = kind == 3
        val base = when (difficulty) {
            Difficulty.EASY -> if (words) 3 else 4
            Difficulty.MEDIUM -> if (words) 4 else 5
            Difficulty.HARD -> if (words) 5 else 7
        }
        val length = base + if (words) 0 else random.nextInt(0, 2)
        val alphabet = when (kind) {
            0 -> (0..9).map { it.toString() }.shuffled(random).take(8)
            1 -> symbolPalettes.random(random).shuffled(random)
            2 -> ('A'..'Z').map { it.toString() }.shuffled(random).take(7)
            else -> memoryWords.shuffled(random).take(6)
        }
        val sequence = List(length) { alphabet.random(random) }
        val reverse = when (difficulty) {
            Difficulty.EASY -> false
            Difficulty.MEDIUM -> random.nextInt(3) == 0
            Difficulty.HARD -> random.nextInt(2) == 0
        }
        val caption = when (kind) {
            0 -> "Numbers"
            1 -> "Shapes"
            2 -> "Letters"
            else -> "Words"
        }
        val perItem = if (words) 1400L else 1000L
        return Puzzle.Memory(
            sequence = sequence,
            alphabet = alphabet,
            showMillis = perItem * length + 1600L,
            attempt = attempt,
            reverse = reverse,
            caption = caption
        )
    }

    private fun memoryKey(puzzle: Puzzle.Memory): String =
        puzzle.sequence.joinToString("|") + if (puzzle.reverse) "|rev" else ""

    private fun <T> fresh(recent: Set<String>, key: (T) -> String, make: () -> T): T {
        var last = make()
        repeat(32) {
            if (key(last) !in recent) return last
            last = make()
        }
        return last
    }
}
