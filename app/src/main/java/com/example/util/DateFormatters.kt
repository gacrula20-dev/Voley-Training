package com.example.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object DateFormatters {
    private val spanishLocale = Locale.forLanguageTag("es-AR")

    fun formatShortDate(epochMillis: Long): String {
        val sdf = SimpleDateFormat("EEE dd MMM", spanishLocale)
        return sdf.format(Date(epochMillis)).replaceFirstChar { it.uppercase(spanishLocale) }
    }

    fun formatFullDate(epochMillis: Long): String {
        val sdf = SimpleDateFormat("EEEE dd 'de' MMMM, yyyy", spanishLocale)
        return sdf.format(Date(epochMillis)).replaceFirstChar { it.uppercase(spanishLocale) }
    }

    fun formatNumericDate(epochMillis: Long): String {
        val sdf = SimpleDateFormat("dd/MM/yyyy", spanishLocale)
        return sdf.format(Date(epochMillis))
    }

    fun formatDuration(minutes: Int): String {
        if (minutes < 60) return "$minutes min"
        val h = minutes / 60
        val m = minutes % 60
        return if (m == 0) "${h}h" else "${h}h ${m}m"
    }
}
