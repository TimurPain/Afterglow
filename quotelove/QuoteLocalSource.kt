package ru.timurtanyrbergenov.afterglow.fragments.quotelove

import android.content.Context
import android.util.Log
import org.json.JSONObject

object QuoteLocalSource {

    private const val TAG = "QuoteLocalSource"
    private const val FILE = "quotes_cis.json"

    fun loadCisQuotes(context: Context): List<Quote> {
        return try {
            val raw = context.assets.open(FILE)
                .bufferedReader()
                .use { it.readText() }

            // Корень — объект, массив лежит в поле "items"
            val root = JSONObject(raw)
            val array = root.optJSONArray("items") ?: return emptyList()

            (0 until array.length()).mapNotNull { i ->
                val obj = array.optJSONObject(i) ?: return@mapNotNull null

                val isActive = obj.optBoolean("isActive", true)
                if (!isActive) return@mapNotNull null

                val citazione = obj.optString("citazione").ifBlank { return@mapNotNull null }
                val autore = obj.optString("autore").ifBlank { "Неизвестный автор" }
                // id в файле — число, приводим к строке
                val id = "cis_${obj.optInt("id", i)}"

                Quote(
                    id = id,
                    citazione = citazione,
                    autore = autore,
                    isActive = true,
                    source = Source.LOCAL
                )
            }
        } catch (e: Exception) {
            Log.e(TAG, "Не удалось загрузить $FILE из assets", e)
            emptyList()
        }
    }
}