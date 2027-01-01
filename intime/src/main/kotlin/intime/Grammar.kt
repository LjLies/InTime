// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package intime

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters

/** What a recognised stretch of text contributes. */
enum class CK { POINT, IN, DURATION, RANGE, UNTIL, FROM, VOID, NOW, REL }

/**
 * A recognised component: [parts] is what it says; [s] and [e] are its unit span; [strength] is 0
 * (only usable when the whole input is a bare time phrase), 1 (plausible) or 2 (clearly a time).
 */
class Comp(val kind: CK, val parts: Parts, val s: Int, val e: Int, val strength: Int, val rel: Span? = null) {
    override fun toString() = "$kind[$s,$e)s$strength:$parts" + (rel?.let { " rel=$it" } ?: "")
}

/** A time of day while it is being built: hour and minute as said, an optional part of day. */
data class ClockV(val h: Int, val m: Int, val end: Int, val strength: Int, val pod: Int = -1)

data class QtyV(val span: Span, val end: Int, val strength: Int = 2)

class Grammar(val lang: Lang, val u: List<U>, val now: LocalDateTime, val bare: Boolean) {
    val n = u.size

    /** While reading the first end of "from X to Y", "X to Y" is not a minute-first time. */
    private var rangeStart = false

    /** Dates said as an evening ("New Year's Eve", "Silvester"): a clock 1-11 on them is pm. */
    val eveDays = HashSet<String>()

    // ---------------------------------------------------------------- unit helpers

    fun has(i: Int, t: T) = i in 0 until n && u[i].has(t)
    fun sense(i: Int, t: T): S? = if (i in 0 until n) u[i].get(t) else null
    fun isPunct(i: Int) = i in 0 until n && u[i].kind == K.PUNCT

    /** A cardinal number at i. */
    fun card(i: Int): Int? {
        if (i !in 0 until n) return null
        val x = u[i]
        if (x.kind == K.NUM && x.tok != null && !x.tok.ord) return x.tok.a
        return x.get(T.NUM)?.v
    }

    fun isWordNum(i: Int) = i in 0 until n && u[i].kind != K.NUM && u[i].has(T.NUM)

    /** Day of month at i (cardinal or ordinal). */
    fun dayNum(i: Int): Int? {
        if (i !in 0 until n) return null
        val x = u[i]
        if (x.kind == K.NUM && x.tok != null) return x.tok.a.takeIf { it in 1..31 }
        val v = x.get(T.ORD)?.v ?: x.get(T.NUM)?.v ?: return null
        return v.takeIf { it in 1..31 }
    }

    fun isOrd(i: Int) = i in 0 until n && ((u[i].tok?.ord == true) || (u[i].has(T.ORD) && !u[i].has(T.NUM)))

    fun skip(i: Int, vararg ts: T): Int {
        var j = i
        while (j < n && ts.any { u[j].has(it) }) j++
        return j
    }

    /** The unit after i is the end, punctuation or a known time-ish word (not an unknown word). */
    fun boundaryAt(i: Int): Boolean {
        if (i >= n) return true
        val x = u[i]
        if (x.kind == K.PUNCT) return true
        return x.senses.any {
            it.t in setOf(T.POD, T.DAYREL, T.DAYPOD, T.WEEKDAY, T.AT, T.AROUND, T.ON, T.REMIND, T.AND, T.OCLOCK,
                T.SHARP, T.APPROX, T.TORANGE, T.UNTIL, T.FROM, T.HOLIDAY, T.THE, T.NEXT, T.THIS, T.IN_PRE, T.FOR,
                T.WEEKEND, T.PM, T.AM, T.OR, T.MONTH)
        }
    }

    // ---------------------------------------------------------------- clocks

    /** Hour said at i: a number 0..24 or noon/midnight. Returns (hour, isWordNoonMidnight). */
    fun hourAt(i: Int): Int? {
        if (i !in 0 until n) return null
        val x = u[i]
        if (x.has(T.HOURW)) {
            return if (x.senses.any { it.t == T.POD && it.v == Pod.MIDNIGHT }) 0 else 12
        }
        // "a mezzogiorno", "à midi", "um Mitternacht" are single phrases
        if (isNoonPhrase(i)) return if (x.senses.any { it.t == T.POD && it.v == Pod.MIDNIGHT }) 0 else 12
        val c = card(i) ?: return null
        if (x.tok?.ord == true) return null
        return c.takeIf { it in 0..24 }
    }

    private val noonWords = setOf("noon", "midday", "midnight", "mezzogiorno", "mezzanotte", "mezzodi", "mittag",
        "mitternacht", "midi", "minuit", "mediodia", "medianoche")

    fun isNoonPhrase(i: Int): Boolean {
        if (i !in 0 until n) return false
        val x = u[i]
        if (!x.senses.any { it.t == T.POD && (it.v == Pod.NOON || it.v == Pod.MIDNIGHT) }) return false
        return x.text.split(' ').last() in noonWords
    }

    /** A minute amount at i: "quarter", "half", "ten", "10 minutes", "oh five". Returns (minutes, end). */
    fun minAt(i: Int, allowHalf: Boolean = true): Pair<Int, Int>? {
        if (i !in 0 until n) return null
        var j = i
        if (has(j, T.ART) && (has(j + 1, T.QUARTER) || has(j + 1, T.HALF))) j++
        if (has(j, T.THE) && has(j + 1, T.QUARTER)) j++
        if (has(j, T.THREEQ)) return 45 to j + 1
        u[j].tok?.let { t -> if (t.kind == K.SLASH && t.c < 0) when (t.a * 10 + t.b) { 12 -> return 30 to j + 1; 14 -> return 15 to j + 1; 34 -> return 45 to j + 1 } }
        if (has(j, T.QUARTER) && !has(j, T.NUM)) return 15 to j + 1
        if (allowHalf && has(j, T.HALF)) return 30 to j + 1
        if (has(j, T.ZERO) && card(j + 1)?.let { it in 1..9 } == true) {
            var e = j + 2
            if (sense(e, T.UNIT)?.v == Un.MIN) e++
            return card(j + 1)!! to e
        }
        val c = card(j) ?: return null
        if (lang == Lang.ZH && has(j + 1, T.KE)) return (c * 15).takeIf { it < 60 }?.let { it to j + 2 }
        if (c !in 0..59) return null
        var e = j + 1
        if (sense(e, T.UNIT)?.v == Un.MIN) e++
        return c to e
    }

    /** A half/quarter phrase that starts with "and": e mezza, y media, et demie, et quart. */
    fun connectorPhrase(i: Int): Boolean {
        if (i !in 0 until n) return false
        val t = u[i].text
        return (has(i, T.HALF) || has(i, T.QUARTER) || has(i, T.THREEQ)) &&
            (t.startsWith("e ") || t.startsWith("y ") || t.startsWith("et ") || t.startsWith("and ") || t.startsWith("und "))
    }

    private fun minuteUnitFollows(i: Int, end: Int) = end > i && sense(end - 1, T.UNIT)?.v == Un.MIN

    private fun mk(h: Int, m: Int, end: Int, st: Int, pod: Int = -1): ClockV? {
        if (h !in 0..24 || m !in 0..59) return null
        return ClockV(h, m, end, st, pod)
    }

    private fun minus(h: Int, m: Int, end: Int, st: Int): ClockV? {
        if (m !in 1..59) return null
        var hh = h - 1
        if (h == 0) hh = 23
        if (hh < 0) hh += 24
        if (h == 1) hh = 12
        return mk(hh, 60 - m, end, st)
    }

