package com.example

import androidx.compose.ui.graphics.Color
import com.example.data.ai.CustomAiModelClient
import com.example.data.ai.CustomChatMessage
import com.example.data.ai.WellnessAiEngine
import com.example.data.markdown.MarkdownBlock
import com.example.data.markdown.MarkdownParser
import com.example.data.model.AiThinkingLevel
import com.example.data.model.BuiltInNotificationSound
import com.example.data.model.CustomAiProvider
import com.example.data.model.CustomProviderTuning
import com.example.data.model.DayTimeSlot
import com.example.data.model.HolidayThemeId
import com.example.data.model.NotificationScheduleConfig
import com.example.data.model.NotificationScheduleMode
import com.example.data.model.NotificationSoundSelection
import com.example.data.model.NotificationSoundSettings
import com.example.data.model.ReleaseNotesRegistry
import com.example.data.model.ReminderCategory
import com.example.ui.theme.HolidayThemeResolver
import com.example.ui.theme.colorSchemeForHoliday
import com.example.ui.theme.toTrueBlackAmoled
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

class SonderV011UnitTest {

    @Test
    fun builtInNotificationSounds_containsExactly10UniqueSounds() {
        val sounds = BuiltInNotificationSound.entries
        assertEquals(10, sounds.size)
        assertEquals(10, sounds.map { it.rawResName }.distinct().size)
        assertEquals(10, sounds.map { it.displayName }.distinct().size)
    }

    @Test
    fun notificationSoundSettings_categoryOverridesFallbackToDefault() {
        val dew = NotificationSoundSelection.builtIn(BuiltInNotificationSound.MORNING_DEW)
        val bell = NotificationSoundSelection.builtIn(BuiltInNotificationSound.TWILIGHT_BELL)
        val settings = NotificationSoundSettings(
            defaultSound = dew,
            eveningSoundOverride = bell
        )
        assertEquals(dew, settings.soundFor(ReminderCategory.TEMP_CHECK))
        assertEquals(bell, settings.soundFor(ReminderCategory.EVENING))
        assertEquals(dew, settings.soundFor(ReminderCategory.SCREENING))
    }

    @Test
    fun dynamicSchedule_customDaysWithPerDayTimesComputesNextCorrectly() {
        // Mon=1, Wed=3, Fri=5 with custom Wednesday time 14:30 and default 09:00
        val sched = NotificationScheduleConfig(
            mode = NotificationScheduleMode.CUSTOM_DAYS,
            enabledDaysOfWeek = setOf(1, 3, 5),
            perDayTimes = mapOf(3 to DayTimeSlot(14, 30))
        )
        // Wednesday 2026-12-23 at 10:00 -> should still fire today at 14:30
        val wedMorning = LocalDateTime.of(2026, 12, 23, 10, 0)
        assertEquals(
            LocalDateTime.of(2026, 12, 23, 14, 30),
            sched.computeNextOccurrence(baseHour = 9, baseMinute = 0, now = wedMorning)
        )
        // Wednesday 2026-12-23 at 15:00 -> should skip Thursday and fire Friday at 09:00
        val wedAfternoon = LocalDateTime.of(2026, 12, 23, 15, 0)
        assertEquals(
            LocalDateTime.of(2026, 12, 25, 9, 0),
            sched.computeNextOccurrence(baseHour = 9, baseMinute = 0, now = wedAfternoon)
        )
    }

    @Test
    fun dynamicSchedule_everyNDaysRespectsAnchorDate() {
        val sched = NotificationScheduleConfig(
            mode = NotificationScheduleMode.EVERY_N_DAYS,
            intervalDays = 3,
            startDateIso = "2026-12-01"
        )
        val now = LocalDateTime.of(2026, 12, 2, 12, 0)
        assertEquals(
            LocalDateTime.of(2026, 12, 4, 20, 0),
            sched.computeNextOccurrence(baseHour = 20, baseMinute = 0, now = now)
        )
    }

