package com.example

import com.example.data.markdown.MarkdownBlock
import com.example.data.markdown.MarkdownInline
import com.example.data.markdown.MarkdownParser
import com.example.data.model.AiModelLabelFormatter
import com.example.data.model.CustomAiProvider
import com.example.data.model.DailyEntry
import com.example.data.model.ReleaseNotesRegistry
import com.example.data.model.TemperatureCheck
import com.example.ui.SonderUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SonderV007UnitTest {

    @Test
    fun geminiPreset_replacedHydrogenWithHelium() {
        val presets = CustomAiProvider.GEMINI.presetModels
        assertEquals("gemini-4-helium", presets.first())
        assertFalse(presets.contains("gemini-4-hydrogen"))
        assertEquals("Gemini 4 Helium", AiModelLabelFormatter.formatCustomModelId("gemini-4-helium"))
    }

    @Test
    fun recentFeelingsAndFactors_sharedNewestFirstDeduplicatedAndCappedAt8() {
        val checkOlder = TemperatureCheck(
            id = "c1",
            dateKey = "2026-12-19",
            loggedAtMillis = 1_000L,
            moodLevel = 3,
            temperature = 5,
            feelings = listOf("Calm", "Grateful", "Tired", "Hopeful", "Restless"),
            factors = listOf("Sleep", "Work", "Coffee", "Nature", "Reading"),
            note = ""
        )
        val eodMid = DailyEntry(
            dateKey = "2026-12-20",
            overallMoodLevel = 4,
            overallFeelings = listOf("calm", "Inspired", "Joyful", "Focused", "Tender"),
            factors = listOf("sleep", "Family", "Music", "Exercise", "Therapy"),
            reflectionNote = "",
            aiSummary = "",
            createdAtMillis = 2_000L,
            updatedAtMillis = 2_000L
        )
        val checkNewest = TemperatureCheck(
            id = "c2",
            dateKey = "2026-12-21",
            loggedAtMillis = 3_000L,
            moodLevel = 5,
            temperature = 7,
            feelings = listOf("Radiant", "Peaceful"),
            factors = listOf("Walk", "Friends"),
            note = ""
        )
        val state = SonderUiState(
            allCheckIns = listOf(checkOlder, checkNewest),
            allDailyEntries = listOf(eodMid)
        )

        val recentFeelings = state.recentFeelings
        assertEquals(8, recentFeelings.size)
        assertEquals(
            listOf("Radiant", "Peaceful", "calm", "Inspired", "Joyful", "Focused", "Tender", "Grateful"),
            recentFeelings
        )

        val recentFactors = state.recentFactors
        assertEquals(8, recentFactors.size)
        assertEquals(
            listOf("Walk", "Friends", "sleep", "Family", "Music", "Exercise", "Therapy", "Work"),
            recentFactors
        )
    }

    @Test
    fun markdownParser_parsesRichBlocksInlinesAndSafeLinks() {
        val md = """
            # Reflection
            Feeling **calm** and *steady*, even ***hopeful*** with `breath` and [Guide](https://example.com/guide).
            Unsafe [skip](javascript:alert(1)).

            - First item
            - Second item

            1. Step one
            2. Step two

            > Take a slow breath.

            ```kotlin
            val mood = "steady"
            ```

            ---
        """.trimIndent()

        val blocks = MarkdownParser.parse(md)
        assertTrue(blocks[0] is MarkdownBlock.Heading)
        assertEquals(1, (blocks[0] as MarkdownBlock.Heading).level)

        val para = blocks[1] as MarkdownBlock.Paragraph
        assertTrue(para.inlines.any { it is MarkdownInline.Bold })
        assertTrue(para.inlines.any { it is MarkdownInline.Italic })
        assertTrue(para.inlines.any { it is MarkdownInline.BoldItalic })
        assertTrue(para.inlines.any { it is MarkdownInline.InlineCode && it.code == "breath" })
        assertTrue(para.inlines.any { it is MarkdownInline.Link && it.url == "https://example.com/guide" })
        assertFalse(para.inlines.any { it is MarkdownInline.Link && it.url.startsWith("javascript:") })

        assertTrue(blocks.any { it is MarkdownBlock.UnorderedList && it.items.size == 2 })
        assertTrue(blocks.any { it is MarkdownBlock.OrderedList && it.items.size == 2 })
        assertTrue(blocks.any { it is MarkdownBlock.Blockquote })
        assertTrue(blocks.any { it is MarkdownBlock.CodeBlock && it.language == "kotlin" })
        assertTrue(blocks.any { it is MarkdownBlock.HorizontalRule })
    }

    @Test
    fun markdownParser_handlesPartialStreamingSafely() {
        val streaming = "You sound **really thoughtful\n\n```text\nbreathe in"
        val blocks = MarkdownParser.parse(streaming)
        assertEquals(2, blocks.size)
        assertTrue(blocks[0] is MarkdownBlock.Paragraph)
        assertTrue(blocks[1] is MarkdownBlock.CodeBlock)
    }

    @Test
    fun releaseNotesRegistry_containsAllVersionsOrderedNewestFirstAndPlayNotesUnder500Chars() {
        val versions = ReleaseNotesRegistry.allVersions.map { it.versionName }
        assertEquals(
            listOf("0.0.12", "0.0.11", "0.0.10", "0.0.7", "0.0.6", "0.0.5", "0.0.4", "0.0.3", "0.0.2", "0.0.1"),
            versions
        )
        assertEquals("0.0.7", ReleaseNotesRegistry.currentVersion("0.0.7").versionName)
        assertEquals(
            listOf("0.0.12", "0.0.11", "0.0.10", "0.0.6", "0.0.5", "0.0.4", "0.0.3", "0.0.2", "0.0.1"),
            ReleaseNotesRegistry.previousVersions("0.0.7").map { it.versionName }
        )
        ReleaseNotesRegistry.allVersions.forEach { entry ->
            assertTrue("Missing summary for ${entry.versionName}", entry.summary.isNotBlank())
        }
        assertTrue(
            "Google Play notes must be <= 500 chars, was ${ReleaseNotesRegistry.GOOGLE_PLAY_V007_NOTES.length}",
            ReleaseNotesRegistry.GOOGLE_PLAY_V007_NOTES.length <= 500
        )
    }
}
