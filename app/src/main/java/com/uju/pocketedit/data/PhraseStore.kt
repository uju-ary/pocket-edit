package com.uju.pocketedit.data

import android.content.Context
import org.json.JSONArray
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object PhraseStore {

    private const val PREFS_NAME = "pocket_edit_phrases"
    private const val KEY_CUSTOM = "custom_phrases_json"

    val defaultPhrases: List<String> = listOf(
        "I Love You",
        "Wish you were here",
        "You Are Invited",
        "Greetings from",
        "Get Well Soon",
        "Miss You",
        "Happy Birthday",
        "Thank You",
        "Merry Christmas",
        "Happy New Year",
        "Happy Halloween"
    )

    val timeFormatPatterns: List<String> = listOf(
        "MMMM dd",
        "EEEE",
        "'©' yyyy",
        "EEEE, MMMM dd",
        "EEEE, MMMM dd, yyyy",
        "h:mmaa",
        "MM/dd/yy"
    )

    fun formatNow(pattern: String): String {
        return runCatching {
            SimpleDateFormat(pattern, Locale.getDefault()).format(Date())
        }.getOrElse { "" }
    }

    fun getCustomPhrases(context: Context): List<String> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_CUSTOM, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val item = arr.optString(i).trim()
                    if (item.isNotEmpty()) add(item)
                }
            }
        }.getOrDefault(emptyList())
    }

    fun addCustomPhrase(context: Context, phrase: String): List<String> {
        val trimmed = phrase.trim()
        if (trimmed.isEmpty()) return getCustomPhrases(context)
        val current = getCustomPhrases(context).toMutableList()
        if (!current.contains(trimmed)) {
            current.add(0, trimmed)
            saveCustomPhrases(context, current)
        }
        return current
    }

    fun removeCustomPhrase(context: Context, phrase: String): List<String> {
        val updated = getCustomPhrases(context).filterNot { it == phrase }
        saveCustomPhrases(context, updated)
        return updated
    }

    private fun saveCustomPhrases(context: Context, list: List<String>) {
        val arr = JSONArray()
        list.forEach { arr.put(it) }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_CUSTOM, arr.toString())
            .apply()
    }
}
