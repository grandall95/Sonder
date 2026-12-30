package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.model.AiEngineSource
import com.example.data.model.AssessmentType
import com.example.data.model.CustomItem
import com.example.data.model.CustomItemType
import com.example.data.model.DailyEntry
import com.example.data.model.JournalChatMessage
import com.example.data.model.JournalEntry
import com.example.data.model.JournalPromptResponse
import com.example.data.model.JournalStyle
import com.example.data.model.TemperatureCheck
import com.example.data.model.WellnessAssessment
import kotlinx.coroutines.flow.Flow
import org.json.JSONArray
import org.json.JSONObject

@Entity(tableName = "check_ins")
data class CheckInEntity(
    @PrimaryKey val id: String,
    val dateKey: String,
    val moodLevel: Int,
    val temperature: Int,
    val feelingsJson: String,
    val factorsJson: String,
    val note: String,
    val loggedAtMillis: Long
)

@Entity(tableName = "daily_entries")
data class DailyEntryEntity(
    @PrimaryKey val dateKey: String,
    val overallMoodLevel: Int,
    val overallFeelingsJson: String,
    val factorsJson: String,
    val reflectionNote: String,
    val aiSummary: String,
    val createdAtMillis: Long,
    val updatedAtMillis: Long,
    val aiSummaryPromptUsed: String? = null,
    val aiSummarySentData: String? = null,
    val aiSummaryEngineSource: String? = null,
    val aiSummaryModelLabel: String? = null
)

@Entity(tableName = "journal_entries")
data class JournalEntryEntity(
    @PrimaryKey val id: String,
    val dateKey: String,
    val style: String,
    val title: String,
    val bodyText: String,
    val promptsJson: String,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
)

@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey val id: String,
    val entryId: String = "",
    val dateKey: String,
    val role: String,
    val engineSource: String,
    val modelLabel: String = "",
    val text: String,
    val createdAtMillis: Long,
    val promptUsed: String? = null,
    val sentContextData: String? = null
)

@Entity(tableName = "assessments")
data class AssessmentEntity(
    @PrimaryKey val id: String,
    val type: String,
    val answersJson: String,
    val difficultyAnswer: Int?,
    val totalScore: Int,
    val severityBand: String,
    val completedAtMillis: Long
)

@Entity(tableName = "custom_items")
data class CustomItemEntity(
    @PrimaryKey val id: String,
    val itemType: String,
    val name: String,
    val definition: String,
    val createdAtMillis: Long
)

@Dao
interface SonderDao {
    @Query("SELECT * FROM check_ins ORDER BY loggedAtMillis DESC")
    fun observeAllCheckIns(): Flow<List<CheckInEntity>>

    @Query("SELECT * FROM check_ins WHERE dateKey = :dateKey ORDER BY loggedAtMillis ASC")
    fun observeCheckInsForDate(dateKey: String): Flow<List<CheckInEntity>>

    @Query("SELECT * FROM check_ins WHERE dateKey >= :startDateKey AND dateKey <= :endDateKey ORDER BY loggedAtMillis ASC")
    suspend fun getCheckInsInRange(startDateKey: String, endDateKey: String): List<CheckInEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCheckIn(entity: CheckInEntity)

    @Query("DELETE FROM check_ins WHERE id = :id")
    suspend fun deleteCheckIn(id: String)

    @Query("SELECT * FROM daily_entries ORDER BY dateKey DESC")
    fun observeAllDailyEntries(): Flow<List<DailyEntryEntity>>

    @Query("SELECT * FROM daily_entries WHERE dateKey = :dateKey LIMIT 1")
    fun observeDailyEntry(dateKey: String): Flow<DailyEntryEntity?>

    @Query("SELECT * FROM daily_entries WHERE dateKey = :dateKey LIMIT 1")
    suspend fun getDailyEntry(dateKey: String): DailyEntryEntity?

