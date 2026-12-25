package com.example.data.local

import com.example.data.model.FeelingItem
import com.example.data.model.MoodSmiley

enum class TemperatureBand(val label: String) {
    QUIET("Quiet"),
    MODERATE("Moderate"),
    INTENSE("Intense");

    companion object {
        fun fromTemperature(temp: Int): TemperatureBand = when (temp.coerceIn(1, 10)) {
            in 1..3 -> QUIET
            in 4..6 -> MODERATE
            else -> INTENSE
        }
    }
}

data class EmotionSuggestionSet(
    val contextLabel: String,
    val matchedFeelings: List<FeelingItem>,
    val mixedFeelings: List<FeelingItem>
)

/**
 * Maps the 2D emotional circumplex (5 Mood Smileys x 3 Emotional Temperature Bands)
 * directly to real entries in the bundled 850-feeling lexicon, plus contrasting mixed
 * emotions so users can capture nuanced, layered feelings in one tap.
 */
object AffectSuggestionMapper {

    // 5 Mood Levels x 3 Intensity Bands = 15 curated candidate pools drawn verbatim from feelings_catalog.json
    private val matrix: Map<Pair<Int, TemperatureBand>, List<String>> = mapOf(
        // --- 1: LOW ---
        (1 to TemperatureBand.QUIET) to listOf(
            "Numb", "Empty", "Drained", "Detached", "Exhausted", "Defeated",
            "Melancholy", "Hopeless or hopelessness", "Lonely or Loneliness",
            "Apathy or Apathetic", "Weary or Weariness", "Heavy-hearted",
            "Sad or Sadness", "Helpless or Helplessness", "Burned out"
        ),
        (1 to TemperatureBand.MODERATE) to listOf(
            "Sad or Sadness", "Lonely or Loneliness", "Heavy-hearted", "Discouraged",
            "Defeated", "Ashamed", "Guilty or Guilt", "Helpless or Helplessness",
            "Vulnerable or Vulnerability", "Melancholy", "Drained", "Trapped",
            "Grief or Grief-stricken", "Despair or Despondent", "Heavy"
        ),
        (1 to TemperatureBand.INTENSE) to listOf(
            "Overwhelm or Overwhelmed", "Despair or Despondent", "Anguish",
            "Panicked, Panicky or Panic", "Grief or Grief-stricken", "Devastated",
            "Heartbroken", "Fury or Furious", "Trapped", "Distress or Distressed",
            "Hopeless or hopelessness", "Helpless or Helplessness", "Ashamed",
            "Angry or Anger", "Anxiety or Anxious"
        ),

        // --- 2: HEAVY ---
        (2 to TemperatureBand.QUIET) to listOf(
            "Tired", "Weary or Weariness", "Burned out", "Gloomy", "Heavy",
            "Drained", "Bored or Boredom", "Apathy or Apathetic", "Discouraged",
            "Melancholy", "Lonely or Loneliness", "Exhausted", "Detached",
            "Disengaged", "Heavy-hearted"
        ),
        (2 to TemperatureBand.MODERATE) to listOf(
            "Worried or Worry", "Uneasy", "Frustrated or Frustration", "Tired",
            "Stress or Stressed or Stressed Out", "Vulnerable or Vulnerability",
            "Restless", "Discouraged", "Irritated, Irritation or Irritable",
            "Uncertain", "Tense or Tension", "Heavy", "Guilty or Guilt",
            "Discontent or Discontented", "Sad or Sadness"
        ),
        (2 to TemperatureBand.INTENSE) to listOf(
            "Stress or Stressed or Stressed Out", "Anxiety or Anxious",
            "Overwhelm or Overwhelmed", "Frustrated or Frustration",
            "Irritated, Irritation or Irritable", "Angry or Anger",
            "Agitated or Agitation", "Tense or Tension", "Edgy",
            "Resentful or Resentment", "Restless", "Impatient or Impatience",
            "Distress or Distressed", "Worried or Worry", "Panicked, Panicky or Panic"
        ),

        // --- 3: STEADY ---
        (3 to TemperatureBand.QUIET) to listOf(
            "Calm", "Quiet", "Still", "Peaceful", "Grounded", "Serene or serenity",
            "Patient", "Pensive", "Reflective", "Balanced", "Comfortable or Comfort",
            "Safe", "Content or Contentment", "Bored or Boredom", "Tired"
        ),
        (3 to TemperatureBand.MODERATE) to listOf(
            "Grounded", "Balanced", "Reflective", "Pensive", "Content or Contentment",
            "Calm", "Curious or Curiosity", "Present", "Patient", "Ambivalent",
            "Uncertain", "Comfortable or Comfort", "Engaged", "Peaceful", "Hopeful"
        ),
        (3 to TemperatureBand.INTENSE) to listOf(
            "Alert", "Engaged", "Curious or Curiosity", "Restless", "Anticipation",
            "Energized or Energetic", "Tense or Tension", "Ambivalent", "Uncertain",
            "Edgy", "Impatient or Impatience", "Reflective", "Present",
            "Disquieted", "Vulnerable or Vulnerability"
        ),

        // --- 4: GOOD ---
        (4 to TemperatureBand.QUIET) to listOf(
            "Peaceful", "Content or Contentment", "Calm", "Grateful",
            "Relief or Relieved", "Warm or warm glow", "Safe", "Comfortable or Comfort",
            "Serene or serenity", "Tender", "Kind or Kindly", "Grounded",
            "Balanced", "Hopeful", "Pleased"
        ),
        (4 to TemperatureBand.MODERATE) to listOf(
            "Grateful", "Hopeful", "Content or Contentment", "Happy or Happiness",
            "Warm or warm glow", "Relief or Relieved", "Love, Loved or Loving",
            "Confident", "Optimistic or Optimism", "Cheerful", "Proud",
            "Curious or Curiosity", "Grounded", "Kind-hearted", "Playful"
        ),
        (4 to TemperatureBand.INTENSE) to listOf(
            "Energized or Energetic", "Inspired", "Proud", "Optimistic or Optimism",
            "Enthused, Enthusiastic or Enthusiasm", "Confident", "Playful",
            "Cheerful", "Joy or Joyful", "Anticipation", "Engaged",
            "Delight or delighted", "Happy or Happiness", "Vibrant", "Passionate"
        ),

        // --- 5: RADIANT ---
        (5 to TemperatureBand.QUIET) to listOf(
            "Serene or serenity", "Bliss or Blissful", "Fulfilled", "Peaceful",
            "Grateful", "Love, Loved or Loving", "Warm or warm glow",
            "Awe or Awed", "Wonder", "Content or Contentment", "Radiant",
            "Tender", "Safe", "Grounded", "Delight or delighted"
        ),
        (5 to TemperatureBand.MODERATE) to listOf(
            "Joy or Joyful", "Radiant", "Fulfilled", "Grateful", "Happy or Happiness",
            "Love, Loved or Loving", "Inspired", "Proud", "Delight or delighted",
            "Bliss or Blissful", "Wonder", "Optimistic or Optimism", "Cheerful",
            "Aliveness", "Vibrant"
        ),
        (5 to TemperatureBand.INTENSE) to listOf(
            "Joy or Joyful", "Exhilarated", "Ecstatic or ecstasy", "Thrilled or Thrill",
            "Invigorated", "Elated or Elation", "Euphoric or Euphoria", "Aliveness",
            "Overjoyed", "Vibrant", "Triumph or Triumphant", "Awe or Awed",
            "Enthused, Enthusiastic or Enthusiasm", "Passion or Passionate", "Radiant"
        )
    )

