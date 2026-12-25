package com.example

import com.example.data.ai.NanoAvailability
import com.example.data.backup.AutoBackupEngine
import com.example.data.backup.AutoBackupFileRef
import com.example.data.model.AiEngineMode
import com.example.data.model.AiEngineSource
import com.example.data.model.AiModelLabelFormatter
import com.example.data.model.AutoBackupFrequency
import com.example.data.model.AutoBackupRetentionMode
import com.example.data.model.AutoBackupSettings
import com.example.data.model.CustomAiProvider
import com.example.data.model.CustomProviderConfig
import com.example.data.model.TrendInsight
import com.example.data.model.UserPreferences
import com.example.ui.SonderUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime

class SonderV006UnitTest {

    @Test
    fun aiNamingConsistency_allUiBadgesFollowAgentAndSimpleModelPattern() {
        val geminiConfig = CustomProviderConfig(
            provider = CustomAiProvider.GEMINI,
            modelId = "gemini-4-hydrogen",
            hasApiKey = true
        )
        val state = SonderUiState(
            preferences = UserPreferences(
                aiEngineMode = AiEngineMode.CUSTOM_BYOK,
                aiAssistantName = "Sonder",
                activeCustomProvider = CustomAiProvider.GEMINI,
                customProviders = mapOf(CustomAiProvider.GEMINI to geminiConfig)
            ),
            trendInsight = TrendInsight(
                engineSource = AiEngineSource.CUSTOM_BYOK,
                overview = "Warm summary",
                emotionalPatterns = listOf("Pattern"),
                factorConnections = listOf("Factor"),
                assessmentNote = "Note",
                selfCareAdvice = listOf("Rest"),
                customModelLabel = AiModelLabelFormatter.simpleModelName(
                    AiEngineSource.CUSTOM_BYOK,
                    "gemini-4-hydrogen"
                )
            )
        )

        assertEquals("Sonder (Gemini 4 Hydrogen)", state.activeAiBadgeText)
        assertEquals("Sonder (Gemini 4 Hydrogen)", state.activeCustomBadgeText)
        assertEquals("Sonder (Gemini 4 Hydrogen)", state.activeConversationSpeakerLabel)
        assertEquals("Sonder (Gemini 4 Hydrogen)", state.activeTrendInsightBadgeText)
    }

    @Test
    fun aiNamingConsistency_customAgentNameAndLocalEnginesMatchFormat() {
        val nanoState = SonderUiState(
            preferences = UserPreferences(
                aiEngineMode = AiEngineMode.AUTO_ON_DEVICE_FIRST,
                aiAssistantName = "Lyra"
            ),
            nanoAvailability = NanoAvailability.Available
        )
        assertEquals("Lyra (Gemini Nano)", nanoState.activeAiBadgeText)
        assertEquals("Lyra (Gemini Nano)", nanoState.activeConversationSpeakerLabel)
        assertEquals("Lyra (Gemini Nano)", nanoState.activeTrendInsightBadgeText)

        val offlineState = nanoState.copy(
            nanoAvailability = NanoAvailability.Unavailable("Unsupported"),
            trendInsight = TrendInsight(
                engineSource = AiEngineSource.LOCAL_ADAPTIVE,
                overview = "Summary",
                emotionalPatterns = emptyList(),
                factorConnections = emptyList(),
                assessmentNote = "",
                selfCareAdvice = emptyList()
            )
        )
        assertEquals("Lyra (Setup Required)", offlineState.activeAiBadgeText)
        assertEquals("Lyra (Smart Local Guide)", offlineState.activeTrendInsightBadgeText)
    }

