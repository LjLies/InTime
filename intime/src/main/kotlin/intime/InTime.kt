// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package intime

import java.time.LocalDateTime

/**
 * Finds and parses the time in a transcribed voice note.
 *
 * ```kotlin
 * val parts = InTime.parse("domani alle sei di sera", "it")
 * parts.toJson()                       // {"day": "tomorrow", "clock": "6", "part_of_day": "evening"}
 * InTime.resolve(parts, LocalDateTime.now()).start
 * ```
 */
object InTime {
    private val EUROPEAN = listOf(Lang.IT, Lang.EN, Lang.DE, Lang.FR, Lang.ES)

    /**
     * Parses [text] (a whole note or just the words for the time) and returns the parts of the time
     * that were said. [lang] is a hint ("it", "en", "de", "fr", "es", "zh"), not a constraint. [now]
     * is only used for the few expressions that are dates by nature ("the 20th", "Easter", "end of the
     * month"); pass the same moment you later pass to [resolve].
     */
    @JvmStatic
    @JvmOverloads
    fun parse(text: String, lang: String? = null, now: LocalDateTime = LocalDateTime.now()): Parts =
        analyse(text, lang, now).parts

    /** Like [parse], returning the JSON text. */
    @JvmStatic
    @JvmOverloads
    fun parseJson(text: String, lang: String? = null, now: LocalDateTime = LocalDateTime.now()): String =
        parse(text, lang, now).toJson()

    /** Turns parts into a start (and, with duration or until, an end) at [now]. */
    @JvmStatic
    fun resolve(parts: Parts, now: LocalDateTime): Resolved = Resolver.resolve(parts, now)

    /** Parses the JSON form of the parts and resolves it. */
    @JvmStatic
    fun resolveJson(json: String, now: LocalDateTime): Resolved = Resolver.resolve(Parts.fromJson(json), now)

    /** The best reading over the candidate languages, with diagnostics. */
    @JvmStatic
    @JvmOverloads
    fun analyse(text: String, lang: String? = null, now: LocalDateTime = LocalDateTime.now()): Reading {
        val toks = Text.tokenize(text)
        val hint = Lang.of(lang)
        val langs = LinkedHashSet<Lang>()
        if (hint != null) langs.add(hint)
        if (Text.hasCjk(text)) langs.add(Lang.ZH) else langs.addAll(EUROPEAN)
        var best: Reading? = null
        fun known(r: Reading) = r.units.count { it.senses.isNotEmpty() && it.kind == K.WORD }
        var hinted: Reading? = null
        for (l in langs) {
            val r = readIn(toks, l, now)
            if (l == hint) hinted = r
            // with a hint, another language reads the note only when more of its words are that
            // language's: "a 5" in an Italian note is not the French "à 5"
            if (hinted != null && l != hint && known(r) <= known(hinted)) continue
            val bonus = if (l == hint) 1.0 else 0.0
            val familiarity = known(r) * 0.05
            val sc = r.score + bonus + familiarity
            val cand = Reading(l, r.parts, sc, r.comps, r.units, r.start, r.end, r.times, r.advanceReminders)
            if (best == null || sc > best.score + 1e-9) best = cand
        }
        return best ?: Reading(Lang.EN, Parts(), 0.0, emptyList(), emptyList())
    }

    /**
     * The range of time a question is about ("what did I write last week?", "my appointments
     * between tomorrow and Friday"), or null if it names no time. Unlike a reminder's time it can
     * be in the past, a whole day, week or month, or open on one side ("before now"). Two times or
     * more are taken as the ends of a range. The caller decides what the range is for.
     */
    @JvmStatic
    @JvmOverloads
    fun range(text: String, lang: String? = null, now: LocalDateTime = LocalDateTime.now()): AskedRange? {
        val toks = Text.tokenize(text)
        val best = analyse(text, lang, now)
        if (Lang.of(lang) != null || best.lang == Lang.ZH) return Ranges(toks, best.units, best.lang, best.times, now).find()
        // A question can have only words the reminder grammar leaves out ("yesterday"), so without
        // a hint each language is tried: the one that reads most of the words as a time is right
        // ("last weekend", not "weekend"), then the one the rest of the question is in
        return EUROPEAN.map { readIn(toks, it, now) }
            .sortedByDescending { r -> r.units.count { it.senses.isNotEmpty() && it.kind == K.WORD } }
            .mapNotNull { Ranges(toks, it.units, it.lang, it.times, now).find() }
            .maxByOrNull { it.end - it.start }
    }

    private fun readIn(toks: List<Tok>, l: Lang, now: LocalDateTime): Reading {
        val units = Tagger.tag(toks, l)
        val g = Grammar(l, units, now, bare = false)
        val comps = g.scan()
        var a = Assembler.assemble(g, comps, bare = false)
        var score = a.score
        var cs = comps
        // only a phrase made of time words alone ("half six", "20 minuti") is read as a bare time:
        // "comprare un iPhone 15" has words that aren't about time, so 15 is not an hour
        if (a.parts.isEmpty && wordCount(toks) <= 8 && units.all { it.kind == K.PUNCT || it.known }) {
            val gb = Grammar(l, units, now, bare = true)
            val cb = gb.scan()
            val ab = Assembler.assemble(gb, cb, bare = true)
            if (!ab.parts.isEmpty) { a = ab; score = ab.score * 0.8; cs = cb }
        }
        var start = -1
        var end = -1
        if (!a.parts.isEmpty && a.unitStart >= 0 && a.unitEnd > a.unitStart) {
            start = toks[units[a.unitStart].t0].start
            end = toks[units[a.unitEnd - 1].t1 - 1].end
        }
        fun textStart(unit: Int) = toks[units[unit].t0].start
        fun textEnd(unit: Int) = toks[units[unit - 1].t1 - 1].end
        fun found(time: AsmTime) = FoundTime(
            time.parts, time.score, time.past, textStart(time.unitStart), textEnd(time.unitEnd),
        )
        val times = a.all.filter { it.unitStart >= 0 && it.unitEnd > it.unitStart }.map(::found)
        val advances = a.advances.map {
            AdvanceReminder(it.offset, it.anchor?.let(::found), textStart(it.unitStart), textEnd(it.unitEnd))
        }
        return Reading(l, a.parts, score, cs, units, start, end, times, advances)
    }

    private fun wordCount(toks: List<Tok>) = toks.count { it.kind != K.PUNCT }
}
