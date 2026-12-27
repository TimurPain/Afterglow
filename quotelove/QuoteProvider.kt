package ru.timurtanyrbergenov.afterglow.fragments.quotelove

import android.content.Context
import android.util.Log
import java.time.LocalDate

object QuoteProvider {

    private const val TAG = "QuoteProvider"

    private val fallback = listOf(
        Quote(
            id = "fallback_1",
            citazione = "Цитата дня",
            autore = "Неизвестный автор",
            source = Source.LOCAL
        )
    )

    /**
     * Возвращает цитату дня.
     *
     * Объединяет:
     *  1. Локальные СНГ-цитаты (assets, всегда доступны)
     *  2. Удалённые зарубежные (свежий кэш → сеть → устаревший кэш)
     *  3. Fallback, если совсем ничего
     */
    suspend fun getTodayQuote(context: Context): Quote {
        // 1. Уже выбрана сегодня — возвращаем ту же (стабильность в течение дня)
        QuoteHistory.getTodayQuote(context)?.let {
            Log.d(TAG, "Сегодняшняя цитата из истории: ${it.id}")
            return it
        }

        val local = QuoteLocalSource.loadCisQuotes(context)
        val remote = loadRemoteWithCache(context)
        val pool = (local + remote).ifEmpty { fallback }

        Log.d(TAG, "Пул цитат: локальных=${local.size}, удалённых=${remote.size}")

        // 2. Исключаем то, что показывали за последние 7 дней
        val recentIds = QuoteHistory.getRecentIds(context)
        val candidates = pool.filter { it.id !in recentIds }

        // 3. Случайный выбор; если пул маленький и все «недавние» — берём из полного
        val chosen = when {
            candidates.isNotEmpty() -> candidates.random()
            else -> {
                Log.w(TAG, "Все цитаты были недавно — случайная из полного пула")
                pool.random()
            }
        }

        QuoteHistory.saveTodayQuote(context, chosen)
        return chosen
    }

    /** Принудительно обновить удалённые цитаты (например, по pull-to-refresh). */
    suspend fun refreshRemote(context: Context): Boolean {
        val fetched = QuoteRemoteSource.fetchQuotes()
        if (fetched.isEmpty()) return false
        QuoteCache.save(context, fetched)
        return true
    }

    private suspend fun loadRemoteWithCache(context: Context): List<Quote> {
        // 1. Свежий кэш на сегодня — без выхода в сеть
        QuoteCache.getToday(context)?.let {
            Log.d(TAG, "Удалённые: свежий кэш (${it.size})")
            return it
        }

        // 2. Сеть
        val fetched = QuoteRemoteSource.fetchQuotes()
        if (fetched.isNotEmpty()) {
            Log.d(TAG, "Удалённые: загружено из сети (${fetched.size})")
            QuoteCache.save(context, fetched)
            return fetched
        }

        // 3. Сеть недоступна — используем устаревший кэш
        val stale = QuoteCache.getStale(context)
        if (stale != null) {
            Log.w(TAG, "Удалённые: сеть недоступна, старый кэш (${stale.size})")
            return stale
        }

        Log.w(TAG, "Удалённые: ничего нет")
        return emptyList()
    }
}