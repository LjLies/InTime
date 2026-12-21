// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package intime

/** A token or phrase after lexicon lookup: the input to the grammar. */
class U(
    val text: String,
    val t0: Int,
    val t1: Int,
    val tok: Tok?,
    val senses: List<S>,
) {
    val kind: K get() = tok?.kind ?: K.WORD
    fun has(t: T) = senses.any { it.t == t }
    fun get(t: T): S? = senses.firstOrNull { it.t == t }
    val known: Boolean get() = senses.isNotEmpty() || (tok != null && tok.kind != K.WORD)
    override fun toString(): String = text + (if (senses.isEmpty()) "" else senses.joinToString(",", "{", "}") { it.t.name + (if (it.v != 0 || it.w != 0) "(${it.v},${it.w})" else "") })
}

object Tagger {
    private val COMMON_FILLERS = setOf("uhm", "uh", "umm", "hmm", "mmm", "mm", "ehm", "ehh", "eh", "uhh", "hm", "ah", "ahm")
    private val FILLERS = mapOf(
        Lang.EN to COMMON_FILLERS + setOf("um", "er", "erm"),
        Lang.IT to COMMON_FILLERS + setOf("ehmm", "boh"),
        Lang.DE to COMMON_FILLERS + setOf("aehm", "ahm", "ohm", "hmm", "ah"),
        Lang.FR to COMMON_FILLERS + setOf("euh", "heu", "bah", "ben", "euhh"),
        Lang.ES to COMMON_FILLERS + setOf("em", "este", "pues"),
    )
    /** Turns raw tokens into units for one language, by longest phrase match in its lexicon. */
    fun tag(toks: List<Tok>, lang: Lang): List<U> {
        if (lang == Lang.ZH) return tagZh(toks)
        val lx = Lexicons.get(lang)
        val out = ArrayList<U>()
        var i = 0
        val n = toks.size
        val fill = FILLERS[lang] ?: emptySet()
        while (i < n) {
            val t = toks[i]
            if (t.kind == K.PUNCT) { out.add(U(t.text, i, i + 1, t, emptyList())); i++; continue }
            if (t.kind == K.WORD && t.text in fill) { i++; continue }
            var matched = false
            val maxL = minOf(lx.maxLen, n - i)
            for (len in maxL downTo 1) {
                var ok = true
                val sb = StringBuilder()
                for (k in i until i + len) {
                    if (toks[k].kind == K.PUNCT) { ok = false; break }
                    if (k > i) sb.append(' ')
                    sb.append(toks[k].text)
                }
                if (!ok) continue
                val senses = lx[sb.toString()] ?: continue
                if (len == 1 && t.kind != K.WORD) break
                out.add(U(sb.toString(), i, i + len, if (len == 1) t else null, senses))
                i += len; matched = true; break
            }
            if (matched) continue
            if (t.kind != K.WORD) {
                val s = when (t.kind) {
                    K.NUM -> if (t.ord) listOf(S(T.ORD, t.a)) else listOf(S(T.NUM, t.a))
                    K.DASH -> listOf(S(T.TORANGE))
                    else -> emptyList()
                }
                out.add(U(t.text, i, i + 1, t, s)); i++; continue
            }
            if (lang == Lang.DE) {
                val split = decompound(t.text, lx)
                if (split != null) {
                    out.add(U(split.first, i, i + 1, null, lx[split.first]!!))
                    out.add(U(split.second, i, i + 1, null, lx[split.second]!!))
                    i++; continue
                }
            }
            val fz = fuzzy(t.text, lx)
            out.add(U(t.text, i, i + 1, t, fz ?: emptyList()))
            i++
        }
        return out
    }

    private val fuzzyTags = setOf(T.WEEKDAY, T.MONTH, T.DAYREL, T.POD, T.UNIT, T.HOLIDAY, T.DAYPOD, T.WEEKEND, T.HOURW)
    private val fuzzyIndex = HashMap<Lang, List<Pair<String, List<S>>>>()

