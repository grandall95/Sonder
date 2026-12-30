package com.example.data

import android.content.Context
import com.example.data.backup.BackupManager
import com.example.data.backup.BackupRestoreSummary
import com.example.data.export.WellnessReportPayload
import com.example.data.local.FeelingsCatalogRepository
import com.example.data.local.PreferencesRepository
import com.example.data.local.SonderDatabase
import com.example.data.local.toDomain
import com.example.data.local.toEntity
import com.example.data.model.AiEngineSource
import com.example.data.model.AiModelLabelFormatter
import com.example.data.model.AssessmentQuestions
import com.example.data.model.AssessmentType
import com.example.data.model.BackupRestoreConflictMode
import com.example.data.model.CustomItem
import com.example.data.model.CustomItemType
import com.example.data.model.DailyEntry
import com.example.data.model.ExportContentType
import com.example.data.model.ExportDateFilter
import com.example.data.model.FeelingItem
import com.example.data.model.JournalChatMessage
import com.example.data.model.JournalEntry
import com.example.data.model.JournalPromptResponse
import com.example.data.model.JournalStyle
import com.example.data.model.ResolvedExportWindow
import com.example.data.model.TemperatureCheck
import com.example.data.model.WellnessAssessment
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.UUID

class SonderRepository(context: Context) {

    private val dao = SonderDatabase.getInstance(context).dao()
    val catalogRepository = FeelingsCatalogRepository(context)

    private val dateFormatter = DateTimeFormatter.ISO_LOCAL_DATE

    fun todayKey(): String = LocalDate.now().format(dateFormatter)

    val allCheckIns: Flow<List<TemperatureCheck>> =
        dao.observeAllCheckIns().map { list -> list.map { it.toDomain() } }

    fun observeCheckInsForDate(dateKey: String): Flow<List<TemperatureCheck>> =
        dao.observeCheckInsForDate(dateKey).map { list -> list.map { it.toDomain() } }

    val allDailyEntries: Flow<List<DailyEntry>> =
        dao.observeAllDailyEntries().map { list -> list.map { it.toDomain() } }

    fun observeDailyEntry(dateKey: String): Flow<DailyEntry?> =
        dao.observeDailyEntry(dateKey).map { it?.toDomain() }

    val allJournalEntries: Flow<List<JournalEntry>> =
        dao.observeAllJournalEntries().map { list -> list.map { it.toDomain() } }

    val allChatMessages: Flow<List<JournalChatMessage>> =
        dao.observeAllChatMessages().map { list -> list.map { it.toDomain() } }

    fun observeChatMessagesForEntry(entryId: String): Flow<List<JournalChatMessage>> =
        dao.observeChatMessagesForEntry(entryId).map { list -> list.map { it.toDomain() } }

    val allAssessments: Flow<List<WellnessAssessment>> =
        dao.observeAllAssessments().map { list -> list.map { it.toDomain() } }

    val customItems: Flow<List<CustomItem>> =
        dao.observeCustomItems().map { list -> list.map { it.toDomain() } }

    suspend fun loadBundledFeelings(): List<FeelingItem> = catalogRepository.loadCatalog()

    suspend fun saveTemperatureCheck(
        moodLevel: Int,
        temperature: Int,
        feelings: List<String>,
        factors: List<String>,
        note: String,
        dateKey: String = todayKey()
    ): TemperatureCheck {
        val check = TemperatureCheck(
            id = "ci_${UUID.randomUUID().toString().replace("-", "").take(16)}",
            dateKey = dateKey,
            moodLevel = moodLevel.coerceIn(1, 5),
            temperature = temperature.coerceIn(1, 10),
            feelings = feelings.distinct().take(40),
            factors = factors.distinct().take(20),
            note = note.trim().take(2000),
            loggedAtMillis = System.currentTimeMillis()
        )
        dao.upsertCheckIn(check.toEntity())
        return check
    }

    suspend fun deleteTemperatureCheck(id: String) {
        dao.deleteCheckIn(id)
    }

