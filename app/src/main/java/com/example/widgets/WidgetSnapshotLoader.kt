package com.example.widgets

import android.content.Context
import com.example.data.local.PreferencesRepository
import com.example.data.local.PromptCatalogEngine
import com.example.data.local.SonderDatabase
import com.example.data.local.toDomain
import com.example.data.model.PersonalizationFormatter
import com.example.data.model.UserPreferences
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

object WidgetSnapshotLoader {

    private val isoFmt = DateTimeFormatter.ISO_LOCAL_DATE
    private val displayDateFmt = DateTimeFormatter.ofPattern("EEE, MMM d", Locale.getDefault())

    suspend fun loadPreferences(context: Context): UserPreferences =
        PreferencesRepository(context.applicationContext).preferencesFlow.first()

    suspend fun loadSnapshot(
        context: Context,
        prefs: UserPreferences,
        config: WidgetInstanceConfig,
        today: LocalDate = LocalDate.now(),
        nowTime: LocalTime = LocalTime.now()
    ): WidgetSnapshot {
        val hidePersonalData = WidgetThemeResolver.shouldHidePersonalData(prefs, config)
        val todayKey = today.format(isoFmt)
        val startDate = today.minusDays(6)
        val startKey = startDate.format(isoFmt)

        val baseGreeting = when (nowTime.hour) {
            in 5..11 -> "Good morning"
            in 12..16 -> "Good afternoon"
            else -> "Good evening"
        }

        val activeHoliday = WidgetThemeResolver.resolveHoliday(prefs, config, today)

        // When privacy hides personal details, avoid reading or exposing mood history altogether.
        val genericPrompts = PromptCatalogEngine.buildGroupedPrompts(
            recentCheckIns = emptyList(),
            latestDailyEntry = null,
            usedPromptIds = emptyList()
        ).flatMap { it.prompts }
        val daySeed = today.toEpochDay().toInt().let { if (it < 0) -it else it }

        if (hidePersonalData) {
            val genericPrompt = genericPrompts.getOrNull(daySeed % genericPrompts.size.coerceAtLeast(1))
            val placeholderDays = (0L..6L).map { offset ->
                val d = startDate.plusDays(offset)
                DayMoodPoint(
                    dateKey = d.format(isoFmt),
                    dayLetter = d.dayOfWeek.name.first().toString(),
                    moodLevel = null,
                    checkInCount = 0
                )
            }
            return WidgetSnapshot(
                todayKey = todayKey,
                dateLabel = today.format(displayDateFmt),
                greeting = "$baseGreeting.",
                userName = "",
                todayCheckInCount = 0,
                latestTodayMoodLevel = null,
                latestTodayTemp = null,
                hasEndOfDayToday = false,
                journalCountToday = 0,
                last7Days = placeholderDays,
                dailyPromptText = genericPrompt?.text
                    ?: "What small moment would you like to pause and reflect on today?",
                dailyPromptCategory = genericPrompt?.categoryTitle ?: "Daily Reflection",
                activeHoliday = activeHoliday,
                hidePersonalData = true
            )
        }

        val dao = SonderDatabase.getInstance(context.applicationContext).dao()
        val recentCheckIns = runCatching {
            dao.getCheckInsInRange(startKey, todayKey).map { it.toDomain() }
        }.getOrDefault(emptyList())
        val recentDaily = runCatching {
            dao.getDailyEntriesInRange(startKey, todayKey).map { it.toDomain() }
        }.getOrDefault(emptyList())
        val todayJournals = runCatching {
            dao.getJournalEntriesForDate(todayKey)
        }.getOrDefault(emptyList())

        val todayCheckIns = recentCheckIns.filter { it.dateKey == todayKey }.sortedBy { it.loggedAtMillis }
        val todayDaily = recentDaily.firstOrNull { it.dateKey == todayKey }
        val latestCheck = todayCheckIns.lastOrNull()

        val last7Days = (0L..6L).map { offset ->
            val d = startDate.plusDays(offset)
            val key = d.format(isoFmt)
            val checks = recentCheckIns.filter { it.dateKey == key }
            val daily = recentDaily.firstOrNull { it.dateKey == key }
            val avgMood = when {
                daily != null -> daily.overallMoodLevel
                checks.isNotEmpty() -> (checks.map { it.moodLevel }.average() + 0.5).toInt().coerceIn(1, 5)
                else -> null
            }
            DayMoodPoint(
                dateKey = key,
                dayLetter = d.dayOfWeek.name.first().toString(),
                moodLevel = avgMood,
                checkInCount = checks.size + (if (daily != null) 1 else 0)
            )
        }

        val promptGroups = PromptCatalogEngine.buildGroupedPrompts(
            recentCheckIns = recentCheckIns.takeLast(8),
            latestDailyEntry = todayDaily ?: recentDaily.lastOrNull(),
            usedPromptIds = emptyList()
        )
        val candidatePrompts = promptGroups.firstOrNull { it.isRecommended }?.prompts
            ?.takeIf { it.isNotEmpty() }
            ?: genericPrompts
        val chosenPrompt = candidatePrompts.getOrNull(daySeed % candidatePrompts.size.coerceAtLeast(1))

        val formattedGreeting = PersonalizationFormatter.formatGreeting(
            baseGreeting = baseGreeting,
            userName = prefs.userName
        )

        return WidgetSnapshot(
            todayKey = todayKey,
            dateLabel = today.format(displayDateFmt),
            greeting = formattedGreeting,
            userName = prefs.resolvedUserName,
            todayCheckInCount = todayCheckIns.size,
            latestTodayMoodLevel = todayDaily?.overallMoodLevel ?: latestCheck?.moodLevel,
            latestTodayTemp = latestCheck?.temperature,
            hasEndOfDayToday = todayDaily != null,
            journalCountToday = todayJournals.size,
            last7Days = last7Days,
            dailyPromptText = chosenPrompt?.text
                ?: "What small moment would you like to pause and reflect on today?",
            dailyPromptCategory = chosenPrompt?.categoryTitle ?: "Daily Reflection",
            activeHoliday = activeHoliday,
            hidePersonalData = false
        )
    }
}
