package com.example.data.local

import android.content.Context
import android.util.Log
import com.example.data.model.FeelingItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray

private const val TAG = "FeelingsCatalog"

class FeelingsCatalogRepository(private val context: Context) {

    @Volatile
    private var cachedCatalog: List<FeelingItem>? = null

    val curatedCommonNames: List<String> = listOf(
        "Calm",
        "Grateful",
        "Hopeful",
        "Content or Contentment",
        "Happy or Happiness",
        "Joy or Joyful",
        "Energized or Energetic",
        "Peaceful",
        "Grounded",
        "Inspired",
        "Curious or Curiosity",
        "Loved",
        "Proud",
        "Relieved",
        "Reflective",
        "Pensive",
        "Restless",
        "Tired",
        "Drained",
        "Burned out",
        "Overwhelm or Overwhelmed",
        "Stress or Stressed or Stressed Out",
        "Anxiety or Anxious",
        "Worried or Worry",
        "Frustrated or Frustration",
        "Irritated, Irritation or Irritable",
        "Angry or Anger",
        "Sad or Sadness",
        "Lonely or Loneliness",
        "Melancholy",
        "Numb",
        "Vulnerable or Vulnerability"
    )

    suspend fun loadCatalog(): List<FeelingItem> {
        cachedCatalog?.let { return it }
        return withContext(Dispatchers.IO) {
            cachedCatalog?.let { return@withContext it }
            val loaded = try {
                val raw = context.assets.open("feelings_catalog.json").bufferedReader().use { it.readText() }
                val arr = JSONArray(raw)
                buildList(arr.length()) {
                    for (i in 0 until arr.length()) {
                        val obj = arr.getJSONObject(i)
                        val name = obj.optString("name").trim()
                        if (name.isNotEmpty()) {
                            add(
                                FeelingItem(
                                    name = name,
                                    origin = obj.optString("origin").trim(),
                                    definition = obj.optString("definition").trim(),
                                    isCustom = false
                                )
                            )
                        }
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to read feelings_catalog.json", e)
                emptyList()
            }
            cachedCatalog = loaded
            loaded
        }
    }

    fun resolveQuickPicks(allFeelings: List<FeelingItem>): List<FeelingItem> {
        val byLower = allFeelings.associateBy { it.name.lowercase() }
        val curated = curatedCommonNames.mapNotNull { target ->
            byLower[target.lowercase()]
                ?: allFeelings.firstOrNull {
                    it.name.equals(target, ignoreCase = true) ||
                        it.name.startsWith("$target ", ignoreCase = true)
                }
        }
        return if (curated.isNotEmpty()) curated.distinctBy { it.name.lowercase() } else allFeelings.take(24)
    }

    fun definitionsFor(selectedNames: List<String>, allFeelings: List<FeelingItem>): List<Pair<String, String>> {
        val lookup = allFeelings.associateBy { it.name.lowercase() }
        return selectedNames.map { name ->
            val found = lookup[name.lowercase()]
            val def = buildString {
                if (!found?.origin.isNullOrBlank()) {
                    append("(${found?.origin}) ")
                }
                append(found?.definition.orEmpty())
            }.trim()
            name to def
        }
    }
}
