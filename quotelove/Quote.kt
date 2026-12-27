package ru.timurtanyrbergenov.afterglow.fragments.quotelove

data class Quote(
    val id: String,
    val citazione: String,
    val autore: String,
    val isActive: Boolean = true,
    val source: Source = Source.LOCAL
)

enum class Source { LOCAL, REMOTE }