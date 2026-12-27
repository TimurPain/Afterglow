package ru.timurtanyrbergenov.afterglow.fragments.quotelove

import android.content.Context
import android.util.Log
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

/**
 * Кэш удалённых цитат.
 *  - getToday()  — только если загружено сегодня
 *  - getStale()  — независимо от даты (fallback при отсутствии сети)
 */
object QuoteCache {

    private const val TAG = "QuoteCache"
    private const val PREFS = "quote_cache"
    private const val KEY_QUOTES = "remote_quotes_json"
    private const val KEY_DATE = "remote_quotes_date"

    fun getToday(context: Context): List<Quote>? {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val date = prefs.getString(KEY_DATE, null) ?: return null
        if (date != LocalDate.now().toString()) return null
        return readQuotes(prefs.getString(KEY_QUOTES, null))
    }

    fun getStale(context: Context): List<Quote>? {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return readQuotes(prefs.getString(KEY_QUOTES, null))
    }

    fun save(context: Context, quotes: List<Quote>) {
        if (quotes.isEmpty()) return
        try {
            val array = JSONArray()
            quotes.forEach { q ->
                array.put(JSONObject().apply {
                    put("citazione", q.citazione)
                    put("autore", q.autore)
                })
            }
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_QUOTES, array.toString())
                .putString(KEY_DATE, LocalDate.now().toString())
                .apply()
        } catch (e: Exception) {
            Log.e(TAG, "Не удалось сохранить кэш", e)
        }
    }

    private fun readQuotes(json: String?): List<Quote>? {
        if (json.isNullOrBlank()) return null
        return try {
            val array = JSONArray(json)
            (0 until array.length()).mapNotNull { i ->
                val obj = array.optJSONObject(i) ?: return@mapNotNull null
                val citazione = obj.optString("citazione").ifBlank { return@mapNotNull null }
                val autore = obj.optString("autore").ifBlank { "Unknown" }
                Quote(
                    id = "remote_${i}",
                    citazione = citazione,
                    autore = autore,
                    isActive = true,
                    source = Source.REMOTE
                )
            }
        } catch (e: Exception) {
            Log.e(TAG, "Не удалось прочитать кэш", e)
            null
        }
    }
}
