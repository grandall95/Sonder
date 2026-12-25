package com.example.data.ai

import com.example.data.model.AiEngineSource
import com.example.data.model.DailyEntry
import com.example.data.model.JournalChatMessage
import com.example.data.model.JournalEntry
import com.example.data.model.JournalStyle
import com.example.data.model.MoodSmiley
import com.example.data.model.OfflineMemoryState
import com.example.data.model.ReflectionFocus
import com.example.data.model.TemperatureCheck
import com.example.data.model.TrendInsight
import java.util.Locale

data class LocalReplyResult(
    val text: String,
    val usedPromptId: String,
    val resolvedFocus: ReflectionFocus
)

data class LocalTrendResult(
    val insight: TrendInsight,
    val usedAdviceIds: List<String>
)

/**
 * Intelligent, non-repeating offline reflection and self-care engine.
 * Combines real Room pattern correlations, bundled 850-feeling lexicon definitions,
 * user-message theme detection, selectable Reflection Focuses, and persistent
 * anti-repetition memory so questions and self-care advice stay genuinely fresh.
 */
object OfflineReflectionEngine {

    private data class PromptTemplate(
        val id: String,
        val focus: ReflectionFocus,
        val render: (ctx: TurnContext) -> String
    )

    private data class SelfCareItem(
        val id: String,
        val category: String,
        val text: String
    )

    private data class TurnContext(
        val primaryFeeling: String?,
        val secondaryFeeling: String?,
        val primaryDefinition: String?,
        val primaryFactor: String?,
        val avgTemp: Double?,
        val moodLabel: String?,
        val turnCount: Int,
        val detectedTheme: String?,
        val patternBrief: LocalPatternSnapshot?
    )

    fun resolveEffectiveFocus(
        selected: ReflectionFocus,
        memory: OfflineMemoryState,
        turnSeed: Int
    ): ReflectionFocus {
        if (selected != ReflectionFocus.AUTO) return selected
        val recent = memory.usedFocusNames.takeLast(3).toSet()
        val fresh = ReflectionFocus.selectableAngles.filterNot { it.name in recent }
        val pool = fresh.ifEmpty { ReflectionFocus.selectableAngles }
        return pool[(turnSeed.coerceAtLeast(0)) % pool.size]
    }

    fun generateStarterPrompts(
        focus: ReflectionFocus,
        dayEntry: DailyEntry?,
        dayChecks: List<TemperatureCheck>,
        memory: OfflineMemoryState
    ): List<String> {
        val feelings = (dayEntry?.overallFeelings.orEmpty() + dayChecks.flatMap { it.feelings }).distinct()
        val factors = (dayEntry?.factors.orEmpty() + dayChecks.flatMap { it.factors }).distinct()
        val f1 = feelings.getOrNull(0)
        val f2 = feelings.getOrNull(1)
        val factor = factors.firstOrNull()
        val maxTemp = dayChecks.maxOfOrNull { it.temperature }
        val minTemp = dayChecks.minOfOrNull { it.temperature }

        val effective = resolveEffectiveFocus(focus, memory, feelings.size + factors.size)

        val candidates = buildList {
            if (f1 != null && f2 != null) {
                add("Help me explore feeling both $f1 and $f2 today.")
            } else if (f1 != null) {
                add("What might \"$f1\" be trying to tell me right now?")
            }
            if (factor != null) {
                add("How did $factor shape my mood and energy today?")
            }
            if (maxTemp != null && minTemp != null && (maxTemp - minTemp) >= 3) {
                add("My intensity shifted from $minTemp/10 to $maxTemp/10—let's unpack that shift.")
            } else if (maxTemp != null && maxTemp >= 7) {
                add("Things reached $maxTemp/10 intensity today—help me decompress.")
            }
            when (effective) {
                ReflectionFocus.UNPACK_FEELINGS -> add("Walk me through the layered emotions underneath today.")
                ReflectionFocus.FACTORS_AND_TRIGGERS -> add("What quietly lifted or drained my battery today?")
                ReflectionFocus.BODY_AND_ENERGY -> add("Guide me through a quick body & energy check-in.")
                ReflectionFocus.PERSPECTIVE -> add("Offer a gentler perspective on how today went.")
                ReflectionFocus.BOUNDARIES_NEXT_STEP -> add("Help me choose one small boundary or reset for tomorrow.")
                ReflectionFocus.AUTO -> add("Ask me a fresh, grounded question to close out the day.")
            }
            add("What is one honest moment from today worth remembering?")
        }
        return candidates.distinct().take(3)
    }