    @Query("SELECT * FROM daily_entries WHERE dateKey >= :startDateKey AND dateKey <= :endDateKey ORDER BY dateKey ASC")
    suspend fun getDailyEntriesInRange(startDateKey: String, endDateKey: String): List<DailyEntryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDailyEntry(entity: DailyEntryEntity)

    // --- Journal Entries (v0.0.5 Multi-Entry & Multi-Style) ---

    @Query("SELECT * FROM journal_entries ORDER BY dateKey DESC, createdAtMillis DESC")
    fun observeAllJournalEntries(): Flow<List<JournalEntryEntity>>

    @Query("SELECT * FROM journal_entries WHERE dateKey = :dateKey ORDER BY createdAtMillis DESC")
    fun observeJournalEntriesForDate(dateKey: String): Flow<List<JournalEntryEntity>>

    @Query("SELECT * FROM journal_entries WHERE dateKey = :dateKey ORDER BY createdAtMillis ASC")
    suspend fun getJournalEntriesForDate(dateKey: String): List<JournalEntryEntity>

    @Query("SELECT * FROM journal_entries WHERE dateKey >= :startDateKey AND dateKey <= :endDateKey ORDER BY dateKey ASC, createdAtMillis ASC")
    suspend fun getJournalEntriesInRange(startDateKey: String, endDateKey: String): List<JournalEntryEntity>

    @Query("SELECT * FROM journal_entries WHERE id = :id LIMIT 1")
    suspend fun getJournalEntry(id: String): JournalEntryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertJournalEntry(entity: JournalEntryEntity)

    @Query("DELETE FROM journal_entries WHERE id = :id")
    suspend fun deleteJournalEntry(id: String)

    @Query("SELECT * FROM journal_entries ORDER BY createdAtMillis ASC")
    suspend fun getAllJournalEntries(): List<JournalEntryEntity>

    @Query("DELETE FROM journal_entries")
    suspend fun clearAllJournalEntries()

    // --- Chat Messages ---

    @Query("SELECT * FROM chat_messages ORDER BY createdAtMillis ASC")
    fun observeAllChatMessages(): Flow<List<ChatMessageEntity>>

    @Query("SELECT * FROM chat_messages WHERE entryId = :entryId ORDER BY createdAtMillis ASC")
    fun observeChatMessagesForEntry(entryId: String): Flow<List<ChatMessageEntity>>

    @Query("SELECT * FROM chat_messages WHERE entryId = :entryId ORDER BY createdAtMillis ASC")
    suspend fun getChatMessagesForEntry(entryId: String): List<ChatMessageEntity>

    @Query("SELECT * FROM chat_messages WHERE dateKey = :dateKey ORDER BY createdAtMillis ASC")
    fun observeChatMessages(dateKey: String): Flow<List<ChatMessageEntity>>

    @Query("SELECT * FROM chat_messages WHERE dateKey = :dateKey ORDER BY createdAtMillis ASC")
    suspend fun getChatMessages(dateKey: String): List<ChatMessageEntity>

    @Query("SELECT * FROM chat_messages WHERE dateKey >= :startDateKey AND dateKey <= :endDateKey ORDER BY createdAtMillis ASC")
    suspend fun getChatMessagesInRange(startDateKey: String, endDateKey: String): List<ChatMessageEntity>

    @Query("SELECT * FROM chat_messages WHERE role = 'model' ORDER BY createdAtMillis DESC LIMIT :limit")
    suspend fun getRecentModelMessages(limit: Int = 12): List<ChatMessageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertChatMessage(entity: ChatMessageEntity)

    @Query("DELETE FROM chat_messages WHERE entryId = :entryId")
    suspend fun deleteChatMessagesForEntry(entryId: String)

    @Query("DELETE FROM chat_messages WHERE dateKey = :dateKey")
    suspend fun clearChatMessages(dateKey: String)

    @Query("SELECT * FROM assessments ORDER BY completedAtMillis DESC")
    fun observeAllAssessments(): Flow<List<AssessmentEntity>>

