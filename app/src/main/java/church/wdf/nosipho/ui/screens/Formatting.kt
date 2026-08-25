package church.wdf.nosipho.ui.screens

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * "2 days" · "3h 14m" · "45s" — ported from Meetings.tsx's countdown().
 * Callers handle the <= 0 (overdue / waiting-for-host) case themselves so they
 * can pick their own wording; this only formats a real time remaining.
 */
fun countdown(seconds: Int): String {
    if (seconds <= 0) return "soon"
    val d = seconds / 86_400
    val h = (seconds % 86_400) / 3_600
    val m = (seconds % 3_600) / 60
    return when {
        d > 0 -> "$d day${if (d > 1) "s" else ""}"
        h > 0 -> "${h}h ${m}m"
        m > 0 -> "${m}m"
        else -> "${seconds}s"
    }
}

private val whenFormatter = DateTimeFormatter.ofPattern("EEE d MMM, HH:mm", Locale.ENGLISH)

/** Ported from Meetings.tsx's when(). */
fun formatWhen(iso: String, timezone: String): String = runCatching {
    Instant.parse(iso).atZone(ZoneId.of(timezone)).format(whenFormatter)
}.getOrDefault(iso)

fun initials(name: String): String =
    name.split(" ").filter { it.isNotBlank() }.take(2).mapNotNull { it.firstOrNull()?.uppercaseChar() }.joinToString("")

fun greeting(): String {
    val hour = java.time.LocalTime.now().hour
    return when {
        hour < 12 -> "Good morning"
        hour < 17 -> "Good afternoon"
        else -> "Good evening"
    }
}