    fun generateReply(
        selectedFocus: ReflectionFocus,
        dayEntry: DailyEntry?,
        dayChecks: List<TemperatureCheck>,
        feelingsWithDefinitions: List<Pair<String, String>>,
        history: List<JournalChatMessage>,
        userPrompt: String,
        patternSnapshot: LocalPatternSnapshot?,
        memory: OfflineMemoryState
    ): LocalReplyResult {
        val lower = userPrompt.lowercase(Locale.getDefault())
        // Compassionate crisis check first
        if (containsCrisisSignal(lower)) {
            return LocalReplyResult(
                text = "I hear how intensely heavy things feel right now, and you don't have to carry that alone. Please consider reaching out to someone you trust, a healthcare professional, or calling/texting 988 (US & Canada, free 24/7) or Crisis Text Line (text HOME to 741741).",
                usedPromptId = "crisis_support",
                resolvedFocus = ReflectionFocus.BODY_AND_ENERGY
            )
        }

        val effectiveFocus = resolveEffectiveFocus(
            selected = selectedFocus,
            memory = memory,
            turnSeed = history.size + dayChecks.size
        )

        val allFeelings = (dayEntry?.overallFeelings.orEmpty() + dayChecks.flatMap { it.feelings }).distinct()
        val allFactors = (dayEntry?.factors.orEmpty() + dayChecks.flatMap { it.factors }).distinct()
        val avgTemp = dayChecks.takeIf { it.isNotEmpty() }?.map { it.temperature.toDouble() }?.average()
        val moodLabel = dayEntry?.let { MoodSmiley.fromLevel(it.overallMoodLevel).label }
            ?: dayChecks.lastOrNull()?.let { MoodSmiley.fromLevel(it.moodLevel).label }

        val firstDef = feelingsWithDefinitions.firstOrNull { it.second.isNotBlank() }
        val theme = detectUserTheme(lower, allFactors)

        val ctx = TurnContext(
            primaryFeeling = allFeelings.getOrNull(0),
            secondaryFeeling = allFeelings.getOrNull(1),
            primaryDefinition = firstDef?.second?.take(140),
            primaryFactor = allFactors.firstOrNull(),
            avgTemp = avgTemp,
            moodLabel = moodLabel,
            turnCount = history.count { it.role == "user" },
            detectedTheme = theme,
            patternBrief = patternSnapshot
        )

        val acknowledgement = buildAcknowledgement(ctx, lower)

        // Pick a fresh question from the resolved focus pool, avoiding recently used prompt IDs
        val focusTemplates = promptBank.filter { it.focus == effectiveFocus }
        val usedSet = memory.usedPromptIds.toSet()
        val unusedInFocus = focusTemplates.filterNot { it.id in usedSet }
        val chosen = when {
            unusedInFocus.isNotEmpty() -> unusedInFocus.first()
            else -> {
                // Least-recently-used ordering inside this focus
                focusTemplates.minByOrNull { tmpl ->
                    val idx = memory.usedPromptIds.indexOf(tmpl.id)
                    if (idx == -1) Int.MIN_VALUE else idx
                } ?: promptBank.first()
            }
        }

        val question = chosen.render(ctx)
        val fullReply = "$acknowledgement\n\n$question"

        return LocalReplyResult(
            text = fullReply,
            usedPromptId = chosen.id,
            resolvedFocus = effectiveFocus
        )
    }