    /** The core of a clock time, without prepositions. Returns the longest reading at j. */
    fun clockCore(j: Int): ClockV? {
        val c = ArrayList<ClockV>()
        fun add(v: ClockV?) { if (v != null) c.add(v) }
        if (j !in 0 until n) return null
        val x = u[j]
        val tok = x.tok
        if (tok != null && tok.kind == K.TIME) {
            add(mk(tok.a, tok.b, j + 1, 2))
            if (tok.b == 0 && connectorPhrase(j + 1)) {
                add(mk(tok.a, if (has(j + 1, T.HALF)) 30 else if (has(j + 1, T.THREEQ)) 45 else 15, j + 2, 2))
            }
        }
        if (tok != null && tok.kind == K.PAIR && tok.c == 2) add(mk(tok.a, tok.b, j + 1, 1))
        // 630, 1830, "eighteen hundred"
        val big = card(j)
        if (big != null && big in 100..2400 && (tok?.lead0 == true || (tok?.text?.length ?: 0) >= 3 || big % 100 == 0)) {
            if (big % 100 < 60) add(mk(big / 100, big % 100, j + 1, if (isWordNum(j)) 2 else 1))
        }
        // German: halb neun, Viertel neun, dreiviertel neun; fünf vor/nach halb neun
        if (lang == Lang.DE) {
            if (has(j, T.HALF) && !has(j, T.NUMHALF)) hourAt(j + 1)?.let { h -> if (h in 1..24) add(minus(h, 30, j + 2, 2)) }
            if (has(j, T.QUARTER) && !has(j + 1, T.PAST) && !has(j + 1, T.TO)) hourAt(j + 1)?.let { h -> if (h in 1..24) add(minus(h, 45, j + 2, 2)) }
            if (has(j, T.THREEQ)) hourAt(j + 1)?.let { h -> if (h in 1..24) add(minus(h, 15, j + 2, 2)) }
            val mm = minAt(j, allowHalf = false)
            if (mm != null && (has(mm.second, T.TO) || has(mm.second, T.PAST)) && has(mm.second + 1, T.HALF)) {
                hourAt(mm.second + 2)?.let { h ->
                    val base = (h - 1 + 24) % 24 * 60 + 30
                    val t = if (has(mm.second, T.TO)) base - mm.first else base + mm.first
                    add(mk(((t / 60) + 24) % 24, ((t % 60) + 60) % 60, mm.second + 3, 2))
                }
            }
        }
        // English: "half six" = 6:30
        if (lang == Lang.EN && has(j, T.HALF) && !has(j + 1, T.PAST) && !has(j + 1, T.AND)) {
            hourAt(j + 1)?.let { h -> if (h in 1..12 && !has(j + 2, T.UNIT)) add(mk(h, 30, j + 2, 1)) }
        }
        // Minute first: "ten past six", "quarter to nine", "zehn vor acht", "veinte para las ocho"
        val mf = minAt(j)
        if (mf != null) {
            val (mv, me) = mf
            val minWord = has(j, T.QUARTER) || has(j, T.HALF) || has(j, T.THREEQ) || has(j + 1, T.QUARTER) ||
                has(j + 1, T.HALF) || minuteUnitFollows(j, me)
            val plausibleMin = minWord || mv % 5 == 0 && mv in 5..30 || isWordNum(j) && mv in 1..30
            var k = me
            if (has(k, T.PAST) && lang in setOf(Lang.EN, Lang.DE) && !has(j, T.THREEQ)) {
                var k2 = k + 1
                if (has(k2, T.THE) || has(k2, T.ARTCLOCK)) k2++
                hourAt(k2)?.let { h ->
                    if (plausibleMin && !has(j, T.HALF) || has(j, T.HALF) && lang == Lang.EN) add(mk(h % 24, mv, k2 + 1, 2))
                }
            }
            if (has(k, T.TO) && !has(j, T.HALF) && mv in 1..30 && plausibleMin && !rangeStart) {
                val itOk = lang != Lang.IT || has(j, T.QUARTER) || has(j + 1, T.QUARTER) || (j > 0 && has(j - 1, T.MANCANO))
                val esOk = lang != Lang.ES || u[k].text.startsWith("para")
                val frOk = lang != Lang.FR
                if (itOk && esOk && frOk) {
                    var k2 = k + 1
                    if (has(k2, T.THE) || has(k2, T.ARTCLOCK)) k2++
                    hourAt(k2)?.let { h -> if (h in 1..24 || h == 0) add(minus(h, mv, k2 + 1, 2)) }
                }
            }
            // Italian "mancano dieci alle otto"
            if (lang == Lang.IT && j > 0 && has(j - 1, T.MANCANO) && (has(k, T.AT) || has(k, T.TO))) {
                hourAt(k + 1)?.let { h -> add(minus(h, mv, k + 2, 2)) }
            }
        }
        // Chinese: 差十分九点
        if (lang == Lang.ZH && has(j, T.CHA)) {
            minAt(j + 1)?.let { (mv, me) ->
                hourAt(me)?.let { h -> if (has(me + 1, T.OCLOCK)) add(minus(h, mv, me + 2, 2)) }
            }
        }
        // Hour first
        val h = hourAt(j)
        if (h != null) {
            val isNoonWord = has(j, T.HOURW) || isNoonPhrase(j)
            var k = j + 1
            var st = if (isNoonWord) 2 else 0
            var hadOclock = false
            if (has(k, T.OCLOCK) && !(lang == Lang.ZH && has(k, T.SHARP) && !u[k].text.startsWith("点"))) {
                k++; st = 2; hadOclock = true
            }
            // the plain hour
            if (!isNoonWord) add(mk(h, 0, k, st))
            // "e mezza", "y media", "et demie", "et quart", "y cuarto" are single phrases
            if (connectorPhrase(k)) {
                when {
                    has(k, T.HALF) -> add(mk(h, 30, k + 1, 2))
                    has(k, T.QUARTER) -> add(mk(h, 15, k + 1, 2))
                    has(k, T.THREEQ) -> add(mk(h, 45, k + 1, 2))
                }
            }
            // "and"/"past": sei e mezza, ocho y cuarto, huit heures et quart, 18 e 30
            if ((has(k, T.PAST) || has(k, T.AND)) && !u[k].text.contains(' ')) {
                val mm = minAt(k + 1)
                if (mm != null) {
                    val (mv, me) = mm
                    val wordy = has(k + 1, T.QUARTER) || has(k + 1, T.HALF) || has(k + 1, T.THREEQ) || has(k + 2, T.QUARTER) || has(k + 2, T.HALF) || has(k + 1, T.ART)
                    val okConn = when (lang) {
                        Lang.IT, Lang.ES, Lang.FR -> true
                        Lang.EN -> wordy || minuteUnitFollows(k + 1, me) || hadOclock
                        Lang.DE -> hadOclock || wordy
                        Lang.ZH -> true
                    }
                    if (okConn && !(lang == Lang.EN && has(k + 1, T.HALF) && !hadOclock && !isNoonWord && false)) {
                        add(mk(h, mv, me, 2))
                    }
                }
            }
            // "meno": sette meno dieci, neuf heures moins le quart, nueve menos cuarto, 九点差十分
            if (has(k, T.MINUS) || (lang == Lang.ZH && has(k, T.CHA))) {
                minAt(k + 1)?.let { (mv, me) -> add(minus(h, mv, me, 2)) }
            }
            // no connector: six thirty, 8 Uhr 30, huit heures trente, 三点十五(分), 6 30
            if (!isNoonWord || hadOclock) {
                val mm = minAt(k, allowHalf = lang == Lang.ZH && hadOclock)
                if (mm != null && !has(k, T.QUARTER) && !has(k, T.THREEQ)) {
                    val (mv, me) = mm
                    val lead0 = (u[k].tok?.lead0 == true) || has(k, T.ZERO)
                    val ok = mv in 10..59 || lead0 || (hadOclock && mv in 1..59) || (lang == Lang.ZH && hadOclock)
                    val notUnit = !has(me, T.UNIT) || minuteUnitFollows(k, me)
                    if (ok && notUnit && (card(k) != null || has(k, T.ZERO)) || (lang == Lang.ZH && hadOclock && (has(k, T.HALF) || has(k + 1, T.KE)))) {
                        add(mk(h, mv, me, if (hadOclock || isWordNum(j) && isWordNum(k)) 2 else 1))
                    }
                }
                if (lang == Lang.ZH && hadOclock && has(k, T.HALF)) add(mk(h, 30, k + 1, 2))
                if (lang == Lang.ZH && hadOclock && card(k) != null && has(k + 1, T.KE)) add(mk(h, (card(k)!! * 15).coerceAtMost(45), k + 2, 2))
            }
        }
        return c.maxWithOrNull(compareBy<ClockV>({ it.end }, { it.strength }))
    }

    /**
     * The bare number at [num], said after words that start at [i], counts what follows at [next]:
     * "about two changes", "circa due piante". Only after a word that goes with amounts as well as
     * with times ("about", not "at about" or "verso le"), and only when a word that could be the
     * thing counted follows: "around six if it rains" and "around six" alone are times. So is one
     * right after a day or part of day ("Saturday around ten car boot sale") or, except for
     * "about", one that starts the request ("remind me around 8 take out the trash").
     */
    private fun countsSomething(i: Int, num: Int, next: Int): Boolean {
        if (num != i + 1 || !has(i, T.ABOUTNUM)) return false
        // Italian and Spanish times need their article ("circa alle due", "sobre las dos"), so "circa
        // due" is always an amount; not before a part of day, where it was likely misheard
        if (lang in setOf(Lang.IT, Lang.ES)) return !has(next, T.POD) && !has(next, T.DAYPOD)
        // "about two or three plants" counts what follows the second number
        val at = if (has(next, T.OR) && card(next + 1) != null) next + 2 else next
        if (at >= n) return false
        val x = u[at]
        val thing = x.kind == K.WORD && x.senses.isEmpty() && x.text !in SMALL_WORDS.getValue(lang) ||
            lang == Lang.ZH && has(at, T.GE)
        if (!thing) return false
        if (listOf(T.POD, T.DAYREL, T.DAYPOD, T.WEEKDAY).any { has(i - 1, it) }) return false
        return !((i == 0 || has(i - 1, T.REMIND)) && u[i].text != "about" && lang != Lang.ZH)
    }

    /** A clock time with its prepositions and suffixes (at, around, o'clock, sharp, am/pm). */
    fun clockPiece(i: Int, ctxClock: Boolean): Pair<Parts, Comp>? {
        var j = i
        var pre = 0
        var weakAt = false
        var guard = 0
        while (j < n && guard < 4) {
            if (has(j, T.AT) || has(j, T.AROUND) || has(j, T.OCLOCKPRE) || (lang == Lang.DE && has(j, T.SHARP))) {
                // "for"/"für"/"pour" and Italian "a" mostly aren't about time before a number:
                // "a dinner for 2", "a 15 euro", "3 a 1"; Italian says "alle 15", "all'una"
                weakAt = has(j, T.FOR) || lang == Lang.IT && u[j].text in setOf("a", "ad")
                pre = 2; j++; guard++; continue
            }
            if ((has(j, T.ARTCLOCK) || has(j, T.THE) && lang in setOf(Lang.IT, Lang.ES)) && pre == 0) {
                pre = 1; j++; guard++; continue
            }
            if (has(j, T.FOR) && lang == Lang.EN && pre == 0) { pre = 1; weakAt = true; j++; guard++; continue }
            break
        }
        if (j > i && pre == 0) return null
        // Italian says "l'una": "un 10 copie" is not ten past one
        if (lang == Lang.IT && u.getOrNull(j)?.text == "un") return null
        val core = clockCore(j) ?: return null
        var h = core.h; var m = core.m
        var st = core.strength
        var k = core.end
        var pod = core.pod
        var g = 0
        var marked = false // o'clock, am or pm said after the number
        while (k < n && g < 5) {
            g++
            if (has(k, T.OCLOCK) && !(lang == Lang.ZH && false)) {
                if (lang == Lang.ES && u[k].text == "hora") break
                st = 2; marked = true; k++; continue
            }
            if (has(k, T.SHARP) || has(k, T.APPROX)) { k++; continue }
            if (has(k, T.AM)) {
                if (h == 12) h = 0
                pod = Pod.MORNING; st = 2; marked = true; k++; continue
            }
            if (has(k, T.PM)) {
                if (h in 1..11) h += 12
                st = 2; marked = true; k++; continue
            }
            break
        }
        // an amount, not a time: "300 euro", "at 20%", "per 4 persone", "at 12 Main Street"
        if (has(k, T.MEASURE)) return null
        // a number is a time after a weak word ("pour 2", "a 15") or as compact digits ("214", "300")
        // only with something that says so: o'clock, am/pm, or a clear "alle"/"at" before the digits
        // (a number alone: "1500 hours" and "7 e mezza" are already times by their own words)
        val number = card(j) != null && core.end == j + 1
        // compact digits are a time with "hours" after them, as in "1500 hours"
        val compact = u[j].tok?.kind == K.NUM && (card(j) ?: 0) >= 100 && sense(k, T.UNIT)?.v != Un.HOUR
        if (number && !marked && (weakAt || compact && pre < 2 && !bare)) return null
        if (number && !marked && countsSomething(i, j, k)) return null
        // strength from context
        var strength = maxOf(st, if (pre == 2) 2 else if (pre == 1) 1 else 0)
        if (strength == 1 && pre == 1 && st == 0) {
            // "le 6", "for 6": only when what follows is not an unknown word
            if (!boundaryAt(k) && !has(k, T.POD) && !has(k, T.DAYPOD)) return null
        }
        if (ctxClock && strength < 2) strength = maxOf(strength, 1)
        // an article is not a time by itself: "un pranzo", "una cena", "ein Abendessen" are meals, not one o'clock
        // ("one" is tagged as an article in English but is a real number word: "one in the afternoon")
        if (strength == 0 && has(j, T.ART) && u[j].text != "one") return null
        // a following part of day ("6 di sera") makes a bare number a time
        if (strength == 0 && (has(k, T.POD) || has(k, T.DAYPOD) || (lang == Lang.ZH && j > 0 && has(j - 1, T.POD)))) strength = 1
        if (strength == 0 && i > 0 && (has(i - 1, T.POD) || has(i - 1, T.DAYPOD) || has(i - 1, T.DAYREL))) strength = 1
        if (strength == 0 && i > 0 && (has(i - 1, T.WEEKDAY))) strength = 1
        if (strength == 0 && !boundaryAt(k)) return null
        if (h == 24) h = 0
        val clock = if (m == 0) "$h" else "$h:${m.toString().padStart(2, '0')}"
        val parts = Parts(clock = clock, partOfDay = if (pod >= 0) Pod.NAMES[pod] else null)
        return parts to Comp(CK.POINT, parts, i, k, strength)
    }

