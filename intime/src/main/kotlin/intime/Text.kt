// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package intime

import java.text.Normalizer

/** The kinds of raw token the tokenizer produces. */
enum class K { WORD, NUM, TIME, PAIR, SLASH, DDATE, PUNCT, DASH }

/**
 * A raw token. For NUM, [a] is the value; for TIME, [a]:[b]; for PAIR (6.30 or 6,30), [a] and [b];
 * for SLASH and DDATE (20/12, 20.12.), day [a], month [b], year [c] or -1.
 */
class Tok(
    val text: String,
    val kind: K,
    val a: Int = -1,
    val b: Int = -1,
    val c: Int = -1,
    /** Written as an ordinal: 1st, 20th, 1°, 1er, or German "20." */
    val ord: Boolean = false,
    /** Digits with a leading zero, like "05". */
    val lead0: Boolean = false,
) {
    /** Character offsets in the original text. */
    var start = -1
    var end = -1

    override fun toString() = when (kind) {
        K.WORD, K.PUNCT, K.DASH -> text
        K.NUM -> "#$a" + (if (ord) "." else "")
        K.TIME -> "$a:$b"
        else -> "[$text]"
    }
}

object Text {
    private val combining = Regex("\\p{Mn}+")

    /** Lowercases, strips accents and turns apostrophes and hyphens between letters into spaces. */
    fun fold(s: String): String {
        var t = s.lowercase()
        t = t.replace("ß", "ss").replace("æ", "ae").replace("œ", "oe").replace("ø", "o")
        t = Normalizer.normalize(t, Normalizer.Form.NFD)
        t = combining.replace(t, "")
        t = Normalizer.normalize(t, Normalizer.Form.NFC)
        t = simplify(t)
        t = t.replace('’', '\'').replace('‘', '\'').replace('`', '\'').replace('´', '\'')
            .replace('–', '-').replace('—', '-').replace('‐', '-')
        return t
    }

    private val TRAD = mapOf('這' to '这', '個' to '个', '時' to '时', '點' to '点', '兩' to '两', '後' to '后', '號' to '号', '鐘' to '钟', '週' to '周', '禮' to '礼', '開' to '开', '從' to '从', '為' to '为', '會' to '会', '兒' to '儿', '間' to '间', '剛' to '刚', '經' to '经', '過' to '过', '還' to '还', '現' to '现', '馬' to '马', '節' to '节', '誕' to '诞', '慶' to '庆', '勞' to '劳', '動' to '动', '婦' to '妇', '萬' to '万', '聖' to '圣', '親' to '亲', '記' to '记', '別' to '别', '鬧' to '闹', '訴' to '诉', '們' to '们', '樣' to '样', '東' to '东', '長' to '长', '門' to '门', '數' to '数', '歲' to '岁', '裡' to '里', '裏' to '里', '對' to '对', '錯' to '错', '說' to '说', '頭' to '头', '幾' to '几', '單' to '单', '雙' to '双', '黃' to '黄', '覺' to '觉', '飯' to '饭', '課' to '课', '與' to '与', '國' to '国', '習' to '习', '學' to '学', '車' to '车', '電' to '电', '話' to '话', '買' to '买', '賣' to '卖', '錢' to '钱', '醫' to '医', '藥' to '药', '診' to '诊', '報' to '报', '傳' to '传', '達' to '达', '飛' to '飞', '機' to '机', '場' to '场', '銀' to '银', '團' to '团', '體' to '体', '廳' to '厅', '館' to '馆', '園' to '园', '語' to '语', '讀' to '读', '寫' to '写', '帶' to '带', '參' to '参', '處' to '处', '發' to '发', '麵' to '面', '燒' to '烧', '氣' to '气', '遠' to '远', '歷' to '历', '農' to '农', '曆' to '历', '陽' to '阳', '陰' to '阴', '邊' to '边', '無' to '无', '準' to '准', '備' to '备', '鬥' to '斗', '結' to '结', '續' to '续', '鍾' to '钟', '區' to '区')

    /** Traditional Chinese characters used in times, as simplified ones. */
    fun simplify(s: String): String = if (!hasCjk(s)) s else String(CharArray(s.length) { TRAD[s[it]] ?: s[it] })

    private fun isCjk(c: Char) = c.code in 0x3400..0x9FFF || c.code in 0xF900..0xFAFF

    fun hasCjk(s: String) = s.any { isCjk(it) }