    fun generateOfflineSummary(
        dayEntry: DailyEntry?,
        dayChecks: List<TemperatureCheck>,
        dayJournalEntries: List<JournalEntry> = emptyList(),
        messages: List<JournalChatMessage> = emptyList()
    ): String {
        val moodStr = dayEntry?.let { MoodSmiley.fromLevel(it.overallMoodLevel).label.lowercase() }
            ?: dayChecks.lastOrNull()?.let { MoodSmiley.fromLevel(it.moodLevel).label.lowercase() }
            ?: "layered"
        val feelings = (dayEntry?.overallFeelings.orEmpty() + dayChecks.flatMap { it.feelings }).distinct().take(4)
        val factors = (dayEntry?.factors.orEmpty() + dayChecks.flatMap { it.factors }).distinct().take(3)

        val openEndedHighlights = dayJournalEntries
            .filter { it.style == JournalStyle.OPEN_ENDED && it.bodyText.isNotBlank() }
            .map { it.bodyText.trim().replace("\n", " ").take(130) }

        val promptHighlights = dayJournalEntries
            .filter { it.style == JournalStyle.PROMPT_BASED }
            .flatMap { it.promptResponses }
            .filter { it.answerText.isNotBlank() }
            .map { it.answerText.trim().replace("\n", " ").take(130) }

        val chatUserTurns = messages
            .filter { it.role == "user" && !it.text.startsWith("I just finished my end-of-day") }
            .map { it.text.trim().replace("\n", " ").take(130) }

        val allHighlights = (openEndedHighlights + promptHighlights + chatUserTurns).filter { it.isNotBlank() }
        val entryCount = dayJournalEntries.size
        val styleLabels = dayJournalEntries.map { it.style.label.lowercase() }.distinct()

        return buildString {
            append("You moved through a $moodStr day")
            if (feelings.isNotEmpty()) {
                append(", naming ${feelings.joinToString(", ")}")
            }
            if (factors.isNotEmpty()) {
                append(" with ${factors.joinToString(" and ")} playing a notable role")
            }
            append(".")
            if (dayChecks.size >= 2) {
                val minT = dayChecks.minOf { it.temperature }
                val maxT = dayChecks.maxOf { it.temperature }
                append(" Your emotional intensity ranged from $minT/10 to $maxT/10 across ${dayChecks.size} temperature checks.")
            }
            if (entryCount > 0) {
                val styleNote = if (styleLabels.isNotEmpty()) " (${styleLabels.joinToString(", ")})" else ""
                append(" Across $entryCount journal ${if (entryCount == 1) "entry" else "entries"}$styleNote")
                val keyHighlight = allHighlights.lastOrNull()
                if (!keyHighlight.isNullOrBlank()) {
                    append(", you reflected on: \"$keyHighlight\".")
                } else {
                    append(", you created space to check in with yourself.")
                }
            } else if (allHighlights.isNotEmpty()) {
                append(" In reflection, you highlighted: \"${allHighlights.last()}\".")
            }
        }
    }

