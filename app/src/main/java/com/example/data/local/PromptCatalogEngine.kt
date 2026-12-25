package com.example.data.local

import com.example.data.model.DailyEntry
import com.example.data.model.TemperatureCheck
import java.util.Locale

data class JournalPromptItem(
    val id: String,
    val categoryId: String,
    val categoryTitle: String,
    val text: String,
    val tags: Set<String> = emptySet()
)

data class JournalPromptCategoryGroup(
    val id: String,
    val title: String,
    val subtitle: String,
    val isRecommended: Boolean = false,
    val prompts: List<JournalPromptItem>
)

/**
 * 100% local, zero-AI prompt library and context-aware recommender for Prompt-Based journaling.
 * - When emotional temperature check-in data is available for the selected date (or recent days),
 *   intelligently ranks and surfaces a "Recommended for Your Check-Ins" category at the top.
 * - When no check-in data is available, surfaces all expandable categories directly so users can
 *   explore and add any prompts they want to write about.
 */
object PromptCatalogEngine {

    private data class CategoryMeta(
        val id: String,
        val title: String,
        val subtitle: String
    )

    private val categories: List<CategoryMeta> = listOf(
        CategoryMeta(
            id = "grounding",
            title = "Grounding & Calm",
            subtitle = "Decompress intense emotions and reconnect with your nervous system"
        ),
        CategoryMeta(
            id = "heavy_feelings",
            title = "Unpacking Heavy Emotions",
            subtitle = "Make space for sadness, exhaustion, overwhelm, or tangled feelings"
        ),
        CategoryMeta(
            id = "energy_boundaries",
            title = "Energy, Work & Boundaries",
            subtitle = "Sort what drained your battery and what needs a healthier limit"
        ),
        CategoryMeta(
            id = "gratitude_joy",
            title = "Gratitude, Joy & Savoring",
            subtitle = "Capture bright moments, warmth, and small wins worth remembering"
        ),
        CategoryMeta(
            id = "relationships",
            title = "Relationships & Connection",
            subtitle = "Reflect on conversations, belonging, solitude, and feeling understood"
        ),
        CategoryMeta(
            id = "self_compassion",
            title = "Self-Compassion & Growth",
            subtitle = "Reframe inner criticism and honor quiet resilience"
        ),
        CategoryMeta(
            id = "daily_clarity",
            title = "Daily Clarity & Next Steps",
            subtitle = "Check in with your mind, priorities, and intentions for tomorrow"
        )
    )