    // Cross-valence / mixed-emotion companions per mood so nuanced human states are always 1 tap away
    private val mixedCompanions: Map<Int, List<String>> = mapOf(
        1 to listOf("Grateful", "Hopeful", "Reflective", "Vulnerable or Vulnerability", "Relief or Relieved", "Love, Loved or Loving"),
        2 to listOf("Hopeful", "Grateful", "Reflective", "Calm", "Relief or Relieved", "Curious or Curiosity"),
        3 to listOf("Grateful", "Restless", "Tired", "Hopeful", "Melancholy", "Vulnerable or Vulnerability"),
        4 to listOf("Tired", "Reflective", "Vulnerable or Vulnerability", "Restless", "Worried or Worry", "Pensive"),
        5 to listOf("Tired", "Vulnerable or Vulnerability", "Reflective", "Overwhelm or Overwhelmed", "Pensive", "Tender")
    )

    fun suggest(
        moodLevel: Int,
        temperature: Int,
        allFeelings: List<FeelingItem>,
        shuffleOffset: Int = 0,
        matchedCount: Int = 10,
        mixedCount: Int = 3
    ): EmotionSuggestionSet {
        val level = moodLevel.coerceIn(1, 5)
        val band = TemperatureBand.fromTemperature(temperature)
        val mood = MoodSmiley.fromLevel(level)
        val contextLabel = "${mood.label} · ${band.label} (${temperature.coerceIn(1, 10)}/10)"

        val lookup = allFeelings.associateBy { it.name.lowercase() }

        fun resolveNames(candidates: List<String>): List<FeelingItem> {
            return candidates.mapNotNull { target ->
                lookup[target.lowercase()]
                    ?: allFeelings.firstOrNull {
                        it.name.equals(target, ignoreCase = true) ||
                            it.name.startsWith("$target ", ignoreCase = true)
                    }
            }.distinctBy { it.name.lowercase() }
        }

        val customFeelings = allFeelings.filter { it.isCustom }
        val primaryPool = resolveNames(matrix[level to band].orEmpty())
        val rotatedPrimary = rotateList(primaryPool, shuffleOffset * 4)
        val matched = (rotatedPrimary + customFeelings.take(2))
            .distinctBy { it.name.lowercase() }
            .take(matchedCount)
            .ifEmpty { allFeelings.take(matchedCount) }

        val matchedKeys = matched.map { it.name.lowercase() }.toSet()
        val mixedPool = resolveNames(mixedCompanions[level].orEmpty())
            .filterNot { it.name.lowercase() in matchedKeys }
        val mixed = rotateList(mixedPool, shuffleOffset * 2).take(mixedCount)

        return EmotionSuggestionSet(
            contextLabel = contextLabel,
            matchedFeelings = matched,
            mixedFeelings = mixed
        )
    }

    private fun <T> rotateList(items: List<T>, offset: Int): List<T> {
        if (items.size <= 1) return items
        val shift = ((offset % items.size) + items.size) % items.size
        if (shift == 0) return items
        return items.drop(shift) + items.take(shift)
    }
}