    fun generateLocalTrendInsight(
        snapshot: LocalPatternSnapshot,
        memory: OfflineMemoryState
    ): LocalTrendResult {
        val avgMoodStr = snapshot.averageMood?.let { String.format(Locale.US, "%.1f/5", it) } ?: "steady"
        val avgTempStr = snapshot.averageTemp?.let { String.format(Locale.US, "%.1f/10", it) }
        val topFeelingNames = snapshot.topFeelings.take(3).map { it.first }

        val overview = buildString {
            append("Across ${snapshot.rangeLabel.lowercase()}, your emotional baseline averaged $avgMoodStr")
            if (avgTempStr != null) append(" with an average intensity of $avgTempStr")
            append(" across ${snapshot.totalCheckIns} temperature check${if (snapshot.totalCheckIns == 1) "" else "s"} and ${snapshot.totalDailyEntries} daily reflection${if (snapshot.totalDailyEntries == 1) "" else "s"}.")
            if (topFeelingNames.isNotEmpty()) {
                append(" Your most frequent emotional themes were ${topFeelingNames.joinToString(", ")}.")
            }
        }

        val patterns = buildList {
            if (snapshot.topFeelings.isNotEmpty()) {
                val top = snapshot.topFeelings.first()
                add("\"${top.first}\" appeared most frequently (${top.second}×), shaping your dominant emotional tone in this window.")
            }
            if (snapshot.mixedEmotionPairs.isNotEmpty()) {
                val pair = snapshot.mixedEmotionPairs.first()
                add("You frequently held mixed emotions together—most notably ${pair.first} alongside ${pair.second}.")
            }
            snapshot.timeOfDayInsight?.let { add(it) }
            if (snapshot.highIntensityCount >= 2) {
                add("Intensity reached 7/10 or higher on ${snapshot.highIntensityCount} check-ins, pointing to moments where quick nervous-system grounding can help.")
            }
            if (isEmpty()) {
                add("Continue logging quick temperature checks at different times of day to reveal your personal morning-to-evening rhythm.")
            }
        }.take(4)

        val factorObservations = buildList {
            snapshot.moodLifters.forEach { lifter ->
                add(
                    String.format(
                        Locale.US,
                        "%s acted as a mood lifter—averaging %.1f/5 (+%.1f above your baseline across %d logs).",
                        lifter.factor, lifter.avgMood, lifter.deltaFromBaseline, lifter.count
                    )
                )
            }
            snapshot.energyDrains.forEach { drain ->
                add(
                    String.format(
                        Locale.US,
                        "%s correlated with heavier check-ins—averaging %.1f/5 (%.1f vs baseline across %d logs).",
                        drain.factor, drain.avgMood, drain.deltaFromBaseline, drain.count
                    )
                )
            }
            if (isEmpty() && snapshot.topFactors.isNotEmpty()) {
                val topF = snapshot.topFactors.take(3).joinToString(", ") { "${it.first} (${it.second}×)" }
                add("Your most logged influences were $topF. A few more varied days will highlight which ones lift vs. drain your mood.")
            }
            if (isEmpty()) {
                add("Tagging contributing factors like Sleep, Work, Rest, or Weather on check-ins lets Sonder measure what truly affects your mood.")
            }
        }.take(4)

        val assessmentNote = buildString {
            val phq = snapshot.latestPhq9
            val gad = snapshot.latestGad7
            if (phq == null && gad == null) {
                append("Complete your bi-weekly PHQ-9 and GAD-7 check-ins to track longer-term wellbeing trends alongside daily moods.")
            } else {
                phq?.let {
                    val delta = snapshot.previousPhq9?.let { prev ->
                        val d = it.totalScore - prev.totalScore
                        when {
                            d < 0 -> " (${-d} pts lower than last screening)"
                            d > 0 -> " (+$d pts vs last screening)"
                            else -> " (steady vs last screening)"
                        }
                    }.orEmpty()
                    append("PHQ-9: ${it.totalScore}/27 (${it.severityBand})$delta. ")
                }
                gad?.let {
                    val delta = snapshot.previousGad7?.let { prev ->
                        val d = it.totalScore - prev.totalScore
                        when {
                            d < 0 -> " (${-d} pts lower than last screening)"
                            d > 0 -> " (+$d pts vs last screening)"
                            else -> " (steady vs last screening)"
                        }
                    }.orEmpty()
                    append("GAD-7: ${it.totalScore}/21 (${it.severityBand})$delta. ")
                }
                append("Screenings are for personal reflection only and do not constitute a medical diagnosis.")
            }
        }.trim()

        // Pick 4 non-repeating self-care practices matched to detected needs
        val targetCategories = selectAdviceCategories(snapshot)
        val usedAdvice = memory.usedAdviceIds.toSet()
        val selectedAdvice = mutableListOf<SelfCareItem>()

        for (category in targetCategories) {
            if (selectedAdvice.size >= 4) break
            val pool = selfCareLibrary.filter { it.category == category }
            val pick = pool.firstOrNull { it.id !in usedAdvice && selectedAdvice.none { s -> s.id == it.id } }
                ?: pool.minByOrNull { item ->
                    val idx = memory.usedAdviceIds.indexOf(item.id)
                    if (idx == -1) Int.MIN_VALUE else idx
                }
            if (pick != null && selectedAdvice.none { it.id == pick.id }) {
                selectedAdvice.add(pick)
            }
        }
        // Top up to 4 if needed from general unused items
        if (selectedAdvice.size < 4) {
            val extras = selfCareLibrary
                .filterNot { item -> selectedAdvice.any { it.id == item.id } }
                .sortedBy { item ->
                    val idx = memory.usedAdviceIds.indexOf(item.id)
                    if (idx == -1) Int.MIN_VALUE else idx
                }
            for (extra in extras) {
                if (selectedAdvice.size >= 4) break
                selectedAdvice.add(extra)
            }
        }

        val personalizedAdvice = selectedAdvice.map { item ->
            val lifter = snapshot.moodLifters.firstOrNull()?.factor
            val drain = snapshot.energyDrains.firstOrNull()?.factor
            item.text
                .replace("{LIFTER}", lifter ?: "something restorative")
                .replace("{DRAIN}", drain ?: "your heaviest stressor")
        }

        return LocalTrendResult(
            insight = TrendInsight(
                engineSource = AiEngineSource.LOCAL_ADAPTIVE,
                overview = overview,
                emotionalPatterns = patterns,
                factorConnections = factorObservations,
                assessmentNote = assessmentNote,
                selfCareAdvice = personalizedAdvice
            ),
            usedAdviceIds = selectedAdvice.map { it.id }
        )
    }

