// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package intime

import java.time.LocalDateTime

object Merge {
    /** Combines two partial readings, or null if they say different things about the same part. */
    fun merge(a: Parts, b: Parts): Parts? {
        fun <X> pick(x: X?, y: X?): Pair<Boolean, X?> = when {
            x == null -> true to y
            y == null -> true to x
            x == y -> true to x
            else -> false to null
        }
        val day = pick(a.day, b.day); if (!day.first) return null
        val clock = pick(a.clock, b.clock); if (!clock.first) return null
        var podOk = pick(a.partOfDay, b.partOfDay)
        if (!podOk.first) {
            // "tonight at 8" + "8 pm"-style evening/night disagreements are compatible
            val s = setOf(a.partOfDay, b.partOfDay)
            podOk = when {
                s == setOf("evening", "night") -> true to "evening"
                s == setOf("evening", "midnight") || s == setOf("night", "midnight") -> true to "midnight"
                s == setOf("noon", "afternoon") && (a.clock != null || b.clock != null) -> true to "afternoon"
                else -> return null
            }
        }
        val inSpan = pick(a.inSpan, b.inSpan); if (!inSpan.first) return null
        val anchor = pick(a.anchor, b.anchor); if (!anchor.first) return null
        val duration = pick(a.duration, b.duration); if (!duration.first) return null
        val until = pick(a.until, b.until); if (!until.first) return null
        val r = Parts(inSpan.second, day.second, clock.second, podOk.second, a.sameTime || b.sameTime, anchor.second,
            duration.second, until.second)
        // cross-field conflicts
        if (r.inSpan != null && r.inSpan.hasDate && (r.day != null || r.anchor != null && a.anchor == null && b.anchor == null)) return null
        if (r.inSpan != null && r.anchor == null && r.day != null) return null
        if (r.inSpan != null && r.anchor == null && r.inSpan.hasTime && (r.clock != null || r.partOfDay != null || r.sameTime)) return null
        if (r.inSpan != null && r.anchor == null && r.inSpan.isZero && (r.day != null || r.clock != null || r.partOfDay != null)) return null
        if (r.anchor != null && r.day != null) return null
        if (r.clock != null && r.partOfDay in setOf("noon", "midnight") && (a.clock == null) != (b.clock == null)) {
            val h = Clock.hourOf(r.clock)
            if (h !in setOf(11, 12, 0, 1)) return null
        }
        if (r.sameTime && r.clock != null) return null
        if (r.duration != null && r.until != null) return null
        // a day with a part of day that came from another day word: "stasera" + "domani"
        return r
    }
}

object Clock {
    /** Moves a clock time by a span of hours and minutes ("half an hour before 5" is 4:30). */
    fun shift(p: Parts, sp: Span): Parts? {
        if (sp.hasDate) return null
        val t = Resolver.timeOf(p.copy(sameTime = false), LocalDateTime.of(2000, 1, 1, 0, 0)) ?: return null
        var total = t.hour * 60 + t.minute + sp.hours * 60 + sp.minutes
        total = ((total % 1440) + 1440) % 1440
        val (clock, pod) = from24(total / 60, total % 60)
        return Parts(day = p.day, clock = clock, partOfDay = pod)
    }

    fun from24(h: Int, m: Int): Pair<String, String?> {
        val mm = if (m == 0) "" else ":" + m.toString().padStart(2, '0')
        return when (h) {
            0 -> "0$mm" to null
            in 1..6 -> "$h$mm" to "morning"
            else -> "$h$mm" to null
        }
    }

    fun hourOf(clock: String) = clock.substringBefore(':').toIntOrNull() ?: 0
    fun minOf(clock: String) = clock.substringAfter(':', "0").toIntOrNull() ?: 0
}

/**
 * A time found in a note: its [parts], how sure the grammar is of it ([score]), whether it was
 * said about the past ("ieri alle 5", "last Monday at 3"), and where it is in the note.
 */
class FoundTime(val parts: Parts, val score: Double, val past: Boolean, val start: Int, val end: Int) {
    /** The words of the note that say this time. */
    fun matchedText(original: String): String? = if (start in 0..end && end <= original.length) original.substring(start, end) else null
}

/** A reminder requested before an event elsewhere in the note, such as "remind me an hour before". */
data class AdvanceReminder(
    /** Negative offset to add to the event's start. */
    val offset: Span,
    /** The event before applying the offset, when the note gives a single possible anchor. */
    val anchor: FoundTime?,
    /** The offset phrase in the original text, as character offsets. */
    val start: Int,
    val end: Int,
) {
    fun matchedText(original: String): String? =
        if (start in 0..end && end <= original.length) original.substring(start, end) else null
}