    private val ampm = Regex("(\\d)\\s*([ap])\\.?\\s?m\\.?(?![a-z])")
    private val ordSuffix = Regex("^(\\d{1,2})(st|nd|rd|th|°|º|ª|o|a|er|re|eme|e|ieme|ten|te)$")

    /** Splits folded text into tokens. CJK characters become one token each. */
    /** Folds character by character, remembering where each folded character came from. */
    fun foldMapped(raw: String): Pair<String, IntArray> {
        val sb = StringBuilder()
        val map = ArrayList<Int>()
        for ((idx, ch) in raw.withIndex()) {
            // Italian "è" (is) on its own stays apart from "e" (and): "il 25 è Natale" is not "25 and Christmas"
            val alone = (ch == 'è' || ch == 'È') && raw.getOrNull(idx - 1)?.isLetter() != true && raw.getOrNull(idx + 1)?.isLetter() != true
            val f = if (alone) "è" else fold(ch.toString())
            for (fc in f) { sb.append(fc); map.add(idx) }
        }
        map.add(raw.length)
        return sb.toString() to map.toIntArray()
    }

    /** Digits as a number; one too long to be any (a phone or card number) counts as the largest. */
    private fun int(digits: String) = digits.toIntOrNull() ?: Int.MAX_VALUE