    // ---------------------------------------------------------------- parts of day

    fun podPiece(i: Int): Pair<Parts, Comp>? {
        var j = i
        var late = false
        // "at noon", "um Mitternacht", "verso sera"
        if ((has(j, T.AT) || has(j, T.AROUND)) && (has(j + 1, T.POD) || has(j + 1, T.DAYPOD)) && !has(j, T.POD)) j++
        if (has(j, T.LATE) && (has(j + 1, T.POD) || has(j + 1, T.THE) && has(j + 2, T.POD))) { late = true; j++ }
        else if (has(j, T.EARLY) && (has(j + 1, T.POD) || has(j + 1, T.THE) && has(j + 2, T.POD))) j++
        if (j > i && has(j, T.THE)) j++
        if (has(j, T.DAYPOD)) {
            val s = sense(j, T.DAYPOD)!!
            if (s.v < 0) return Parts() to Comp(CK.VOID, Parts(), i, j + 1, 1)
            val p = Parts(day = dayRelName(s.v), partOfDay = Pod.NAMES[s.w])
            return p to Comp(CK.POINT, p, i, j + 1, 2)
        }
        val s = sense(j, T.POD) ?: return null
        var pod = s.v
        if (late && pod == Pod.EVENING) pod = Pod.NIGHT
        // "this morning" style THIS + POD
        var day: String? = null
        if (i > 0 && has(i - 1, T.THIS) && j == i) { /* handled by caller via dayPiece */ }
        // Spanish "tarde"/"noche" alone are weak (they also mean "late"/"night" in general)
        val weak = (lang == Lang.ES && (u[j].text == "tarde" || u[j].text == "noche" || u[j].text == "temprano")) ||
            (lang == Lang.EN && (u[j].text == "early" || u[j].text == "eve" || u[j].text == "lunch" || u[j].text == "dinner")) ||
            (lang == Lang.ZH && (u[j].text == "晚" || u[j].text == "早" || u[j].text == "夜" || u[j].text == "晨" || u[j].text == "朝")) ||
            (lang == Lang.IT && (u[j].text == "presto" || u[j].text == "cena" || u[j].text == "pranzo")) ||
            (lang == Lang.FR && (u[j].text == "tot" || u[j].text == "diner" || u[j].text == "dejeuner")) ||
            (lang == Lang.DE && (u[j].text == "fruh"))
        if (u[j].text == "morning" && i > 0 && u[i - 1].text == "good") return null
        if (u[j].text in MEALS && j == i) {
            val p = Parts(partOfDay = Pod.NAMES[pod])
            return p to Comp(CK.POINT, p, i, j + 1, 0)
        }
        val p = Parts(day = day, partOfDay = Pod.NAMES[pod])
        return p to Comp(CK.POINT, p, i, j + 1, if (weak) 1 else 2)
    }

    private val MEALS = setOf("lunch", "dinner", "supper", "breakfast", "pranzo", "cena", "colazione", "diner", "dejeuner",
        "petit dejeuner", "comida", "la comida", "almuerzo", "desayuno", "la cena", "abendessen", "mittagessen", "fruhstuck",
        "abendbrot", "merienda", "merenda", "gouter", "aperitivo", "apero", "午饭", "晚饭", "早饭", "早餐", "午餐", "晚餐", "中饭")

    fun dayRelName(v: Int): String? = when (v) {
        0 -> "today"; 1 -> "tomorrow"; 2 -> "the day after tomorrow"; else -> null
    }

    // ---------------------------------------------------------------- days and dates

    private fun ddmm(d: Int, m: Int): String? {
        if (m !in 1..12 || d !in 1..31) return null
        if (d > LocalDate.of(2024, m, 1).lengthOfMonth()) return null
        return "${d.toString().padStart(2, '0')}/${m.toString().padStart(2, '0')}"
    }

    private fun ddmm(d: LocalDate) = ddmm(d.dayOfMonth, d.monthValue)!!

    /** The next date (today or later) with this day of month, for "the 20th" with no month. */
    private fun dayOfMonth(d: Int): String? {
        val today = now.toLocalDate()
        var ym = today.withDayOfMonth(1)
        for (k in 0..2) {
            if (d <= ym.lengthOfMonth()) {
                val dt = ym.withDayOfMonth(d)
                if (!dt.isBefore(today)) return ddmm(dt)
            }
            ym = ym.plusMonths(1)
        }
        return null
    }

    fun holidayDate(code: Int, year: Int): LocalDate? {
        if (code > 0) return try { LocalDate.of(year, code / 100, code % 100) } catch (e: Exception) { null }
        val easter = Holidays.easter(year)
        return when (code) {
            Hol.EASTER -> easter
            Hol.EASTER_MONDAY -> easter.plusDays(1)
            Hol.GOOD_FRIDAY -> easter.minusDays(2)
            Hol.HOLY_THURSDAY -> easter.minusDays(3)
            Hol.PALM_SUNDAY -> easter.minusDays(7)
            Hol.PENTECOST -> easter.plusDays(49)
            Hol.WHIT_MONDAY -> easter.plusDays(50)
            Hol.ASCENSION -> easter.plusDays(39)
            Hol.CORPUS_CHRISTI -> easter.plusDays(60)
            Hol.MARDI_GRAS -> easter.minusDays(47)
            Hol.ASH_WEDNESDAY -> easter.minusDays(46)
            Hol.ROSENMONTAG -> easter.minusDays(48)
            Hol.MOTHERS_DAY -> LocalDate.of(year, 5, 1).with(TemporalAdjusters.dayOfWeekInMonth(2, DayOfWeek.SUNDAY))
            Hol.MOTHERS_DAY_ES -> LocalDate.of(year, 5, 1).with(TemporalAdjusters.firstInMonth(DayOfWeek.SUNDAY))
            Hol.MOTHERS_DAY_FR -> {
                val d = LocalDate.of(year, 5, 31).with(TemporalAdjusters.lastInMonth(DayOfWeek.SUNDAY))
                if (d == easter.plusDays(49)) d.plusWeeks(1) else d
            }
            Hol.FATHERS_DAY_US -> LocalDate.of(year, 6, 1).with(TemporalAdjusters.dayOfWeekInMonth(3, DayOfWeek.SUNDAY))
            Hol.THANKSGIVING -> LocalDate.of(year, 11, 1).with(TemporalAdjusters.dayOfWeekInMonth(4, DayOfWeek.THURSDAY))
            Hol.CNY, Hol.CNY_EVE, Hol.LANTERN, Hol.MID_AUTUMN, Hol.DRAGON_BOAT -> Holidays.lunar(code, year)
            Hol.QINGMING -> LocalDate.of(year, 4, if (year % 4 == 0 || year % 4 == 1) 4 else 5)
            else -> null
        }
    }

    fun holiday(code: Int): String? {
        val today = now.toLocalDate()
        if (code == Hol.REVEILLON) {
            // French "réveillon": Christmas Eve, or New Year's Eve once Christmas is over
            return if (today.monthValue == 12 && today.dayOfMonth in 25..31) "31/12" else "24/12"
        }
        var d = holidayDate(code, today.year) ?: return null
        if (d.isBefore(today)) d = holidayDate(code, today.year + 1) ?: return null
        return ddmm(d)
    }

    /** Monday of next week plus the weekday, for "下周二" and "Tuesday of next week". */
    fun weekdayNextWeek(wd: Int): String {
        val today = now.toLocalDate()
        val monday = today.with(TemporalAdjusters.next(DayOfWeek.MONDAY)).let {
            if (today.dayOfWeek == DayOfWeek.MONDAY) today.plusWeeks(1) else it
        }
        return ddmm(monday.plusDays((wd - 1).toLong()))
    }

    private fun yearAfter(j: Int): Int {
        val y = card(j)
        if (y != null && y in 1990..2100) return j + 1
        return j
    }

    /** "next week" said after/before the unit at j? Returns end index if so. */
    private fun nextWeekAt(j: Int): Int? {
        var k = j
        if (has(k, T.OF) || has(k, T.THE)) k++
        if (has(k, T.THE)) k++
        if (has(k, T.NEXT)) {
            var q = k + 1
            if (has(q, T.GE)) q++
            if (sense(q, T.UNIT)?.v == Un.WEEK) return q + 1
        }
        if (sense(k, T.UNIT)?.v == Un.WEEK && has(k + 1, T.NEXT)) return k + 2
        return null
    }

