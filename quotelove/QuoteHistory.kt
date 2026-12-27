package ru.timurtanyrbergenov.afterglow.fragments.quotelove

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

object QuoteHistory {

    private const val TAG = "QuoteHistory"
    private const val PREFS = "quote_history"
    private const val KEY_TODAY_DATE = "today_date"
    private const val KEY_TODAY_QUOTE = "today_quote"
    private const val KEY_RECENT = "recent_ids"
    private const val MAX_HISTORY_SIZE = 7

    /** Возвращает сегодняшнюю цитату, если её уже выбирали сегодня, иначе null. */
    fun getTodayQuote(context: Context): Quote? {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val date = prefs.getString(KEY_TODAY_DATE, null) ?: return null
        if (date != LocalDate.now().toString()) return null

        val raw = prefs.getString(KEY_TODAY_QUOTE, null) ?: return null
        return try {
            val obj = JSONObject(raw)
            Quote(
                id = obj.getString("id"),
                citazione = obj.getString("citazione"),
                autore = obj.getString("autore"),
                isActive = true,
                source = Source.valueOf(obj.optString("source", "LOCAL"))
            )
        } catch (e: Exception) {
            Log.e(TAG, "Не удалось прочитать сегодняшнюю цитату", e)
            null
        }
    }

    /** Сохраняет выбранную цитату на сегодня и добавляет её ID в скользящее окно. */
    fun saveTodayQuote(context: Context, quote: Quote) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

        val recent = readRecentIds(prefs).toMutableList()
        if (recent.isEmpty() || recent.last() != quote.id) {
            recent.add(quote.id)
            while (recent.size > MAX_HISTORY_SIZE) recent.removeAt(0)
        }

        val recentArray = JSONArray().apply { recent.forEach { put(it) } }
        val quoteObj = JSONObject().apply {
            put("id", quote.id)
            put("citazione", quote.citazione)
            put("autore", quote.autore)
            put("source", quote.source.name)
        }

        prefs.edit()
            .putString(KEY_TODAY_DATE, LocalDate.now().toString())
            .putString(KEY_TODAY_QUOTE, quoteObj.toString())
            .putString(KEY_RECENT, recentArray.toString())
            .apply()
    }

    /** ID цитат, которые показывали за последние 7 дней (включая сегодняшнюю). */
    fun getRecentIds(context: Context): Set<String> {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return readRecentIds(prefs).toSet()
    }

    private fun readRecentIds(prefs: SharedPreferences): List<String> {
        val raw = prefs.getString(KEY_RECENT, null) ?: return emptyList()
        return try {
            val array = JSONArray(raw)
            (0 until array.length()).map { array.getString(it) }
        } catch (e: Exception) {
            emptyList()
        }
    }
}