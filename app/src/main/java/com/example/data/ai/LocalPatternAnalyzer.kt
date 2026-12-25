package com.example.data.ai

import com.example.data.model.AssessmentType
import com.example.data.model.DailyEntry
import com.example.data.model.MoodSmiley
import com.example.data.model.TemperatureCheck
import com.example.data.model.WellnessAssessment
import java.util.Calendar
import java.util.Locale

data class FactorMoodImpact(
    val factor: String,
    val count: Int,
    val avgMood: Double,
    val avgTemp: Double?,
    val deltaFromBaseline: Double
)

data class LocalPatternSnapshot(
    val rangeLabel: String,
    val totalCheckIns: Int,
    val totalDailyEntries: Int,
    val averageMood: Double?,
    val averageTemp: Double?,
    val moodLifters: List<FactorMoodImpact>,
    val energyDrains: List<FactorMoodImpact>,
    val topFeelings: List<Pair<String, Int>>,
    val topFactors: List<Pair<String, Int>>,
    val mixedEmotionPairs: List<Pair<String, String>>,
    val timeOfDayInsight: String?,
    val highIntensityCount: Int,
    val lowEnergyCount: Int,
    val latestPhq9: WellnessAssessment?,
    val previousPhq9: WellnessAssessment?,
    val latestGad7: WellnessAssessment?,
    val previousGad7: WellnessAssessment?
) {
    fun toPromptBrief(): String = buildString {
        appendLine("Computed Local Pattern Correlations ($rangeLabel):")
        if (averageMood != null) {
            append(String.format(Locale.US, "- Baseline mood: %.1f/5 across %d check-ins", averageMood, totalCheckIns))
            if (averageTemp != null) {
                append(String.format(Locale.US, ", avg intensity: %.1f/10", averageTemp))
            }
            appendLine()
        }
        if (moodLifters.isNotEmpty()) {
            appendLine(
                "- Mood lifters: " + moodLifters.joinToString("; ") {
                    String.format(Locale.US, "%s (avg %.1f/5, +%.1f vs baseline, %dx)", it.factor, it.avgMood, it.deltaFromBaseline, it.count)
                }
            )
        }
        if (energyDrains.isNotEmpty()) {
            appendLine(
                "- Energy drains: " + energyDrains.joinToString("; ") {
                    String.format(Locale.US, "%s (avg %.1f/5, %.1f vs baseline, %dx)", it.factor, it.avgMood, it.deltaFromBaseline, it.count)
                }
            )
        }
        if (mixedEmotionPairs.isNotEmpty()) {
            appendLine(
                "- Co-occurring mixed feelings: " + mixedEmotionPairs.joinToString("; ") { "${it.first} + ${it.second}" }
            )
        }
        if (!timeOfDayInsight.isNullOrBlank()) {
            appendLine("- Time-of-day rhythm: $timeOfDayInsight")
        }
        latestPhq9?.let { phq ->
            val delta = previousPhq9?.let { " (delta ${phq.totalScore - it.totalScore})" }.orEmpty()
            appendLine("- Latest PHQ-9: ${phq.totalScore}/27 (${phq.severityBand})$delta")
        }
        latestGad7?.let { gad ->
            val delta = previousGad7?.let { " (delta ${gad.totalScore - it.totalScore})" }.orEmpty()
            appendLine("- Latest GAD-7: ${gad.totalScore}/21 (${gad.severityBand})$delta")
        }
    }.trim()
}

/**
 * Pure on-device statistical engine that extracts real mood-to-factor correlations,
 * time-of-day rhythms, mixed-emotion co-occurrences, and screening deltas from Room data.
 */
object LocalPatternAnalyzer {