    @Test
    fun autoBackupFrequencyAndSettings_computeIntervalsAndSummaries() {
        assertEquals(1, AutoBackupFrequency.DAILY.effectiveIntervalDays(10))
        assertEquals(7, AutoBackupFrequency.WEEKLY.effectiveIntervalDays(10))
        assertEquals(30, AutoBackupFrequency.MONTHLY.effectiveIntervalDays(10))
        assertEquals(12, AutoBackupFrequency.CUSTOM_DAYS.effectiveIntervalDays(12))
        assertEquals(1, AutoBackupFrequency.CUSTOM_DAYS.effectiveIntervalDays(0))
        assertEquals(365, AutoBackupFrequency.CUSTOM_DAYS.effectiveIntervalDays(999))
        assertEquals("Every 5 days", AutoBackupFrequency.CUSTOM_DAYS.displayLabel(5))

        val disabled = AutoBackupSettings(enabled = false)
        assertEquals("Off", disabled.summaryLabel())

        val enabledEncrypted = AutoBackupSettings(
            enabled = true,
            frequency = AutoBackupFrequency.WEEKLY,
            encrypted = true
        )
        assertEquals("Weekly · Encrypted", enabledEncrypted.summaryLabel())

        val enabledCustomUnencrypted = AutoBackupSettings(
            enabled = true,
            frequency = AutoBackupFrequency.CUSTOM_DAYS,
            customIntervalDays = 3,
            encrypted = false
        )
        assertEquals("Every 3 days · Unencrypted", enabledCustomUnencrypted.summaryLabel())
    }

    @Test
    fun autoBackupPruning_keepsNewestNAndIgnoresUnrelatedFiles() {
        val sampleName = AutoBackupEngine.buildAutoBackupFileName(
            encrypted = true,
            now = LocalDateTime.of(2026, 12, 16, 14, 30, 0)
        )
        assertEquals("Sonder_AutoBackup_Encrypted_2026-12-16_143000.sonderbackup", sampleName)
        assertTrue(AutoBackupEngine.isAutoBackupFileName(sampleName))
        assertFalse(AutoBackupEngine.isAutoBackupFileName("Sonder_Backup_Encrypted_12-16-2026.sonderbackup"))
        assertFalse(AutoBackupEngine.isAutoBackupFileName("notes.txt"))

        val files = listOf(
            AutoBackupFileRef("Sonder_AutoBackup_Encrypted_2026-12-10_080000.sonderbackup", 100L),
            AutoBackupFileRef("Sonder_AutoBackup_Encrypted_2026-12-11_080000.sonderbackup", 200L),
            AutoBackupFileRef("Sonder_AutoBackup_Encrypted_2026-12-12_080000.sonderbackup", 300L),
            AutoBackupFileRef("Sonder_AutoBackup_Encrypted_2026-12-13_080000.sonderbackup", 400L),
            AutoBackupFileRef("Sonder_AutoBackup_Encrypted_2026-12-14_080000.sonderbackup", 500L),
            AutoBackupFileRef("Sonder_AutoBackup_Encrypted_2026-12-15_080000.sonderbackup", 600L),
            AutoBackupFileRef("Sonder_AutoBackup_Encrypted_2026-12-16_080000.sonderbackup", 700L),
            AutoBackupFileRef("Sonder_Backup_Encrypted_12-01-2026.sonderbackup", 50L),
            AutoBackupFileRef("readme.txt", 10L)
        )

        val toPruneFive = AutoBackupEngine.selectFilesToPrune(
            files = files,
            retentionMode = AutoBackupRetentionMode.KEEP_LAST_N,
            retentionCount = 5
        )
        assertEquals(2, toPruneFive.size)
        assertEquals(
            listOf(
                "Sonder_AutoBackup_Encrypted_2026-12-11_080000.sonderbackup",
                "Sonder_AutoBackup_Encrypted_2026-12-10_080000.sonderbackup"
            ),
            toPruneFive.map { it.name }
        )

        val toPruneAll = AutoBackupEngine.selectFilesToPrune(
            files = files,
            retentionMode = AutoBackupRetentionMode.KEEP_ALL,
            retentionCount = 5
        )
        assertTrue(toPruneAll.isEmpty())
    }
}