    suspend fun saveEndOfDayEntry(
        dateKey: String,
        overallMoodLevel: Int,
        overallFeelings: List<String>,
        factors: List<String>,
        reflectionNote: String
    ): DailyEntry {
        val now = System.currentTimeMillis()
        val existing = dao.getDailyEntry(dateKey)?.toDomain()
        val entry = DailyEntry(
            dateKey = dateKey,
            overallMoodLevel = overallMoodLevel.coerceIn(1, 5),
            overallFeelings = overallFeelings.distinct().take(40),
            factors = factors.distinct().take(20),
            reflectionNote = reflectionNote.trim().take(5000),
            aiSummary = existing?.aiSummary.orEmpty(),
            createdAtMillis = existing?.createdAtMillis ?: now,
            updatedAtMillis = now,
            aiSummaryPromptUsed = existing?.aiSummaryPromptUsed,
            aiSummarySentData = existing?.aiSummarySentData,
            aiSummaryEngineSource = existing?.aiSummaryEngineSource,
            aiSummaryModelLabel = existing?.aiSummaryModelLabel
        )
        dao.upsertDailyEntry(entry.toEntity())
        return entry
    }

    suspend fun updateDailyAiSummary(
        dateKey: String,
        aiSummary: String,
        promptUsed: String? = null,
        sentContextData: String? = null,
        engineSource: String? = null,
        modelLabel: String? = null
    ) {
        val now = System.currentTimeMillis()
        val existing = dao.getDailyEntry(dateKey)?.toDomain()
        val updated = existing?.copy(
            aiSummary = aiSummary.trim().take(4000),
            updatedAtMillis = now,
            aiSummaryPromptUsed = promptUsed,
            aiSummarySentData = sentContextData,
            aiSummaryEngineSource = engineSource,
            aiSummaryModelLabel = modelLabel
        ) ?: DailyEntry(
            dateKey = dateKey,
            overallMoodLevel = 3,
            overallFeelings = emptyList(),
            factors = emptyList(),
            reflectionNote = "",
            aiSummary = aiSummary.trim().take(4000),
            createdAtMillis = now,
            updatedAtMillis = now,
            aiSummaryPromptUsed = promptUsed,
            aiSummarySentData = sentContextData,
            aiSummaryEngineSource = engineSource,
            aiSummaryModelLabel = modelLabel
        )
        dao.upsertDailyEntry(updated.toEntity())
    }

    // --- Multi-Entry, Multi-Style Journal CRUD ---

    suspend fun createJournalEntry(
        dateKey: String,
        style: JournalStyle,
        title: String = "",
        bodyText: String = "",
        promptResponses: List<JournalPromptResponse> = emptyList()
    ): JournalEntry {
        val now = System.currentTimeMillis()
        val defaultTitle = title.trim().ifBlank {
            when (style) {
                JournalStyle.CONVERSATIONAL -> "Guided Reflection"
                JournalStyle.OPEN_ENDED -> "Open Reflection"
                JournalStyle.PROMPT_BASED -> "Prompted Reflection"
            }
        }
        val entry = JournalEntry(
            id = "je_${UUID.randomUUID().toString().replace("-", "").take(16)}",
            dateKey = dateKey,
            style = style,
            title = defaultTitle,
            bodyText = bodyText.trim(),
            promptResponses = promptResponses,
            createdAtMillis = now,
            updatedAtMillis = now
        )
        dao.upsertJournalEntry(entry.toEntity())
        return entry
    }

    suspend fun updateJournalEntry(entry: JournalEntry): JournalEntry {
        val updated = entry.copy(
            title = entry.title.trim(),
            bodyText = entry.bodyText.trim(),
            updatedAtMillis = System.currentTimeMillis()
        )
        dao.upsertJournalEntry(updated.toEntity())
        return updated
    }

    suspend fun deleteJournalEntry(entryId: String) {
        dao.deleteChatMessagesForEntry(entryId)
        dao.deleteJournalEntry(entryId)
    }

    suspend fun getJournalEntriesForDate(dateKey: String): List<JournalEntry> =
        dao.getJournalEntriesForDate(dateKey).map { it.toDomain() }

    suspend fun getJournalEntry(entryId: String): JournalEntry? =
        dao.getJournalEntry(entryId)?.toDomain()