    fun analyze(
        checkIns: List<TemperatureCheck>,
        dailyEntries: List<DailyEntry>,
        assessments: List<WellnessAssessment>,
        rangeLabel: String
    ): LocalPatternSnapshot {
        val allMoods = checkIns.map { it.moodLevel.toDouble() } + dailyEntries.map { it.overallMoodLevel.toDouble() }
        val baselineMood = allMoods.takeIf { it.isNotEmpty() }?.average()
        val avgTemp = checkIns.takeIf { it.isNotEmpty() }?.map { it.temperature.toDouble() }?.average()

        // Factor-to-mood impact deltas
        val factorSamples = mutableMapOf<String, MutableList<Pair<Double, Double?>>>()
        checkIns.forEach { c ->
            c.factors.forEach { f ->
                factorSamples.getOrPut(f) { mutableListOf() }.add(c.moodLevel.toDouble() to c.temperature.toDouble())
            }
        }
        dailyEntries.forEach { d ->
            d.factors.forEach { f ->
                factorSamples.getOrPut(f) { mutableListOf() }.add(d.overallMoodLevel.toDouble() to null)
            }
        }

        val impacts = if (baselineMood != null) {
            factorSamples.map { (factor, samples) ->
                val fMood = samples.map { it.first }.average()
                val fTemp = samples.mapNotNull { it.second }.takeIf { it.isNotEmpty() }?.average()
                FactorMoodImpact(
                    factor = factor,
                    count = samples.size,
                    avgMood = fMood,
                    avgTemp = fTemp,
                    deltaFromBaseline = fMood - baselineMood
                )
            }
        } else emptyList()

        val lifters = impacts
            .filter { it.deltaFromBaseline >= 0.25 || (impacts.size == 1 && it.avgMood >= 3.5) }
            .sortedByDescending { it.deltaFromBaseline * 10 + it.count }
            .take(3)

        val drains = impacts
            .filter { it.deltaFromBaseline <= -0.25 || (impacts.size == 1 && it.avgMood <= 2.5) }
            .sortedBy { it.deltaFromBaseline * 10 - it.count }
            .take(3)

        val topFeelings = (checkIns.flatMap { it.feelings } + dailyEntries.flatMap { it.overallFeelings })
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .take(8)
            .map { it.key to it.value }

        val topFactors = (checkIns.flatMap { it.factors } + dailyEntries.flatMap { it.factors })
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .take(6)
            .map { it.key to it.value }

        // Co-occurring feeling pairs logged in the same check-in or day
        val pairCounts = mutableMapOf<Pair<String, String>, Int>()
        val allFeelingSets = checkIns.map { it.feelings } + dailyEntries.map { it.overallFeelings }
        allFeelingSets.forEach { list ->
            val unique = list.distinct().sorted()
            for (i in unique.indices) {
                for (j in i + 1 until unique.size) {
                    val key = unique[i] to unique[j]
                    pairCounts[key] = (pairCounts[key] ?: 0) + 1
                }
            }
        }
        val mixedPairs = pairCounts.entries
            .sortedByDescending { it.value }
            .take(3)
            .map { it.key }

        // Morning vs Afternoon vs Evening rhythm
        val timeBuckets = checkIns.groupBy { c ->
            val hour = Calendar.getInstance().apply { timeInMillis = c.loggedAtMillis }.get(Calendar.HOUR_OF_DAY)
            when (hour) {
                in 5..11 -> "morning"
                in 12..16 -> "afternoon"
                else -> "evening"
            }
        }
        val timeInsight = if (timeBuckets.size >= 2) {
            val ranked = timeBuckets.mapValues { (_, list) -> list.map { it.moodLevel.toDouble() }.average() }
            val best = ranked.maxByOrNull { it.value }
            val lowest = ranked.minByOrNull { it.value }
            if (best != null && lowest != null && best.key != lowest.key && (best.value - lowest.value) >= 0.4) {
                String.format(
                    Locale.US,
                    "Mood tended to peak in the %s (avg %.1f/5) and dip in the %s (avg %.1f/5).",
                    best.key, best.value, lowest.key, lowest.value
                )
            } else {
                val avgEveningTemp = timeBuckets["evening"]?.map { it.temperature }?.average()
                val avgMorningTemp = timeBuckets["morning"]?.map { it.temperature }?.average()
                if (avgEveningTemp != null && avgMorningTemp != null && kotlin.math.abs(avgEveningTemp - avgMorningTemp) >= 1.5) {
                    val direction = if (avgEveningTemp > avgMorningTemp) "rose" else "cooled"
                    String.format(
                        Locale.US,
                        "Emotional intensity %s from %.1f/10 in the morning to %.1f/10 in the evening.",
                        direction, avgMorningTemp, avgEveningTemp
                    )
                } else null
            }
        } else null

        val phqList = assessments.filter { it.type == AssessmentType.PHQ9 }.sortedByDescending { it.completedAtMillis }
        val gadList = assessments.filter { it.type == AssessmentType.GAD7 }.sortedByDescending { it.completedAtMillis }

        return LocalPatternSnapshot(
            rangeLabel = rangeLabel,
            totalCheckIns = checkIns.size,
            totalDailyEntries = dailyEntries.size,
            averageMood = baselineMood,
            averageTemp = avgTemp,
            moodLifters = lifters,
            energyDrains = drains,
            topFeelings = topFeelings,
            topFactors = topFactors,
            mixedEmotionPairs = mixedPairs,
            timeOfDayInsight = timeInsight,
            highIntensityCount = checkIns.count { it.temperature >= 7 },
            lowEnergyCount = checkIns.count { it.moodLevel <= 2 && it.temperature <= 4 },
            latestPhq9 = phqList.getOrNull(0),
            previousPhq9 = phqList.getOrNull(1),
            latestGad7 = gadList.getOrNull(0),
            previousGad7 = gadList.getOrNull(1)
        )
    }

    fun moodLabel(avg: Double): String = MoodSmiley.fromLevel(avg.toInt().coerceIn(1, 5)).label
}