    fun dayPiece(i: Int): Pair<Parts, Comp>? {
        val cands = ArrayList<Pair<Parts, Comp>>()
        fun add(p: Parts, e: Int, st: Int = 2) { cands.add(p to Comp(CK.POINT, p, i, e, st)) }
        fun addVoid(e: Int) { cands.add(Parts() to Comp(CK.VOID, Parts(), i, e, 1)) }
        var j = i
        var g = 0
        var hadArt = false
        while (g < 3 && (has(j, T.ON) || has(j, T.THE) || (has(j, T.AT) && lang != Lang.EN) || has(j, T.OF) && dayNum(j + 1) != null && g == 0)) {
            if (has(j, T.DAYREL) || has(j, T.WEEKDAY) || has(j, T.HOLIDAY) || has(j, T.DAYPOD)) break
            hadArt = true; j++; g++
        }
        val start = j
        // today / tomorrow / ...
        sense(j, T.DAYREL)?.let { s ->
            when {
                s.v < 0 -> addVoid(j + 1)
                s.v == 3 -> add(Parts(anchor = Parts(day = "the day after tomorrow"), inSpan = Span(days = 1)), j + 1)
                else -> {
                    var e = j + 1
                    // "domani a otto", "demain en huit": handled by anchorExpr
                    add(Parts(day = dayRelName(s.v)), e)
                }
            }
        }
        sense(j, T.DAYPOD)?.let { s ->
            if (s.v < 0) addVoid(j + 1) else add(Parts(day = dayRelName(s.v), partOfDay = Pod.NAMES[s.w]), j + 1)
        }
        // THIS + POD: this afternoon, questa sera
        if (has(j, T.THIS) && has(j + 1, T.POD)) {
            val p = sense(j + 1, T.POD)!!.v
            add(Parts(day = "today", partOfDay = Pod.NAMES[p]), j + 2)
        }
        // weekdays
        run {
            var k = j
            var next = false
            var afterNext = false
            var g2 = 0
            while (g2 < 3 && (has(k, T.NEXT) || has(k, T.THIS) || has(k, T.THE) || has(k, T.GE) || has(k, T.AFTERNEXT))) {
                if (has(k, T.WEEKDAY)) break
                if (has(k, T.AFTERNEXT)) afterNext = true
                if (has(k, T.NEXT)) next = true
                k++; g2++
            }
            // 下周二, "next week tuesday"
            var zhNextWeek = false
            if (has(k - 1, T.NEXT) && sense(k, T.UNIT)?.v == Un.WEEK && has(k + 1, T.WEEKDAY)) { zhNextWeek = true; k++ }
            val wd = sense(k, T.WEEKDAY) ?: return@run
            if (has(k, T.LAST) && !has(k, T.NEXT)) return@run
            var e = k + 1
            var wdNext = false
            if (has(e, T.NEXT) && !has(e, T.UNIT)) { e++; wdNext = true }
            if (has(e, T.AFTERNEXT)) { afterNext = true; e++ }
            // weekday + date: lunedì 20, Monday the 20th, Freitag den 20.
            var q = e
            if (has(q, T.THE) || (isPunct(q) && u[q].text == ",")) q++
            if (has(q, T.THE)) q++
            val dn = dayNum(q)
            if (dn != null && !has(q + 1, T.UNIT) && !has(q + 1, T.OCLOCK) && !has(q + 1, T.PAST) && !has(q + 1, T.MINUS) &&
                !has(q + 1, T.AND) && !has(q + 1, T.PM) && !has(q + 1, T.AM) && (u[q].tok?.kind != K.TIME)) {
                // a month may follow
                var r = q + 1
                if (has(r, T.OF)) r++
                val mo = sense(r, T.MONTH)
                if (mo != null) { ddmm(dn, mo.v)?.let { add(Parts(day = it), yearAfter(r + 1)) } }
                else if (isOrd(q) || has(q - 1, T.THE) || lang != Lang.EN) {
                    dayOfMonth(dn)?.let { add(Parts(day = it), q + 1, 2) }
                }
            }
            val name = Resolver.WEEKDAYS[wd.v - 1]
            val nw = nextWeekAt(e)
            when {
                afterNext -> add(Parts(anchor = Parts(day = name), inSpan = Span(weeks = 1)), e)
                zhNextWeek -> add(Parts(day = weekdayNextWeek(wd.v)), e)
                nw != null -> add(Parts(day = weekdayNextWeek(wd.v)), nw)
                else -> add(Parts(day = name), e)
            }
        }
        // next week / la settimana prossima / 下周
        run {
            var k = j
            if (has(k, T.THE)) k++
            if (has(k, T.NEXT)) {
                var q = k + 1
                if (has(q, T.GE)) q++
                if (sense(q, T.UNIT)?.v == Un.WEEK && !has(q + 1, T.WEEKDAY)) add(Parts(day = "next week"), q + 1)
                if (has(q, T.WEEKEND)) add(Parts(day = "saturday"), q + 1)
                if (has(q, T.AFTERNEXT) && sense(q + 1, T.UNIT)?.v == Un.WEEK) add(Parts(inSpan = Span(weeks = 2)), q + 2)
            }
            if (sense(k, T.UNIT)?.v == Un.WEEK && has(k + 1, T.NEXT)) add(Parts(day = "next week"), k + 2)
            if (has(k, T.AFTERNEXT) && sense(k + 1, T.UNIT)?.v == Un.WEEK) add(Parts(inSpan = Span(weeks = 2)), k + 2)
            if (sense(k, T.UNIT)?.v == Un.WEEK && has(k + 1, T.AFTERNEXT)) add(Parts(inSpan = Span(weeks = 2)), k + 2)
            if (has(k, T.WEEKEND)) {
                var e = k + 1
                if (has(e, T.NEXT)) e++
                if (has(e, T.AFTERNEXT)) add(Parts(anchor = Parts(day = "saturday"), inSpan = Span(weeks = 1)), e + 1)
                else add(Parts(day = "saturday"), e)
            }
            if (has(k, T.THIS) && has(k + 1, T.WEEKEND)) add(Parts(day = "saturday"), k + 2)
        }
        // holidays: Christmas, la vigilia di Natale
        run {
            var k = j
            if (has(k, T.THE)) k++
            if (has(k, T.DAYW) && (has(k + 1, T.OF) || has(k + 1, T.HOLIDAY))) {
                val q = if (has(k + 1, T.OF)) k + 2 else k + 1
                if (has(q, T.HOLIDAY)) k = q
            }
            val hs = sense(k, T.HOLIDAY) ?: return@run
            holiday(hs.v)?.let { d ->
                var pod: String? = null
                val txt = u[k].text
                if (hs.v == 1231 && pod == null && (txt.contains("notte") || txt.contains("nacht") || txt.contains("nuit") ||
                        txt.contains("noche") || txt.contains("夜") || txt.contains("sera") || txt.contains("soir") ||
                        txt.contains("eve") || txt.contains("abend") || txt.contains("cenone") || txt.contains("veglione") ||
                        txt.contains("reveillon") || txt.contains("vieja") || txt.contains("nye"))) {
                    pod = if (txt.contains("notte") || txt.contains("nacht") || txt.contains("nuit")) "night" else null
                }
                if (hs.v == 1224 && (txt.contains("notte") || txt.contains("nuit") || txt.contains("nacht"))) pod = "night"
                if (Regex("\\b(sera|soir|abend|evening|noche)\\b").containsMatchIn(txt) || txt.contains("夜") && hs.v != 1224) pod = pod ?: "evening"
                if (hs.v == 1231 || hs.v == 1224 || hs.v == Hol.CNY_EVE || hs.v == Hol.REVEILLON) eveDays.add(d)
                add(Parts(day = d, partOfDay = pod), yearAfter(k + 1))
            }
        }
        // EVE + holiday/date ("la veille de Noël" is in the lexicon; "the eve of X", "la vigilia di Pasqua")
        if (has(j, T.EVE)) {
            var k = j + 1
            if (has(k, T.OF)) k++
            val inner = dayPiece(k)
            if (inner != null && inner.first.day != null && inner.first.day!!.contains('/')) {
                val d = inner.first.day!!
                // any year would do, but only a leap year has 29 February (Mardi Gras in 2028)
                val date = LocalDate.of(if (d == "29/02") 2024 else 2023, d.substring(3).toInt(), d.substring(0, 2).toInt())
                val eveText = u[j].text
                val pod = if (eveText.contains("sera") || eveText.contains("abend") || eveText.contains("soir") ||
                    eveText.contains("night") || eveText.contains("noche") || eveText.contains("evening")) "evening" else null
                add(Parts(day = ddmm(date.minusDays(1)), partOfDay = pod), inner.second.e)
            }
        }
        // dates: 20 dicembre, the 20th of December, December 20th, 20/12, 20.12., 12月20日
        run {
            var k = j
            if (has(k, T.THE) && !hadArt) k++
            val dn = dayNum(k)
            if (dn != null) {
                var q = k + 1
                var g3 = 0
                while (g3 < 2 && (has(q, T.OF) || has(q, T.THE))) { q++; g3++ }
                val mo = sense(q, T.MONTH)
                if (mo != null && !(lang == Lang.ZH)) {
                    ddmm(dn, mo.v)?.let { add(Parts(day = it), yearAfter(q + 1)) }
                } else if (lang == Lang.ZH && has(k + 1, T.MONTHUNIT_ZH)) {
                    val mm = card(k)
                    val dd = dayNum(k + 2)
                    if (mm != null && dd != null && has(k + 3, T.DAYUNIT_ZH)) ddmm(dd, mm)?.let { add(Parts(day = it), k + 4) }
                    else if (mm != null && mm in 1..12 && (k + 2 >= n || !has(k + 2, T.UNIT))) {
                        // a month alone: the 1st
                        ddmm(1, mm)?.let { add(Parts(day = it), k + 2, 1) }
                    }
                } else if (lang == Lang.ZH && has(k + 1, T.DAYUNIT_ZH) && (k + 2 >= n || u[k + 2].senses.isNotEmpty() || isPunct(k + 2))) {
                    dayOfMonth(dn)?.let { add(Parts(day = it), k + 2) }
                } else {
                    // the day of the month alone
                    val ordinal = isOrd(k)
                    val article = hadArt || k > j
                    val follows = has(k + 1, T.UNIT) || has(k + 1, T.OCLOCK) || has(k + 1, T.PAST) || has(k + 1, T.MINUS) ||
                        has(k + 1, T.PM) || has(k + 1, T.AM) || has(k + 1, T.TO) && card(k + 2) != null && lang !in setOf(Lang.IT, Lang.ES, Lang.FR) || has(k + 1, T.AND) && lang == Lang.IT ||
                        u[k].kind == K.TIME || u[k].kind == K.PAIR || has(k + 1, T.POD)
                    val prevAt = i > 0 && (has(i - 1, T.AT) || has(i - 1, T.ARTCLOCK)) && !hadArt
                    val allowed = when (lang) {
                        Lang.IT -> article && u.getOrNull(k - 1)?.text in setOf("il", "l", "del", "al", "dal", "entro il", "per il", "nel", "sul", "giorno", "dell") || ordinal
                        Lang.ES -> article && u.getOrNull(k - 1)?.text in setOf("el", "del", "al", "para el", "hasta el", "el dia", "dia") || ordinal
                        Lang.FR -> article && u.getOrNull(k - 1)?.text in setOf("le", "du", "au", "pour le", "d ici le", "jusqu au") || ordinal
                        Lang.DE -> ordinal
                        Lang.EN -> ordinal
                        Lang.ZH -> false
                    }
                    // a spelled ordinal is a day only as "il quarto", "the fourth", ending the phrase:
                    // "al quarto piano", "Secondo Marco", "im vierten Stock" are not dates
                    val spelled = ordinal && u[k].tok?.kind != K.NUM
                    val spelledOk = !spelled || article && (boundaryAt(k + 1) || has(k + 1, T.OF))
                    // "on the 25th we have lunch": after "on" an ordinal in digits is a day ("on the 3rd floor" is not)
                    val onDay = k > i && has(i, T.ON) && !spelled && !has(k + 1, T.MEASURE)
                    if (allowed && spelledOk && !follows && !prevAt && (boundaryAt(k + 1) || lang !in setOf(Lang.EN, Lang.FR) || !ordinal || onDay)) dayOfMonth(dn)?.let { add(Parts(day = it), k + 1, 1) }
                }
            }
            // MONTH [the] dd
            val mo = sense(k, T.MONTH)
            if (mo != null) {
                var q = k + 1
                if (has(q, T.THE)) q++
                val d2 = dayNum(q)
                if (d2 != null && !has(q + 1, T.UNIT) && !has(q + 1, T.OCLOCK)) ddmm(d2, mo.v)?.let { add(Parts(day = it), yearAfter(q + 1)) }
            }
            val t = u.getOrNull(k)?.tok
            if (t != null && (t.kind == K.SLASH || t.kind == K.DDATE)) {
                val d = ddmm(t.a, t.b) ?: ddmm(t.b, t.a)
                if (d != null) add(Parts(day = d), k + 1)
            }
            if (t != null && t.kind == K.PAIR && t.c == 2 && (hadArt || k > i) && !(i > 0 && has(i - 1, T.AT))) {
                if (t.b in 1..12 && t.a in 1..31) ddmm(t.a, t.b)?.let { add(Parts(day = it), k + 1) }
            }
        }
        // end of the month/week/year; next month
        run {
            if (has(j, T.MONTHREL)) {
                val first = now.toLocalDate().plusMonths(1).withDayOfMonth(1)
                add(Parts(day = ddmm(first)), j + 1, 1)
            }
            if (has(j, T.ENDOF)) {
                var k = j + 1
                var g4 = 0
                while (g4 < 2 && (has(k, T.OF) || has(k, T.THE) || has(k, T.THIS))) { k++; g4++ }
                val un = sense(k, T.UNIT)?.v
                val today = now.toLocalDate()
                when {
                    un == Un.MONTH || has(k, T.MONTHUNIT_ZH) -> {
                        var e = k + 1
                        var d = today.withDayOfMonth(today.lengthOfMonth())
                        if (has(e, T.NEXT)) { e++; d = today.plusMonths(1).let { it.withDayOfMonth(it.lengthOfMonth()) } }
                        add(Parts(day = ddmm(d)), e, 1)
                    }
                    un == Un.WEEK -> {
                        var e = k + 1
                        if (has(e, T.NEXT)) { e++; add(Parts(day = weekdayNextWeek(5)), e, 1) } else add(Parts(day = "friday"), e, 1)
                    }
                    un == Un.YEAR -> add(Parts(day = "31/12"), k + 1, 1)
                    un == Un.DAY || has(k, T.DAYW) -> add(Parts(partOfDay = "evening"), k + 1, 1)
                    has(k, T.MONTH) -> {
                        val mo = sense(k, T.MONTH)!!.v
                        val d = LocalDate.of(today.year, mo, 1)
                        add(Parts(day = ddmm(d.withDayOfMonth(d.lengthOfMonth()))), k + 1, 1)
                    }
                }
            }
            // zh: 月底 / 下个月5号
            if (lang == Lang.ZH && has(j, T.MONTHREL)) {
                val dn = dayNum(j + 1)
                if (dn != null && has(j + 2, T.DAYUNIT_ZH)) {
                    val first = now.toLocalDate().plusMonths(1).withDayOfMonth(1)
                    if (dn <= first.lengthOfMonth()) add(Parts(day = ddmm(first.withDayOfMonth(dn))), j + 3)
                }
            }
        }
        // day only as THIS + DAYW ("this day") ignore
        if (start > i && cands.isEmpty()) return null
        return cands.maxByOrNull { it.second.e }
    }