    private fun selectAdviceCategories(snapshot: LocalPatternSnapshot): List<String> {
        val categories = mutableListOf<String>()
        if (snapshot.highIntensityCount >= 1 || (snapshot.averageTemp ?: 5.0) >= 6.5) {
            categories.add("grounding")
        }
        if (snapshot.lowEnergyCount >= 1 || (snapshot.averageMood ?: 3.0) <= 2.6) {
            categories.add("restoration")
        }
        if (snapshot.energyDrains.any { it.factor.equals("Work", true) || it.factor.equals("Finances", true) || it.factor.equals("News & Media", true) }) {
            categories.add("boundaries")
        }
        if (snapshot.energyDrains.any { it.factor.equals("Relationships", true) || it.factor.equals("Family", true) || it.factor.equals("Social", true) }) {
            categories.add("connection")
        }
        if (snapshot.moodLifters.isNotEmpty()) {
            categories.add("anchor")
        }
        if ((snapshot.averageMood ?: 3.0) >= 3.8) {
            categories.add("savoring")
        }
        categories.addAll(listOf("clarity", "grounding", "restoration", "boundaries"))
        return categories.distinct()
    }

    private fun buildAcknowledgement(ctx: TurnContext, lowerPrompt: String): String {
        val isEodOpening = lowerPrompt.startsWith("i just finished my end-of-day")
        return when {
            isEodOpening -> buildString {
                append("Thank you for taking a quiet moment to check in at the end of the day.")
                if (ctx.primaryFeeling != null && ctx.secondaryFeeling != null) {
                    append(" Holding ${ctx.primaryFeeling} alongside ${ctx.secondaryFeeling} shows how layered today really was.")
                } else if (ctx.primaryFeeling != null) {
                    append(" Naming ${ctx.primaryFeeling}")
                    if (!ctx.primaryDefinition.isNullOrBlank()) {
                        append("—${ctx.primaryDefinition.trimEnd('.').lowercase(Locale.getDefault())}—")
                    } else {
                        append(" ")
                    }
                    append("gives today's experience clear shape.")
                }
                if (ctx.primaryFactor != null) {
                    append(" It also stands out that ${ctx.primaryFactor} was right in the mix.")
                }
            }
            ctx.detectedTheme == "work" ->
                "It sounds like work and responsibilities have been taking up real mental bandwidth${ctx.primaryFeeling?.let { " alongside feeling $it" }.orEmpty()}."
            ctx.detectedTheme == "sleep" ->
                "Fatigue and sleep debt quietly amplify everything we feel—it makes complete sense that your energy feels stretched right now."
            ctx.detectedTheme == "relationships" ->
                "Interpersonal moments often leave an echo long after a conversation ends${ctx.primaryFeeling?.let { ", especially when $it is present" }.orEmpty()}."
            ctx.detectedTheme == "overwhelm" ->
                "When emotional intensity climbs${ctx.avgTemp?.let { String.format(Locale.US, " (averaging %.1f/10 today)", it) }.orEmpty()}, slowing down enough to put words to it is already meaningful regulation."
            ctx.detectedTheme == "gratitude" ->
                "There's real warmth in noticing what went well today${ctx.primaryFeeling?.let { " while honoring $it" }.orEmpty()}—savoring those details helps them stick."
            ctx.detectedTheme == "body" ->
                "Listening to those physical cues is a smart way to read your nervous system before stress builds further."
            ctx.detectedTheme == "uncertainty" ->
                "Sitting with unanswered questions takes quiet courage—uncertainty often feels heavier than a clear problem."
            else -> buildString {
                if (ctx.primaryFeeling != null && ctx.turnCount == 0 && !ctx.primaryDefinition.isNullOrBlank()) {
                    append("You noted ${ctx.primaryFeeling} (${ctx.primaryDefinition.trimEnd('.')}). ")
                } else {
                    append("Thank you for putting that into words. ")
                }
                if (ctx.primaryFactor != null && ctx.turnCount <= 1) {
                    append("Looking at how ${ctx.primaryFactor} interacted with today's mood can uncover helpful clues.")
                } else {
                    append("There's genuine clarity in slowing down to examine what's underneath that thought.")
                }
            }
        }
    }