    @Query("SELECT * FROM assessments WHERE completedAtMillis >= :startMillis AND completedAtMillis <= :endMillis ORDER BY completedAtMillis ASC")
    suspend fun getAssessmentsInRange(startMillis: Long, endMillis: Long): List<AssessmentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAssessment(entity: AssessmentEntity)

    @Query("SELECT * FROM custom_items ORDER BY name COLLATE NOCASE ASC")
    fun observeCustomItems(): Flow<List<CustomItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCustomItem(entity: CustomItemEntity)

    @Query("DELETE FROM custom_items WHERE id = :id")
    suspend fun deleteCustomItem(id: String)

    @Query("SELECT * FROM check_ins ORDER BY loggedAtMillis ASC")
    suspend fun getAllCheckIns(): List<CheckInEntity>

    @Query("SELECT * FROM daily_entries ORDER BY dateKey ASC")
    suspend fun getAllDailyEntries(): List<DailyEntryEntity>

    @Query("SELECT * FROM chat_messages ORDER BY createdAtMillis ASC")
    suspend fun getAllChatMessages(): List<ChatMessageEntity>

    @Query("SELECT * FROM assessments ORDER BY completedAtMillis ASC")
    suspend fun getAllAssessments(): List<AssessmentEntity>

    @Query("SELECT * FROM custom_items ORDER BY createdAtMillis ASC")
    suspend fun getAllCustomItems(): List<CustomItemEntity>

    @Query("DELETE FROM check_ins")
    suspend fun clearAllCheckIns()

    @Query("DELETE FROM daily_entries")
    suspend fun clearAllDailyEntries()

    @Query("DELETE FROM chat_messages")
    suspend fun clearAllChatMessages()

    @Query("DELETE FROM assessments")
    suspend fun clearAllAssessments()

    @Query("DELETE FROM custom_items")
    suspend fun clearAllCustomItems()
}

@Database(
    entities = [
        CheckInEntity::class,
        DailyEntryEntity::class,
        JournalEntryEntity::class,
        ChatMessageEntity::class,
        AssessmentEntity::class,
        CustomItemEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class SonderDatabase : RoomDatabase() {
    abstract fun dao(): SonderDao

    companion object {
        /**
         * Lossless schema migration from v0.0.4 (version 1) to v0.0.5 (version 2):
         * - Creates `journal_entries` table for Conversational, Open-Ended, and Prompt-Based entries.
         * - Adds `entryId` column to `chat_messages`.
         * - Automatically migrates any existing v0.0.4 date-keyed chat threads into Conversational
         *   `journal_entries` rows and links existing `chat_messages` so zero user history is lost.
         */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `journal_entries` (
                        `id` TEXT NOT NULL,
                        `dateKey` TEXT NOT NULL,
                        `style` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `bodyText` TEXT NOT NULL,
                        `promptsJson` TEXT NOT NULL,
                        `createdAtMillis` INTEGER NOT NULL,
                        `updatedAtMillis` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "ALTER TABLE `chat_messages` ADD COLUMN `entryId` TEXT NOT NULL DEFAULT ''"
                )
                db.execSQL(
                    """
                    INSERT OR IGNORE INTO `journal_entries` (`id`, `dateKey`, `style`, `title`, `bodyText`, `promptsJson`, `createdAtMillis`, `updatedAtMillis`)
                    SELECT
                        'je_legacy_' || `dateKey`,
                        `dateKey`,
                        'CONVERSATIONAL',
                        'Guided Reflection',
                        '',
                        '[]',
                        MIN(`createdAtMillis`),
                        MAX(`createdAtMillis`)
                    FROM `chat_messages`
                    GROUP BY `dateKey`
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    UPDATE `chat_messages`
                    SET `entryId` = 'je_legacy_' || `dateKey`
                    WHERE `entryId` = ''
                    """.trimIndent()
                )
            }
        }

        /**
         * Lossless additive migration from schema version 2 to 3:
         * - Persists each AI reply's simple human-readable model label (e.g., "Gemini 4 Hydrogen")
         *   so older conversation turns accurately retain which model produced them.
         */
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE `chat_messages` ADD COLUMN `modelLabel` TEXT NOT NULL DEFAULT ''"
                )
            }
        }

        /**
         * Lossless additive migration from schema version 3 to 4 (v0.1.0):
         * - Stores exact prompt & context payloads locally for AI content reporting (excluded from backups/exports).
         */
        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `chat_messages` ADD COLUMN `promptUsed` TEXT DEFAULT NULL")
                db.execSQL("ALTER TABLE `chat_messages` ADD COLUMN `sentContextData` TEXT DEFAULT NULL")
                db.execSQL("ALTER TABLE `daily_entries` ADD COLUMN `aiSummaryPromptUsed` TEXT DEFAULT NULL")
                db.execSQL("ALTER TABLE `daily_entries` ADD COLUMN `aiSummarySentData` TEXT DEFAULT NULL")
                db.execSQL("ALTER TABLE `daily_entries` ADD COLUMN `aiSummaryEngineSource` TEXT DEFAULT NULL")
                db.execSQL("ALTER TABLE `daily_entries` ADD COLUMN `aiSummaryModelLabel` TEXT DEFAULT NULL")
            }
        }

        @Volatile
        private var instance: SonderDatabase? = null

        fun getInstance(context: Context): SonderDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    SonderDatabase::class.java,
                    "sonder_wellness.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    .build()
                    .also { instance = it }
            }
    }
}