    @Test
    fun holidayThemeResolver_matchesAll8HolidaysIncludingMovableDates() {
        assertEquals(HolidayThemeId.NEW_YEARS, HolidayThemeResolver.activeHoliday(LocalDate.of(2026, 12, 31)))
        assertEquals(HolidayThemeId.NEW_YEARS, HolidayThemeResolver.activeHoliday(LocalDate.of(2027, 1, 1)))
        assertEquals(HolidayThemeId.VALENTINES, HolidayThemeResolver.activeHoliday(LocalDate.of(2027, 2, 14)))
        assertEquals(HolidayThemeId.ST_PATRICKS, HolidayThemeResolver.activeHoliday(LocalDate.of(2027, 3, 17)))
        // Verify Gregorian Easter Sunday across multiple years
        assertEquals(LocalDate.of(2025, 4, 20), HolidayThemeResolver.computeEasterSunday(2025))
        assertEquals(LocalDate.of(2026, 4, 5), HolidayThemeResolver.computeEasterSunday(2026))
        assertEquals(LocalDate.of(2027, 3, 28), HolidayThemeResolver.computeEasterSunday(2027))
        assertEquals(HolidayThemeId.EASTER, HolidayThemeResolver.activeHoliday(LocalDate.of(2026, 4, 5)))
        assertEquals(HolidayThemeId.FOURTH_OF_JULY, HolidayThemeResolver.activeHoliday(LocalDate.of(2026, 7, 4)))
        assertEquals(HolidayThemeId.HALLOWEEN, HolidayThemeResolver.activeHoliday(LocalDate.of(2026, 10, 31)))
        // 2026 US Thanksgiving = 4th Thursday of Nov = Nov 26, 2026
        assertEquals(LocalDate.of(2026, 11, 26), HolidayThemeResolver.computeUsThanksgiving(2026))
        assertEquals(HolidayThemeId.THANKSGIVING, HolidayThemeResolver.activeHoliday(LocalDate.of(2026, 11, 26)))
        assertEquals(HolidayThemeId.CHRISTMAS, HolidayThemeResolver.activeHoliday(LocalDate.of(2026, 12, 25)))
        assertNull(HolidayThemeResolver.activeHoliday(LocalDate.of(2026, 8, 15)))
        // Override takes priority, and auto=false disables auto-activation
        assertNull(HolidayThemeResolver.resolveEffectiveHoliday(autoEnabled = false, override = null, today = LocalDate.of(2026, 12, 25)))
        assertEquals(
            HolidayThemeId.HALLOWEEN,
            HolidayThemeResolver.resolveEffectiveHoliday(autoEnabled = false, override = HolidayThemeId.HALLOWEEN, today = LocalDate.of(2026, 8, 15))
        )
    }

    @Test
    fun amoledTrueBlack_setsCoreDarkSurfacesToPureBlack() {
        val base = colorSchemeForHoliday(HolidayThemeId.CHRISTMAS, darkTheme = true)
        val amoled = base.toTrueBlackAmoled()
        assertEquals(Color.Black, amoled.background)
        assertEquals(Color.Black, amoled.surface)
        assertEquals(Color.Black, amoled.surfaceContainerLowest)
        assertEquals(base.primary, amoled.primary)
    }

    @Test
    fun journalSystemPrompt_respectsEmojiToggleAndSafetyFooterDefault() {
        val withEmojis = WellnessAiEngine.buildJournalSystemPrompt(
            aiName = "Sonder",
            allowEmojis = true
        )
        assertTrue(withEmojis.contains(WellnessAiEngine.EMOJI_ALLOWED_DIRECTIVE))
        assertTrue(withEmojis.contains(WellnessAiEngine.SAFETY_FOOTER))

        val noEmojis = WellnessAiEngine.buildJournalSystemPrompt(
            aiName = "Nova",
            allowEmojis = false,
            customSystemPrompt = "You are {ai_name}, brief and grounded.",
            overrideSafetyFooter = false
        )
        assertTrue(noEmojis.contains("You are Nova, brief and grounded."))
        assertTrue(noEmojis.contains(WellnessAiEngine.EMOJI_DISABLED_DIRECTIVE))
        assertTrue(noEmojis.contains(WellnessAiEngine.SAFETY_FOOTER))

        val expertOverride = WellnessAiEngine.buildJournalSystemPrompt(
            aiName = "Nova",
            allowEmojis = true,
            customSystemPrompt = "Custom prompt only.",
            overrideSafetyFooter = true
        )
        assertFalse(expertOverride.contains(WellnessAiEngine.SAFETY_FOOTER))
    }