    private fun detectUserTheme(lower: String, factors: List<String>): String? = when {
        listOf("work", "boss", "deadline", "meeting", "project", "job", "burnout", "career").any { it in lower } -> "work"
        listOf("sleep", "tired", "exhaust", "fatigue", "drained", "insomnia", "nap", "rest").any { it in lower } -> "sleep"
        listOf("partner", "friend", "family", "mom", "dad", "spouse", "argument", "conflict", "lonely", "relationship").any { it in lower } -> "relationships"
        listOf("overwhelm", "anxious", "anxiety", "panic", "stress", "racing", "too much", "pressure").any { it in lower } -> "overwhelm"
        listOf("grateful", "thankful", "proud", "happy", "joy", "relieved", "good", "win", "excited").any { it in lower } -> "gratitude"
        listOf("headache", "chest", "stomach", "shoulder", "tense", "tight", "body", "breathe", "breath").any { it in lower } -> "body"
        listOf("unsure", "uncertain", "stuck", "confused", "decision", "choice", "don't know").any { it in lower } -> "uncertainty"
        factors.any { it.equals("Work", true) } -> "work"
        factors.any { it.equals("Sleep", true) } -> "sleep"
        factors.any { it.equals("Relationships", true) || it.equals("Family", true) } -> "relationships"
        else -> null
    }

    private fun containsCrisisSignal(lower: String): Boolean = listOf(
        "kill myself", "suicide", "want to die", "better off dead", "hurt myself", "self-harm", "end my life"
    ).any { it in lower }