    suspend fun appendChatMessage(
        entryId: String,
        dateKey: String,
        role: String,
        engineSource: AiEngineSource,
        text: String,
        modelLabel: String = "",
        promptUsed: String? = null,
        sentContextData: String? = null
    ): JournalChatMessage {
        val now = System.currentTimeMillis()
        val msg = JournalChatMessage(
            id = "msg_${UUID.randomUUID().toString().replace("-", "").take(16)}",
            entryId = entryId,
            dateKey = dateKey,
            role = role,
            engineSource = engineSource,
            modelLabel = modelLabel.trim(),
            text = text.trim(),
            createdAtMillis = now,
            promptUsed = promptUsed,
            sentContextData = sentContextData
        )
        dao.upsertChatMessage(msg.toEntity())
        // Bump parent journal entry's updatedAtMillis so previews and ordering stay accurate
        dao.getJournalEntry(entryId)?.let { parent ->
            dao.upsertJournalEntry(parent.copy(updatedAtMillis = now))
        }
        return msg
    }

    suspend fun getChatMessagesForEntry(entryId: String): List<JournalChatMessage> =
        dao.getChatMessagesForEntry(entryId).map { it.toDomain() }

    suspend fun getChatMessages(dateKey: String): List<JournalChatMessage> =
        dao.getChatMessages(dateKey).map { it.toDomain() }

    suspend fun getRecentModelMessages(limit: Int = 12): List<JournalChatMessage> =
        dao.getRecentModelMessages(limit).map { it.toDomain() }

    suspend fun saveAssessment(
        type: AssessmentType,
        answers: List<Int>,
        difficultyAnswer: Int?
    ): WellnessAssessment {
        val total = answers.sum()
        val band = AssessmentQuestions.severityBand(type, total)
        val assessment = WellnessAssessment(
            id = "${type.name.lowercase()}_${UUID.randomUUID().toString().replace("-", "").take(14)}",
            type = type,
            answers = answers,
            difficultyAnswer = difficultyAnswer,
            totalScore = total,
            severityBand = band,
            completedAtMillis = System.currentTimeMillis()
        )
        dao.upsertAssessment(assessment.toEntity())
        return assessment
    }

    suspend fun addCustomItem(
        itemType: CustomItemType,
        name: String,
        definition: String
    ): CustomItem {
        val item = CustomItem(
            id = "custom_${UUID.randomUUID().toString().replace("-", "").take(14)}",
            itemType = itemType,
            name = name.trim().take(80),
            definition = definition.trim().take(400),
            createdAtMillis = System.currentTimeMillis()
        )
        dao.upsertCustomItem(item.toEntity())
        return item
    }

    /**
     * Updates a custom feeling or factor in the picker catalog only.
     * Existing check-ins and daily entries intentionally retain their original logged labels.
     */
    suspend fun updateCustomItem(
        id: String,
        name: String,
        definition: String
    ): Result<CustomItem> = runCatching {
        val cleanName = name.trim().take(80)
        require(cleanName.isNotEmpty()) { "Name cannot be empty." }
        val existing = dao.getAllCustomItems().firstOrNull { it.id == id }
            ?: error("Custom item not found.")
        val duplicate = dao.getAllCustomItems().any {
            it.id != id &&
                it.itemType == existing.itemType &&
                it.name.equals(cleanName, ignoreCase = true)
        }
        require(!duplicate) { "A custom item named \"$cleanName\" already exists." }
        val updated = existing.copy(
            name = cleanName,
            definition = definition.trim().take(400)
        )
        dao.upsertCustomItem(updated)
        updated.toDomain()
    }

    /**
     * Deletes a custom feeling or factor from the picker catalog only.
     * Historical check-ins and daily entries remain untouched.
     */
    suspend fun deleteCustomItem(id: String) {
        dao.deleteCustomItem(id)
    }

    suspend fun createFullBackupJson(
        prefsRepository: PreferencesRepository,
        encrypted: Boolean,
        passphrase: String?,
        includeApiKeys: Boolean
    ): String = BackupManager.createBackupJson(
        dao = dao,
        prefsRepository = prefsRepository,
        encrypted = encrypted,
        passphrase = passphrase,
        includeApiKeys = includeApiKeys
    )