    @Test
    fun customAiTuning_serializesOnlyConfiguredFieldsPerProvider() {
        val defaultGemini = CustomAiModelClient.buildGeminiBody(
            modelId = "gemini-4-helium",
            tuning = CustomProviderTuning(),
            systemPrompt = "hi",
            messages = listOf(CustomChatMessage("user", "hello")),
            expectJson = false
        )
        assertNull(defaultGemini.optJSONObject("generationConfig"))

        val tunedGemini = CustomAiModelClient.buildGeminiBody(
            modelId = "gemini-4-helium",
            tuning = CustomProviderTuning(
                temperature = 0.8f,
                topP = 0.9f,
                maxOutputTokens = 1024,
                thinkingEnabled = true,
                thinkingLevel = AiThinkingLevel.LOW
            ),
            systemPrompt = "hi",
            messages = listOf(CustomChatMessage("user", "hello")),
            expectJson = false
        )
        val genCfg = tunedGemini.getJSONObject("generationConfig")
        assertEquals(0.8, genCfg.getDouble("temperature"), 0.01)
        assertEquals(0.9, genCfg.getDouble("topP"), 0.01)
        assertEquals(1024, genCfg.getInt("maxOutputTokens"))
        assertEquals("low", genCfg.getJSONObject("thinkingConfig").getString("thinkingLevel"))

        val tunedOpenAi = CustomAiModelClient.buildOpenAiCompatibleBody(
            provider = CustomAiProvider.OPENAI,
            modelId = "gpt-6.2-sol",
            tuning = CustomProviderTuning(
                temperature = 0.6f,
                maxOutputTokens = 800,
                thinkingLevel = AiThinkingLevel.MEDIUM
            ),
            systemPrompt = "hi",
            messages = listOf(CustomChatMessage("user", "hello")),
            streaming = true,
            expectJson = false
        )
        assertEquals(0.6, tunedOpenAi.getDouble("temperature"), 0.01)
        assertEquals(800, tunedOpenAi.getInt("max_completion_tokens"))
        assertEquals("medium", tunedOpenAi.getString("reasoning_effort"))

        val tunedOpenRouter = CustomAiModelClient.buildOpenAiCompatibleBody(
            provider = CustomAiProvider.OPENROUTER,
            modelId = "meta/muse-ember-1.1:free",
            tuning = CustomProviderTuning(thinkingEnabled = true, thinkingLevel = AiThinkingLevel.HIGH),
            systemPrompt = "hi",
            messages = listOf(CustomChatMessage("user", "hello")),
            streaming = true,
            expectJson = false
        )
        val reasoning = tunedOpenRouter.getJSONObject("reasoning")
        assertTrue(reasoning.getBoolean("enabled"))
        assertEquals("high", reasoning.getString("effort"))
    }

    @Test
    fun sseChunkParser_preservesEmojisAndDetectsFinishMarkers() {
        val emojiChunk = """{"choices":[{"delta":{"content":"Feeling steady 🌿\uD83D\uDC9B"},"finish_reason":null}]}"""
        assertEquals("Feeling steady 🌿💛", CustomAiModelClient.extractOpenAiDelta(emojiChunk))
        assertFalse(CustomAiModelClient.isTerminalSseChunk(emojiChunk, isGemini = false))

        val terminalChunk = """{"choices":[{"delta":{},"finish_reason":"stop"}]}"""
        assertTrue(CustomAiModelClient.isTerminalSseChunk(terminalChunk, isGemini = false))

        val blocks = MarkdownParser.parse("Grateful for **today** 😊✨")
        assertEquals(1, blocks.size)
        assertTrue(blocks[0] is MarkdownBlock.Paragraph)
    }

    @Test
    fun releaseNotesV011_validAndPlayNotesUnder500Chars() {
        val v011 = ReleaseNotesRegistry.currentVersion("0.0.11")
        assertEquals("0.0.11", v011.versionName)
        assertEquals(11, v011.versionCode)
        assertNotNull(v011.sections.firstOrNull())
        assertTrue(
            "Google Play v0.0.11 notes must be <= 500 chars, was ${ReleaseNotesRegistry.GOOGLE_PLAY_V011_NOTES.length}",
            ReleaseNotesRegistry.GOOGLE_PLAY_V011_NOTES.length <= 500
        )
    }
}