internal fun encodeStringList(items: List<String>): String =
    JSONArray(items).toString()

internal fun decodeStringList(raw: String): List<String> = runCatching {
    val arr = JSONArray(raw)
    List(arr.length()) { arr.optString(it) }.filter { it.isNotBlank() }
}.getOrDefault(emptyList())

internal fun encodeIntList(items: List<Int>): String =
    JSONArray(items).toString()

internal fun decodeIntList(raw: String): List<Int> = runCatching {
    val arr = JSONArray(raw)
    List(arr.length()) { arr.optInt(it) }
}.getOrDefault(emptyList())

internal fun encodePromptResponses(items: List<JournalPromptResponse>): String {
    val arr = JSONArray()
    items.forEach { item ->
        arr.put(JSONObject().apply {
            put("promptId", item.promptId)
            put("category", item.category)
            put("promptText", item.promptText)
            put("answerText", item.answerText)
        })
    }
    return arr.toString()
}

internal fun decodePromptResponses(raw: String): List<JournalPromptResponse> = runCatching {
    val arr = JSONArray(raw)
    buildList {
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val text = o.optString("promptText").trim()
            if (text.isBlank()) continue
            add(
                JournalPromptResponse(
                    promptId = o.optString("promptId").ifBlank { "p_$i" },
                    category = o.optString("category").ifBlank { "Reflection" },
                    promptText = text,
                    answerText = o.optString("answerText")
                )
            )
        }
    }
}.getOrDefault(emptyList())

fun CheckInEntity.toDomain(): TemperatureCheck = TemperatureCheck(
    id = id,
    dateKey = dateKey,
    moodLevel = moodLevel,
    temperature = temperature,
    feelings = decodeStringList(feelingsJson),
    factors = decodeStringList(factorsJson),
    note = note,
    loggedAtMillis = loggedAtMillis
)

fun TemperatureCheck.toEntity(): CheckInEntity = CheckInEntity(
    id = id,
    dateKey = dateKey,
    moodLevel = moodLevel,
    temperature = temperature,
    feelingsJson = encodeStringList(feelings),
    factorsJson = encodeStringList(factors),
    note = note,
    loggedAtMillis = loggedAtMillis
)