    // ---------------------------------------------------------------- same time

    fun sameTimePiece(i: Int): Pair<Parts, Comp>? {
        if (!has(i, T.SAMETIME)) return null
        val p = Parts(sameTime = true)
        return p to Comp(CK.POINT, p, i, i + 1, 2)
    }

    // ---------------------------------------------------------------- points

    class PointV(val parts: Parts, val s: Int, val e: Int, val strength: Int)

    /** Day, clock, part of day and "same time" pieces next to each other, merged. */
    fun pointAt(i: Int, ctxClock: Boolean): PointV? {
        var parts = Parts()
        var j = i
        var any = false
        var strength = 0
        var guard = 0
        var lastEnd = i
        while (j < n && guard < 8) {
            guard++
            val cands = listOfNotNull(dayPiece(j), clockPiece(j, ctxClock && !any), podPiece(j), sameTimePiece(j))
                .filter { it.second.kind == CK.POINT }
            val best = cands.filter { it.second.strength >= 1 || bare || ctxClock }.maxWithOrNull(compareBy<Pair<Parts, Comp>>({ it.second.e }, { it.second.strength }))
            if (best == null) {
                // glue between pieces: commas, articles
                if (any && (isPunct(j) && u[j].text == "," || has(j, T.THE) || has(j, T.OF) || has(j, T.ON) || has(j, T.AND) && lang != Lang.ZH) && j + 1 < n) {
                    val nx = listOfNotNull(dayPiece(j + 1), clockPiece(j + 1, false), podPiece(j + 1), sameTimePiece(j + 1))
                        .filter { it.second.kind == CK.POINT }.maxByOrNull { it.second.e }
                    if (nx != null && Merge.merge(parts, nx.first) != null && nx.second.strength >= 1) {
                        if (has(j, T.AND) && (parts.clock != null || nx.first.clock != null)) break
                        j++; continue
                    }
                }
                break
            }
            if (parts.clock != null && best.first.clock == null && best.first.partOfDay in setOf("noon", "midnight") && best.first.day == null) break
            if (rangeStart && parts.clock != null && best.first.clock == null && best.first.day == null && isNoonPhrase(j)) break
            val merged = Merge.merge(parts, best.first) ?: break
            // a weak clock after a strong one (6 30 handled in core) is not merged
            parts = merged
            strength = maxOf(strength, best.second.strength)
            any = true
            j = best.second.e
            lastEnd = j
        }
        if (!any) return null
        return PointV(parts, i, lastEnd, strength)
    }

    // ---------------------------------------------------------------- quantities

    fun spanOf(unit: Int, halves: Int): Span? = when (unit) {
        Un.MIN -> Span(minutes = halves / 2)
        Un.HOUR -> Span(minutes = halves * 30).normalized()
        Un.DAY -> if (halves % 2 == 0) Span(days = halves / 2) else Span(days = halves / 2, hours = 12)
        Un.WEEK -> if (halves % 2 == 0) Span(weeks = halves / 2) else Span(days = halves * 7 / 2, hours = if (halves * 7 % 2 == 1) 12 else 0)
        Un.MONTH -> {
            val months = halves / 2
            val d = ChronoUnit.DAYS.between(now.toLocalDate(), now.toLocalDate().plusMonths(months.toLong())).toInt() +
                (if (halves % 2 == 1) 15 else 0)
            Span(days = d)
        }
        Un.YEAR -> {
            val d = ChronoUnit.DAYS.between(now.toLocalDate(), now.toLocalDate().plusYears((halves / 2).toLong())).toInt() +
                (if (halves % 2 == 1) 182 else 0)
            Span(days = d)
        }
        Un.SEC -> Span(minutes = 0)
        else -> null
    }

