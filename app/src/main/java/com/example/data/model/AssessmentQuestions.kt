package com.example.data.model

object AssessmentQuestions {

    val scaleOptions: List<Pair<Int, String>> = listOf(
        0 to "Not at all",
        1 to "Several days",
        2 to "More than half the days",
        3 to "Nearly every day"
    )

    val difficultyOptions: List<Pair<Int, String>> = listOf(
        0 to "Not difficult at all",
        1 to "Somewhat difficult",
        2 to "Very difficult",
        3 to "Extremely difficult"
    )

    val phq9PromptHeader =
        "Over the last 2 weeks, how often have you been bothered by any of the following problems?"

    val phq9Items: List<String> = listOf(
        "Little interest or pleasure in doing things",
        "Feeling down, depressed, or hopeless",
        "Trouble falling or staying asleep, or sleeping too much",
        "Feeling tired or having little energy",
        "Poor appetite or overeating",
        "Feeling bad about yourself — or that you are a failure or have let yourself or your family down",
        "Trouble concentrating on things, such as reading or watching television",
        "Moving or speaking so slowly that other people could have noticed? Or the opposite — being so fidgety or restless that you have been moving around a lot more than usual",
        "Thoughts that you would be better off dead, or of hurting yourself in some way"
    )

    val gad7Items: List<String> = listOf(
        "Feeling nervous, anxious, or on edge",
        "Not being able to stop or control worrying",
        "Worrying too much about different things",
        "Trouble relaxing",
        "Being so restless that it is hard to sit still",
        "Becoming easily annoyed or irritable",
        "Feeling afraid, as if something awful might happen"
    )

    val difficultyQuestion =
        "If you checked off any problems, how difficult have these problems made it for you to do your work, take care of things at home, or get along with other people?"

    fun itemsFor(type: AssessmentType): List<String> = when (type) {
        AssessmentType.PHQ9 -> phq9Items
        AssessmentType.GAD7 -> gad7Items
    }

    fun severityBand(type: AssessmentType, score: Int): String = when (type) {
        AssessmentType.PHQ9 -> when (score) {
            in 0..4 -> "Minimal"
            in 5..9 -> "Mild"
            in 10..14 -> "Moderate"
            in 15..19 -> "Moderately Severe"
            else -> "Severe"
        }
        AssessmentType.GAD7 -> when (score) {
            in 0..4 -> "Minimal"
            in 5..9 -> "Mild"
            in 10..14 -> "Moderate"
            else -> "Severe"
        }
    }

    fun shouldShowSupportResources(type: AssessmentType, answers: List<Int>, totalScore: Int): Boolean {
        if (type == AssessmentType.PHQ9) {
            val item9 = answers.getOrNull(8) ?: 0
            return item9 > 0 || totalScore >= 15
        }
        return totalScore >= 15
    }
}
