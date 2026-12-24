// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package intime

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters

/**
 * A stretch of time a question is about ("what did I write last week?"): from [from] until [to],
 * [to] not included. Null is an open side: "before now" has no [from].
 */
data class TimeRange(val from: LocalDateTime?, val to: LocalDateTime?) {
    operator fun contains(t: LocalDateTime): Boolean = (from == null || !t.isBefore(from)) && (to == null || t.isBefore(to))
}

/**
 * The range a question asks about. "Monday" can be the next or the last one, and "before Friday"
 * from now until then or any time before now; the words don't say which. Then [range] is the one
 * to come and [earlier] the one in the past. Otherwise [earlier] is null. [start] and [end] are where its words begin and end in the text.
 */
data class AskedRange(val range: TimeRange, val earlier: TimeRange?, val start: Int, val end: Int)

/** A period while it's being worked out; [point] when a clock time was said, not a stretch. */
internal data class Period(val from: LocalDateTime, val to: LocalDateTime, val point: Boolean = false)

/**
 * Something said about time: the period, the next one if it comes back ([shift] gives the ones
 * before and after), over tokens [s, e).
 */
internal class Atom(
    val s: Int, val e: Int, val period: Period, val shift: ((Int) -> Period)? = null,
    /** A time of day with no day ("between 9 and 12"): it goes on the day said elsewhere. */
    val time: Parts? = null,
    /** A whole single day, which such a time can go on. */
    val day: LocalDate? = null,
    /** Said as "until …": the range has no beginning of its own. */
    val until: Boolean = false,
    /** Read by the reminder grammar, whose words can begin with "since" or "by". */
    val read: Boolean = false,
    /** "now", which is a range only with something else. */
    val isNow: Boolean = false,
    /** Every time it comes, also when the words said which one is meant. */
    val every: ((Int) -> Period)? = shift,
)

