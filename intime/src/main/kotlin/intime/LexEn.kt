// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package intime

import intime.Lexicons.daypod
import intime.Lexicons.hol
import intime.Lexicons.months
import intime.Lexicons.nums
import intime.Lexicons.ords
import intime.Lexicons.pod
import intime.Lexicons.qty
import intime.Lexicons.unit
import intime.Lexicons.wd

object LexEn {
    val units = listOf(
        "zero", "one", "two", "three", "four", "five", "six", "seven", "eight", "nine", "ten",
        "eleven", "twelve", "thirteen", "fourteen", "fifteen", "sixteen", "seventeen", "eighteen", "nineteen",
    )
    val tens = listOf("twenty", "thirty", "forty", "fifty", "sixty", "seventy", "eighty", "ninety")
    val ordUnits = listOf(
        "zeroth", "first", "second", "third", "fourth", "fifth", "sixth", "seventh", "eighth", "ninth", "tenth",
        "eleventh", "twelfth", "thirteenth", "fourteenth", "fifteenth", "sixteenth", "seventeenth",
        "eighteenth", "nineteenth",
    )

    fun build(lx: Lex) = with(lx) {
        val n = HashMap<String, Int>()
        units.forEachIndexed { i, w -> n[w] = i }
        tens.forEachIndexed { t, w ->
            n[w] = (t + 2) * 10
            for (u in 1..9) n["$w ${units[u]}"] = (t + 2) * 10 + u
        }
        for (h in 1..24) if (h < 20) n["${units[h]} hundred"] = h * 100 else n["twenty ${units[h - 20]} hundred"] = h * 100
        n["twenty hundred"] = 2000
        n["hundred"] = 100; n["a hundred"] = 100; n["one hundred"] = 100
        n["dozen"] = 12; n["a dozen"] = 12
        nums(n)
        val o = HashMap<String, Int>()
        ordUnits.forEachIndexed { i, w -> if (i > 0) o[w] = i }
        o["twentieth"] = 20; o["thirtieth"] = 30
        for (u in 1..9) { o["twenty ${ordUnits[u]}"] = 20 + u; if (u == 1) o["thirty first"] = 31 }
        ords(o)
        add(T.ART, "a", "an", "one")
        add(T.ZERO, "oh", "o", "zero", "nought")

        add(T.HALF, "half", "a half")
        add(T.QUARTER, "quarter", "a quarter")
        add(T.THREEQ, "three quarters", "three quarter")
        qty(Un.MIN, 30, "half an hour", "half hour", "a half hour", "half a hour", "half of an hour", "half n hour")
        qty(Un.MIN, 15, "quarter of an hour", "quarter hour", "a quarter of an hour", "a quarter hour", "quarter of a hour")
        qty(Un.MIN, 45, "three quarters of an hour", "three quarter of an hour", "three quarters of a hour")
        qty(Un.WEEK, 2, "fortnight", "a fortnight", "fortnights")
        qty(Un.DAY, 1, "a day", "one day")
        qty(Un.HOUR, 24, "twenty four hours")
        add(T.OCLOCK, "o clock", "oclock", "o clocks", "a clock", "o clock sharp", "of the clock", "clock", "hundred hours")
        add(T.SHARP, "sharp", "on the dot", "exactly", "precisely", "on the hour", "dead on")
        add(T.AT, "at", "by", "at about", "@", "come", "around about")
        add(T.AROUND, "around", "about", "approximately", "roughly", "round", "circa", "somewhere around",
            "at around", "at about", "maybe", "like", "close to", "near", "towards", "toward", "approx", "sometime around")
        add(T.APPROX, "ish", "or so", "give or take", "or thereabouts", "more or less", "roughly")
        add(T.AM, "am", "a m")
        add(T.PM, "pm", "p m")
        add(T.PAST, "past", "after")
        add(T.TO, "to", "of", "till", "til", "before", "until", "too")
        add(T.AND, "and", "&", "n")
        add(T.OR, "or", "to")
        add(T.HOURW, "noon", "midday", "midnight", "twelve noon", "twelve midnight", "mid day")

        pod(Pod.MORNING, "morning", "mornings", "in the morning", "the morning", "a m", "early morning",
            "in the early morning", "first thing in the morning", "first thing", "breakfast", "breakfast time",
            "at breakfast", "dawn", "at dawn", "sunrise", "at sunrise", "early", "mid morning", "midmorning",
            "late morning", "morning time", "in the a m", "before work", "morn")
        pod(Pod.AFTERNOON, "afternoon", "afternoons", "in the afternoon", "the afternoon", "after lunch",
            "early afternoon", "late afternoon", "mid afternoon", "midafternoon", "arvo", "after noon",
            "in the early afternoon", "in the late afternoon", "teatime", "tea time", "in the p m", "after school")
        pod(Pod.EVENING, "evening", "evenings", "in the evening", "the evening", "this eve", "dinner",
            "dinnertime", "dinner time", "at dinner", "supper", "suppertime", "supper time", "sunset",
            "at sunset", "early evening", "late evening", "end of the day", "end of day", "after work",
            "eod", "close of business", "cob", "dusk", "at dusk", "evening time", "eve", "after dinner")
        pod(Pod.NIGHT, "night", "nights", "at night", "in the night", "the night", "overnight", "nighttime",
            "night time", "late at night", "late night", "bedtime", "bed time", "before bed",
            "before going to bed", "before i go to bed", "late tonight", "in the middle of the night")
        pod(Pod.NOON, "noon", "midday", "lunchtime", "lunch time", "at lunch", "lunch", "noontime",
            "twelve noon", "mid day", "around lunch", "over lunch", "at lunchtime")
        pod(Pod.MIDNIGHT, "midnight", "twelve midnight")
        daypod(0, Pod.MORNING, "this morning", "this a m")
        daypod(0, Pod.AFTERNOON, "this afternoon", "this arvo", "this p m")
        daypod(0, Pod.EVENING, "tonight", "tonite", "this evening", "to night", "this eve", "tonight s")
        daypod(0, Pod.NIGHT, "later tonight", "tonight late", "late tonight")
        daypod(1, Pod.NIGHT, "tomorrow night")
        daypod(-1, Pod.NIGHT, "last night")
        add(S(T.DAYREL, 0), "today", "to day", "todays", "today s", "this day")
        add(S(T.DAYREL, 1), "tomorrow", "tomorrows", "tomorrow s", "to morrow", "tomorow", "tommorow", "tommorrow",
            "tmrw", "tmr", "tomorro", "tomorra", "morrow", "the morrow")
        add(S(T.DAYREL, 2), "the day after tomorrow", "day after tomorrow", "overmorrow", "the day after tomorrow s",
            "day after tmrw", "the day after tmrw")
        add(S(T.DAYREL, -1), "yesterday", "the day before yesterday")
        wd(listOf("monday|mondays", "tuesday|tuesdays|tues", "wednesday|wednesdays|wednes day|weds",
            "thursday|thursdays|thurs", "friday|fridays", "saturday|saturdays", "sunday|sundays"))
        months(listOf("january|jan", "february|feb", "march|mar", "april|apr", "may", "june|jun", "july|jul",
            "august|aug", "september|sept|sep", "october|oct", "november|nov", "december|dec"))
        hol(1225, "christmas", "christmas day", "xmas", "x mas", "christmas morning", "chrismas", "xmas day")
        hol(1224, "christmas eve", "xmas eve", "christmas eve s", "christmas evening")
        hol(1226, "boxing day", "st stephen s day", "saint stephen s day")
        hol(1231, "new year s eve", "new years eve", "new year eve", "nye", "hogmanay")
        hol(101, "new year s day", "new years day", "new year s", "new years", "new year", "new year day")
        hol(214, "valentine s day", "valentines day", "valentine s", "valentines", "st valentine s day", "valentine day")
        hol(1031, "halloween", "hallowe en", "all hallows eve")
        hol(1101, "all saints day", "all saints", "all saints day")
        hol(1102, "all souls day")
        hol(704, "independence day", "fourth of july", "the fourth of july", "july fourth", "the 4th of july")
        hol(317, "st patrick s day", "saint patrick s day", "st patricks day", "paddy s day", "st paddy s day")
        hol(1111, "veterans day", "armistice day", "remembrance day")
        hol(1105, "guy fawkes night", "bonfire night")
        hol(106, "epiphany", "twelfth night")
        hol(815, "assumption day", "the assumption")
        hol(1208, "immaculate conception")
        hol(Hol.EASTER, "easter", "easter sunday", "easter day")
        hol(Hol.EASTER_MONDAY, "easter monday")
        hol(Hol.GOOD_FRIDAY, "good friday")
        hol(Hol.HOLY_THURSDAY, "maundy thursday", "holy thursday")
        hol(Hol.PALM_SUNDAY, "palm sunday")
        hol(Hol.PENTECOST, "pentecost", "whitsun", "whit sunday")
        hol(Hol.WHIT_MONDAY, "whit monday")
        hol(Hol.ASCENSION, "ascension day", "ascension")
        hol(Hol.MARDI_GRAS, "mardi gras", "shrove tuesday", "pancake day", "fat tuesday")
        hol(Hol.ASH_WEDNESDAY, "ash wednesday")
        hol(Hol.MOTHERS_DAY, "mother s day", "mothers day", "mother day")
        hol(Hol.FATHERS_DAY_US, "father s day", "fathers day", "father day")
        hol(Hol.THANKSGIVING, "thanksgiving", "thanksgiving day")
        hol(Hol.CNY, "chinese new year", "lunar new year", "spring festival")
        add(T.WEEKEND, "weekend", "week end", "the weekend", "weekends")
        add(T.NEXT, "next", "coming", "this coming", "the next", "following", "the following", "upcoming",
            "the coming", "nxt")
        add(T.THIS, "this", "these")
        add(T.LAST, "last", "past", "previous")
        add(T.AFTERNEXT, "after next")
        unit(Un.MIN, "minute", "minutes", "min", "mins", "minute s", "mn", "minuets")
        unit(Un.HOUR, "hour", "hours", "hr", "hrs", "hour s")
        unit(Un.DAY, "day", "days", "day s")
        unit(Un.WEEK, "week", "weeks", "wk", "wks", "week s")
        unit(Un.MONTH, "month", "months", "month s")
        unit(Un.YEAR, "year", "years", "year s")
        unit(Un.SEC, "second", "seconds", "sec", "secs")
        add(T.IN_PRE, "in", "within", "in about", "in around", "in like", "in another", "in just", "in exactly",
            "in approximately", "in roughly", "in maybe", "inside of", "in the next", "within the next", "give it",
            "in a bit more than", "within about")
        add(T.IN_POST, "from now", "later", "hence", "from today", "time", "s time", "from right now",
            "from this moment", "from now on", "after this", "from here")
        add(T.AFTER, "after", "following", "past")
        add(T.BEFORE, "before", "prior to", "ahead of", "earlier than", "earlier")
        add(T.FROM, "from", "starting", "starting at", "starting from", "beginning", "beginning at", "starting on",
            "from around", "from about", "as of", "since")
        add(T.UNTIL, "until", "till", "til", "up to", "up until", "up till", "through", "thru", "no later than",
            "until about", "till about", "untill", "untill", "un til", "until around", "all the way to")
        add(T.TORANGE, "to", "till", "til", "until", "through", "thru", "-")
        add(T.BETWEEN, "between", "from between", "sometime between", "somewhere between")
        add(T.FOR, "for", "lasting", "for about", "for around", "for like", "for roughly", "for approximately",
            "for maybe", "for a good", "for another", "for the next", "takes", "lasts", "for just")
        add(T.LONG, "long", "s long", "in length")
        add(T.SAMETIME, "same time", "the same time", "this time", "at this time", "at the same time",
            "at this same time", "same hour", "the same hour", "at the same hour", "this same time",
            "around this time", "around the same time", "about this time", "about the same time", "same time as now",
            "same time as today", "at this hour", "this very time", "same time as right now")
        add(T.NOW, "now", "right now", "right away", "immediately", "asap", "straight away", "at once", "now now")
        add(T.COUPLE, "a couple of", "couple of", "a couple", "couple", "a pair of", "a couple more", "couple more")
        add(T.FEW, "a few", "few", "several", "some", "a handful of", "a few more", "a couple of more", "a little")
        add(T.REMIND, "remind", "reminder", "remind me", "reminding", "alert", "alert me", "notify", "notify me",
            "ping me", "ping", "wake me", "wake me up", "alarm", "set an alarm", "don t forget", "dont forget",
            "do not forget", "remember", "tell me", "nudge me", "buzz me", "text me", "message me", "call me")
        add(T.THE, "the")
        add(T.ON, "on", "on the", "for the")
        add(T.OF, "of", "of the", "in", "in the")
        add(T.LATER, "later", "later on", "sometime", "some time", "soon", "in a bit", "in a while",
            "in a little while", "one of these days", "at some point", "eventually", "shortly", "sometime soon",
            "later today", "in a sec", "in a second", "in a moment", "in a minute", "whenever")
        add(T.ENDOF, "end of", "the end of", "by the end of", "at the end of", "end of the")
        add(T.MONTHREL, "next month", "the next month", "the following month")
        add(T.DAYW, "day", "the day", "a day")
        // the other evening, a few days ago: something that happened
        daypod(-1, Pod.EVENING, "the other evening")
        daypod(-1, Pod.MORNING, "the other morning")
        daypod(-1, Pod.NIGHT, "the other night")
        add(S(T.DAYREL, -1), "the other day", "a few days ago", "days ago", "a while ago")
        // amounts: a number before these is not a time ("300 euro", "for 4 people")
        add(T.MEASURE, "euro", "euros", "dollars", "dollar", "bucks", "pounds", "quid", "%", "percent", "per cent", "kilos", "kilo", "kg", "grams", "litres", "liters", "litre", "liter", "metres", "meters", "miles", "km", "people", "persons", "years", "degrees", "times", "pieces", "floor", "pages", "points", "votes", "street", "st", "road", "avenue", "lane")
        add(T.CORRECT, "no", "nope", "no wait", "wait", "sorry", "i mean", "actually", "no actually", "or rather", "make that", "scratch that", "no no", "correction", "no sorry", "wait no", "hang on", "no make it", "rather", "change that to", "change it to", "let s say", "lets say")
        add(T.CLAUSE, "that", "because", "since", "so that", "where", "when i", "cause")
        unit(Un.HOUR, "our", "ours")
        add(S(T.NUM, 40), "for ty", "four ty")
        add(S(T.NUM, 50), "fif ty")
        add(S(T.NUM, 30), "thir ty")
        add(S(T.NUM, 20), "twen ty")
        for (u in 1..9) { add(S(T.NUM, 40 + u), "for ty " + LexEn.units[u]); add(S(T.NUM, 50 + u), "fif ty " + LexEn.units[u]); add(S(T.NUM, 30 + u), "thir ty " + LexEn.units[u]); add(S(T.NUM, 20 + u), "twen ty " + LexEn.units[u]) }
        add(T.PAST, "passed", "past the")
        pod(Pod.MIDNIGHT, "mid night", "midnite")
        add(T.HOURW, "mid night", "midnite")
        qty(Un.WEEK, 2, "fort night", "fort nite", "a fort night", "fortnite")
        add(T.LATER, "one of these evenings", "one of these nights", "one of these mornings", "one evening", "some evening", "some day", "someday")
        add(T.ADJ, "good", "short", "solid", "full", "whole", "few more", "extra", "more", "little", "quick")
        add(T.NOWIS, "it s", "it is", "it s already", "it is already", "now it s", "it s now")
        add(T.ABOUTNUM, "about", "around", "approximately", "roughly", "round", "circa", "approx", "maybe", "like",
            "close to", "near")
        add(T.HALFOF, "half of")
        add(T.LATE, "late", "later in the", "toward the end of the")
        add(T.EARLY, "early", "first thing", "earlier in the")
        add(T.EVE, "eve", "the eve of", "the night before", "the evening before")
        add(T.VOID, "ago", "every", "each", "per", "a week ago", "last week", "this week", "every day")
    }
}
