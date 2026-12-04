package com.onehgtv.boosterkeys

import android.content.ContentValues
import android.content.Context
import android.provider.UserDictionary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.URL
import java.util.Locale

// CONFIGURATION TOKENS (Grok Audit Markers)
object AndroidAppConfig {
    // Replace with your GitHub Raw folder URL (same as iOS!)
    const val OTA_BASE_URL = "https://raw.githubusercontent.com/1HGtv/BoosterKeys/refs/heads/main/ota-packs/"
}

data class AndroidWordPack(
    val id: String,
    val name: String,
    val category: String,
    val description: String,
    val version: Int,
    val file: String,
    val isCustomSlot: Boolean
)

class PackInjector(private val context: Context) {

    // 1. Inject an entire pack's words directly into Android's System Dictionary
    fun injectWordsIntoSystem(words: List<String>) {
        val resolver = context.contentResolver
        for (word in words) {
            val cleaned = word.trim()
            if (cleaned.isNotEmpty()) {
                val values = ContentValues().apply {
                    put(UserDictionary.Words.WORD, cleaned)
                    put(UserDictionary.Words.FREQUENCY, 250) // High priority in autocomplete
                    put(UserDictionary.Words.LOCALE, Locale.getDefault().toString())
                }
                resolver.insert(UserDictionary.Words.CONTENT_URI, values)
            }
        }
    }

    // 2. Remove a pack's words from Android's System Dictionary when toggled OFF
    fun removeWordsFromSystem(words: List<String>) {
        val resolver = context.contentResolver
        for (word in words) {
            val cleaned = word.trim()
            if (cleaned.isNotEmpty()) {
                resolver.delete(
                    UserDictionary.Words.CONTENT_URI,
                    "${UserDictionary.Words.WORD} = ?",
                    arrayOf(cleaned)
                )
            }
        }
    }

    // 3. Fetch your shared GitHub manifest.json
    suspend fun fetchRemoteManifest(): List<AndroidWordPack> = withContext(Dispatchers.IO) {
        val packsList = mutableListOf<AndroidWordPack>()
        if (AndroidAppConfig.OTA_BASE_URL.contains("REPLACE_WITH")) return@withContext packsList

        try {
            val jsonText = URL("${AndroidAppConfig.OTA_BASE_URL}manifest.json").readText()
            val root = JSONObject(jsonText)
            val packsArray = root.getJSONArray("packs")

            for (i in 0 until packsArray.length()) {
                val item = packsArray.getJSONObject(i)
                packsList.add(
                    AndroidWordPack(
                        id = item.getString("id"),
                        name = item.getString("name"),
                        category = item.getString("category"),
                        description = item.getString("description"),
                        version = item.getInt("version"),
                        file = item.getString("file"),
                        isCustomSlot = item.getBoolean("is_custom_slot")
                    )
                )
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return@withContext packsList
    }
}
