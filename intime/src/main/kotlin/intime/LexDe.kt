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

object LexDe {
    val units = listOf(
        "null", "eins", "zwei", "drei", "vier", "funf", "sechs", "sieben", "acht", "neun", "zehn",
        "elf", "zwolf", "dreizehn", "vierzehn", "funfzehn", "sechzehn", "siebzehn", "achtzehn", "neunzehn",
    )
    val tens = listOf("zwanzig", "dreissig", "vierzig", "funfzig", "sechzig", "siebzig", "achtzig", "neunzig")
    val ordUnits = listOf(
        "nullte", "erste", "zweite", "dritte", "vierte", "funfte", "sechste", "siebte", "achte", "neunte", "zehnte",
        "elfte", "zwolfte", "dreizehnte", "vierzehnte", "funfzehnte", "sechzehnte", "siebzehnte", "achtzehnte",
        "neunzehnte",
    )

    fun build(lx: Lex) = with(lx) {
        val n = HashMap<String, Int>()
        units.forEachIndexed { i, w -> n[w] = i }
        n["ein"] = 1; n["eine"] = 1; n["einer"] = 1; n["einem"] = 1; n["einen"] = 1; n["zwo"] = 2; n["sechzen"] = 16
        n["siebzen"] = 17; n["eins"] = 1
        tens.forEachIndexed { t, w ->
            val v = (t + 2) * 10
            n[w] = v
            for (u in 1..9) {
                val uw = if (u == 1) "ein" else units[u]
                n["${uw}und$w"] = v + u
                n["$uw und $w"] = v + u
            }
        }
        n["hundert"] = 100; n["einhundert"] = 100
        nums(n)
        val o = HashMap<String, Int>()
        fun ordForms(base: String, v: Int) {
            for (suf in listOf("", "n", "r", "m", "s")) o[base + suf] = v
        }
        ordUnits.forEachIndexed { i, w -> if (i > 0) ordForms(w, i) }
        ordForms("siebente", 7)
        tens.forEachIndexed { t, w ->
            val v = (t + 2) * 10
            ordForms(w + "ste", v)
            for (u in 1..9) {
                val uw = if (u == 1) "ein" else units[u]
                ordForms("${uw}und${w}ste", v + u)
            }
        }
        ords(o)
        add(T.ART, "ein", "eine", "einer", "einem", "einen")
        add(T.ZERO, "null")

        add(T.HALF, "halb", "halbe", "halben", "einhalb")
        add(T.QUARTER, "viertel", "ein viertel")
        add(T.THREEQ, "dreiviertel", "drei viertel", "dreivierteln")
        add(S(T.NUMHALF, 3), "anderthalb", "eineinhalb", "ein einhalb", "einundhalb", "einenhalb", "ein und halb",
            "anderhalb", "eineinhalb")
        add(S(T.NUMHALF, 5), "zweieinhalb", "zwei einhalb", "zweiundhalb")
        add(S(T.NUMHALF, 7), "dreieinhalb", "drei einhalb")
        add(S(T.NUMHALF, 9), "viereinhalb", "vier einhalb")
        qty(Un.MIN, 30, "halbe stunde", "halben stunde", "halbstunde", "halbe stundchen", "einer halben stunde",
            "eine halbe stunde", "ner halben stunde", "na halbe stunde", "halbes stundchen", "einem halben stundchen",
            "ein halbes stundchen")
        qty(Un.MIN, 15, "viertelstunde", "viertel stunde", "einer viertelstunde", "eine viertelstunde",
            "ner viertelstunde", "viertelstundchen")
        qty(Un.MIN, 45, "dreiviertelstunde", "drei viertel stunde", "dreiviertel stunde", "einer dreiviertelstunde",
            "eine dreiviertelstunde", "drei viertelstunde")
        qty(Un.HOUR, 1, "stundchen", "ein stundchen")
        qty(Un.WEEK, 1, "acht tage", "acht tagen", "8 tage", "8 tagen")
        qty(Un.WEEK, 2, "vierzehn tage", "vierzehn tagen", "14 tage", "14 tagen")
        add(T.OCLOCK, "uhr", "uhr genau", "uhr punkt")
        add(T.SHARP, "punkt", "punktlich", "genau", "puenktlich", "auf die minute")
        add(T.AT, "um", "um ca", "ab", "fur", "so um", "gegen", "bis um", "spatestens um", "zu", "so")
        add(T.AROUND, "gegen", "kurz vor", "kurz nach", "ungefahr", "etwa", "circa", "zirka", "ca", "so gegen", "so um", "rund", "so",
            "um ca", "ungefahr um", "etwa um", "irgendwann gegen", "so ungefahr", "so etwa", "gegen um")
        add(T.APPROX, "ungefahr", "etwa", "oder so", "rum", "herum", "rum", "circa")
        add(T.PAST, "nach")
        add(T.AND, "und")
        add(T.TO, "vor")
        add(T.OR, "oder", "bis")
        add(T.HOURW, "mittag", "mitternacht")
        pod(Pod.MORNING, "morgens", "am morgen", "fruh", "frueh", "in der fruh", "fruhmorgens", "vormittag",
            "vormittags", "am vormittag", "des morgens", "am fruhen morgen", "fruh morgens", "morgen fruh",
            "fruhstuck", "zum fruhstuck", "beim fruhstuck", "in aller fruh", "am morgen fruh", "vormittag",
            "morgends", "fruhs", "in den morgenstunden", "morgenstunden", "am spaten vormittag")
        pod(Pod.AFTERNOON, "nachmittag", "nachmittags", "am nachmittag", "am spaten nachmittag",
            "am fruhen nachmittag", "nach dem mittagessen", "spatnachmittag", "nachmitag", "nachmittag s")
        pod(Pod.EVENING, "abend", "abends", "am abend", "des abends", "zum abendessen", "abendessen",
            "beim abendessen", "am fruhen abend", "feierabend", "nach feierabend", "nach der arbeit", "abendbrot",
            "zum abendbrot", "am abend", "abens", "sonnenuntergang", "abendzeit")
        pod(Pod.NIGHT, "nacht", "nachts", "in der nacht", "spat abends", "spatabends", "am spaten abend",
            "vor dem schlafengehen", "vorm schlafengehen", "vorm schlafen", "vor dem schlafen", "spat in der nacht",
            "nach dem abendessen", "in der nacht", "des nachts", "spat am abend")
        pod(Pod.NOON, "mittag", "mittags", "zu mittag", "am mittag", "mittagessen", "zum mittagessen",
            "beim mittagessen", "mittagspause", "in der mittagspause", "um die mittagszeit", "mittagszeit",
            "zur mittagszeit", "gegen mittag", "um mittag", "12 uhr mittags")
        pod(Pod.MIDNIGHT, "mitternacht", "um mitternacht")
        daypod(0, Pod.MORNING, "heute morgen", "heute fruh", "heute vormittag", "heute in der fruh", "heut fruh",
            "heute morgens", "heut morgen")
        daypod(0, Pod.AFTERNOON, "heute nachmittag", "heut nachmittag", "heute mittag nachmittag")
        daypod(0, Pod.EVENING, "heute abend", "heut abend", "heute abends", "heutabend", "heuteabend")
        daypod(0, Pod.NIGHT, "heute nacht", "heut nacht", "diese nacht", "heute nachts")
        daypod(0, Pod.NOON, "heute mittag", "heut mittag")
        daypod(1, Pod.MORNING, "morgen fruh", "morgen fruh", "morgen vormittag", "morgen morgen", "morgenfruh",
            "morgen in der fruh", "morgen frueh", "morgen am morgen", "morgen fruh morgens")
        daypod(1, Pod.NOON, "morgen mittag")
        add(S(T.DAYREL, 0), "heute", "heut", "heutzutage")
        add(S(T.DAYREL, 1), "morgen", "morgn", "morgen tag")
        add(S(T.DAYREL, 2), "ubermorgen", "uber morgen", "uebermorgen", "ubermorgn")
        add(S(T.DAYREL, -1), "gestern", "vorgestern", "gestern abend")
        wd(listOf("montag|montags", "dienstag|dienstags", "mittwoch|mittwochs", "donnerstag|donnerstags",
            "freitag|freitags", "samstag|samstags|sonnabend|sonnabends", "sonntag|sonntags"))
        months(listOf("januar|janner|jan", "februar|feber|feb", "marz|maerz|mrz", "april|apr", "mai", "juni|jun",
            "juli|jul", "august|aug", "september|sept|sep", "oktober|okt", "november|nov", "dezember|dez"))
        hol(1225, "weihnachten", "erster weihnachtstag", "ersten weihnachtstag", "weihnachtstag", "1 weihnachtstag",
            "weihnachtsfeiertag", "ersten weihnachtsfeiertag", "an weihnachten", "zu weihnachten", "weinachten",
            "weihnachtsmorgen", "christtag")
        hol(1224, "heiligabend", "heiliger abend", "heiligen abend", "heilig abend", "weihnachtsabend",
            "am heiligabend", "heiligabends", "heiligem abend")
        hol(1226, "zweiter weihnachtstag", "zweiten weihnachtstag", "2 weihnachtstag", "stephanstag",
            "zweiten weihnachtsfeiertag", "zweiter weihnachtsfeiertag")
        hol(1231, "silvester", "sylvester", "silvesterabend", "silvesternacht", "an silvester", "zu silvester",
            "silvestertag")
        hol(101, "neujahr", "neujahrstag", "an neujahr", "zu neujahr", "neujahrsmorgen")
        hol(106, "heilige drei konige", "heiligen drei konige", "dreikonigstag", "dreikonig", "epiphanias")
        hol(214, "valentinstag", "valentin")
        hol(1031, "halloween", "reformationstag")
        hol(1101, "allerheiligen")
        hol(1102, "allerseelen")
        hol(1003, "tag der deutschen einheit", "einheitstag")
        hol(501, "tag der arbeit", "erster mai", "ersten mai", "maifeiertag")
        hol(1206, "nikolaus", "nikolaustag", "nikolausabend")
        hol(1111, "martinstag", "sankt martin", "elfter elfter")
        hol(Hol.EASTER, "ostern", "ostersonntag", "zu ostern", "an ostern")
        hol(Hol.EASTER_MONDAY, "ostermontag")
        hol(Hol.GOOD_FRIDAY, "karfreitag")
        hol(Hol.HOLY_THURSDAY, "grundonnerstag")
        hol(Hol.PALM_SUNDAY, "palmsonntag")
        hol(Hol.PENTECOST, "pfingsten", "pfingstsonntag")
        hol(Hol.WHIT_MONDAY, "pfingstmontag")
        hol(Hol.ASCENSION, "christi himmelfahrt", "himmelfahrt", "vatertag")
        hol(Hol.CORPUS_CHRISTI, "fronleichnam")
        hol(Hol.ROSENMONTAG, "rosenmontag")
        hol(Hol.MARDI_GRAS, "faschingsdienstag", "fastnacht", "veilchendienstag")
        hol(Hol.ASH_WEDNESDAY, "aschermittwoch")
        hol(Hol.MOTHERS_DAY, "muttertag")
        add(T.WEEKEND, "wochenende", "am wochenende", "weekend", "wochenend", "das wochenende", "ubers wochenende")
        add(T.NEXT, "nachste", "nachsten", "nachster", "nachstes", "kommende", "kommenden", "kommender",
            "kommendes", "nachstem", "folgende", "folgenden", "naechsten", "naechste")
        add(T.THIS, "diese", "diesen", "dieser", "diesem", "dieses", "den", "kommenden")
        add(T.LAST, "letzte", "letzten", "letzter", "vergangene", "vergangenen", "vorige", "vorigen")
        add(T.AFTERNEXT, "ubernachste", "ubernachsten", "ubernachster", "uebernaechste", "uebernaechsten")
        unit(Un.MIN, "minute", "minuten", "min", "minutchen", "minuetchen", "minutn")
        unit(Un.HOUR, "stunde", "stunden", "std", "stundchen", "stund")
        unit(Un.DAY, "tag", "tage", "tagen", "tages")
        unit(Un.WEEK, "woche", "wochen", "wochchen")
        unit(Un.MONTH, "monat", "monate", "monaten", "monats")
        unit(Un.YEAR, "jahr", "jahre", "jahren")
        unit(Un.SEC, "sekunde", "sekunden", "sek")
        add(T.IN_PRE, "in", "innerhalb von", "innerhalb", "binnen", "in etwa", "in ungefahr", "in circa", "in ca",
            "in so", "in so etwa", "in rund", "in knapp", "in gut", "in einer guten", "in spatestens",
            "spatestens in", "in den nachsten", "innerhalb der nachsten", "in zirka")
        add(T.IN_POST, "ab jetzt", "von jetzt an", "spater", "von jetzt", "ab sofort", "ab heute", "von heute an",
            "danach", "darauf", "drauf")
        add(T.AFTER, "nach", "nach dem", "nach der", "nachdem")
        add(T.BEFORE, "vor", "vor dem", "vor der", "vorher", "davor", "fruher", "vorm")
        add(T.FROM, "von", "ab", "ab dem", "vom", "von der", "ab der", "ab um", "von um", "beginnend um",
            "anfangend um", "seit")
        add(T.UNTIL, "bis", "bis zum", "bis zur", "bis um", "bis spatestens", "spatestens bis", "bis spatestens um",
            "bis gegen", "bis ca", "bis etwa", "bis in den", "bis in die", "bis hin zum", "bis zu", "bis am",
            "bis nach", "bis kurz vor", "bis einschliesslich")
        add(T.TORANGE, "bis", "bis um", "bis zum", "bis zur", "-")
        add(T.BETWEEN, "zwischen")
        add(T.FOR, "fur", "fur etwa", "fur ungefahr", "fur ca", "fur circa", "fur rund", "dauert", "dauer",
            "fur gut", "fur knapp", "fur so", "fur die nachsten", "uber")
        add(T.LONG, "lang", "lange", "lang lang", "dauernd", "andauernd", "lang dauern", "lang dauert")
        add(T.SAMETIME, "um diese zeit", "um die gleiche zeit", "zur gleichen zeit", "zur selben zeit",
            "um dieselbe zeit", "um die selbe zeit", "gleiche zeit", "selbe zeit", "gleiche uhrzeit",
            "um diese uhrzeit", "um die gleiche uhrzeit", "zur gleichen uhrzeit", "um dieselbe uhrzeit",
            "um die selbe uhrzeit", "dieselbe zeit", "die gleiche zeit", "dieselbe uhrzeit", "selbe uhrzeit",
            "zu dieser zeit", "zu dieser uhrzeit", "um genau diese zeit", "um diese zeit herum", "gleiche zeit wie heute",
            "wie heute")
        add(T.NOW, "jetzt", "sofort", "jetzt gleich", "gleich jetzt", "umgehend", "jetzt sofort")
        add(T.COUPLE, "ein paar", "paar", "ein paar wenige", "zwei drei", "ein zwei")
        add(T.FEW, "einige", "einigen", "wenige", "wenigen", "mehrere", "mehreren", "ein paar")
        add(T.REMIND, "erinnere", "erinner", "erinnern", "erinnerung", "denk dran", "nicht vergessen", "wecker",
            "wecke", "weck", "erinnere mich", "erinner mich", "erinnert", "benachrichtige", "sag mir", "sag bescheid",
            "melde dich", "mach mir", "stell", "stelle", "trag ein", "notiere", "merk dir", "denke daran", "denk daran",
            "dran denken", "vergiss nicht", "nicht zu vergessen")
        add(T.THE, "der", "die", "das", "den", "dem", "des")
        add(T.ON, "am", "an", "an dem", "fur", "zum", "fur den", "auf", "den", "fur kommenden",
            "spatestens", "spatestens am", "noch")
        add(T.OF, "von", "des", "im", "in", "vom")
        add(T.LATER, "spater", "nachher", "bald", "demnachst", "irgendwann", "gleich", "in kurze", "in kurzem",
            "nachste zeit", "in nachster zeit", "in der nachsten zeit", "bei gelegenheit", "einer tage",
            "eines tages", "dieser tage", "in ein paar tagen oder so", "zeitnah", "baldmoglichst", "gleich mal")
        add(T.ENDOF, "ende", "zum ende", "am ende", "ende des", "ende der", "bis ende", "gegen ende", "zum ende des",
            "zum ende der", "end")
        add(T.MONTHREL, "nachsten monat", "nachster monat", "im nachsten monat", "kommenden monat")
        add(T.DAYW, "tag", "den tag", "dem tag")
        add(T.LATE, "spat", "spaten", "spater", "spatem")
        add(T.EARLY, "fruh", "fruhen", "fruhem")
        add(T.EVE, "vorabend", "am vorabend", "abend vor", "am abend vor", "der abend vor", "tag vor", "am tag vor")
        add(T.VOID, "vor", "jeden", "jede", "jedes", "jeweils", "diese woche", "letzte woche", "taglich")
        // the other evening, a few days ago: something that happened
        add(S(T.DAYREL, -1), "neulich", "letztens", "kurzlich", "vor ein paar tagen", "vor kurzem")
        // amounts: a number before these is not a time ("300 euro", "for 4 people")
        add(T.MEASURE, "euro", "dollar", "%", "prozent", "kilo", "kg", "gramm", "liter", "meter", "kilometer", "km", "personen", "leute", "jahre", "grad", "mal", "stuck", "stock", "seiten", "punkte", "strasse")
        add(T.CORRECT, "nein warte", "warte", "nein", "ich meine", "besser gesagt", "sorry", "quatsch", "korrektur", "doch nicht", "lieber", "nee", "ne warte", "moment", "halt", "oder besser", "sagen wir", "nein doch", "warte mal")
        add(T.CLAUSE, "dass", "weil", "da", "damit", "wo", "wenn")
        add(T.AM, "a m")
        add(T.PM, "pm", "p m")
        add(T.LATER, "eines abends", "eines tages", "irgendwann mal", "irgendwann abends")
        add(T.ADJ, "knappe", "knappen", "knapp", "gute", "guten", "gut", "kleine", "kleinen", "ganze", "ganzen", "weitere", "weiteren", "halbe")
        qty(Un.MIN, 45, "drei viertelstunden", "drei viertel stunden", "3 viertelstunden")
        qty(Un.MIN, 30, "zwei viertelstunden", "2 viertelstunden")
        hol(1003, "am tag der deutschen einheit")
        add(T.NOWIS, "es ist", "jetzt ist es", "es ist schon", "ist es")
        add(T.ABOUTNUM, "etwa", "ungefahr", "circa", "rund", "zirka", "ca", "so ungefahr", "so etwa")
    }
}
