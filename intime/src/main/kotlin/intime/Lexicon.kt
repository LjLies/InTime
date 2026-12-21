// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package intime

/** Languages the parser knows. */
enum class Lang(val code: String) {
    EN("en"), IT("it"), DE("de"), FR("fr"), ES("es"), ZH("zh");

    companion object {
        fun of(code: String?): Lang? {
            if (code == null) return null
            val c = code.lowercase().take(2)
            return values().firstOrNull { it.code == c }
        }
    }
}

/** Semantic tags a word or phrase can carry. */
enum class T {
    NUM, ORD, ART, ZERO, HALF, QUARTER, THREEQ, QTY, NUMHALF, OCLOCK, UNIT, PAST, AND, TO, MINUS,
    AT, AROUND, SHARP, AM, PM, POD, HOURW, DAYREL, DAYPOD, WEEKDAY, MONTH, HOLIDAY, WEEKEND, NEXT,
    THIS, LAST, IN_PRE, IN_POST, AFTER, BEFORE, IN_ADVANCE, FROM, UNTIL, TORANGE, BETWEEN, FOR, LONG, SAMETIME,
    NOW, COUPLE, FEW, OR, REMIND, THE, ON, OF, APPROX, ARTCLOCK, WEEKLATER, GE, VOID, LATER,
    MANCANO, ENDOF, MONTHREL, DAYW, ABOUTNUM, HALFOF, CHA, KE, DAYUNIT_ZH, MONTHUNIT_ZH, YEAR, EVE,
    LATE, EARLY, FIRSTTHING, MEASURE, NOTIME, AFTERNEXT, OCLOCKPRE, LUNCH, CORRECT, CLAUSE, ADJ, NOWIS,
}

data class S(val t: T, val v: Int = 0, val w: Int = 0)

object Pod {
    const val MORNING = 0; const val AFTERNOON = 1; const val EVENING = 2; const val NIGHT = 3
    const val NOON = 4; const val MIDNIGHT = 5
    val NAMES = arrayOf("morning", "afternoon", "evening", "night", "noon", "midnight")
}

object Un {
    const val MIN = 0; const val HOUR = 1; const val DAY = 2; const val WEEK = 3; const val MONTH = 4
    const val YEAR = 5; const val SEC = 6
}

/** Holiday codes: a fixed date is month*100+day; movable feasts are negative. */
object Hol {
    const val EASTER = -1; const val EASTER_MONDAY = -2; const val GOOD_FRIDAY = -3
    const val PENTECOST = -4; const val WHIT_MONDAY = -5; const val ASCENSION = -6
    const val CORPUS_CHRISTI = -7; const val MARDI_GRAS = -8; const val MOTHERS_DAY = -9
    const val THANKSGIVING = -10; const val FATHERS_DAY_US = -11; const val ASH_WEDNESDAY = -12
    const val HOLY_THURSDAY = -13; const val PALM_SUNDAY = -14; const val MOTHERS_DAY_ES = -15
    const val MOTHERS_DAY_FR = -16; const val CNY = -17; const val MID_AUTUMN = -18
    const val DRAGON_BOAT = -19; const val QINGMING = -20; const val ROSENMONTAG = -21
    const val CNY_EVE = -22; const val LANTERN = -23; const val FATHERS_DAY_DE = -24; const val REVEILLON = -25
}

class Lex(val lang: Lang) {
    val map = HashMap<String, MutableList<S>>()
    var maxLen = 1

    fun add(s: S, vararg phrases: String) {
        for (p in phrases) {
            val key = key(p)
            val l = map.getOrPut(key) { ArrayList(2) }
            if (s !in l) l.add(s)
            val len = key.count { it == ' ' } + 1
            if (len > maxLen) maxLen = len
        }
    }

    fun add(t: T, vararg phrases: String) = add(S(t), *phrases)

    operator fun get(k: String): List<S>? = map[k]

    companion object {
        fun key(p: String): String {
            if (Text.hasCjk(p)) return p.filter { !it.isWhitespace() }.map { it.toString() }.joinToString(" ")
            return Text.tokenize(p).joinToString(" ") { it.text }
        }
    }
}

object Lexicons {
    private val cache = HashMap<Lang, Lex>()

    @Synchronized
    fun get(l: Lang): Lex = cache.getOrPut(l) {
        val lx = Lex(l)
        when (l) {
            Lang.EN -> LexEn.build(lx)
            Lang.IT -> LexIt.build(lx)
            Lang.DE -> LexDe.build(lx)
            Lang.FR -> LexFr.build(lx)
            Lang.ES -> LexEs.build(lx)
            Lang.ZH -> LexZh.build(lx)
        }
        lx
    }

    // helpers shared by the language files
    fun Lex.nums(words: Map<String, Int>) { for ((w, v) in words) add(S(T.NUM, v), w) }
    fun Lex.ords(words: Map<String, Int>) { for ((w, v) in words) add(S(T.ORD, v), w) }
    fun Lex.pod(p: Int, vararg ph: String) = add(S(T.POD, p), *ph)
    fun Lex.daypod(d: Int, p: Int, vararg ph: String) = add(S(T.DAYPOD, d, p), *ph)
    fun Lex.unit(u: Int, vararg ph: String) = add(S(T.UNIT, u), *ph)
    fun Lex.qty(u: Int, n: Int, vararg ph: String) = add(S(T.QTY, u, n), *ph)
    fun Lex.hol(code: Int, vararg ph: String) = add(S(T.HOLIDAY, code), *ph)
    fun Lex.wd(names: List<String>) { names.forEachIndexed { i, w -> add(S(T.WEEKDAY, i + 1), *w.split('|').toTypedArray()) } }
    fun Lex.months(names: List<String>) { names.forEachIndexed { i, w -> add(S(T.MONTH, i + 1), *w.split('|').toTypedArray()) } }
}