    /** A misheard or misspelt long word one edit away from a day, month, unit or part-of-day word. */
    private fun fuzzy(w: String, lx: Lex): List<S>? {
        if (w.length < 6) return null
        val idx = synchronized(fuzzyIndex) {
            fuzzyIndex.getOrPut(lx.lang) {
                lx.map.entries.filter { (k, v) -> !k.contains(' ') && k.length >= 5 && v.any { it.t in fuzzyTags } && v.none { it.t == T.NUM } }
                    .map { it.key to it.value }
            }
        }
        var best: List<S>? = null
        for ((k, v) in idx) {
            if (kotlin.math.abs(k.length - w.length) > 1) continue
            if (k[0] != w[0]) continue
            if (dist1(k, w)) { if (best != null && best != v) return null; best = v }
        }
        return best
    }

    private fun dist1(a: String, b: String): Boolean {
        if (a == b) return false
        if (a.length == b.length) {
            var d = 0; var p = -1
            for (i in a.indices) if (a[i] != b[i]) { d++; if (p < 0) p = i }
            if (d == 1) return true
            // a swap of two neighbours
            return d == 2 && p + 1 < a.length && a[p] == b[p + 1] && a[p + 1] == b[p]
        }
        val (s, l) = if (a.length < b.length) a to b else b to a
        var i = 0; var j = 0; var skipped = false
        while (i < s.length && j < l.length) {
            if (s[i] == l[j]) { i++; j++ } else { if (skipped) return false; skipped = true; j++ }
        }
        return true
    }

    private fun decompound(w: String, lx: Lex): Pair<String, String>? {
        if (w.length < 6) return null
        for (k in 3..w.length - 3) {
            val a = w.substring(0, k)
            val b = w.substring(k)
            if (lx[a] != null && lx[b] != null) {
                val sa = lx[a]!!; val sb = lx[b]!!
                val good = sa.any { it.t in setOf(T.WEEKDAY, T.DAYREL, T.POD, T.HOLIDAY, T.NEXT) } &&
                    sb.any { it.t == T.POD || it.t == T.DAYREL }
                if (good) return a to b
            }
        }
        return null
    }

    private fun tagZh(toks: List<Tok>): List<U> {
        val lx = Lexicons.get(Lang.ZH)
        val out = ArrayList<U>()
        var i = 0
        val n = toks.size
        while (i < n) {
            val t = toks[i]
            if (t.kind != K.WORD || t.text.length != 1 || !Text.hasCjk(t.text)) {
                if (t.kind == K.WORD) {
                    // Latin words inside Chinese text: try the English lexicon for am/pm and the like
                    val en = Lexicons.get(Lang.EN)[t.text]
                    out.add(U(t.text, i, i + 1, t, en?.filter { it.t == T.AM || it.t == T.PM } ?: emptyList()))
                } else {
                    val s = when (t.kind) {
                        K.NUM -> if (t.ord) listOf(S(T.ORD, t.a)) else listOf(S(T.NUM, t.a))
                        K.DASH -> listOf(S(T.TORANGE))
                        else -> emptyList()
                    }
                    out.add(U(t.text, i, i + 1, t, s))
                }
                i++; continue
            }
            var matched = false
            val maxL = minOf(lx.maxLen, n - i)
            for (len in maxL downTo 1) {
                val sb = StringBuilder()
                var ok = true
                for (k in i until i + len) {
                    if (toks[k].kind != K.WORD) { ok = false; break }
                    if (k > i) sb.append(' ')
                    sb.append(toks[k].text)
                }
                if (!ok) continue
                val senses = lx[sb.toString()] ?: continue
                out.add(U(sb.toString().replace(" ", ""), i, i + len, null, senses))
                i += len; matched = true; break
            }
            if (matched) continue
            if (LexZh.isNumeral(t.text[0])) {
                var j = i
                val sb = StringBuilder()
                while (j < n && toks[j].kind == K.WORD && toks[j].text.length == 1 && LexZh.isNumeral(toks[j].text[0])) {
                    sb.append(toks[j].text); j++
                }
                var s = sb.toString()
                // "零" alone between hour and minutes (八点零五) is a filler
                if (s == "零" || s == "〇") { out.add(U(s, i, j, null, listOf(S(T.ZERO)))); i = j; continue }
                if (s.startsWith("零")) s = s.substring(1)
                val v = LexZh.value(s)
                out.add(U(sb.toString(), i, j, null, if (v >= 0) listOf(S(T.NUM, v)) else emptyList()))
                i = j; continue
            }
            out.add(U(t.text, i, i + 1, t, emptyList()))
            i++
        }
        return out
    }
}