/** The words for periods that the reminder grammar has no use for, by language. */
internal class PeriodWords(
    /** One, two or more days back: "yesterday", "the day before yesterday". */
    val yesterday: List<String>, val dayBefore: List<String>,
    /** The evening and night just gone, as one word or phrase. */
    val lastNight: List<String>,
    /** "last week": the calendar week before this one. */
    val last: List<String>,
    /** "the past week": the seven days up to now. With a number, [last] means this too. */
    val past: List<String>,
    val these: List<String>, val next: List<String>,
    /** Words for "ago", before or after the amount. */
    val agoBefore: List<String> = emptyList(), val agoAfter: List<String> = emptyList(),
    val before: List<String>, val after: List<String>, val since: List<String>, val until: List<String>,
    /** Before an amount: from now until it has passed. */
    val within: List<String>,
    val now: List<String>,
    /** All the time until now, and all the time to come. */
    val soFar: List<String>, val fromNow: List<String>,
    /** What can stand between two of the words above without changing them. */
    val skip: List<String>,
    /** What a month's name needs before it to be one ("in March", not "may I"). */
    val inMonth: List<String>,
) {
    companion object {
        val EN = PeriodWords(
            yesterday = listOf("yesterday"), dayBefore = listOf("the day before yesterday", "day before yesterday"),
            lastNight = listOf("last night"),
            last = listOf("last", "previous"), past = listOf("past", "the past", "the last"),
            these = listOf("this", "the current"), next = listOf("next", "the next", "coming", "the coming", "following", "upcoming"),
            agoAfter = listOf("ago"),
            before = listOf("before", "prior to", "earlier than"), after = listOf("after", "later than"),
            since = listOf("since", "starting", "starting from", "from"), until = listOf("until", "till", "up to", "by", "up until"),
            within = listOf("within", "within the next", "in the next", "over the next"),
            now = listOf("now", "right now", "this moment"),
            soFar = listOf("so far", "in the past", "until now", "up to now"),
            fromNow = listOf("from now on", "in the future", "from now"),
            skip = listOf("the", "on", "in", "of", "at"),
            inMonth = listOf("in", "of", "from", "since", "until", "before", "after", "between", "and", "to", "during", "for"),
        )
        val IT = PeriodWords(
            yesterday = listOf("ieri"), dayBefore = listOf("l altro ieri", "altro ieri", "altroieri", "l altroieri", "avantieri"),
            lastNight = listOf("ieri notte"),
            last = listOf("scorso", "scorsa", "scorsi", "scorse", "passato", "passata", "passati", "passate"),
            past = listOf("ultimo", "ultima", "ultimi", "ultime"),
            these = listOf("questo", "questa", "questi", "queste"),
            next = listOf("prossimo", "prossima", "prossimi", "prossime", "che viene", "entrante"),
            agoAfter = listOf("fa", "or sono"),
            before = listOf("prima di", "prima del", "prima della", "prima dell", "prima d", "prima delle"),
            after = listOf("dopo", "dopo il", "dopo la", "dopo le", "successivi a", "successive a"),
            since = listOf("da", "dal", "dalla", "dall", "dalle", "a partire da", "a partire dal", "a partire dalla"),
            until = listOf("fino a", "fino al", "fino alla", "fino alle", "fino all", "entro", "entro il", "entro la", "entro le", "sino a"),
            within = listOf("entro", "entro i", "nel giro di", "nei prossimi", "nelle prossime"),
            now = listOf("adesso", "ora", "questo momento"),
            soFar = listOf("finora", "fin ora", "in passato", "fino a ora", "fino ad ora", "fino adesso", "fino ad adesso"),
            fromNow = listOf("d ora in poi", "da ora in poi", "in futuro", "da adesso in poi"),
            skip = listOf("il", "la", "lo", "l", "i", "gli", "le", "di", "del", "della", "dell", "dello", "nel", "nella", "nell", "negli", "nelle", "nei"),
            inMonth = listOf("a", "ad", "in", "di", "da", "nel", "tra", "fra", "e", "prima di", "dopo", "fino a", "mese di", "per"),
        )
        val DE = PeriodWords(
            yesterday = listOf("gestern"), dayBefore = listOf("vorgestern"), lastNight = listOf("letzte nacht", "gestern nacht"),
            last = listOf("letzte", "letzten", "letzter", "letztes", "letztem", "vergangene", "vergangenen", "vergangenes", "vorige", "vorigen", "voriges"),
            past = emptyList(),
            these = listOf("diese", "diesen", "dieser", "dieses", "diesem"),
            next = listOf("nachste", "nachsten", "nachster", "nachstes", "nachstem", "naechste", "naechsten", "kommende", "kommenden", "kommendes"),
            agoBefore = listOf("vor"),
            before = listOf("vor", "vor dem", "vor der"), after = listOf("nach", "nach dem", "nach der"),
            since = listOf("seit", "ab", "seit dem", "seit der", "ab dem", "ab der"), until = listOf("bis", "bis zum", "bis zur"),
            within = listOf("innerhalb von", "innerhalb der nachsten", "in den nachsten", "binnen"),
            now = listOf("jetzt"),
            soFar = listOf("bisher", "bis jetzt", "in der vergangenheit"), fromNow = listOf("ab jetzt", "von jetzt an", "in zukunft"),
            skip = listOf("der", "die", "das", "den", "dem", "des", "in", "im", "am"),
            inMonth = listOf("im", "in", "seit", "bis", "vor", "nach", "zwischen", "und", "von", "ab", "fur"),
        )
        val FR = PeriodWords(
            yesterday = listOf("hier"), dayBefore = listOf("avant hier"), lastNight = listOf("la nuit derniere", "cette nuit"),
            last = listOf("dernier", "derniere", "derniers", "dernieres", "passe", "passee", "passes", "passees", "precedent", "precedente"),
            past = emptyList(),
            these = listOf("ce", "cette", "cet", "ces"),
            next = listOf("prochain", "prochaine", "prochains", "prochaines", "qui vient", "a venir"),
            agoBefore = listOf("il y a", "y a"),
            before = listOf("avant", "avant le", "avant la", "avant l"), after = listOf("apres", "apres le", "apres la"),
            since = listOf("depuis", "depuis le", "depuis la", "a partir de", "a partir du"),
            until = listOf("jusqu a", "jusqu au", "jusqu en", "jusqu a la", "d ici", "d ici a"),
            within = listOf("d ici", "dans les prochains", "dans les prochaines", "en moins de"),
            now = listOf("maintenant", "present"),
            soFar = listOf("jusqu ici", "jusqu a present", "jusqu a maintenant", "dans le passe"),
            fromNow = listOf("a partir de maintenant", "desormais", "dans le futur", "a l avenir"),
            skip = listOf("le", "la", "l", "les", "de", "du", "des", "dans", "au"),
            inMonth = listOf("en", "de", "d", "depuis", "avant", "apres", "entre", "et", "a", "mois de", "mois d", "jusqu en", "pour"),
        )
        val ES = PeriodWords(
            yesterday = listOf("ayer"), dayBefore = listOf("anteayer", "antes de ayer", "antier", "antes de anoche"), lastNight = listOf("anoche"),
            last = listOf("pasado", "pasada", "pasados", "pasadas", "anterior"), past = listOf("ultimo", "ultima", "ultimos", "ultimas"),
            these = listOf("este", "esta", "estos", "estas"),
            next = listOf("proximo", "proxima", "proximos", "proximas", "que viene", "siguiente", "siguientes"),
            agoBefore = listOf("hace"),
            before = listOf("antes de", "antes del", "antes de la", "antes de las"),
            after = listOf("despues de", "despues del", "despues de la", "despues de las", "tras"),
            since = listOf("desde", "desde el", "desde la", "a partir de", "a partir del"),
            until = listOf("hasta", "hasta el", "hasta la", "hasta las"),
            within = listOf("en los proximos", "en las proximas", "en menos de"),
            now = listOf("ahora", "ahora mismo"),
            soFar = listOf("hasta ahora", "en el pasado"), fromNow = listOf("a partir de ahora", "de ahora en adelante", "en el futuro"),
            skip = listOf("el", "la", "los", "las", "de", "del", "en"),
            inMonth = listOf("en", "de", "desde", "hasta", "antes de", "despues de", "entre", "y", "a", "mes de", "para"),
        )
        val ZH = PeriodWords(
            yesterday = listOf("昨天", "昨日"), dayBefore = listOf("前天"), lastNight = listOf("昨晚", "昨夜", "昨天晚上"),
            last = listOf("上", "上个", "上一个"), past = listOf("过去", "过去的", "最近", "最近的"),
            these = listOf("这", "这个", "本"), next = listOf("下", "下个", "下一个", "未来", "接下来", "接下来的"),
            agoAfter = listOf("前", "之前", "以前"),
            // these come after what they are about ("明天之前"), which the prefixes can't say yet
            before = emptyList(), after = emptyList(), since = listOf("从", "自从"), until = listOf("到", "直到"),
            within = emptyList(), now = listOf("现在"),
            soFar = listOf("到现在为止", "到目前为止", "现在之前", "以往"), fromNow = listOf("从现在开始", "将来"),
            skip = listOf("的", "在"), inMonth = listOf("在", "从", "到", "和"),
        )

        fun of(l: Lang) = when (l) {
            Lang.EN -> EN; Lang.IT -> IT; Lang.DE -> DE; Lang.FR -> FR; Lang.ES -> ES; Lang.ZH -> ZH
        }
    }
}