    // 30 distinct, thoughtfully crafted reflection templates across 5 focuses (never cycling same question back-to-back)
    private val promptBank: List<PromptTemplate> = listOf(
        // UNPACK FEELINGS (6)
        PromptTemplate("uf_1", ReflectionFocus.UNPACK_FEELINGS) { ctx ->
            if (ctx.primaryFeeling != null && ctx.secondaryFeeling != null) {
                "If ${ctx.primaryFeeling} and ${ctx.secondaryFeeling} could sit at the same table, what would each one want you to know right now?"
            } else {
                "Which single emotion from today feels the loudest—and is there a quieter feeling hiding just behind it?"
            }
        },
        PromptTemplate("uf_2", ReflectionFocus.UNPACK_FEELINGS) { ctx ->
            "When did ${ctx.primaryFeeling ?: "today's strongest feeling"} first show up, and did its intensity shift as the hours passed?"
        },
        PromptTemplate("uf_3", ReflectionFocus.UNPACK_FEELINGS) { ctx ->
            "If you had to describe today's emotional weather as a short phrase or metaphor, what comes to mind?"
        },
        PromptTemplate("uf_4", ReflectionFocus.UNPACK_FEELINGS) { ctx ->
            "What expectation or hope of yours was connected to feeling ${ctx.primaryFeeling ?: "this way"} today?"
        },
        PromptTemplate("uf_5", ReflectionFocus.UNPACK_FEELINGS) { ctx ->
            "Was there a moment today where you felt pressured to hide or brush past how you genuinely felt?"
        },
        PromptTemplate("uf_6", ReflectionFocus.UNPACK_FEELINGS) { ctx ->
            "Looking back at today's feelings without trying to fix them—which one simply needs to be acknowledged?"
        },

        // FACTORS & TRIGGERS (6)
        PromptTemplate("ft_1", ReflectionFocus.FACTORS_AND_TRIGGERS) { ctx ->
            val factor = ctx.primaryFactor ?: "the biggest event of your day"
            "Thinking specifically about $factor—what single detail had the biggest impact on your mood?"
        },
        PromptTemplate("ft_2", ReflectionFocus.FACTORS_AND_TRIGGERS) { ctx ->
            val lifter = ctx.patternBrief?.moodLifters?.firstOrNull()?.factor
            if (lifter != null) {
                "Your recent logs show $lifter often lifts your mood. Did you get enough of that today, or did something crowd it out?"
            } else {
                "What small part of today quietly gave you energy—even for just five minutes?"
            }
        },
        PromptTemplate("ft_3", ReflectionFocus.FACTORS_AND_TRIGGERS) { ctx ->
            "Was today's shift sparked by one specific moment, or by a slow buildup of smaller frictions?"
        },
        PromptTemplate("ft_4", ReflectionFocus.FACTORS_AND_TRIGGERS) { ctx ->
            val drain = ctx.patternBrief?.energyDrains?.firstOrNull()?.factor ?: ctx.primaryFactor ?: "today's demands"
            "With $drain in mind, what piece of it felt within your influence—and what piece wasn't yours to carry?"
        },
        PromptTemplate("ft_5", ReflectionFocus.FACTORS_AND_TRIGGERS) { ctx ->
            "How did your environment—noise, pace, weather, or screen time—quietly nudge your emotional temperature today?"
        },
        PromptTemplate("ft_6", ReflectionFocus.FACTORS_AND_TRIGGERS) { ctx ->
            "If you could replay one transition in today's schedule at half speed, which moment would you soften?"
        },

        // BODY & ENERGY (6)
        PromptTemplate("be_1", ReflectionFocus.BODY_AND_ENERGY) { ctx ->
            "Where in your body do you notice today's emotional temperature right now—jaw, shoulders, chest, stomach, or overall heaviness?"
        },
        PromptTemplate("be_2", ReflectionFocus.BODY_AND_ENERGY) { ctx ->
            "On a scale from depleted to recharged, how is your physical battery compared to your mental energy right now?"
        },
        PromptTemplate("be_3", ReflectionFocus.BODY_AND_ENERGY) { ctx ->
            "Did your body give you an early signal today—fatigue, restlessness, tension—before your mind fully caught up?"
        },
        PromptTemplate("be_4", ReflectionFocus.BODY_AND_ENERGY) { ctx ->
            "If your nervous system could ask for one simple physical comfort tonight—quiet, warmth, stretching, water, or early rest—what would it pick?"
        },
        PromptTemplate("be_5", ReflectionFocus.BODY_AND_ENERGY) { ctx ->
            "At what point today did your breathing feel easiest and least hurried?"
        },
        PromptTemplate("be_6", ReflectionFocus.BODY_AND_ENERGY) { ctx ->
            "What kind of rest are you actually craving right now: physical sleep, sensory quiet, social space, or a mental break from decisions?"
        },

        // PERSPECTIVE & REFRAMING (6)
        PromptTemplate("pr_1", ReflectionFocus.PERSPECTIVE) { ctx ->
            "If a close friend had your exact day and felt ${ctx.primaryFeeling ?: "what you're feeling"}, what gentle sentence would you offer them?"
        },
        PromptTemplate("pr_2", ReflectionFocus.PERSPECTIVE) { ctx ->
            "Is there a harsh story or assumption your mind is telling about today that deserves a second, fairer look?"
        },
        PromptTemplate("pr_3", ReflectionFocus.PERSPECTIVE) { ctx ->
            "A month from now, what part of today will still matter—and what part will likely feel much smaller?"
        },
        PromptTemplate("pr_4", ReflectionFocus.PERSPECTIVE) { ctx ->
            "What is one thing you handled with more patience or resilience today than you're giving yourself credit for?"
        },
        PromptTemplate("pr_5", ReflectionFocus.PERSPECTIVE) { ctx ->
            "Can both be true right now: that parts of today were genuinely difficult, and that you still showed up meaningfully?"
        },
        PromptTemplate("pr_6", ReflectionFocus.PERSPECTIVE) { ctx ->
            "What value of yours was quietly being protected or tested by what happened today?"
        },

        // BOUNDARIES & NEXT STEP (6)
        PromptTemplate("bn_1", ReflectionFocus.BOUNDARIES_NEXT_STEP) { ctx ->
            "What is one small commitment, worry, or open loop you can consciously set down until tomorrow morning?"
        },
        PromptTemplate("bn_2", ReflectionFocus.BOUNDARIES_NEXT_STEP) { ctx ->
            "Thinking about tomorrow, what single 10-minute buffer or boundary would protect your peace the most?"
        },
        PromptTemplate("bn_3", ReflectionFocus.BOUNDARIES_NEXT_STEP) { ctx ->
            "Is there a kind, honest 'no' or 'not right now' that would lighten your load this week?"
        },
        PromptTemplate("bn_4", ReflectionFocus.BOUNDARIES_NEXT_STEP) { ctx ->
            "What is the gentlest next step you could take tonight so tomorrow morning starts 10% calmer?"
        },
        PromptTemplate("bn_5", ReflectionFocus.BOUNDARIES_NEXT_STEP) { ctx ->
            "Who or what could you lean on slightly more this week instead of handling everything solo?"
        },
        PromptTemplate("bn_6", ReflectionFocus.BOUNDARIES_NEXT_STEP) { ctx ->
            "Before you close this entry, what single intention feels realistic and kind for the next 24 hours?"
        }
    )