fun DailyEntryEntity.toDomain(): DailyEntry = DailyEntry(
    dateKey = dateKey,
    overallMoodLevel = overallMoodLevel,
    overallFeelings = decodeStringList(overallFeelingsJson),
    factors = decodeStringList(factorsJson),
    reflectionNote = reflectionNote,
    aiSummary = aiSummary,
    createdAtMillis = createdAtMillis,
    updatedAtMillis = updatedAtMillis,
    aiSummaryPromptUsed = aiSummaryPromptUsed,
    aiSummarySentData = aiSummarySentData,
    aiSummaryEngineSource = aiSummaryEngineSource,
    aiSummaryModelLabel = aiSummaryModelLabel
)

fun DailyEntry.toEntity(): DailyEntryEntity = DailyEntryEntity(
    dateKey = dateKey,
    overallMoodLevel = overallMoodLevel,
    overallFeelingsJson = encodeStringList(overallFeelings),
    factorsJson = encodeStringList(factors),
    reflectionNote = reflectionNote,
    aiSummary = aiSummary,
    createdAtMillis = createdAtMillis,
    updatedAtMillis = updatedAtMillis,
    aiSummaryPromptUsed = aiSummaryPromptUsed,
    aiSummarySentData = aiSummarySentData,
    aiSummaryEngineSource = aiSummaryEngineSource,
    aiSummaryModelLabel = aiSummaryModelLabel
)

fun JournalEntryEntity.toDomain(): JournalEntry = JournalEntry(
    id = id,
    dateKey = dateKey,
    style = JournalStyle.fromName(style),
    title = title,
    bodyText = bodyText,
    promptResponses = decodePromptResponses(promptsJson),
    createdAtMillis = createdAtMillis,
    updatedAtMillis = updatedAtMillis
)

fun JournalEntry.toEntity(): JournalEntryEntity = JournalEntryEntity(
    id = id,
    dateKey = dateKey,
    style = style.name,
    title = title,
    bodyText = bodyText,
    promptsJson = encodePromptResponses(promptResponses),
    createdAtMillis = createdAtMillis,
    updatedAtMillis = updatedAtMillis
)

fun ChatMessageEntity.toDomain(): JournalChatMessage = JournalChatMessage(
    id = id,
    entryId = entryId,
    dateKey = dateKey,
    role = role,
    engineSource = AiEngineSource.fromName(engineSource),
    modelLabel = modelLabel,
    text = text,
    createdAtMillis = createdAtMillis,
    promptUsed = promptUsed,
    sentContextData = sentContextData
)

fun JournalChatMessage.toEntity(): ChatMessageEntity = ChatMessageEntity(
    id = id,
    entryId = entryId,
    dateKey = dateKey,
    role = role,
    engineSource = engineSource.name,
    modelLabel = modelLabel,
    text = text,
    createdAtMillis = createdAtMillis,
    promptUsed = promptUsed,
    sentContextData = sentContextData
)

fun AssessmentEntity.toDomain(): WellnessAssessment = WellnessAssessment(
    id = id,
    type = AssessmentType.fromName(type),
    answers = decodeIntList(answersJson),
    difficultyAnswer = difficultyAnswer,
    totalScore = totalScore,
    severityBand = severityBand,
    completedAtMillis = completedAtMillis
)

fun WellnessAssessment.toEntity(): AssessmentEntity = AssessmentEntity(
    id = id,
    type = type.name,
    answersJson = encodeIntList(answers),
    difficultyAnswer = difficultyAnswer,
    totalScore = totalScore,
    severityBand = severityBand,
    completedAtMillis = completedAtMillis
)

fun CustomItemEntity.toDomain(): CustomItem = CustomItem(
    id = id,
    itemType = CustomItemType.fromName(itemType),
    name = name,
    definition = definition,
    createdAtMillis = createdAtMillis
)

fun CustomItem.toEntity(): CustomItemEntity = CustomItemEntity(
    id = id,
    itemType = itemType.name,
    name = name,
    definition = definition,
    createdAtMillis = createdAtMillis
)
