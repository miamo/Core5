package com.miamo.core5.utils

import android.content.Context
import android.content.res.Configuration
import java.text.SimpleDateFormat
import java.util.*

/**
 * Utility-Klasse für benutzerfreundliche Datumsformatierung
 * Unterstützt verschiedene Sprachen und Formate
 */
object DateFormatter {

    /**
     * Formatiert ein Datum benutzerfreundlich basierend auf der aktuellen Sprache
     */
    fun formatDateForDisplay(context: Context, date: Date): String {
        val locale = getCurrentLocale(context)
        return when (locale.language) {
            "de" -> formatGermanDate(date)
            "en" -> formatEnglishDate(date)
            else -> formatEnglishDate(date) // Fallback
        }
    }

    /**
     * Formatiert ein Datum für deutsche Benutzer
     */
    private fun formatGermanDate(date: Date): String {
        val calendar = Calendar.getInstance()
        val today = Calendar.getInstance()
        calendar.time = date

        return when {
            isToday(calendar, today) -> "Heute"
            isYesterday(calendar, today) -> "Gestern"
            // Call site updated:
            isThisWeek(calendar) -> getGermanDayName(calendar.get(Calendar.DAY_OF_WEEK))
            // Call site updated:
            isThisYear(calendar) -> {
                val formatter = SimpleDateFormat("dd. MMMM", Locale.GERMAN)
                formatter.format(date)
            }
            else -> {
                val formatter = SimpleDateFormat("dd.MM.yyyy", Locale.GERMAN)
                formatter.format(date)
            }
        }
    }

    /**
     * Formatiert ein Datum für englische Benutzer
     */
    private fun formatEnglishDate(date: Date): String {
        val calendar = Calendar.getInstance()
        val today = Calendar.getInstance()
        calendar.time = date

        return when {
            isToday(calendar, today) -> "Today"
            isYesterday(calendar, today) -> "Yesterday"
            // Call site updated:
            isThisWeek(calendar) -> getEnglishDayName(calendar.get(Calendar.DAY_OF_WEEK))
            // Call site updated:
            isThisYear(calendar) -> {
                val formatter = SimpleDateFormat("MMM dd", Locale.ENGLISH)
                formatter.format(date)
            }
            else -> {
                val formatter = SimpleDateFormat("MMM dd, yyyy", Locale.ENGLISH)
                formatter.format(date)
            }
        }
    }

    /**
     * Formatiert ein Datum mit Zeitstempel
     */
    fun formatDateTime(context: Context, date: Date): String {
        val dateStr = formatDateForDisplay(context, date)
        val timeFormatter = SimpleDateFormat("HH:mm", getCurrentLocale(context))
        val timeStr = timeFormatter.format(date)

        return "$dateStr um $timeStr" // Deutsch
            .replace("um", if (getCurrentLocale(context).language == "de") "um" else "at")
    }

    /**
     * Formatiert ein Datum für die Datenbank (ISO-Format)
     */
    fun formatDateForDatabase(date: Date): String {
        val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return formatter.format(date)
    }

    /**
     * Formatiert ein Datum für die Anzeige in Listen (kompakt)
     */
    fun formatDateCompact(context: Context, date: Date): String {
        val calendar = Calendar.getInstance()
        val today = Calendar.getInstance() // 'today' is used by isToday, isYesterday
        calendar.time = date

        return when {
            isToday(calendar, today) -> {
                if (getCurrentLocale(context).language == "de") "Heute" else "Today"
            }
            isYesterday(calendar, today) -> {
                if (getCurrentLocale(context).language == "de") "Gestern" else "Yesterday"
            }
            // Call site updated:
            isThisWeek(calendar) -> {
                val formatter = SimpleDateFormat("E", getCurrentLocale(context))
                formatter.format(date)
            }
            // Call site updated:
            isThisYear(calendar) -> {
                val formatter = SimpleDateFormat("dd.MM", Locale.GERMAN)
                    .apply {
                        if (getCurrentLocale(context).language != "de") {
                            applyPattern("MMM dd")
                        }
                    }
                formatter.format(date)
            }
            else -> {
                val formatter = SimpleDateFormat("dd.MM.yy", Locale.GERMAN)
                    .apply {
                        if (getCurrentLocale(context).language != "de") {
                            applyPattern("MMM dd, yy")
                        }
                    }
                formatter.format(date)
            }
        }
    }

    // Helper-Funktionen
    private fun isToday(calendar: Calendar, today: Calendar): Boolean {
        return calendar.get(Calendar.YEAR) == today.get(Calendar.YEAR) &&
                calendar.get(Calendar.DAY_OF_YEAR) == today.get(Calendar.DAY_OF_YEAR)
    }

    private fun isYesterday(calendar: Calendar, today: Calendar): Boolean {
        val yesterday = today.clone() as Calendar
        yesterday.add(Calendar.DAY_OF_YEAR, -1)
        return calendar.get(Calendar.YEAR) == yesterday.get(Calendar.YEAR) &&
                calendar.get(Calendar.DAY_OF_YEAR) == yesterday.get(Calendar.DAY_OF_YEAR)
    }

    // Modified: 'today' parameter removed
    private fun isThisWeek(calendar: Calendar): Boolean {
        val weekAgo = Calendar.getInstance()
        weekAgo.add(Calendar.WEEK_OF_YEAR, -1)
        val now = Calendar.getInstance()
        return calendar.after(weekAgo) && calendar.before(now)
    }

    // Modified: 'today' parameter removed
    private fun isThisYear(calendar: Calendar): Boolean {
        val currentYear = Calendar.getInstance().get(Calendar.YEAR)
        return calendar.get(Calendar.YEAR) == currentYear
    }

    private fun getGermanDayName(dayOfWeek: Int): String {
        return when (dayOfWeek) {
            Calendar.MONDAY -> "Montag"
            Calendar.TUESDAY -> "Dienstag"
            Calendar.WEDNESDAY -> "Mittwoch"
            Calendar.THURSDAY -> "Donnerstag"
            Calendar.FRIDAY -> "Freitag"
            Calendar.SATURDAY -> "Samstag"
            Calendar.SUNDAY -> "Sonntag"
            else -> ""
        }
    }

    private fun getEnglishDayName(dayOfWeek: Int): String {
        return when (dayOfWeek) {
            Calendar.MONDAY -> "Monday"
            Calendar.TUESDAY -> "Tuesday"
            Calendar.WEDNESDAY -> "Wednesday"
            Calendar.THURSDAY -> "Thursday"
            Calendar.FRIDAY -> "Friday"
            Calendar.SATURDAY -> "Saturday"
            Calendar.SUNDAY -> "Sunday"
            else -> ""
        }
    }

    private fun getCurrentLocale(context: Context): Locale {
        return if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.N) {
            context.resources.configuration.locales[0]
        } else {
            @Suppress("DEPRECATION")
            context.resources.configuration.locale
        }
    }
}