/** One reading of a note, with character offsets in the original text. */
class Reading(
    val lang: Lang,
    val parts: Parts,
    val score: Double,
    val comps: List<Comp>,
    val units: List<U>,
    val start: Int = -1,
    val end: Int = -1,
    /** Every time found, in the order said; [parts] is the best of those not about the past. */
    val times: List<FoundTime> = emptyList(),
    val advanceReminders: List<AdvanceReminder> = emptyList(),
) {
    /** The words of the note that say the time, or null. */
    fun matchedText(original: String): String? = if (start in 0..end && end <= original.length) original.substring(start, end) else null
}

/** One time found in a note, over units [unitStart, unitEnd). */
class AsmTime(val parts: Parts, val score: Double, val past: Boolean, val unitStart: Int, val unitEnd: Int)

data class AsmAdvance(val offset: Span, val anchor: AsmTime?, val unitStart: Int, val unitEnd: Int)

class Assembled(
    val parts: Parts, val score: Double, val unitStart: Int, val unitEnd: Int,
    val all: List<AsmTime> = emptyList(), val advances: List<AsmAdvance> = emptyList(),
)

object Assembler {
    private class Cluster(var parts: Parts, val comps: ArrayList<Comp>, var s: Int, var e: Int, var past: Boolean = false)

    fun assemble(g: Grammar, comps0: List<Comp>, bare: Boolean): Assembled {
        val comps = comps0.filter { (it.strength >= 1 || bare) && it.kind != CK.VOID && it.kind != CK.REL }
        val rels = comps0.filter { it.kind == CK.REL }
        val clusters = ArrayList<Cluster>()
        var cur: Cluster? = null
        for (c in comps) {
            var p = c.parts
            if (c.kind == CK.NOW && comps.size > 1) continue
            val cl = cur
            // "remind me at 5 that tomorrow I have the dentist": a new clause is a new time
            val clause = cl != null && (cl.e until c.s).any { g.has(it, T.CLAUSE) }
            // across a comma or a full stop only a point joins ("domani, alle 9"); how long and
            // until belong to their own clause: "alle 9 chiama l'idraulico, perde da un'ora"
            val punct = cl != null && (cl.e until c.s).any { g.u[it].kind == K.PUNCT }
            val point = c.kind == CK.POINT && p.duration == null && p.until == null
            if (cl != null && !clause && (!punct || point)) {
                // "domani fino alle 5": the until takes the start's day
                val m = Merge.merge(cl.parts, p)
                if (m != null && c.s - cl.e <= 12) {
                    // a piece that adds nothing ("il 25 dicembre è Natale") doesn't stretch the words
                    if (m == cl.parts) continue
                    cl.parts = m; cl.comps.add(c); cl.e = c.e; continue
                }
            }
            val nc = Cluster(p, arrayListOf(c), c.s, c.e)
            clusters.add(nc)
            cur = nc
        }
        // self-corrections: "alle 6, no aspetta, alle 7" keeps the later value
        val corrections = (0 until g.n).filter { g.has(it, T.CORRECT) }
        var ci = 1
        while (ci < clusters.size) {
            val a = clusters[ci - 1]; val b = clusters[ci]
            if (corrections.any { it >= a.e - 1 && it < b.s } || corrections.any { it in a.s until b.s } && b.s - a.e <= 4) {
                a.parts = override(a.parts, b.parts)
                a.comps.addAll(b.comps); a.e = b.e
                clusters.removeAt(ci)
            } else ci++
        }
        if (!bare) {
            // words that end a clause: punctuation, "remind me", "che"/"that"
            fun breakAt(k: Int) = g.u[k].kind == K.PUNCT || g.has(k, T.REMIND) || g.has(k, T.CLAUSE)
            fun sameClause(a: Int, b: Int) = (minOf(a, b) until maxOf(a, b)).none { breakAt(it) }
            // yesterday, last night: a time in the same clause is something that happened
            val past = (0 until g.n).filter { k ->
                g.u[k].senses.any { (it.t == T.DAYREL || it.t == T.DAYPOD) && it.v < 0 } ||
                    // "lunedì scorso", "last Monday" (but not "the last Friday of the month")
                    g.has(k, T.LAST) && !(k > 0 && g.has(k - 1, T.THE)) &&
                    (k > 0 && g.has(k - 1, T.WEEKDAY) || k + 1 < g.n && g.has(k + 1, T.WEEKDAY))
            }
            for (cl in clusters) if (past.any { k -> sameClause(k, cl.s) || sameClause(k, cl.e - 1) }) cl.past = true
        }
        val remind = (0 until g.n).filter { g.has(it, T.REMIND) }
        fun score(cl: Cluster): Double {
            var s = 0.0
            for (c in cl.comps) {
                var w = 0
                for (k in c.s until c.e) w += g.u[k].t1 - g.u[k].t0
                s += w * (if (c.strength >= 2) 1.0 else if (c.strength == 1) 0.6 else 0.3) + 0.5 * c.strength
            }
            // a complete time (a day and a time of day) is more likely the reminder's
            if ((cl.parts.day != null || cl.parts.anchor != null) && (cl.parts.clock != null || cl.parts.partOfDay != null)) s += 0.75
            if (remind.any { it in (cl.s - 4) until cl.s }) s += 5.0
            else if (remind.any { it in cl.s until cl.e }) s += 1.5
            return s
        }
        // "I waited two hours yesterday": nothing to remind
        val pastNote = comps0.any { it.kind == CK.VOID && it.strength >= 1 }
        for (cl in clusters) {
            if (pastNote && cl.parts.day == null && cl.parts.clock == null && cl.parts.anchor == null &&
                cl.comps.all { it.kind == CK.DURATION || it.strength == 0 || it.kind == CK.IN && it.strength < 2 }) cl.past = true
        }
        val scores = clusters.associateWith { score(it) }
        var best: Cluster? = null
        // the best by score alone; a past one carries "past", so it resolves to no moment
        for (cl in clusters) if (best == null || scores.getValue(cl) > scores.getValue(best) + 0.01) best = cl
        val all = clusters.map { cl ->
            val (p, us, ue) = finish(g, clusters, cl, rels)
            AsmTime(if (cl.past) p.copy(past = true) else p, scores.getValue(cl), cl.past, us, ue)
        }
        val advances = advances(g, clusters, rels + g.prefixedAdvanceOffsets(), remind, scores)
        if (best == null) return Assembled(Parts(), 0.0, -1, -1, all, advances)
        val b = all[clusters.indexOf(best)]
        return Assembled(b.parts, b.score, b.unitStart, b.unitEnd, all, advances)
    }