    private val catalog: List<JournalPromptItem> = listOf(
        // Grounding & Calm
        JournalPromptItem(
            id = "grd_1",
            categoryId = "grounding",
            categoryTitle = "Grounding & Calm",
            text = "Where in your body are you holding tension or intensity right now, and what would help soften it by 10%?",
            tags = setOf("high_temp", "anxious", "stress", "body", "overwhelm")
        ),
        JournalPromptItem(
            id = "grd_2",
            categoryId = "grounding",
            categoryTitle = "Grounding & Calm",
            text = "What feels urgent in your mind right now—and what can wait safely until tomorrow?",
            tags = setOf("high_temp", "work", "anxious", "overwhelm", "stress")
        ),
        JournalPromptItem(
            id = "grd_3",
            categoryId = "grounding",
            categoryTitle = "Grounding & Calm",
            text = "Describe one steady sensory detail around you right now (a sound, texture, temperature, or light).",
            tags = setOf("high_temp", "anxious", "nature", "rest")
        ),
        JournalPromptItem(
            id = "grd_4",
            categoryId = "grounding",
            categoryTitle = "Grounding & Calm",
            text = "What part of today moved faster than you wanted, and how can you slow your pace tonight?",
            tags = setOf("high_temp", "work", "commute", "stress")
        ),
        JournalPromptItem(
            id = "grd_5",
            categoryId = "grounding",
            categoryTitle = "Grounding & Calm",
            text = "If you set down every open loop for the next hour, what kind of quiet would feel most restorative?",
            tags = setOf("high_temp", "rest", "sleep", "overwhelm")
        ),

        // Unpacking Heavy Emotions
        JournalPromptItem(
            id = "hvy_1",
            categoryId = "heavy_feelings",
            categoryTitle = "Unpacking Heavy Emotions",
            text = "What is the heaviest feeling you carried today, and what triggered or amplified it?",
            tags = setOf("low_mood", "sad", "heavy", "grief", "lonely", "drained")
        ),
        JournalPromptItem(
            id = "hvy_2",
            categoryId = "heavy_feelings",
            categoryTitle = "Unpacking Heavy Emotions",
            text = "Are you holding two seemingly opposite feelings at the same time today? Name both without judging either.",
            tags = setOf("mixed", "low_mood", "steady_mood", "anxious")
        ),
        JournalPromptItem(
            id = "hvy_3",
            categoryId = "heavy_feelings",
            categoryTitle = "Unpacking Heavy Emotions",
            text = "What unmet need might be sitting underneath today's frustration, sadness, or fatigue?",
            tags = setOf("low_mood", "angry", "sad", "sleep", "rest", "drained")
        ),
        JournalPromptItem(
            id = "hvy_4",
            categoryId = "heavy_feelings",
            categoryTitle = "Unpacking Heavy Emotions",
            text = "Was there a moment today where you pushed through instead of admitting you needed a pause?",
            tags = setOf("low_mood", "sleep", "work", "health", "drained")
        ),
        JournalPromptItem(
            id = "hvy_5",
            categoryId = "heavy_feelings",
            categoryTitle = "Unpacking Heavy Emotions",
            text = "Write freely about what feels unfair, exhausting, or unresolved right now—no silver lining required.",
            tags = setOf("low_mood", "heavy", "angry", "sad", "finances")
        ),

        // Energy, Work & Boundaries
        JournalPromptItem(
            id = "eng_1",
            categoryId = "energy_boundaries",
            categoryTitle = "Energy, Work & Boundaries",
            text = "What gave you energy today, and what quietly drained your battery?",
            tags = setOf("work", "sleep", "health", "exercise", "rest", "steady_mood")
        ),
        JournalPromptItem(
            id = "eng_2",
            categoryId = "energy_boundaries",
            categoryTitle = "Energy, Work & Boundaries",
            text = "What boundary—big or small—would protect your peace and focus over the next 24 hours?",
            tags = setOf("work", "relationships", "family", "news", "overwhelm")
        ),
        JournalPromptItem(
            id = "eng_3",
            categoryId = "energy_boundaries",
            categoryTitle = "Energy, Work & Boundaries",
            text = "Where did you spend energy today trying to control something outside your influence?",
            tags = setOf("work", "finances", "news", "weather", "anxious")
        ),
        JournalPromptItem(
            id = "eng_4",
            categoryId = "energy_boundaries",
            categoryTitle = "Energy, Work & Boundaries",
            text = "How did your sleep, nutrition, or physical movement show up in your emotional weather today?",
            tags = setOf("sleep", "health", "nutrition", "exercise", "rest")
        ),
        JournalPromptItem(
            id = "eng_5",
            categoryId = "energy_boundaries",
            categoryTitle = "Energy, Work & Boundaries",
            text = "What is one obligation or expectation you can simplify or say 'not right now' to this week?",
            tags = setOf("work", "finances", "overwhelm", "low_mood")
        ),

        // Gratitude, Joy & Savoring
        JournalPromptItem(
            id = "joy_1",
            categoryId = "gratitude_joy",
            categoryTitle = "Gratitude, Joy & Savoring",
            text = "What small moment today brought genuine warmth, relief, or a smile—even briefly?",
            tags = setOf("high_mood", "grateful", "joy", "nature", "creativity")
        ),
        JournalPromptItem(
            id = "joy_2",
            categoryId = "gratitude_joy",
            categoryTitle = "Gratitude, Joy & Savoring",
            text = "Who or what made today even slightly easier, kinder, or brighter?",
            tags = setOf("high_mood", "relationships", "family", "social", "grateful")
        ),
        JournalPromptItem(
            id = "joy_3",
            categoryId = "gratitude_joy",
            categoryTitle = "Gratitude, Joy & Savoring",
            text = "Describe one bright detail from today vividly so your future self can revisit it on a tougher day.",
            tags = setOf("high_mood", "joy", "creativity", "nature")
        ),
        JournalPromptItem(
            id = "joy_4",
            categoryId = "gratitude_joy",
            categoryTitle = "Gratitude, Joy & Savoring",
            text = "What personal habit, choice, or mindset helped support your steady mood today?",
            tags = setOf("high_mood", "steady_mood", "exercise", "rest", "sleep")
        ),
        JournalPromptItem(
            id = "joy_5",
            categoryId = "gratitude_joy",
            categoryTitle = "Gratitude, Joy & Savoring",
            text = "What is something you're quietly looking forward to in the days ahead?",
            tags = setOf("high_mood", "steady_mood", "hopeful", "creativity")
        ),

        // Relationships & Connection
        JournalPromptItem(
            id = "rel_1",
            categoryId = "relationships",
            categoryTitle = "Relationships & Connection",
            text = "Which conversation or interaction today left the strongest impression on you, and why?",
            tags = setOf("relationships", "family", "social", "work")
        ),
        JournalPromptItem(
            id = "rel_2",
            categoryId = "relationships",
            categoryTitle = "Relationships & Connection",
            text = "Did you feel genuinely seen or heard today—or is there something unsaid you're still carrying?",
            tags = setOf("relationships", "family", "social", "lonely", "low_mood")
        ),
        JournalPromptItem(
            id = "rel_3",
            categoryId = "relationships",
            categoryTitle = "Relationships & Connection",
            text = "How did solitude versus time with others affect your emotional temperature today?",
            tags = setOf("solitude", "social", "relationships", "family")
        ),
        JournalPromptItem(
            id = "rel_4",
            categoryId = "relationships",
            categoryTitle = "Relationships & Connection",
            text = "Is there someone you'd like to check in on, thank, or share a more honest boundary with?",
            tags = setOf("relationships", "family", "social", "grateful")
        ),

        // Self-Compassion & Growth
        JournalPromptItem(
            id = "cmp_1",
            categoryId = "self_compassion",
            categoryTitle = "Self-Compassion & Growth",
            text = "If a close friend lived your exact day, what kind and fair thing would you say to them tonight?",
            tags = setOf("low_mood", "heavy", "guilt", "shame", "anxious", "stress")
        ),
        JournalPromptItem(
            id = "cmp_2",
            categoryId = "self_compassion",
            categoryTitle = "Self-Compassion & Growth",
            text = "What is one thing you handled with more patience, courage, or care today than you gave yourself credit for?",
            tags = setOf("low_mood", "steady_mood", "high_mood", "work")
        ),
        JournalPromptItem(
            id = "cmp_3",
            categoryId = "self_compassion",
            categoryTitle = "Self-Compassion & Growth",
            text = "What harsh expectation did you place on yourself today that you can gently loosen?",
            tags = setOf("low_mood", "anxious", "work", "overwhelm")
        ),
        JournalPromptItem(
            id = "cmp_4",
            categoryId = "self_compassion",
            categoryTitle = "Self-Compassion & Growth",
            text = "What did today teach you about what you genuinely value or need right now?",
            tags = setOf("steady_mood", "high_mood", "creativity", "solitude")
        ),

        // Daily Clarity & Next Steps
        JournalPromptItem(
            id = "clr_1",
            categoryId = "daily_clarity",
            categoryTitle = "Daily Clarity & Next Steps",
            text = "If today were a chapter in a book, what would you title it and what was its turning point?",
            tags = setOf("steady_mood", "high_mood", "low_mood", "mixed")
        ),
        JournalPromptItem(
            id = "clr_2",
            categoryId = "daily_clarity",
            categoryTitle = "Daily Clarity & Next Steps",
            text = "What thoughts keep circling back in your head right now? Put them on paper to clear mental space.",
            tags = setOf("high_temp", "anxious", "overwhelm", "steady_mood")
        ),
        JournalPromptItem(
            id = "clr_3",
            categoryId = "daily_clarity",
            categoryTitle = "Daily Clarity & Next Steps",
            text = "What is one realistic, gentle thing you can do tomorrow to care for your future self?",
            tags = setOf("steady_mood", "low_mood", "rest", "sleep", "health")
        ),
        JournalPromptItem(
            id = "clr_4",
            categoryId = "daily_clarity",
            categoryTitle = "Daily Clarity & Next Steps",
            text = "What mattered most today—and what noise can you leave behind before sleep?",
            tags = setOf("news", "work", "steady_mood", "rest")
        )
    )