    // 28 categorized self-care practices with unique IDs for long-horizon anti-repetition rotation
    private val selfCareLibrary: List<SelfCareItem> = listOf(
        // Grounding (high intensity / anxiety)
        SelfCareItem("sc_grd_1", "grounding", "Try two rounds of physiological sighs (two short inhales through the nose, one long slow exhale) whenever intensity crosses 7/10."),
        SelfCareItem("sc_grd_2", "grounding", "Use a 60-second sensory reset: drop your shoulders, unclench your jaw, and name three steady sounds or textures around you."),
        SelfCareItem("sc_grd_3", "grounding", "Splash cool water on your face or wrists after high-intensity moments to gently signal your nervous system to downshift."),
        SelfCareItem("sc_grd_4", "grounding", "Externalize racing thoughts onto paper in a 3-minute brain dump—separating 'today's concern' from 'later this week'."),
        SelfCareItem("sc_grd_5", "grounding", "Step outside for five minutes without headphones and let your eyes focus on something distant to soften tunnel-vision stress."),

        // Restoration (low energy / heavy mood)
        SelfCareItem("sc_rst_1", "restoration", "Lower tomorrow's bar intentionally: pick just one 'must-do' and allow everything else to be a bonus while your battery recovers."),
        SelfCareItem("sc_rst_2", "restoration", "Schedule a 15-minute non-screen rest block (eyes closed, warm tea, or quiet music) rather than scrolling when energy dips."),
        SelfCareItem("sc_rst_3", "restoration", "Anchor tonight's wind-down 30 minutes earlier than usual—dim overhead lights and let your mind transition out of task mode."),
        SelfCareItem("sc_rst_4", "restoration", "Pair a low-energy morning with gentle daylight and hydration before opening messages or news."),
        SelfCareItem("sc_rst_5", "restoration", "Treat heaviness as a signal for pacing rather than a personal flaw—one tiny kind act toward your body counts."),

        // Boundaries (work / media / drain factors)
        SelfCareItem("sc_bnd_1", "boundaries", "Create a crisp shutdown ritual after {DRAIN}—close tabs, jot tomorrow's first step, and physically change rooms or clothes."),
        SelfCareItem("sc_bnd_2", "boundaries", "Mute non-essential notifications for a 2-hour focus or recovery window so your attention isn't constantly fragmented."),
        SelfCareItem("sc_bnd_3", "boundaries", "Before saying yes to a new request around {DRAIN}, pause with 'Let me check my bandwidth and get back to you.'"),
        SelfCareItem("sc_bnd_4", "boundaries", "Place a 10-minute decompression buffer between demanding tasks instead of jumping straight from one obligation to the next."),

        // Connection (relationship / social / loneliness)
        SelfCareItem("sc_con_1", "connection", "Send a low-pressure check-in text to one person who makes you feel safe—connection doesn't require a long conversation."),
        SelfCareItem("sc_con_2", "connection", "After tense interpersonal moments around {DRAIN}, give yourself permission to pause before replying until your temperature cools."),
        SelfCareItem("sc_con_3", "connection", "Practice naming a clear, kind boundary out loud: what you need right now rather than what you're frustrated by."),
        SelfCareItem("sc_con_4", "connection", "Spend a few minutes in gentle shared space—a quiet walk, coffee shop, or park—when solitude starts feeling heavy."),

        // Anchoring mood lifters
        SelfCareItem("sc_anc_1", "anchor", "Protect one dedicated pocket of {LIFTER} on your calendar this week—your logs show it reliably supports a brighter baseline."),
        SelfCareItem("sc_anc_2", "anchor", "Pair a challenging block around {DRAIN} with a small dose of {LIFTER} right afterward to cushion the emotional dip."),
        SelfCareItem("sc_anc_3", "anchor", "Notice what specifically makes {LIFTER} nourishing for you and look for a 10-minute miniature version on busy days."),

        // Savoring (good / radiant streaks)
        SelfCareItem("sc_sav_1", "savoring", "Capture one specific sensory detail from a bright moment today—revisiting vivid good moments strengthens emotional resilience."),
        SelfCareItem("sc_sav_2", "savoring", "Take note of the routines that supported your steady mood lately so you have a personal playbook ready for tougher weeks."),
        SelfCareItem("sc_sav_3", "savoring", "Share a quick note of appreciation with someone who contributed to a warm moment this week."),

        // Clarity & self-reflection
        SelfCareItem("sc_clr_1", "clarity", "Log a mid-day temperature check right before your usual afternoon dip to spot early triggers before stress peaks."),
        SelfCareItem("sc_clr_2", "clarity", "When mixed emotions appear together, try replacing 'but' with 'and' (e.g., 'I feel tired AND I'm proud of showing up')."),
        SelfCareItem("sc_clr_3", "clarity", "Review your top contributing factors once a week and choose just one small friction to simplify for the week ahead."),
        SelfCareItem("sc_clr_4", "clarity", "Take a slow 2-minute stretch break between check-ins—gentle movement often shifts stagnant mental loops faster than overthinking.")
    )
}