    /** Keep the event and offset separately so callers can subtract from a full date and time. */
    private fun advances(
        g: Grammar, clusters: List<Cluster>, rels: List<Comp>, remind: List<Int>,
        scores: Map<Cluster, Double>,
    ): List<AsmAdvance> {
        if (rels.isEmpty() || remind.isEmpty()) return emptyList()
        val event = clusters.filter { !it.past && !it.parts.copy(duration = null, until = null).isEmpty }
            .singleOrNull()
        val anchor = event?.let { AsmTime(normalize(it.parts), scores.getValue(it), false, it.s, it.e) }
        return rels.mapNotNull { rel ->
            val offset = rel.rel?.takeUnless { it.isZero } ?: return@mapNotNull null
            // Chinese can put the offset directly before the request ("提前一小时提醒我").
            if (g.lang == Lang.ZH && rel.e in remind) return@mapNotNull AsmAdvance(offset, anchor, rel.s, rel.e)
            val cue = remind.lastOrNull { it < rel.s } ?: return@mapNotNull null
            // Bind an offset in the reminder request. "Remind me at 8. I get there an hour
            // before" is a different use of "before", even though both appear in the note.
            val intervening = cue + 1 until rel.s
            val newClause = intervening.any { k ->
                val unit = g.u[k]
                // A period after a number may have been swallowed as a German-style ordinal.
                unit.kind == K.PUNCT || g.has(k, T.CLAUSE) || unit.tok?.ord == true
            }
            if (newClause || clusters.any { it.s in intervening }) return@mapNotNull null
            AsmAdvance(offset, anchor, rel.s, rel.e)
        }
    }

    /** The parts of one time, completed from the rest of the note, and the units it spans. */
    private fun finish(g: Grammar, clusters: List<Cluster>, best: Cluster, rels: List<Comp>): Triple<Parts, Int, Int> {
        var parts = best.parts
        // the reminder's clock with the day said earlier: "domani il treno è alle 7, ricordami alle 6"
        if (parts.day == null && parts.inSpan == null && parts.anchor == null && parts.clock != null) {
            val idx = clusters.indexOf(best)
            val donor = clusters.subList(0, idx).lastOrNull { it.parts.day != null }
            if (donor != null) {
                var withDay = parts.copy(day = donor.parts.day)
                if (parts.partOfDay == null && donor.parts.partOfDay != null && donor.parts.partOfDay != "noon" && donor.parts.partOfDay != "midnight")
                    withDay = withDay.copy(partOfDay = donor.parts.partOfDay)
                parts = withDay
            }
        }
        // "un'ora prima" referring to the time found elsewhere in the note
        val rel = rels.firstOrNull { it.s >= best.e || it.e <= best.s }
        if (rel != null && rel.rel != null && parts.clock != null && parts.inSpan == null && parts.until == null) {
            Clock.shift(parts, rel.rel)?.let { parts = it.copy(day = parts.day) }
        } else if (rel != null && rel.rel != null && parts.day != null && parts.clock == null && rel.rel.hasDate) {
            parts = parts.copy(anchor = Parts(day = parts.day), day = null, inSpan = rel.rel)
        }
        if ((parts.clock == "0" || parts.clock == null && parts.partOfDay == "midnight") && parts.day != null && parts.day in g.eveDays) {
            val d = parts.day!!
            val next = java.time.LocalDate.of(2023, d.substring(3).toInt(), d.substring(0, 2).toInt()).plusDays(1)
            parts = parts.copy(day = "%02d/%02d".format(next.dayOfMonth, next.monthValue))
        }
        // "New Year's Eve at 8" is in the evening
        val pc = parts.clock
        if (pc != null && parts.partOfDay == null && parts.day != null && parts.day in g.eveDays && Clock.hourOf(pc) in 1..11) {
            parts = parts.copy(partOfDay = "evening")
        }
        var us = best.s; var ue = best.e
        if (rel != null && rel.rel != null && parts != best.parts) { us = minOf(us, rel.s); ue = maxOf(ue, rel.e) }
        return Triple(normalize(parts), us, ue)
    }