    /** One quantity like "two hours", "an hour and a half", "a couple of days", "anderthalb Stunden". */
    fun qtyOne(i: Int): QtyV? {
        if (i !in 0 until n) return null
        var j = i
        var g = 0
        while (g < 2 && (has(j, T.ABOUTNUM) || has(j, T.AROUND)) && !has(j, T.NUM)) { j++; g++ }
        // fixed quantities: mezz'ora, quarter of an hour, fortnight, huit jours
        if (has(j, T.ART) && has(j + 1, T.QTY)) j++
        sense(j, T.QTY)?.let { q ->
            var e = j + 1
            var span = if (q.v == Un.MIN) Span(minutes = q.w).normalized() else spanOf(q.v, q.w * 2)!!
            if (q.v == Un.HOUR && q.w == 1 && (has(e, T.AND) && has(e + 1, T.HALF) || has(e, T.HALF))) {
                span = Span(hours = 1, minutes = 30); e += if (has(e, T.HALF)) 1 else 2
            } else if (q.v == Un.HOUR && q.w == 1 && has(e, T.QUARTER) && connectorPhrase(e)) {
                span = Span(hours = 1, minutes = 15); e += 1
            } else if (q.v == Un.HOUR && q.w == 1 && has(e, T.AND)) {
                minAt(e + 1)?.let { (mv, me) -> if (!has(e + 1, T.HALF)) { span = Span(hours = 1, minutes = mv); e = me } }
            }
            return QtyV(span, e)
        }
        if (j >= n) return null // the note ends on "environ", "circa"
        // 1h30, 2h (written durations)
        u[j].tok?.let { t ->
            if (t.kind == K.TIME && t.text.contains('h') && t.a in 0..99) {
                var e = j + 1
                var sp = Span(hours = t.a, minutes = t.b).normalized()
                if (t.b == 0 && has(e, T.HALF) && connectorPhrase(e)) { sp = sp + Span(minutes = 30); e++ }
                return QtyV(sp, e)
            }
        }
        // amount
        var halves: Int
        var k: Int
        var st = 2
        val c = card(j)
        val t = u.getOrNull(j)?.tok
        when {
            t != null && t.kind == K.PAIR && t.c == 1 && t.b in 1..9 -> { halves = t.a * 2 + (if (t.b == 5) 1 else 0); k = j + 1 }
            has(j, T.NUMHALF) -> { halves = sense(j, T.NUMHALF)!!.v; k = j + 1 }
            has(j, T.COUPLE) -> { halves = 4; k = j + 1; if (has(k, T.OF)) k++ }
            has(j, T.FEW) -> { halves = 6; k = j + 1; if (has(k, T.OF)) k++ }
            c != null && (u[j].tok?.ord != true) -> {
                halves = c * 2; k = j + 1
                // "two or three hours": take the first
                if ((has(k, T.OR) || u.getOrNull(k)?.kind == K.DASH) && card(k + 1) != null) k += 2
                if (has(k, T.AND) && has(k + 1, T.HALF) && sense(k + 2, T.UNIT) != null) { halves += 1; k += 2 }
                else if (has(k, T.HALF) && sense(k + 1, T.UNIT) != null) { halves += 1; k += 1 }
            }
            has(j, T.ART) -> { halves = 2; k = j + 1 }
            lang == Lang.EN && u[j].text in setOf("to", "too") && j > 0 && has(j - 1, T.IN_PRE) && sense(j + 1, T.UNIT) != null -> { halves = 4; k = j + 1 }
            (has(j, T.THREEQ) || has(j, T.QUARTER) && !has(j, T.NUM)) && sense(j + 1, T.UNIT)?.v == Un.HOUR -> {
                return QtyV(Span(minutes = if (has(j, T.THREEQ)) 45 else 15), j + 2)
            }
            has(j, T.HALF) && (has(j + 1, T.ART) || has(j + 1, T.GE)) && sense(j + 2, T.UNIT) != null -> { halves = 1; k = j + 2 }
            has(j, T.HALF) && sense(j + 1, T.UNIT) != null && lang != Lang.EN -> { halves = 1; k = j + 1 }
            sense(j, T.UNIT) != null && has(j + 1, T.AND) && has(j + 2, T.HALF) -> { halves = 2; k = j; st = 1 }
            sense(j, T.UNIT) != null && has(j + 1, T.HALF) && connectorPhrase(j + 1) && j > 0 && (has(j - 1, T.IN_PRE) || has(j - 1, T.FOR)) -> { halves = 2; k = j; st = 2 }
            else -> return null
        }
        if (has(k, T.OF) && sense(k + 1, T.UNIT) != null) k++
        if (has(k, T.ADJ) && !has(k, T.HALF) && (sense(k + 1, T.UNIT) != null || sense(k + 1, T.QTY) != null)) {
            k++
            // "una buona mezz'ora", "einer guten halben Stunde"
            sense(k, T.QTY)?.let { q -> if (halves == 2) { var e = k + 1; return QtyV(if (q.v == Un.MIN) Span(minutes = q.w).normalized() else spanOf(q.v, q.w * 2)!!, e) } }
        }
        if (has(k, T.GE)) k++
        if (lang == Lang.ZH && has(k, T.HALF) && sense(k + 1, T.UNIT) != null) { halves += 1; k++ }
        if (lang == Lang.ZH && halves % 2 == 0 && sense(k, T.QTY)?.let { it.v == Un.MIN && it.w == 30 } == true && u[k].text.startsWith("半")) {
            return QtyV(Span(hours = halves / 2, minutes = 30), k + 1, st)
        }
        val un = sense(k, T.UNIT) ?: run {
            if (lang == Lang.ZH && has(k, T.MONTHUNIT_ZH) && has(k - 1, T.GE)) S(T.UNIT, Un.MONTH) else null
        } ?: return null
        // Chinese "天" after a number is a day count; "日" alone is not
        var e = k + 1
        var span = spanOf(un.v, halves) ?: return null
        // "and a half" after the unit: un'ora e mezza, una hora y media, une heure et demie, zwei Stunden und eine halbe
        if (has(e, T.AND) && has(e + 1, T.HALF) && halves % 2 == 0 && !has(e + 2, T.UNIT)) {
            span = spanOf(un.v, halves + 1)!!; e += 2
        } else if (has(e, T.HALF) && connectorPhrase(e) && halves % 2 == 0) {
            span = spanOf(un.v, halves + 1)!!; e += 1
        } else if (un.v == Un.HOUR && halves % 2 == 0 && has(e, T.QUARTER) && connectorPhrase(e)) {
            span = span + Span(minutes = 15); e += 1
        } else if (un.v == Un.HOUR && halves % 2 == 0 && (has(e, T.AND) && (has(e + 1, T.QUARTER) || has(e + 2, T.QUARTER)))) {
            val q = if (has(e + 1, T.QUARTER)) e + 2 else e + 3
            span = span + Span(minutes = 15); e = q
        } else if (un.v == Un.HOUR && halves % 2 == 0 && (has(e, T.AND) && has(e + 1, T.THREEQ))) {
            span = span + Span(minutes = 45); e += 2
        } else if (un.v == Un.HOUR && halves % 2 == 0 && has(e, T.AND) && card(e + 1)?.let { it in 1..59 } == true &&
            (sense(e + 2, T.UNIT)?.v == Un.MIN || sense(e + 2, T.UNIT) == null)) {
            // un'ora e venti (minuti)
            span = span + Span(minutes = card(e + 1)!!); e += if (sense(e + 2, T.UNIT)?.v == Un.MIN) 3 else 2
        } else if (un.v == Un.HOUR && halves % 2 == 0 && card(e)?.let { it in 1..59 } == true && sense(e + 1, T.UNIT)?.v == Un.MIN) {
            span = span + Span(minutes = card(e)!!); e += 2
        } else if (un.v == Un.HOUR && halves % 2 == 0 && card(e)?.let { it in 5..59 } == true && boundaryAt(e + 1) && !has(e + 1, T.UNIT)) {
            span = span + Span(minutes = card(e)!!); e += 1
        }
        if (un.v == Un.SEC) st = 1
        return QtyV(span, e, st)
    }

    /** A quantity, possibly compound: "2 hours and 15 minutes", "un giorno e mezzo". */
    fun qtyAt(i: Int): QtyV? {
        var q = qtyOne(i) ?: return null
        var guard = 0
        while (guard < 3) {
            guard++
            var k = q.end
            if (has(k, T.AND) || (isPunct(k) && u[k].text == ",")) k++
            val q2 = qtyOne(k) ?: break
            if (q2.span.totalMinutes >= q.span.totalMinutes) break
            q = QtyV(q.span + q2.span, q2.end, minOf(q.strength, q2.strength))
        }
        // trailing approximations: "20 minutes or so", "-ish"
        var e = q.end
        while (has(e, T.APPROX)) e++
        return QtyV(q.span, e, q.strength)
    }

    // ---------------------------------------------------------------- top-level recognisers

    fun inExpr(i: Int): Comp? {
        val cands = ArrayList<Comp>()
        // IN_PRE qty [IN_POST]
        if (has(i, T.IN_PRE)) {
            var j = i + 1
            if (has(j, T.ABOUTNUM) || has(j, T.AROUND)) j++
            val q = qtyAt(j) ?: if (has(i, T.QTY) || has(i, T.ART)) null else null
            if (q != null) {
                var e = q.end
                if (has(e, T.IN_POST) && !has(e, T.AFTER)) e++
                // "in 3 days time"
                cands.add(Comp(CK.IN, Parts(inSpan = q.span), i, e, 2))
            }
            if (q == null && lang == Lang.EN && card(j)?.let { it in 1..60 } == true && (j + 1 >= n || isPunct(j + 1) ||
                    has(j + 1, T.REMIND) || has(j + 1, T.AND) || has(j + 1, T.PM).not() && boundaryAt(j + 1) && !has(j + 1, T.POD))) {
                cands.add(Comp(CK.IN, Parts(inSpan = Span(minutes = card(j)!!)), i, j + 1, 1))
            }
        }
        // qty IN_POST
        run {
            val q = qtyAt(i) ?: return@run
            if (has(q.end, T.IN_POST)) {
                cands.add(Comp(CK.IN, Parts(inSpan = q.span), i, q.end + 1, 2))
            }
            // qty ago → nothing
            if (has(q.end, T.VOID)) cands.add(Comp(CK.VOID, Parts(), i, q.end + 1, 2))
        }
        // AFTER qty: "after 20 minutes", "dopo 20 minuti", "nach 20 Minuten"
        if (has(i, T.AFTER) || (lang == Lang.ZH && has(i, T.IN_PRE))) {
            val q = qtyAt(i + 1)
            if (q != null) cands.add(Comp(CK.IN, Parts(inSpan = q.span), i, q.end, 2))
        }
        // German "vor 3 Tagen", French "il y a", Spanish "hace": ago
        if (has(i, T.VOID) || (lang == Lang.DE && has(i, T.BEFORE))) {
            val q = qtyAt(i + 1)
            if (q != null) cands.add(Comp(CK.VOID, Parts(), i, q.end, 2))
        }
        return cands.maxByOrNull { it.e }
    }

