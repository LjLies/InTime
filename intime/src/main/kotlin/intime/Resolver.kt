// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package intime

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.temporal.TemporalAdjusters

/** The moment a [Parts] means: when it starts and, with a duration or "until", when it ends. */
data class Resolved(val start: LocalDateTime?, val end: LocalDateTime? = null)

/**
 * Turns [Parts] into a date and time, by these rules:
 * - A day with no clock is at 9:00.
 * - Parts of the day: morning 9:00, afternoon 15:00, evening 19:00, night 21:00, noon 12:00,
 *   midnight 0:00.
 * - A clock hour from 1 to 11 is in the afternoon or evening if part_of_day says afternoon,
 *   evening or night; with no part_of_day, an hour of 6 or less is in the afternoon or evening.
 * - A weekday is the next one, never today. "next week" is next Monday.
 * - A DD/MM already past is next year's.
 * - A time of day already past today, with no day said, is tomorrow.
 * - "in" with no clock is added to now (or to the anchor).
 * - With duration or until, the end is the start plus the duration, or "until" resolved by the
 *   same rules, never before the start.
 */
object Resolver {
    val WEEKDAYS = listOf("monday", "tuesday", "wednesday", "thursday", "friday", "saturday", "sunday")

    fun resolve(p: Parts, now: LocalDateTime): Resolved {
        // said about the past: its day isn't known yet, and it is never a moment to come
        if (p.past) return Resolved(null)
        val startParts = p.copy(duration = null, until = null)
        val start: LocalDateTime? = if (startParts.isEmpty) {
            if (p.duration != null || p.until != null) now else null
        } else moment(startParts, now)
        if (start == null) return Resolved(null)
        var end: LocalDateTime? = null
        if (p.duration != null) end = add(start, p.duration)
        if (p.until != null && !p.until.isEmpty) {
            end = untilMoment(p.until, start, now)
        }
        return Resolved(start, end)
    }

    private fun untilMoment(u: Parts, start: LocalDateTime, now: LocalDateTime): LocalDateTime {
        val hasDate = u.day != null || u.anchor != null || (u.inSpan != null)
        val h = u.clock?.let { it.substringBefore(':').trim().toIntOrNull() }
        val twelve = h != null && h in 1..11 && u.partOfDay == null
        if (hasDate) {
            val e = moment(u, now)
            if (!e.isBefore(start)) return e
            if (twelve && !e.plusHours(12).isBefore(start)) return e.plusHours(12)
            return start
        }
        val t = timeOf(u, now) ?: return start
        var e = LocalDateTime.of(start.toLocalDate(), t)
        if (e.isBefore(start) && twelve && !e.plusHours(12).isBefore(start)) return e.plusHours(12)
        if (e.isBefore(start)) e = e.plusDays(1)
        return e
    }

    fun add(t: LocalDateTime, s: Span): LocalDateTime =
        t.plusWeeks(s.weeks.toLong()).plusDays(s.days.toLong()).plusHours(s.hours.toLong())
            .plusMinutes(s.minutes.toLong())

    /** The time of day said by clock, part_of_day or same_time; null if none. */
    fun timeOf(p: Parts, now: LocalDateTime): LocalTime? {
        val clock = p.clock
        if (clock != null) {
            val bits = clock.split(':')
            var h = bits[0].trim().toIntOrNull() ?: 0
            val m = if (bits.size > 1) bits[1].trim().toIntOrNull() ?: 0 else 0
            val pod = p.partOfDay
            if (h in 1..11) {
                if (pod == "afternoon" || pod == "evening" || pod == "night") h += 12
                else if (pod == null && h <= 6) h += 12
            }
            if (h == 12 && pod == "midnight") h = 0
            if (h >= 24) h %= 24
            return LocalTime.of(h, m.coerceIn(0, 59))
        }
        when (p.partOfDay) {
            "morning" -> return LocalTime.of(9, 0)
            "afternoon" -> return LocalTime.of(15, 0)
            "evening" -> return LocalTime.of(19, 0)
            "night" -> return LocalTime.of(21, 0)
            "noon" -> return LocalTime.of(12, 0)
            "midnight" -> return LocalTime.of(0, 0)
        }
        if (p.sameTime) return now.toLocalTime().withSecond(0).withNano(0)
        return null
    }

    /** The date a "day" value means, or null if it is not one we know. */
    fun dateOf(day: String, now: LocalDateTime): LocalDate? {
        val today = now.toLocalDate()
        when (day) {
            "today" -> return today
            "tomorrow" -> return today.plusDays(1)
            "the day after tomorrow" -> return today.plusDays(2)
            "next week" -> return today.with(TemporalAdjusters.next(DayOfWeek.MONDAY))
        }
        val wd = WEEKDAYS.indexOf(day)
        if (wd >= 0) return today.with(TemporalAdjusters.next(DayOfWeek.of(wd + 1)))
        val m = Regex("""(\d{1,2})/(\d{1,2})(?:/(\d{2,4}))?""").matchEntire(day) ?: return null
        val d = m.groupValues[1].toInt()
        val mo = m.groupValues[2].toInt()
        if (m.groupValues[3].isNotEmpty()) {
            var y = m.groupValues[3].toInt()
            if (y < 100) y += 2000
            return safeDate(y, mo, d)
        }
        var date = safeDate(today.year, mo, d) ?: return null
        if (date.isBefore(today)) date = safeDate(today.year + 1, mo, d) ?: return null
        return date
    }

    private fun safeDate(y: Int, m: Int, d: Int): LocalDate? = try {
        LocalDate.of(y, m, d)
    } catch (e: Exception) {
        if (m == 2 && d == 29) LocalDate.of(y, 3, 1) else null
    }

    /** The start moment of parts without duration/until. */
    fun moment(p: Parts, now: LocalDateTime): LocalDateTime {
        val time = timeOf(p, now)
        val inSpan = p.inSpan
        if (p.anchor != null) {
            val a = moment(p.anchor, now)
            val shifted = if (inSpan != null) add(a, inSpan) else a
            return if (time != null && p.anchor.clock == null) LocalDateTime.of(shifted.toLocalDate(), time) else
                if (time != null) LocalDateTime.of(shifted.toLocalDate(), time) else shifted
        }
        val day = p.day
        if (day != null) {
            val date = dateOf(day, now) ?: now.toLocalDate()
            var t = LocalDateTime.of(date, time ?: LocalTime.of(9, 0))
            if (inSpan != null) t = add(t, inSpan)
            return t
        }
        if (inSpan != null) {
            val shifted = add(now, inSpan)
            if (time == null) return shifted
            // "in 3 days at 5": the day comes from "in", the time from the clock.
            if (!inSpan.hasDate) {
                var t = LocalDateTime.of(shifted.toLocalDate(), time)
                if (t.isBefore(now)) t = t.plusDays(1)
                return t
            }
            return LocalDateTime.of(shifted.toLocalDate(), time)
        }
        if (time != null) {
            var t = LocalDateTime.of(now.toLocalDate(), time)
            // a time already past, or exactly now, is the next one
            if (!t.isAfter(now) && !(p.sameTime && p.clock == null)) t = t.plusDays(1)
            return t
        }
        return now
    }
}