    /** b corrects a: the parts b says replace those of a. */
    fun override(a: Parts, b: Parts): Parts {
        var x = a
        if (b.inSpan != null) x = x.copy(inSpan = null, day = null, clock = null, partOfDay = null, anchor = null, sameTime = false)
        if (b.day != null || b.anchor != null) x = x.copy(day = null, anchor = null, inSpan = null)
        if (b.clock != null || b.sameTime) x = x.copy(clock = null, sameTime = false)
        if (b.partOfDay != null) x = x.copy(partOfDay = null)
        if (b.clock != null && x.partOfDay != null && b.partOfDay == null) {
            val h = Clock.hourOf(b.clock)
            if (h >= 13) x = x.copy(partOfDay = null)
        }
        if (b.until != null) x = x.copy(until = null)
        if (b.duration != null) x = x.copy(duration = null)
        return Merge.merge(x, b) ?: b
    }

    fun normalize(p0: Parts): Parts {
        var p = p0
        // "this time next week"
        if (p.sameTime && p.day == "next week" && p.clock == null) p = p.copy(day = null, sameTime = false, inSpan = Span(weeks = 1))
        if (p.partOfDay == "midnight" && p.day == "today" && p.clock == null) p = p.copy(day = null)
        p.clock?.let { c0 ->
            // "stanotte alle due", "tonight at 1": the small hours after tonight
            val h = Clock.hourOf(c0)
            if (p.day == "today" && p.partOfDay in setOf("evening", "night") && h in 0..4) {
                p = p.copy(day = "tomorrow", partOfDay = if (h == 0) null else "morning")
            }
        }
        val c = p.clock
        if (c != null) {
            val h = Clock.hourOf(c)
            val m = Clock.minOf(c)
            val mm = if (m == 0) "" else ":" + m.toString().padStart(2, '0')
            when {
                h == 12 && p.partOfDay in setOf("night", "midnight", "evening") -> p = p.copy(clock = "0$mm", partOfDay = null)
                h in 1..5 && p.partOfDay == "night" -> p = p.copy(partOfDay = "morning")
                h == 12 && p.partOfDay == "noon" -> p = p.copy(partOfDay = null)
                p.partOfDay == "midnight" && h != 0 -> p = p.copy(partOfDay = if (h in 1..5) "morning" else null)
                h in 7..11 && p.partOfDay == "noon" -> p = p.copy(partOfDay = "morning")
                h in 1..5 && p.partOfDay == "noon" -> p = p.copy(partOfDay = "afternoon")
                h >= 13 && p.partOfDay != null -> p = p.copy(partOfDay = null)
            }
        }
        val u = p.until
        if (u != null) {
            var un = normalize(u)
            if (un.partOfDay == "midnight" && un.clock == null && un.day != null && (un.day == p.day || p.day == null && un.day == "today")) un = un.copy(day = null)
            if (un.partOfDay == "midnight" && un.clock == null) { p = p.copy(until = un); return p.let { q -> q.anchor?.let { q.copy(anchor = normalize(it)) } ?: q } }
            if (un.day == null && un.anchor == null && un.inSpan == null && (un.clock != null || un.partOfDay != null) && p.day != null) {
                un = un.copy(day = p.day)
            }
            if (un.clock != null && un.partOfDay == null && p.partOfDay in setOf("afternoon", "evening", "night")) {
                val h = Clock.hourOf(un.clock!!)
                val sh = p.clock?.let { Clock.hourOf(it) } ?: 0
                if (h in 1..11 && (p.clock == null || sh <= h || sh == 12)) un = un.copy(partOfDay = p.partOfDay)
            }
            p = p.copy(until = un)
        }
        p.anchor?.let { p = p.copy(anchor = normalize(it)) }
        if (p.inSpan != null && p.inSpan!!.isZero && (p.day != null || p.clock != null)) p = p.copy(inSpan = null)
        return p
    }
}