    suspend fun restoreFullBackup(
        rawJson: String,
        passphrase: String?,
        conflictMode: BackupRestoreConflictMode,
        prefsRepository: PreferencesRepository
    ): BackupRestoreSummary = BackupManager.restoreBackup(
        rawJson = rawJson,
        passphrase = passphrase,
        conflictMode = conflictMode,
        dao = dao,
        prefsRepository = prefsRepository
    )

    suspend fun buildReportPayload(
        filter: ExportDateFilter,
        contentType: ExportContentType,
        aiAssistantName: String = AiModelLabelFormatter.DEFAULT_AI_NAME,
        userName: String = ""
    ): Pair<ResolvedExportWindow, WellnessReportPayload> {
        val earliestDate = findEarliestDate(contentType)
        val window = filter.resolve(earliestAvailableDate = earliestDate)
        val exportedNow = System.currentTimeMillis()
        val cleanAiName = AiModelLabelFormatter.sanitizeAiName(aiAssistantName)
        val cleanUserName = com.example.data.model.PersonalizationFormatter.sanitizeUserName(userName)

        val payload = when (contentType) {
            ExportContentType.JOURNAL_AND_MOODS -> {
                val checkIns = dao.getCheckInsInRange(window.startKey, window.endKey).map { it.toDomain() }
                val dailyEntries = dao.getDailyEntriesInRange(window.startKey, window.endKey).map { it.toDomain() }
                val journalEntries = dao.getJournalEntriesInRange(window.startKey, window.endKey)
                    .map { it.toDomain() }
                    .groupBy { it.dateKey }
                val chats = dao.getChatMessagesInRange(window.startKey, window.endKey)
                    .map { it.toDomain() }
                    .groupBy { it.dateKey }
                WellnessReportPayload(
                    contentType = ExportContentType.JOURNAL_AND_MOODS,
                    rangeLabel = window.displayLabel,
                    dateRangeDisplay = window.dateRangeDisplay,
                    exportedAtMillis = exportedNow,
                    aiAssistantName = cleanAiName,
                    userName = cleanUserName,
                    checkIns = checkIns,
                    dailyEntries = dailyEntries,
                    journalEntriesByDate = journalEntries,
                    chatMessagesByDate = chats,
                    assessments = emptyList()
                )
            }
            ExportContentType.SCREENINGS_ONLY -> {
                val assessments = dao.getAssessmentsInRange(window.startMillis, window.endMillis)
                    .map { it.toDomain() }
                WellnessReportPayload(
                    contentType = ExportContentType.SCREENINGS_ONLY,
                    rangeLabel = window.displayLabel,
                    dateRangeDisplay = window.dateRangeDisplay,
                    exportedAtMillis = exportedNow,
                    aiAssistantName = cleanAiName,
                    userName = cleanUserName,
                    checkIns = emptyList(),
                    dailyEntries = emptyList(),
                    journalEntriesByDate = emptyMap(),
                    chatMessagesByDate = emptyMap(),
                    assessments = assessments
                )
            }
        }
        return window to payload
    }

    private suspend fun findEarliestDate(contentType: ExportContentType): LocalDate? {
        val zone = ZoneId.systemDefault()
        return when (contentType) {
            ExportContentType.JOURNAL_AND_MOODS -> {
                val keys = buildList {
                    dao.getAllCheckIns().firstOrNull()?.dateKey?.let { add(it) }
                    dao.getAllDailyEntries().firstOrNull()?.dateKey?.let { add(it) }
                    dao.getAllJournalEntries().firstOrNull()?.dateKey?.let { add(it) }
                    dao.getAllChatMessages().firstOrNull()?.dateKey?.let { add(it) }
                }
                keys.mapNotNull { runCatching { LocalDate.parse(it) }.getOrNull() }.minOrNull()
            }
            ExportContentType.SCREENINGS_ONLY -> {
                dao.getAllAssessments().firstOrNull()?.completedAtMillis?.let {
                    Instant.ofEpochMilli(it).atZone(zone).toLocalDate()
                }
            }
        }
    }
}
