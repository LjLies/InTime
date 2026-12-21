// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package intime

/**
 * A span of time counted in weeks, days, hours and minutes, as used by "in" and "duration".
 * Values may be negative only inside an anchored "in" ("two days before Christmas").
 */
data class Span(
    val weeks: Int = 0,
    val days: Int = 0,
    val hours: Int = 0,
    val minutes: Int = 0,
) {
    val isZero: Boolean get() = weeks == 0 && days == 0 && hours == 0 && minutes == 0
    val hasDate: Boolean get() = weeks != 0 || days != 0
    val hasTime: Boolean get() = hours != 0 || minutes != 0

    /** Total minutes, for comparisons. */
    val totalMinutes: Long get() = ((weeks * 7L + days) * 24L + hours) * 60L + minutes

    operator fun plus(o: Span) = Span(weeks + o.weeks, days + o.days, hours + o.hours, minutes + o.minutes)
    operator fun unaryMinus() = Span(-weeks, -days, -hours, -minutes)

    /** Carries 60 minutes into an hour, so that "90 minutes" reads as 1 hour 30. */
    fun normalized(): Span {
        if (weeks < 0 || days < 0 || hours < 0 || minutes < 0) return this
        var m = minutes; var h = hours
        if (m >= 60 && m % 60 == 0 || m > 60) { h += m / 60; m %= 60 }
        return Span(weeks, days, h, m)
    }

    fun toJson(sb: StringBuilder) {
        sb.append('{')
        var first = true
        fun f(k: String, v: Int) {
            if (v == 0) return
            if (!first) sb.append(", ")
            first = false
            sb.append('"').append(k).append("\": ").append(v)
        }
        f("weeks", weeks); f("days", days); f("hours", hours); f("minutes", minutes)
        if (first) sb.append("\"minutes\": 0")
        sb.append('}')
    }

    companion object {
        fun ofMinutes(m: Int) = Span(minutes = m)
    }
}

/**
 * The parts of a time expression that the speaker said. Every field is optional; a field left
 * out (null or false) was not said.
 *
 * - [inSpan] ("in"): a time counted from now, or from [anchor] when that is set.
 * - [day]: "today", "tomorrow", "the day after tomorrow", a weekday ("friday"), "next week" or a
 *   date "DD/MM".
 * - [clock]: the time of day said, "H" or "H:MM", hour as said (12- or 24-hour).
 * - [partOfDay]: morning, afternoon, evening, night, noon or midnight.
 * - [sameTime]: "same time"/"this time".
 * - [anchor]: the moment that [inSpan] counts from.
 * - [duration]: how long it lasts.
 * - [until]: when it ends.
 * - [past]: said about the past ("ieri alle 5", "last Monday at 3"): it resolves to no moment.
 */
data class Parts(
    val inSpan: Span? = null,
    val day: String? = null,
    val clock: String? = null,
    val partOfDay: String? = null,
    val sameTime: Boolean = false,
    val anchor: Parts? = null,
    val duration: Span? = null,
    val until: Parts? = null,
    val past: Boolean = false,
) {
    val isEmpty: Boolean
        get() = inSpan == null && day == null && clock == null && partOfDay == null && !sameTime &&
            anchor == null && duration == null && until == null

    fun toJson(): String = StringBuilder().also { toJson(it) }.toString()

    fun toJson(sb: StringBuilder) {
        sb.append('{')
        var first = true
        fun key(k: String) {
            if (!first) sb.append(", ")
            first = false
            sb.append('"').append(k).append("\": ")
        }
        inSpan?.let { key("in"); it.toJson(sb) }
        day?.let { key("day"); sb.append('"').append(it).append('"') }
        clock?.let { key("clock"); sb.append('"').append(it).append('"') }
        partOfDay?.let { key("part_of_day"); sb.append('"').append(it).append('"') }
        if (sameTime) { key("same_time"); sb.append("true") }
        anchor?.let { key("anchor"); it.toJson(sb) }
        duration?.let { key("duration"); it.toJson(sb) }
        until?.let { key("until"); it.toJson(sb) }
        if (past) { key("past"); sb.append("true") }
        sb.append('}')
    }

    override fun toString(): String = toJson()

    companion object {
        val EMPTY = Parts()

        /** Reads the JSON form written by [toJson] (and the same shape written by hand). */
        fun fromJson(json: String): Parts = fromMap(Json.parse(json) as? Map<*, *> ?: emptyMap<String, Any>())

        @Suppress("UNCHECKED_CAST")
        fun fromMap(m: Map<*, *>): Parts {
            fun span(o: Any?): Span? {
                val s = o as? Map<*, *> ?: return null
                fun n(k: String) = (s[k] as? Number)?.toInt() ?: 0
                return Span(n("weeks"), n("days"), n("hours"), n("minutes"))
            }
            return Parts(
                inSpan = span(m["in"]),
                day = m["day"] as? String,
                clock = m["clock"]?.let { if (it is Number) it.toInt().toString() else it as? String },
                partOfDay = m["part_of_day"] as? String,
                sameTime = m["same_time"] == true,
                anchor = (m["anchor"] as? Map<*, *>)?.let { fromMap(it) },
                duration = span(m["duration"]),
                until = (m["until"] as? Map<*, *>)?.let { fromMap(it) },
                past = m["past"] == true,
            )
        }
    }
}
