package ru.timurtanyrbergenov.afterglow.fragments.quotelove

import android.content.ContentValues.TAG
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object QuoteRemoteSource {

    // ⚠️ Проверьте, что этот файл существует и отдаёт JSON с цитатами.
    // Например, любой публичный GitHub-repo с массивом {"citazione","autore"}.
    private const val URL_QUOTES =
        "https://timurpain.github.io/AfterglowApi/v1/quotes_global.json"

    /** Загружает зарубежные цитаты. Блокирующий вызов — запускать в Dispatchers.IO. */
    private const val CONNECT_TIMEOUT_MS = 10_000
    private const val READ_TIMEOUT_MS = 15_000

    /** Никогда не бросает — при любой ошибке возвращает пустой список. */
    suspend fun fetchQuotes(): List<Quote> = withContext(Dispatchers.IO) {
        try {
            val raw = downloadText(URL_QUOTES)
            Log.d(TAG, "Скачано ${raw.length} символов с $URL_QUOTES")
            parse(raw).also { Log.d(TAG, "Распарсено ${it.size} цитат") }
        } catch (e: Exception) {
            Log.e(TAG, "Ошибка загрузки удалённых цитат", e)
            emptyList()
        }
    }

    private fun downloadText(url: String): String {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
        }
        return try {
            val code = connection.responseCode
            if (code !in 200..299) throw RuntimeException("HTTP $code")
            connection.inputStream.bufferedReader().use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }

    /**
     * Гибкий парсер: поддерживает и корневой массив, и объект с полем "items".
     */
    private fun parse(raw: String): List<Quote> {
        val trimmed = raw.trim()
        val array: JSONArray = when {
            trimmed.startsWith("[") -> JSONArray(trimmed)
            trimmed.startsWith("{") -> {
                val root = JSONObject(trimmed)
                root.optJSONArray("items")
                    ?: root.optJSONArray("quotes")
                    ?: throw RuntimeException("В JSON нет массива items/quotes")
            }
            else -> throw RuntimeException("Неожиданный формат JSON")
        }

        return (0 until array.length()).mapNotNull { i ->
            val obj = array.optJSONObject(i) ?: return@mapNotNull null

            // Поддерживаем разные имена полей
            val citazione = obj.optString("citazione").ifBlank {
                obj.optString("citazione").ifBlank { return@mapNotNull null }
            }
            val autore = obj.optString("autore").ifBlank {
                obj.optString("autore").ifBlank { "Unknown" }
            }

            Quote(
                id = "remote_${i}",
                citazione = citazione,
                autore = autore,
                isActive = true,
                source = Source.REMOTE
            )
        }
    }
}