    fun durExpr(i: Int): Comp? {
        val cands = ArrayList<Comp>()
        if (has(i, T.FOR)) {
            var j = i + 1
            if (has(j, T.ABOUTNUM) || has(j, T.AROUND)) j++
            val q = qtyAt(j)
            if (q != null) {
                // French "pour deux heures" and Spanish "por la tarde" are not durations
                val frHour = lang == Lang.FR && u[i].text == "pour" && q.span.hours > 0 && q.span.minutes == 0 && !has(j, T.QTY)
                if (!frHour) {
                    var e = q.end
                    if (has(e, T.LONG)) e++
                    cands.add(Comp(CK.DURATION, Parts(duration = q.span), i, e, 2))
                }
            }
        }
        run {
            val q = qtyAt(i) ?: return@run
            if (has(q.end, T.LONG)) cands.add(Comp(CK.DURATION, Parts(duration = q.span), i, q.end + 1, 2))
            // "block out two hours", "lerne zwei Stunden": a bare amount of time in a sentence is how long
            if (!bare && lang != Lang.ZH && q.span.hasTime && !q.span.hasDate && !has(q.end, T.IN_POST) && !has(q.end, T.AFTER) &&
                !has(q.end, T.BEFORE) && !has(q.end, T.VOID) && (i == 0 || !has(i - 1, T.IN_PRE) && !has(i - 1, T.FOR) && !has(i - 1, T.AFTER) && !has(i - 1, T.VOID)) &&
                !has(i, T.IN_PRE) && !has(i, T.FOR) && q.span.totalMinutes < 100 * 60 &&
                ((maxOf(0, i - 2) until i).any { u[it].kind == K.WORD && u[it].senses.isEmpty() } ||
                    (q.end until minOf(n, q.end + 2)).any { u[it].kind == K.WORD && u[it].senses.isEmpty() })) {
                cands.add(Comp(CK.DURATION, Parts(duration = q.span), i, q.end, 1))
            }
            // Chinese: 看孩子两个小时 (a quantity not followed by 后)
            if (lang == Lang.ZH && !has(q.end, T.IN_POST) && !has(q.end, T.AFTER) && !has(q.end, T.BEFORE) && i > 0 &&
                !has(i - 1, T.IN_PRE) && (q.span.hasTime) && u[i - 1].senses.isEmpty()) {
                cands.add(Comp(CK.DURATION, Parts(duration = q.span), i, q.end, 1))
            }
        }
        return cands.maxByOrNull { it.e }
    }

    /** A quantity or a day with a definite article, as in "the day before". */
    private fun anchorQuantity(i: Int): QtyV? {
        val qty = qtyAt(i)
        if (qty != null) return qty
        val j = if (has(i, T.THE)) i + 1 else i
        return if (has(j, T.DAYW) && (has(j + 1, T.AFTER) || has(j + 1, T.BEFORE))) {
            QtyV(Span(days = 1), j + 1)
        } else null
    }

    /** "two weeks after tomorrow", "Monday week", "lunedì a otto", "the day after Christmas", "an hour before 5". */
    fun anchorExpr(i: Int): Comp? {
        val cands = ArrayList<Comp>()
        fun withAnchor(q: Span, pt: PointV, s: Int, e: Int, negative: Boolean) {
            val p = pt.parts
            val sp = if (negative) -q else q
            if (p.day == null && p.anchor == null && p.inSpan == null && p.clock != null) {
                // clock arithmetic: an hour before 5
                val c = Clock.shift(p, sp) ?: return
                cands.add(Comp(CK.POINT, c, s, e, 2)); return
            }
            if (p.day == null && p.anchor == null) return
            val anchorParts = Parts(day = p.day, anchor = p.anchor, inSpan = p.inSpan)
            if (p.anchor != null || p.inSpan != null) return
            val outer = Parts(clock = p.clock, partOfDay = p.partOfDay, sameTime = p.sameTime)
            if (p.day == "today") {
                cands.add(Comp(CK.IN, outer.copy(inSpan = sp), s, e, 2)); return
            }
            // a fixed date with a small shift becomes a date ("the day after Christmas")
            val d = p.day!!
            if (d.contains('/') && !sp.hasTime && sp.totalMinutes.let { kotlin.math.abs(it) } <= 14L * 24 * 60) {
                val dd = Resolver.dateOf(d, now)
                if (dd != null) {
                    val nd = dd.plusDays(sp.weeks * 7L + sp.days)
                    if (nd.year == dd.year) {
                        cands.add(Comp(CK.POINT, outer.copy(day = ddmm(nd)), s, e, 2)); return
                    }
                }
            }
            cands.add(Comp(CK.POINT, outer.copy(anchor = anchorParts, inSpan = sp), s, e, 2))
        }
        // qty AFTER/BEFORE/FROM point
        run {
            val q = anchorQuantity(i) ?: return@run
            val k = q.end
            if (sense(k, T.DAYREL)?.v == 2 && (u[k].text.startsWith("dopo") || u[k].text.startsWith("apres") || u[k].text.startsWith("uber"))) {
                withAnchor(q.span, PointV(Parts(day = "tomorrow"), k, k + 1, 2), i, k + 1, false)
                return@run
            }
            val after = has(k, T.AFTER) || (lang == Lang.EN && u.getOrNull(k)?.text == "from") ||
                (lang == Lang.IT && u.getOrNull(k)?.text in setOf("da", "dal", "dalla", "a partire da")) ||
                (lang == Lang.EN && u.getOrNull(k)?.text in setOf("on", "after"))
            val before = has(k, T.BEFORE) && !(lang == Lang.DE && false)
            if (!after && !before) return@run
            val pt = pointAt(k + 1, true) ?: return@run
            if (pt.strength < 1) return@run
            withAnchor(q.span, pt, i, pt.e, before && !after)
        }
        // point qty: "Monday week", "tomorrow week", "Friday fortnight"; point WEEKLATER; point IN qty
        run {
            val dp = dayPiece(i) ?: return@run
            val p = dp.first
            if (p.day == null || p.anchor != null) return@run
            var k = dp.second.e
            val pt = PointV(p, i, k, 2)
            if (has(k, T.WEEKLATER)) {
                val v = sense(k, T.WEEKLATER)!!.v.let { if (it == 0) 7 else it }
                withAnchor(Span(days = v).let { if (v % 7 == 0) Span(weeks = v / 7) else it }, pt, i, k + 1, false); return@run
            }
            if (lang == Lang.EN) {
                val q = qtyOne(k)
                if (q != null && (q.span.weeks > 0 && q.span.days == 0 && !q.span.hasTime) && (u[k].text == "week" || u[k].text == "fortnight" || u[k].text == "a fortnight")) {
                    withAnchor(q.span, pt, i, q.end, false); return@run
                }
                if (u.getOrNull(k)?.text == "week" || u.getOrNull(k)?.text == "fortnight") {
                    withAnchor(if (u[k].text == "week") Span(weeks = 1) else Span(weeks = 2), pt, i, k + 1, false); return@run
                }
            }
            if (has(k, T.IN_PRE) && (lang == Lang.ES || lang == Lang.FR) && (card(k + 1) == 8 || card(k + 1) == 15) && (sense(k + 2, T.UNIT) == null || sense(k + 2, T.UNIT)?.v == Un.DAY)) {
                withAnchor(Span(weeks = if (card(k + 1) == 8) 1 else 2), pt, i, if (sense(k + 2, T.UNIT) != null) k + 3 else k + 2, false); return@run
            }
            if (has(k, T.IN_PRE) && lang != Lang.EN) {
                val q = qtyAt(k + 1)
                if (q != null && q.span.hasDate && !q.span.hasTime) withAnchor(q.span, pt, i, q.end, false)
            }
            // zh: 圣诞节后两天, 圣诞节前一天
            if (lang == Lang.ZH && (has(k, T.AFTER) || has(k, T.BEFORE))) {
                val q = qtyAt(k + 1)
                if (q != null) withAnchor(q.span, pt, i, q.end, has(k, T.BEFORE))
            }
        }
        // English "a week on Monday", "a week Monday"
        return cands.maxByOrNull { it.e }
    }

    /** FROM a TO b, BETWEEN a AND b, a - b. */
    fun rangeExpr(i: Int): Comp? {
        var j = i
        var opener: T? = null
        if (has(j, T.FROM)) { opener = T.FROM; j++ }
        else if (has(j, T.BETWEEN)) { opener = T.BETWEEN; j++ }
        if (opener != null && (has(j, T.THE) || has(j, T.ARTCLOCK)) && !has(j, T.NUM)) j++
        rangeStart = opener != null
        val a = try { pointAt(j, true) ?: rangeNum(j) } finally { rangeStart = false } ?: return null
        var k = a.e
        if (k >= n) return null
        // "à midi", "a mezzogiorno" as the second end
        val noonEnd = isNoonPhrase(k) && u[k].text.split(' ').first() in setOf("a", "al", "to", "um", "bis", "till", "until", "fino")
        val sepOk = when (opener) {
            T.BETWEEN -> has(k, T.AND) || has(k, T.TORANGE) && lang == Lang.ZH
            else -> has(k, T.TORANGE) || has(k, T.UNTIL) || noonEnd
        }
        if (!sepOk) return null
        val dash = u[k].kind == K.DASH
        if (!noonEnd) k++
        if (has(k, T.THE) && !has(k, T.NUM) || has(k, T.ARTCLOCK) && !has(k, T.NUM)) k++
        val b = (if (noonEnd) pointAt(k, true)?.let { pv -> if (pv.parts.clock == null && pv.parts.partOfDay == "noon") PointV(Parts(clock = "12", day = pv.parts.day), pv.s, pv.e, 2) else if (pv.parts.clock == null && pv.parts.partOfDay == "midnight") PointV(Parts(clock = "0", day = pv.parts.day), pv.s, pv.e, 2) else pv } else pointAt(k, true)) ?: rangeNum(k) ?: return null
        if (opener == null && !dash) {
            // without "from" or "between", both ends must clearly be times or days of the same kind
            val ok = (a.parts.clock != null && b.parts.clock != null && a.strength >= 1 && b.strength >= 1 && (a.strength == 2 || b.strength == 2)) ||
                (a.parts.day != null && b.parts.day != null && a.parts.clock == null && b.parts.clock == null) ||
                lang == Lang.ZH && a.parts.clock != null && b.parts.clock != null
            if (!ok) return null
            // "ten to six" is a clock, read as such by clockCore
        }
        if (opener == null && dash && a.parts.clock == null && a.parts.day == null) return null
        var sp = a.parts
        var ep = b.parts
        // day of month shared: dal 20 al 27 dicembre
        if (sp.day == null && sp.clock != null && ep.day != null && ep.day!!.contains('/') && ep.clock == null && sp.partOfDay == null) {
            val dn = sp.clock!!.toIntOrNull()
            if (dn != null && dn in 1..31) sp = Parts(day = ddmm(dn, ep.day!!.substring(3).toInt()))
        }
        // trailing part of day / am-pm applies to both: from 3 to 5 in the afternoon
        if (sp.clock != null && ep.clock != null) {
            val ha = sp.clock!!.substringBefore(':').toInt()
            val hb = ep.clock!!.substringBefore(':').toInt()
            if (sp.partOfDay == null && ep.partOfDay != null && ha in 1..12 && ha <= hb) sp = sp.copy(partOfDay = ep.partOfDay)
            if (ep.partOfDay == null && sp.partOfDay != null && hb in 1..12 && hb >= ha && sp.partOfDay != "morning") ep = ep.copy(partOfDay = sp.partOfDay)
            if (ep.partOfDay == null && sp.partOfDay == "morning" && hb > ha && hb <= 12) ep = ep.copy(partOfDay = "morning")
            if (hb > 12 && ha in 1..11 && ha + 12 <= hb && sp.partOfDay == null) sp = sp.copy(clock = (ha + 12).toString() + sp.clock!!.substringAfter(':', "").let { if (it.isEmpty()) "" else ":$it" })
        }
        if (ep.day == null && sp.day != null && (ep.clock != null || ep.partOfDay != null)) ep = ep.copy(day = sp.day)
        if (sp.day == null && ep.day != null && sp.clock != null && ep.clock != null && sp.anchor == null && sp.inSpan == null) sp = sp.copy(day = ep.day)
        val parts = sp.copy(until = ep)
        return Comp(CK.RANGE, parts, i, b.e, 2)
    }