    /**
     * Builds categorized prompt groups.
     * - If temperature checks (or an end-of-day entry) exist for the target date or recent check-ins,
     *   prepends a smart "Recommended for Your Check-Ins" category ranked by mood, temperature intensity,
     *   feelings, and contributing factors.
     * - Otherwise returns the clean expandable standard categories directly.
     */
    fun buildGroupedPrompts(
        dayChecks: List<TemperatureCheck>,
        dayEntry: DailyEntry?,
        recentChecksFallback: List<TemperatureCheck> = emptyList()
    ): List<JournalPromptCategoryGroup> {
        val activeChecks = dayChecks.ifEmpty { recentChecksFallback.take(5) }
        val hasCheckInData = activeChecks.isNotEmpty() || dayEntry != null

        val standardGroups = categories.map { meta ->
            JournalPromptCategoryGroup(
                id = meta.id,
                title = meta.title,
                subtitle = meta.subtitle,
                isRecommended = false,
                prompts = catalog.filter { it.categoryId == meta.id }
            )
        }

        if (!hasCheckInData) {
            return standardGroups
        }

        val activeTags = mutableSetOf<String>()
        val avgMood = when {
            activeChecks.isNotEmpty() -> activeChecks.map { it.moodLevel }.average()
            dayEntry != null -> dayEntry.overallMoodLevel.toDouble()
            else -> 3.0
        }
        val maxTemp = activeChecks.maxOfOrNull { it.temperature } ?: 5

        when {
            avgMood <= 2.4 -> activeTags.add("low_mood")
            avgMood >= 3.8 -> activeTags.add("high_mood")
            else -> activeTags.add("steady_mood")
        }
        if (maxTemp >= 7) activeTags.add("high_temp")
        if (activeChecks.size >= 2) {
            val minM = activeChecks.minOf { it.moodLevel }
            val maxM = activeChecks.maxOf { it.moodLevel }
            if (maxM - minM >= 2) activeTags.add("mixed")
        }

        val allFeelingsLower = (activeChecks.flatMap { it.feelings } + dayEntry?.overallFeelings.orEmpty())
            .map { it.lowercase(Locale.getDefault()) }
        if (allFeelingsLower.size >= 2) activeTags.add("mixed")

        allFeelingsLower.forEach { f ->
            when {
                listOf("anx", "worr", "nerv", "panic", "tense", "restless", "dread", "uneasy").any { f.contains(it) } -> {
                    activeTags.add("anxious")
                    activeTags.add("overwhelm")
                }
                listOf("stress", "overwhelm", "pressur", "burnout", "frazzl").any { f.contains(it) } -> {
                    activeTags.add("stress")
                    activeTags.add("overwhelm")
                }
                listOf("sad", "grief", "heartbreak", "blue", "melanchol", "down", "hopeless", "empty").any { f.contains(it) } -> {
                    activeTags.add("sad")
                    activeTags.add("heavy")
                }
                listOf("tired", "exhaust", "drain", "fatigu", "weary", "numb").any { f.contains(it) } -> {
                    activeTags.add("drained")
                    activeTags.add("sleep")
                }
                listOf("ang", "frustrat", "irritat", "resent", "annoy").any { f.contains(it) } -> {
                    activeTags.add("angry")
                }
                listOf("lone", "isolat", "disconnect").any { f.contains(it) } -> {
                    activeTags.add("lonely")
                    activeTags.add("relationships")
                }
                listOf("grate", "thank", "appreciat", "blessed").any { f.contains(it) } -> {
                    activeTags.add("grateful")
                }
                listOf("joy", "happy", "bright", "delight", "excited", "proud", "calm", "peace", "content").any { f.contains(it) } -> {
                    activeTags.add("joy")
                    activeTags.add("hopeful")
                }
                listOf("guilt", "shame", "regret", "inadequa").any { f.contains(it) } -> {
                    activeTags.add("guilt")
                    activeTags.add("shame")
                }
            }
        }

        val allFactorsLower = (activeChecks.flatMap { it.factors } + dayEntry?.factors.orEmpty())
            .map { it.lowercase(Locale.getDefault()) }

        allFactorsLower.forEach { factor ->
            when {
                factor.contains("work") -> activeTags.add("work")
                factor.contains("sleep") -> activeTags.add("sleep")
                factor.contains("health") -> activeTags.add("health")
                factor.contains("relationship") -> activeTags.add("relationships")
                factor.contains("family") -> activeTags.add("family")
                factor.contains("social") -> activeTags.add("social")
                factor.contains("finance") -> activeTags.add("finances")
                factor.contains("exercise") -> activeTags.add("exercise")
                factor.contains("rest") -> activeTags.add("rest")
                factor.contains("creativ") -> activeTags.add("creativity")
                factor.contains("news") || factor.contains("media") -> activeTags.add("news")
                factor.contains("nutrition") -> activeTags.add("nutrition")
                factor.contains("commute") -> activeTags.add("commute")
                factor.contains("nature") -> activeTags.add("nature")
                factor.contains("solitude") -> activeTags.add("solitude")
                factor.contains("weather") -> activeTags.add("weather")
            }
        }

        // Score every prompt by matching tags and pick top 6 diverse prompts
        val ranked = catalog
            .map { item -> item to item.tags.count { it in activeTags } }
            .filter { it.second > 0 }
            .sortedWith(compareByDescending<Pair<JournalPromptItem, Int>> { it.second }.thenBy { it.first.id })
            .map { it.first }

        val recommendedPrompts = buildList {
            val perCategoryCount = mutableMapOf<String, Int>()
            for (item in ranked) {
                val count = perCategoryCount[item.categoryId] ?: 0
                if (count < 2) {
                    add(item)
                    perCategoryCount[item.categoryId] = count + 1
                }
                if (size >= 6) break
            }
        }

        if (recommendedPrompts.isEmpty()) {
            return standardGroups
        }

        val contextHints = buildList {
            if (dayChecks.isNotEmpty()) {
                add("${dayChecks.size} temperature check${if (dayChecks.size == 1) "" else "s"} on this day")
            } else if (dayEntry != null) {
                add("end-of-day mood")
            } else {
                add("recent check-ins")
            }
            val topFeeling = (activeChecks.flatMap { it.feelings } + dayEntry?.overallFeelings.orEmpty()).firstOrNull()
            if (!topFeeling.isNullOrBlank()) add(topFeeling)
            val topFactor = (activeChecks.flatMap { it.factors } + dayEntry?.factors.orEmpty()).firstOrNull()
            if (!topFactor.isNullOrBlank()) add(topFactor)
        }

        val recommendedGroup = JournalPromptCategoryGroup(
            id = "recommended",
            title = "Recommended for Your Check-Ins",
            subtitle = "Tailored from ${contextHints.joinToString(" · ")}",
            isRecommended = true,
            prompts = recommendedPrompts
        )

        // Order standard categories so most relevant categories sit higher
        val categoryRelevance = categories.associate { meta ->
            val score = catalog.filter { it.categoryId == meta.id }
                .sumOf { item -> item.tags.count { it in activeTags } }
            meta.id to score
        }
        val orderedStandard = standardGroups.sortedByDescending { categoryRelevance[it.id] ?: 0 }

        return listOf(recommendedGroup) + orderedStandard
    }
}