/** Finds the range of time a question is about; see [InTime.range]. */
internal class Ranges(
    private val toks: List<Tok>, private val units: List<U>, lang: Lang, private val found: List<FoundTime>, private val now: LocalDateTime,
) {
    private val lex = Lexicons.get(lang)
    private val w = PeriodWords.of(lang)
    private val today: LocalDate = now.toLocalDate()

    // ---------------------------------------------------------------- words

    private val keys = HashMap<List<String>, Map<String, Int>>()

    /** The end of the longest of [phrases] beginning at token [i], or null. */
    private fun at(i: Int, phrases: List<String>): Int? {
        val lengths = keys.getOrPut(phrases) { phrases.associate { p -> Lex.key(p).let { it to it.count { c -> c == ' ' } + 1 } } }
        return lengths.entries.filter { (k, n) -> i >= 0 && i + n <= toks.size && text(i, n) == k }.maxOfOrNull { i + it.value }
    }

    private fun text(i: Int, n: Int) = (i until i + n).joinToString(" ") { toks[it].text }

    /** The end of the longest lexicon phrase at [i] with tag [t], and what it says. */
    private fun tagged(i: Int, t: T): Pair<S, Int>? {
        for (n in minOf(lex.maxLen, toks.size - i) downTo 1) {
            val s = lex[text(i, n)]?.firstOrNull { it.t == t } ?: continue
            return s to i + n
        }
        return null
    }

    private fun skip(i: Int): Int {
        var j = i
        while (true) j = at(j, w.skip) ?: return j
    }

    /** Whether one of [phrases] ends right before token [i], articles aside; where it begins. */
    private fun endingBefore(i: Int, phrases: List<String>): Int? {
        for (s in maxOf(0, i - 5) until i) {
            val e = at(s, phrases) ?: continue
            if (e == i || e < i && skip(e) >= i) return s
        }
        return null
    }

    private fun number(i: Int): Pair<Int, Int>? {
        if (i >= toks.size) return null
        if (toks[i].kind == K.NUM) return toks[i].a.takeIf { it in 1..999 }?.let { it to i + 1 }
        tagged(i, T.COUPLE)?.let { return 2 to it.second }
        tagged(i, T.FEW)?.let { return 3 to it.second }
        return tagged(i, T.NUM)?.takeIf { it.first.v in 1..999 }?.let { it.first.v to it.second }
            ?: tagged(i, T.ART)?.let { 1 to it.second }
    }

    // ---------------------------------------------------------------- periods

    private fun day(d: LocalDate) = Period(d.atStartOfDay(), d.plusDays(1).atStartOfDay())

    /** The calendar week, month… [n] after the current one. */
    private fun calendar(unit: Int, n: Int): Period? {
        val k = n.toLong()
        fun p(a: LocalDate, b: LocalDate) = Period(a.atStartOfDay(), b.atStartOfDay())
        return when (unit) {
            Un.HOUR -> now.truncatedTo(ChronoUnit.HOURS).plusHours(k).let { Period(it, it.plusHours(1)) }
            Un.DAY -> day(today.plusDays(k))
            Un.WEEK -> today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).plusWeeks(k).let { p(it, it.plusWeeks(1)) }
            Un.MONTH -> today.withDayOfMonth(1).plusMonths(k).let { p(it, it.plusMonths(1)) }
            Un.YEAR -> today.withDayOfYear(1).plusYears(k).let { p(it, it.plusYears(1)) }
            else -> null
        }
    }

    private fun plus(n: Int, unit: Int): LocalDateTime? {
        val k = n.toLong()
        return when (unit) {
            Un.MIN -> now.plusMinutes(k); Un.HOUR -> now.plusHours(k); Un.DAY -> now.plusDays(k)
            Un.WEEK -> now.plusWeeks(k); Un.MONTH -> now.plusMonths(k); Un.YEAR -> now.plusYears(k)
            else -> null
        }
    }

    /** The [n] units up to now ("the last three days", from the start of the first), or from now on. */
    private fun rolling(n: Int, unit: Int): Period? {
        val far = plus(n, unit) ?: return null
        val whole = unit != Un.MIN && unit != Un.HOUR
        return if (n < 0) Period(if (whole) far.toLocalDate().atStartOfDay() else far, now)
        else Period(now, if (whole) far.toLocalDate().plusDays(1).atStartOfDay() else far)
    }

    private fun weekend(n: Int): Period {
        val sat = today.with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY)).minusDays(1).plusWeeks(n.toLong())
        return Period(sat.atStartOfDay(), sat.plusDays(2).atStartOfDay())
    }

    private fun month(m: Int, years: Int): Period {
        var a = LocalDate.of(today.year, m, 1)
        if (m < today.monthValue) a = a.plusYears(1)
        a = a.plusYears(years.toLong())
        return Period(a.atStartOfDay(), a.plusMonths(1).atStartOfDay())
    }

    /** [p]'s time of day on [d]: a clock time is a point, a part of the day a stretch. */
    private fun timeOn(d: LocalDate, p: Parts): Period {
        fun span(from: Int, hours: Long) = d.atTime(from, 0).let { Period(it, it.plusHours(hours)) }
        if (p.clock == null) when (p.partOfDay) {
            "morning" -> return span(4, 8)
            "noon" -> return span(11, 3)
            "afternoon" -> return span(12, 6)
            "evening" -> return span(17, 9)
            "night" -> return span(20, 10)
            "midnight" -> return d.atStartOfDay().let { Period(it.minusHours(1), it.plusHours(1)) }
        }
        val t = Resolver.timeOf(p, now) ?: return day(d)
        return LocalDateTime.of(d, t).let { Period(it, it, point = true) }
    }

    // ---------------------------------------------------------------- what is said

    /** A period said at token [i] that the reminder grammar doesn't read. */
    private fun periodAt(i: Int): Atom? {
        fun nightBefore(d: LocalDate) = Period(d.minusDays(1).atTime(18, 0), d.atTime(6, 0))
        at(i, w.lastNight)?.let { return Atom(i, it, nightBefore(today)) }
        for ((words, back) in listOf(w.dayBefore to 2L, w.yesterday to 1L)) at(i, words)?.let { e ->
            val d = today.minusDays(back)
            // "ieri sera" is one phrase to the reminder grammar, which leaves it out
            tagged(e, T.POD)?.let { (pod, k) -> return Atom(i, k, timeOn(d, Parts(partOfDay = Pod.NAMES[pod.v]))) }
            return Atom(i, e, day(d), day = d)
        }
        if (endingBefore(i, w.inMonth) != null) at(i, w.now)?.let { return Atom(i, it, Period(now, now, point = true), isNow = true) }
        ago(i)?.let { return it }

        // "within three days"
        at(i, w.within)?.let { j ->
            number(j)?.let { (n, k) -> tagged(k, T.UNIT)?.let { (u, e) -> rolling(n, u.v)?.let { return Atom(i, e, it) } } }
        }
        // "last week", "the last two weeks", "the two last weeks", "la settimana scorsa"
        relative(i)?.let { return it }

        tagged(i, T.WEEKEND)?.let { (_, e) ->
            return Atom(i, e, weekend(0), ::weekend)
        }
        tagged(i, T.MONTH)?.takeIf { endingBefore(i, w.inMonth) != null && !dayNumber(i) }?.let { (m, e) ->
            val y = toks.getOrNull(e)?.takeIf { it.kind == K.NUM && it.a in 1900..2199 }?.a
            if (y != null) return LocalDate.of(y, m.v, 1).let { Atom(i, e + 1, Period(it.atStartOfDay(), it.plusMonths(1).atStartOfDay())) }
            return Atom(i, e, month(m.v, 0), { month(m.v, it) })
        }
        return null
    }

    /** Whether the month at [i] is part of a date: "10 December", "the 10th of December", "December 10". */
    private fun dayNumber(i: Int): Boolean {
        fun n(j: Int) = j in toks.indices && (toks[j].kind == K.NUM && toks[j].a in 1..31 || tagged(j, T.ORD) != null || tagged(j, T.NUM)?.first?.v in 1..31)
        val e = tagged(i, T.MONTH)!!.second
        var j = i - 1
        while (j >= 0 && at(j, w.skip) == j + 1) j--
        return n(j) || n(e) || at(e, listOf("the")) != null && n(e + 1)
    }

    private fun ago(i: Int): Atom? {
        val pre = at(i, w.agoBefore)
        val (n, j) = number(pre ?: i) ?: return null
        val (u, k) = tagged(j, T.UNIT) ?: return null
        val e = if (pre != null) k else at(k, w.agoAfter) ?: return null
        if (u.v == Un.MIN || u.v == Un.HOUR) return plus(-n, u.v)?.let { Atom(i, e, Period(it, it, point = true)) }
        val p = calendar(u.v, -n) ?: return null
        return Atom(i, e, p, day = if (u.v == Un.DAY) p.from.toLocalDate() else null)
    }

    private fun relative(i: Int): Atom? {
        // -1 the calendar one before, -2 the ones up to now, 0 this, 1 next
        fun way(j: Int): Pair<Int, Int>? = listOf(-2 to w.past, -1 to w.last, 0 to w.these, 1 to w.next)
            .mapNotNull { (way, words) -> at(j, words)?.let { way to it } }.maxByOrNull { it.second }

        fun make(way: Int, n: Int?, j: Int, e: Int): Atom? {
            tagged(j, T.WEEKEND)?.takeIf { n == null }?.let { (_, k) ->
                return Atom(i, maxOf(e, k), weekend(if (way == 1) (if (weekend(0).from.isAfter(now)) 0 else 1) else if (way == 0) 0 else -1))
            }
            tagged(j, T.MONTH)?.takeIf { n == null && way != 0 }?.let { (m, k) ->
                return Atom(i, maxOf(e, k), if (way == 1) month(m.v, 0) else month(m.v, -1))
            }
            val (u, k) = tagged(j, T.UNIT) ?: return null
            // "the last days", "nei prossimi giorni": some days, taken as a week
            val some = if (n == null && u.v == Un.DAY && way != 0) 7 else n
            val p = when {
                some != null && way < 0 -> rolling(-some, u.v)
                some != null && way == 1 -> rolling(some, u.v)
                way == -2 -> rolling(-1, u.v)
                some != null -> return null
                else -> calendar(u.v, way)
            } ?: return null
            return Atom(i, maxOf(e, k), p, day = p.from.toLocalDate().takeIf { way == 0 && u.v == Un.DAY })
        }

        way(i)?.let { (way, j) ->
            val n = number(j)
            if (n != null) make(way, n.first, n.second, 0)?.let { return it }
            return make(way, null, j, 0)
        }
        // the word after the unit, or between number and unit ("les deux dernières semaines")
        val n = number(i)
        if (n != null) way(n.second)?.let { (way, k) -> if (way != 0) return make(way, n.first, k, 0) }
        for (start in listOfNotNull(n, null as Int? to i)) {
            val (count, j) = start
            val k = tagged(j, T.UNIT)?.second ?: tagged(j, T.WEEKEND)?.second ?: tagged(j, T.MONTH)?.second ?: continue
            val (way, e) = way(k) ?: continue
            // "mese questo" isn't said, and "the week this…" begins something else
            if (way != 0) make(way, count.takeIf { count != 1 }, j, e)?.let { return it }
        }
        return null
    }

    /** What the reminder grammar read, without its end ("until"). */
    private fun atom(p: Parts, s: Int, e: Int, past: Boolean, until: Boolean = false): Atom? {
        val said = p.copy(duration = null, until = null, past = false)
        if (said.isEmpty || said.sameTime) return null
        val hasTime = said.clock != null || said.partOfDay != null
        fun on(d: LocalDate) = if (hasTime) timeOn(d, said) else day(d)
        fun fixed(d: LocalDate) = Atom(s, e, on(d), day = d.takeIf { !hasTime }, until = until, read = true)
        fun back(first: LocalDate, step: (Long) -> LocalDate) =
            { n: Int -> on(step(n.toLong())) }.let { every ->
                val next = at(s - 1, w.next) == s || at(e, w.next) != null || (s until e).any { at(it, w.next) != null }
                when {
                    past -> Atom(s, e, on(generateSequence(0L) { it - 1 }.map(step).first { !it.isAfter(today) }), until = until, read = true, every = every)
                    next -> Atom(s, e, on(first), until = until, read = true, every = every)
                    else -> Atom(s, e, on(first), every, until = until, read = true)
                }
            }

        val day = said.day
        if (day == null) {
            if (said.anchor == null && said.inSpan == null) {
                val next = timeOn(today, said).let { if (it.to.isAfter(now)) today else today.plusDays(1) }
                return Atom(s, e, on(next), { on(next.plusDays(it.toLong())) }, time = said, until = until, read = true)
            }
            val at = Resolver.resolve(said, now).start ?: return null
            val hours = said.anchor == null && said.inSpan?.hasTime == true
            return if (hours) Atom(s, e, Period(at, at, point = true), until = until, read = true) else fixed(at.toLocalDate())
        }
        if (day == "next week") return Atom(s, e, calendar(Un.WEEK, 1)!!, until = until, read = true)
        val d = Resolver.dateOf(day, now) ?: return null
        if (day in Resolver.WEEKDAYS) return back(d) { d.plusWeeks(it) }
        if (day.count { it == '/' } == 1) {
            // "3 November 2026" doesn't come back
            val year = ((s until e) + skip(e)).firstOrNull { it in toks.indices && toks[it].kind == K.NUM && toks[it].a in 1900..2199 }
            if (year != null) return Atom(s, maxOf(e, year + 1), on(d.withYear(toks[year].a)), day = d.withYear(toks[year].a).takeIf { !hasTime }, until = until, read = true)
            // "the 20th" comes back every month, "20 December" and Christmas every year. The month as
            // the grammar read it, which takes close spellings: "3 November" read as Italian
            val yearly = (s until e).any { toks[it].kind != K.NUM && toks[it].kind != K.WORD } ||
                units.any { it.t0 < e && it.t1 > s && (it.has(T.MONTH) || it.has(T.HOLIDAY)) }
            return back(d) { if (yearly) d.plusYears(it) else d.plusMonths(it) }
        }
        // "tonight", asked in the morning, can be the night just gone
        if (day == "today" && said.partOfDay == "night" && said.clock == null && now.hour < 12) {
            return Atom(s, e, on(today), { on(today.plusDays(it.toLong())) }, until = until, read = true)
        }
        return fixed(d)
    }

    private fun atoms(): List<Atom> {
        val own = ArrayList<Atom>()
        var i = 0
        while (i < toks.size) {
            val a = periodAt(i)
            if (a != null) own += a
            i = a?.e ?: (i + 1)
        }
        val all = ArrayList(own)
        var whole = emptyList<Atom>()
        for (f in found) {
            val s = toks.indexOfFirst { it.start >= f.start }
            val e = toks.indexOfLast { it.end <= f.end } + 1
            if (s < 0 || e <= s) continue
            val inside = own.filter { it.s < e && it.e > s }
            // a past time only when it says so itself ("last Monday"), not for a "yesterday" nearby
            val last = f.past && (at(s - 1, w.last + w.past) != null || at(e, w.last + w.past) != null || (s until e).any { at(it, w.last) != null })
            val until = f.parts.until
            if (until == null) {
                val first = inside.minByOrNull { it.s }
                if (first == null) {
                    atom(f.parts, s, e, last)?.let { all += it }
                } else if (s < first.s && (f.parts.anchor != null || f.parts.day?.contains('/') == true && (s until e).any { tagged(it, T.WEEKDAY) != null }) && inside.all { it.e <= e }) {
                    // "Friday next week" is one day, read whole
                    all -= inside.toSet()
                    atom(f.parts, s, e, last)?.let { all += Atom(it.s, it.e, it.period, day = it.day, read = true) }
                } else if (s < first.s && f.parts.day in Resolver.WEEKDAYS) {
                    atom(f.parts, s, first.s, last)?.let { all += it } // "Freitag nächster Woche"
                }
                continue
            }
            // both ends in one time ("between tomorrow and next week"): an end read above stays as it is
            val begins = f.parts.copy(until = null)
            val saysEnd = inside.any { it.e >= e }
            val saysStart = inside.any { it.e < e }
            val start = if (saysStart) null else atom(begins, s, e, last)
            val end = if (saysEnd) null else atom(until, if (begins.isEmpty) s else e - 1, e, last, until = begins.isEmpty)
            all += listOfNotNull(start, end)
            if (start != null && end != null) whole = listOf(start, end)
        }
        // "the last days of December, from the 28th to the 31st": both ends together say it all
        val list = onDays(inPeriods(all.sortedBy { it.s }))
        return whole.takeIf { it.isNotEmpty() && list.containsAll(it) } ?: list
    }

    /**
     * "Friday next week", "between Monday and Wednesday last week": a day that comes back, said
     * right beside a longer period, is the one in it, and the period isn't another end of a range.
     */
    private fun inPeriods(atoms: List<Atom>): List<Atom> {
        val i = atoms.indexOfFirst { it.shift == null && !it.isNow && it.period.from.plusDays(1).isBefore(it.period.to) }
        if (i < 0) return atoms
        val p = atoms[i].period
        fun beside(a: Atom, b: Atom) = a.e <= b.s && skip(a.e) >= b.s
        if (!(i > 0 && beside(atoms[i - 1], atoms[i]) || i < atoms.lastIndex && beside(atoms[i], atoms[i + 1]))) return atoms
        val placed = atoms.filterIndexed { k, _ -> k != i }.map { a ->
            val inside = a.every?.takeIf { a.time == null }?.let { shift -> (-60..60).map(shift).firstOrNull { it.from >= p.from && it.to <= p.to } } ?: return atoms
            Atom(minOf(a.s, atoms[i].s), maxOf(a.e, atoms[i].e), inside, until = a.until, read = a.read)
        }
        return placed
    }

    /** "yesterday between 9 and 12": the times go on the day, which isn't a period of its own. */
    private fun onDays(atoms: List<Atom>): List<Atom> {
        val day = atoms.singleOrNull { it.day != null } ?: return atoms
        if (atoms.none { it.time != null }) return atoms
        return atoms.filter { it !== day }.map { a ->
            if (a.time == null) a else Atom(minOf(a.s, day.s), maxOf(a.e, day.e), timeOn(day.day!!, a.time), until = a.until, read = true)
        }
    }

    // ---------------------------------------------------------------- the range

    /** The occurrence of [a] that comes first after [p] (a range's end after its beginning). */
    private fun after(p: Period, a: Atom): Period {
        val shift = a.shift ?: return a.period
        var n = 0
        while (n < 60 && shift(n).from.isBefore(p.from)) n++
        while (n > -60 && !shift(n - 1).from.isBefore(p.to)) n--
        return shift(n)
    }

    fun find(): AskedRange? {
        fun words(s: Int, e: Int, r: TimeRange, earlier: TimeRange?) =
            AskedRange(r, earlier?.takeIf { it != r }, toks[s].start, toks[e - 1].end)
        val list = atoms()
        if (list.all { it.isNow }) return open()
        val s = list.minOf { it.s }
        val e = list.maxOf { it.e }
        if (list.size == 1) return single(list[0])?.let { (r, earlier, from) -> words(from, e, r, earlier) }

        // two times or more: possibly the ends of a range, and in any case what's asked is between them
        fun hull(first: Period, rest: List<Atom>): TimeRange {
            var last = first
            val all = rest.map { a -> after(last, a).also { last = it } } + first
            return TimeRange(all.minOf { it.from }, all.maxOf { it.to })
        }
        val first = list[0]
        val rest = list.drop(1)
        val shift = first.shift ?: return words(s, e, hull(first.period, rest), null)
        val fixed = rest.firstOrNull { it.shift == null }
        if (fixed != null) {
            var n = 0
            while (n > -60 && shift(n).from.isAfter(fixed.period.from)) n--
            return words(s, e, hull(shift(n), rest), null)
        }
        return words(s, e, hull(first.period, rest), hull(earlier(first)!!, rest))
    }

    /** The last occurrence of [a] that has begun, if it comes back. */
    private fun earlier(a: Atom): Period? = a.shift?.let { shift -> (0 downTo -60).map(shift).firstOrNull { !it.from.isAfter(now) } }

    /** One time alone: its period, or what's before or after it; and where its words begin. */
    private fun single(a: Atom): Triple<TimeRange, TimeRange?, Int>? {
        fun before(words: List<String>) = endingBefore(a.s, words) ?: a.s.takeIf { a.read && at(a.s, words)?.let { it < a.e } == true }
        // "before Friday": from now until then, or all that came before now
        fun ending(s: Int, to: LocalDateTime) =
            if (to.isAfter(now)) Triple(TimeRange(now, to), TimeRange(null, now), s) else Triple(TimeRange(null, to), null, s)
        // "since Monday": from the next one on, or from the last one until now
        fun beginning(s: Int, from: (Period) -> LocalDateTime) =
            Triple(TimeRange(from(a.period), null), earlier(a)?.let(from)?.takeIf { it.isBefore(now) }?.let { TimeRange(it, now) }, s)
        fun both(s: Int, make: (Period) -> TimeRange) = Triple(make(a.period), earlier(a)?.let(make), s)
        if (a.until) return ending(a.s, a.period.to)
        before(w.until)?.let { return ending(it, a.period.to) }
        before(w.before)?.let { return ending(it, a.period.from) }
        before(w.after)?.let { return beginning(it) { p -> p.to } }
        // "the notes from yesterday" are yesterday's; "from tomorrow" begins then
        before(w.since)?.let { s ->
            if (text(s, 1) != "from" || a.period.from.isAfter(now)) return beginning(s) { it.from }
        }
        return both(a.s) {
            if (it.point) TimeRange(it.from.minusMinutes(POINT), it.to.plusMinutes(POINT)) else TimeRange(it.from, it.to)
        }
    }

    /** "before now", "so far", "in the future". */
    private fun open(): AskedRange? {
        for (i in toks.indices) {
            at(i, w.fromNow)?.let { return AskedRange(TimeRange(now, null), null, toks[i].start, toks[it - 1].end) }
            at(i, w.soFar)?.let { return AskedRange(TimeRange(null, now), null, toks[i].start, toks[it - 1].end) }
            val e = at(i, w.now) ?: continue
            for ((words, r) in listOf(w.before + w.until to TimeRange(null, now), w.after + w.since to TimeRange(now, null))) {
                endingBefore(i, words)?.let { return AskedRange(r, null, toks[it].start, toks[e - 1].end) }
            }
        }
        return null
    }

    private companion object {
        /** "At five" is about what's this many minutes around it. */
        const val POINT = 30L
    }
}