    /** A bare number as a range end: "dalle 3 alle 5", "from 9 to 5". */
    private fun rangeNum(j: Int): PointV? {
        val c = card(j) ?: return null
        if (c !in 0..24) return null
        return PointV(Parts(clock = "$c"), j, j + 1, 1)
    }

    fun untilExpr(i: Int): Comp? {
        if (!has(i, T.UNTIL)) return null
        var j = i + 1
        if ((has(j, T.THE) || has(j, T.ARTCLOCK)) && !has(j, T.NUM) && !has(j, T.DAYREL) && !has(j, T.WEEKDAY) && !has(j, T.DAYPOD) && !has(j, T.POD) && !has(j, T.HOLIDAY)) j++
        val pt = pointAt(j, true) ?: rangeNum(j) ?: return null
        if (pt.strength < 1) return null
        return Comp(CK.UNTIL, Parts(until = pt.parts), i, pt.e, 2)
    }

    fun fromExpr(i: Int): Comp? {
        if (!has(i, T.FROM)) return null
        if (lang == Lang.FR && u[i].text in setOf("de", "du", "des")) return null
        if (lang == Lang.ES && u[i].text in setOf("de", "del")) return null
        if (lang == Lang.IT && u[i].text in setOf("da", "dai")) return null
        val pt = pointAt(i + 1, true) ?: return null
        if (pt.parts.clock == null && pt.parts.day == null) return null
        return Comp(CK.FROM, pt.parts, i, pt.e, 2)
    }

    /** Chinese says "in advance" before the quantity, as in "提前一小时提醒我". */
    fun prefixedAdvanceOffsets(): List<Comp> = (0 until n).mapNotNull { i ->
        if (!has(i, T.IN_ADVANCE)) return@mapNotNull null
        val qty = qtyAt(i + 1) ?: return@mapNotNull null
        Comp(CK.REL, Parts(), i, qty.end, 1, -qty.span)
    }

    private fun prio(k: CK) = when (k) {
        CK.RANGE -> 6; CK.UNTIL -> 5; CK.IN -> 4; CK.DURATION -> 4; CK.FROM -> 3; CK.REL -> 2; CK.POINT -> 1
        else -> 0
    }

    /** Everything recognised in the text, left to right, longest first. */
    fun scan(): List<Comp> {
        val out = ArrayList<Comp>()
        var i = 0
        while (i < n) {
            val cands = ArrayList<Comp>()
            rangeExpr(i)?.let { cands.add(it) }
            anchorExpr(i)?.let { cands.add(it) }
            untilExpr(i)?.let { cands.add(it) }
            inExpr(i)?.let { cands.add(it) }
            durExpr(i)?.let { cands.add(it) }
            fromExpr(i)?.let { cands.add(it) }
            pointAt(i, false)?.let { cands.add(Comp(CK.POINT, it.parts, it.s, it.e, it.strength)) }
            dayPiece(i)?.second?.let { if (it.kind == CK.VOID) cands.add(it) }
            // "it's 4 pm" says what time it is now; "it's at 4 pm" and "it's Thursday at 4 pm", when something is
            if (has(i, T.NOWIS)) pointAt(i + 1, true)?.let {
                if (it.parts.clock != null && (i + 1 until it.e).none { k -> has(k, T.AT) }) cands.add(Comp(CK.VOID, Parts(), i, it.e, 2))
            }
            // after a correction a bare number is a time: "at 10, actually make that 11"
            // only when a time was already said, and not for an article: "facciamo un pranzo" is a lunch, not one o'clock
            if (i > 0 && has(i - 1, T.CORRECT) && !has(i, T.ART) && out.any { it.parts.clock != null })
                clockPiece(i, true)?.let { (p, c) -> cands.add(Comp(CK.POINT, p, i, c.e, 1)) }
            if (has(i, T.NOW)) cands.add(Comp(CK.NOW, Parts(inSpan = Span()), i, i + 1, 0))
            if (has(i, T.LATER)) cands.add(Comp(CK.VOID, Parts(), i, i + 1, 1))
            if (has(i, T.VOID) && cands.isEmpty()) cands.add(Comp(CK.VOID, Parts(), i, i + 1, 0))
            // a bare quantity: "20 minuti" as a whole phrase
            if (bare) qtyAt(i)?.let { q -> cands.add(Comp(CK.IN, Parts(inSpan = q.span), i, q.end, 0)) }
            // "un'ora prima", "the day before": relative to another time in the note
            anchorQuantity(i)?.let { q ->
                if (has(q.end, T.BEFORE) && pointAt(q.end + 1, true) == null) cands.add(Comp(CK.REL, Parts(), i, q.end + 1, 1, -q.span))
            }
            val best = cands.maxWithOrNull(compareBy<Comp>({ it.e }, { it.strength }, { prio(it.kind) }))
            if (best == null || best.e <= i) { i++; continue }
            out.add(best)
            i = best.e
        }
        return out
    }
}

object Holidays {
    /** Gregorian Easter Sunday (anonymous algorithm). */
    fun easter(y: Int): LocalDate {
        val a = y % 19; val b = y / 100; val c = y % 100; val d = b / 4; val e = b % 4
        val f = (b + 8) / 25; val g = (b - f + 1) / 3; val h = (19 * a + b - d - g + 15) % 30
        val i = c / 4; val k = c % 4; val l = (32 + 2 * e + 2 * i - h - k) % 7
        val m = (a + 11 * h + 22 * l) / 451
        val month = (h + l - 7 * m + 114) / 31
        val day = ((h + l - 7 * m + 114) % 31) + 1
        return LocalDate.of(y, month, day)
    }

    // Chinese New Year (Gregorian dates), 2024-2040
    private val cny = mapOf(
        2024 to "02-10", 2025 to "01-29", 2026 to "02-17", 2027 to "02-06", 2028 to "01-26", 2029 to "02-13",
        2030 to "02-03", 2031 to "01-23", 2032 to "02-11", 2033 to "01-31", 2034 to "02-19", 2035 to "02-08",
        2036 to "01-28", 2037 to "02-15", 2038 to "02-04", 2039 to "01-24", 2040 to "02-12",
    )
    private val midAutumn = mapOf(
        2024 to "09-17", 2025 to "10-06", 2026 to "09-25", 2027 to "09-15", 2028 to "10-03", 2029 to "09-22",
        2030 to "09-12", 2031 to "10-01", 2032 to "09-19", 2033 to "09-08", 2034 to "09-27", 2035 to "09-16",
    )
    private val dragon = mapOf(
        2024 to "06-10", 2025 to "05-31", 2026 to "06-19", 2027 to "06-09", 2028 to "05-28", 2029 to "06-16",
        2030 to "06-05", 2031 to "06-24", 2032 to "06-12", 2033 to "06-01", 2034 to "06-20", 2035 to "06-10",
    )

    fun lunar(code: Int, y: Int): LocalDate? {
        fun p(s: String?) = s?.let { LocalDate.of(y, it.substring(0, 2).toInt(), it.substring(3).toInt()) }
        return when (code) {
            Hol.CNY -> p(cny[y])
            Hol.CNY_EVE -> p(cny[y])?.minusDays(1)
            Hol.LANTERN -> p(cny[y])?.plusDays(14)
            Hol.MID_AUTUMN -> p(midAutumn[y])
            Hol.DRAGON_BOAT -> p(dragon[y])
            else -> null
        }
    }
}

/**
 * Words that can follow a time but can't start the name of a counted thing, so that "around six
 * with Anna" stays a time. As the tokenizer folds them; the ones with a meaning of their own in the
 * lexicons ("and", "at", "to") are recognised there.
 */
private val SMALL_WORDS: Map<Lang, Set<String>> = mapOf(
    Lang.EN to words("a an the i you he she it we they my your his her its our their this that these those if so when while " +
        "unless although though but then than as with without by from in into on at for to and or please i'll i'm we'll " +
        "you'll he'll she'll they'll it's he's she's let's don't is are was were will would can could should must may " +
        "might do does did have has had not just also again outside inside near here there which who whose " +
        "regarding concerning"),
    Lang.IT to words("il lo la i gli le l un uno una io tu lui lei noi voi loro mi ti ci vi si se ma poi con senza di da " +
        "in su per a ad al alla e ed o oppure perche quando mentre che non come cosi anche ancora solo qui qua li " +
        "davanti fuori dentro sotto presso riguardo circa grazie devo dobbiamo ho ha e'"),
    Lang.DE to words("der die das den dem des ein eine einen einem einer ich du er sie es wir ihr mich dich ihn uns euch " +
        "mein meine meinen wenn ob weil damit aber dann mit ohne bei beim von vom zu zum zur in im an am auf aus und " +
        "oder bitte ist sind war wird kann muss soll nicht nur auch noch wieder hier dort zuruck wegen"),
    Lang.FR to words("le la les l un une des du de d je j tu il elle on nous vous ils elles me m te se s mon ma mes si " +
        "mais puis alors avec sans chez dans en a au aux sur sous pour par et ou quand pendant que ne pas aussi " +
        "encore ici devant merci"),
    Lang.ES to words("el la los las lo un una yo tu el ella nosotros ellos me te se nos mi si pero luego entonces con sin " +
        "de del en a al por para y o cuando mientras que no tambien otra aqui alli delante gracias"),
    Lang.ZH to emptySet(),
)

private fun words(s: String): Set<String> = s.split(' ').toSet()