    fun tokenize(raw: String): List<Tok> {
        val (s, map) = foldMapped(raw)
        val n = s.length
        val out = object : ArrayList<Tok>() {
            var cur = 0
            override fun add(element: Tok): Boolean {
                element.start = map[cur.coerceIn(0, n)]
                return super.add(element)
            }
        }
        var i = 0
        fun peek(k: Int) = if (k < n) s[k] else '\u0000'
        fun closeLast() {
            for (t in out) if (t.end < 0) {
                var e = i
                while (e > 0 && e - 1 < n && (s[e - 1].isWhitespace())) e--
                t.end = map[e.coerceIn(0, n)]
            }
        }
        while (i < n) {
            closeLast()
            out.cur = i
            val c = s[i]
            if (c.isWhitespace()) { i++; continue }
            if (isCjk(c)) { out.add(Tok(c.toString(), K.WORD)); i++; continue }
            if (c.isDigit()) {
                var j = i
                while (j < n && s[j].isDigit()) j++
                val d1 = s.substring(i, j)
                // 18:30, 18.30, 18,30, 18h30, 18h, 20/12, 20.12.
                if (peek(j) == ':' && peek(j + 1).isDigit()) {
                    var k = j + 1
                    while (k < n && s[k].isDigit()) k++
                    val d2 = s.substring(j + 1, k)
                    if (peek(k) == ':' && peek(k + 1).isDigit()) { // seconds
                        k++; while (k < n && s[k].isDigit()) k++
                    }
                    out.add(Tok(s.substring(i, k), K.TIME, int(d1), int(d2)))
                    i = k; continue
                }
                if (peek(j) == 'h' && !peek(j + 1).isLetter() && d1.length <= 2) {
                    var k = j + 1
                    while (k < n && s[k] == ' ' && peek(k + 1).isDigit()) k++
                    var e = k
                    while (e < n && s[e].isDigit()) e++
                    if (e > k && e - k <= 2) {
                        out.add(Tok(s.substring(i, e), K.TIME, int(d1), int(s.substring(k, e))))
                        i = e
                    } else {
                        out.add(Tok(s.substring(i, j + 1), K.TIME, int(d1), 0))
                        i = j + 1
                    }
                    continue
                }
                if ((peek(j) == '/' || peek(j) == '.' || peek(j) == '-') && peek(j + 1).isDigit()) {
                    val sep = peek(j)
                    var k = j + 1
                    while (k < n && s[k].isDigit()) k++
                    val d2 = s.substring(j + 1, k)
                    var year = -1
                    var e = k
                    if (peek(k) == sep && peek(k + 1).isDigit()) {
                        var y = k + 1
                        while (y < n && s[y].isDigit()) y++
                        year = int(s.substring(k + 1, y))
                        e = y
                    }
                    if (sep == '-') {
                        if (year < 0) {
                            // a range like 3-5
                            out.add(Tok(d1, K.NUM, int(d1), lead0 = d1.length > 1 && d1[0] == '0'))
                            out.add(Tok("-", K.DASH))
                            i = j + 1; continue
                        }
                        // ISO 2026-12-20
                        if (d1.length == 4) {
                            out.add(Tok(s.substring(i, e), K.SLASH, year, int(d2), int(d1))); i = e; continue
                        }
                        out.add(Tok(s.substring(i, e), K.SLASH, int(d1), int(d2), year)); i = e; continue
                    }
                    if (sep == '/') {
                        out.add(Tok(s.substring(i, e), K.SLASH, int(d1), int(d2), year)); i = e; continue
                    }
                    // '.'
                    if (year >= 0 || (peek(k) == '.' && !peek(k + 1).isDigit())) {
                        if (year < 0) e = k + 1
                        out.add(Tok(s.substring(i, e), K.DDATE, int(d1), int(d2), year)); i = e; continue
                    }
                    if (d1.length <= 2 && d2.length <= 2) {
                        out.add(Tok(s.substring(i, k), K.PAIR, int(d1), int(d2), if (d2.length == 1) 1 else 2))
                        i = k; continue
                    }
                    // a decimal like 1.5
                    out.add(Tok(s.substring(i, k), K.PAIR, int(d1), int(d2), d2.length))
                    i = k; continue
                }
                if (peek(j) == ',' && peek(j + 1).isDigit()) {
                    var k = j + 1
                    while (k < n && s[k].isDigit()) k++
                    val d2 = s.substring(j + 1, k)
                    if (d1.length <= 2 && d2.length <= 2) {
                        out.add(Tok(s.substring(i, k), K.PAIR, int(d1), int(d2), d2.length)); i = k; continue
                    }
                }
                // ordinal suffixes and glued letters: 1st, 20th, 6pm, 17h, 20min
                if (peek(j).isLetter() || peek(j) == '°' || peek(j) == 'º' || peek(j) == 'ª') {
                    var k = j
                    while (k < n && (s[k].isLetter() || s[k] == '°' || s[k] == 'º' || s[k] == 'ª') && !isCjk(s[k])) k++
                    val suf = s.substring(j, k)
                    val m = ordSuffix.matchEntire(d1 + suf)
                    if (m != null && suf != "e" && suf != "a" && suf != "o") {
                        out.add(Tok(d1 + suf, K.NUM, int(d1), ord = true)); i = k; continue
                    }
                    if (m != null && (suf == "o" || suf == "a") && d1.length <= 2 && !peek(k).isLetter()) {
                        out.add(Tok(d1 + suf, K.NUM, int(d1), ord = true)); i = k; continue
                    }
                    if (m != null && suf == "e" && d1.length <= 2) {
                        out.add(Tok(d1 + suf, K.NUM, int(d1), ord = true)); i = k; continue
                    }
                    out.add(Tok(d1, K.NUM, int(d1), lead0 = d1.length > 1 && d1[0] == '0'))
                    i = j; continue
                }
                // German ordinal "20." followed by a word
                if (peek(j) == '.' && peek(j + 1) == ' ' && peek(j + 2).isLetter() && d1.length <= 2) {
                    out.add(Tok(d1, K.NUM, int(d1), ord = true)); i = j + 1; continue
                }
                out.add(Tok(d1, K.NUM, int(d1), lead0 = d1.length > 1 && d1[0] == '0'))
                i = j; continue
            }
            if (c.isLetter()) {
                var j = i
                while (j < n && s[j].isLetter() && !isCjk(s[j])) j++
                // a.m. / p.m. / a. m.
                if (j - i == 1 && (c == 'a' || c == 'p') && peek(j) == '.') {
                    var k = j + 1
                    while (k < n && s[k] == ' ') k++
                    if (peek(k) == 'm' && !peek(k + 1).isLetter()) {
                        var e = k + 1
                        if (peek(e) == '.') e++
                        out.add(Tok(c + "m", K.WORD)); i = e; continue
                    }
                }
                out.add(Tok(s.substring(i, j), K.WORD))
                i = j; continue
            }
            when (c) {
                '-' -> {
                    // a dash between words is a space; with spaces around (or digits) it is a range
                    val prevSpace = i > 0 && s[i - 1] == ' '
                    val nextSpace = peek(i + 1) == ' '
                    if (prevSpace && nextSpace) out.add(Tok("-", K.DASH))
                    i++
                }
                '.', ',', ';', '!', '?', ':' -> { out.add(Tok(c.toString(), K.PUNCT)); i++ }
                '&', '+' -> { out.add(Tok("&", K.WORD)); i++ }
                '%' -> { out.add(Tok("%", K.WORD)); i++ }
                '½' -> { out.add(Tok("half", K.WORD)); i++ }
                else -> i++
            }
        }
        closeLast()
        return out
    }
}
