package com.example.callfilter.domain.model

enum class HistoryRetention(val days: Int) {
    ONE_WEEK(7),
    ONE_MONTH(30),
    THREE_MONTHS(90),
    SIX_MONTHS(180);

    val millis: Long
        get() = days * MILLIS_PER_DAY

    companion object {
        const val MILLIS_PER_DAY = 86_400_000L

        val DEFAULT = ONE_WEEK

        fun fromDays(days: Int): HistoryRetention =
            entries.firstOrNull { it.days == days } ?: DEFAULT
    }
}
