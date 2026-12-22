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

object LexIt {
    val units = listOf(
        "zero", "uno", "due", "tre", "quattro", "cinque", "sei", "sette", "otto", "nove", "dieci",
        "undici", "dodici", "tredici", "quattordici", "quindici", "sedici", "diciassette", "diciotto", "diciannove",
    )
    val tens = listOf("venti", "trenta", "quaranta", "cinquanta", "sessanta", "settanta", "ottanta", "novanta")

    fun build(lx: Lex) = with(lx) {
        val n = HashMap<String, Int>()
        units.forEachIndexed { i, w -> n[w] = i }
        n["una"] = 1; n["un"] = 1; n["l una"] = 1; n["dicianove"] = 19; n["diciasette"] = 17
        tens.forEachIndexed { t, w ->
            val v = (t + 2) * 10
            n[w] = v
            for (u in 1..9) {
                val uw = units[u]
                val elided = if (uw[0] == 'u' || uw[0] == 'o') w.dropLast(1) + uw else w + uw
                n[elided] = v + u
                n[w + uw] = v + u
                n["$w $uw"] = v + u
            }
        }
        n["cento"] = 100; n["centoventi"] = 120; n["novanta"] = 90
        nums(n)
        ords(mapOf("primo" to 1, "1o" to 1, "secondo" to 2, "terzo" to 3, "quarto" to 4, "quinto" to 5))
        add(T.ART, "un", "una", "uno")
        add(T.ZERO, "zero")
        add(S(T.NUM, 10), "una decina", "decina")
        add(S(T.NUM, 15), "una quindicina", "quindicina")
        add(S(T.NUM, 20), "una ventina", "ventina")
        add(S(T.NUM, 30), "una trentina", "trentina")
        add(S(T.NUM, 40), "una quarantina", "quarantina")
        add(S(T.NUM, 50), "una cinquantina", "cinquantina")

        add(T.HALF, "mezza", "mezzo", "e mezza", "e mezzo")
        add(T.QUARTER, "quarto", "un quarto")
        add(T.THREEQ, "tre quarti", "tre quarto")
        qty(Un.MIN, 30, "mezz ora", "mezzora", "mezza ora", "mezzoretta", "mezz oretta", "mezzorata", "mezza oretta",
            "una mezz ora", "una mezzora", "una mezzoretta", "una mezz oretta", "mezzo ora", "mez ora", "mezz ore")
        qty(Un.MIN, 15, "quarto d ora", "quarto dora", "un quarto d ora", "un quarto dora", "quarto d oretta",
            "quarto di ora", "un quartino", "quarto d'ora")
        qty(Un.MIN, 45, "tre quarti d ora", "tre quarti dora", "tre quarti di ora", "tre quarto d ora")
        qty(Un.HOUR, 1, "oretta", "un oretta", "un ora", "un ora circa", "una ora", "un oretta circa", "un ora buona")
        qty(Un.DAY, 15, "una quindicina di giorni", "quindicina di giorni")
        qty(Un.MIN, 1, "un minuto", "un minutino", "un attimo", "un secondo")
        add(T.OCLOCK, "in punto", "precise", "esatte", "spaccate", "precise precise", "giuste")
        add(T.OCLOCKPRE, "ore", "alle ore", "per le ore", "verso le ore", "entro le ore", "dalle ore", "le ore")
        add(T.SHARP, "in punto", "precise", "esatte", "spaccate", "precisi", "puntuale", "puntuali", "spaccato")
        add(T.AT, "alle", "alla", "all", "a", "ad", "per le", "per l", "entro le", "entro l", "per la", "entro la",
            "e le", "ai", "dopo le", "verso le")
        add(T.ARTCLOCK, "le", "l")
        add(T.AROUND, "verso", "verso le", "verso l", "intorno alle", "intorno all", "attorno alle", "attorno all",
            "sulle", "sull", "circa", "circa alle", "tipo alle", "tipo", "piu o meno", "piu o meno alle",
            "su per giu", "all incirca", "grosso modo", "verso la", "intorno a", "intorno al", "attorno a",
            "per le", "massimo", "al massimo", "non oltre le", "entro e non oltre le", "pressappoco",
            "indicativamente", "approssimativamente", "dalle parti delle")
        add(T.APPROX, "circa", "o giu di li", "piu o meno", "all incirca", "o giu di la", "o poco piu", "o cosi",
            "pressappoco", "su per giu")
        add(T.PAST, "e", "ed", "passate", "dopo")
        add(T.AND, "e", "ed", "e le", "e l", "e il")
        add(T.MINUS, "meno")
        add(T.TO, "alle", "all")
        add(T.MANCANO, "mancano", "manca", "meno")
        add(T.OR, "o", "oppure", "massimo", "al massimo")
        add(T.HOURW, "mezzogiorno", "mezzanotte", "mezzodi", "mezzo giorno", "mezza notte")
        pod(Pod.MORNING, "mattina", "mattino", "di mattina", "del mattino", "della mattina", "la mattina",
            "in mattinata", "mattinata", "di mattino", "al mattino", "alla mattina", "in mattina", "nella mattina",
            "nella mattinata", "la mattinata", "di prima mattina", "prima mattina", "primo mattino", "presto",
            "di buon ora", "di buonora", "all alba", "alba", "colazione", "a colazione", "ora di colazione",
            "tarda mattinata", "in tarda mattinata", "metà mattina", "meta mattina", "a meta mattina",
            "a metà mattinata", "mattiniero", "mattine", "la mattina presto", "mattina presto",
            "di mattina presto", "domattina presto", "ora di colazione", "dopo colazione")
        pod(Pod.AFTERNOON, "pomeriggio", "del pomeriggio", "di pomeriggio", "nel pomeriggio", "il pomeriggio",
            "al pomeriggio", "in pomeriggio", "nel primo pomeriggio", "primo pomeriggio", "tardo pomeriggio",
            "nel tardo pomeriggio", "dopo pranzo", "dopopranzo", "pomeriggi", "a metà pomeriggio",
            "meta pomeriggio", "a meta pomeriggio", "pome", "pomeriggo", "dopo mangiato", "ora di merenda", "merenda",
            "a merenda", "dopo la scuola", "dopo scuola", "all uscita da scuola", "uscita di scuola")
        pod(Pod.EVENING, "sera", "di sera", "della sera", "la sera", "in serata", "serata", "alla sera",
            "verso sera", "in sera", "nella serata", "la serata", "prima serata", "in prima serata", "cena",
            "a cena", "ora di cena", "all ora di cena", "per cena", "prima di cena", "tramonto", "al tramonto",
            "sere", "aperitivo", "all aperitivo", "ora dell aperitivo", "dopo il lavoro", "fine giornata",
            "a fine giornata", "in fine giornata", "dopo lavoro", "uscita dal lavoro", "all uscita dal lavoro",
            "di sera tardi", "sul tardi")
        pod(Pod.NIGHT, "notte", "di notte", "della notte", "nella notte", "la notte", "nottata", "in nottata",
            "stanotte tardi", "tarda serata", "in tarda serata", "a tarda sera", "tarda sera", "dopo cena",
            "dopocena", "prima di dormire", "prima di andare a letto", "prima di andare a dormire",
            "prima di coricarmi", "notti", "a notte fonda", "notte fonda", "ora di andare a letto", "a letto")
        pod(Pod.NOON, "mezzogiorno", "mezzodi", "pranzo", "a pranzo", "ora di pranzo", "all ora di pranzo",
            "per pranzo", "prima di pranzo", "pausa pranzo", "in pausa pranzo", "durante la pausa pranzo",
            "mezzo giorno", "verso pranzo", "a mezzogiorno", "a mezzodi")
        pod(Pod.MIDNIGHT, "mezzanotte", "mezza notte", "a mezzanotte")
        daypod(0, Pod.MORNING, "stamattina", "stamani", "stamane", "sta mattina", "questa mattina", "stamattina presto",
            "sta mattina", "stammattina", "questa mattinata", "sta mane")
        daypod(0, Pod.AFTERNOON, "oggi pomeriggio", "questo pomeriggio", "sto pomeriggio", "oggi pome",
            "nel pomeriggio di oggi", "oggi dopo pranzo")
        daypod(0, Pod.EVENING, "stasera", "sta sera", "questa sera", "stassera", "stasera tardi", "sta serata",
            "questa serata", "in serata oggi", "oggi in serata", "stasera dopo cena", "sera di oggi", "oggi sera",
            "stasira")
        daypod(0, Pod.NIGHT, "stanotte", "sta notte", "questa notte", "stanotte tardi", "questa nottata")
        daypod(1, Pod.MORNING, "domattina", "domani mattina", "domani mattino", "domattina presto",
            "domani di mattina", "doma mattina", "domani in mattinata", "domani mattina presto", "domatina")
        daypod(1, Pod.EVENING, "domani sera", "domanisera", "domani in serata", "domani di sera", "domani alla sera")
        daypod(1, Pod.AFTERNOON, "domani pomeriggio", "domani nel pomeriggio", "domani di pomeriggio", "domani pome")
        add(S(T.DAYREL, 0), "oggi", "oggigiorno", "entro oggi", "entro stasera", "in data odierna",
            "quest oggi", "oggi stesso")
        add(S(T.DAYREL, 1), "domani", "doman", "dimani", "domani stesso", "l indomani")
        add(S(T.DAYREL, 2), "dopodomani", "dopo domani", "domani l altro", "doman l altro", "dopo dopodomani",
            "dopodomani", "dopo domani", "post domani", "posdomani", "dopodomattina")
        add(S(T.DAYREL, -1), "ieri", "l altro ieri", "altroieri", "ieri sera", "ieri mattina", "ieri notte")
        wd(listOf("lunedi|lunedì|lunedi prossimo", "martedi", "mercoledi|mercoled", "giovedi", "venerdi",
            "sabato|sabati", "domenica|domeniche"))
        months(listOf("gennaio", "febbraio|febraio", "marzo", "aprile", "maggio", "giugno", "luglio", "agosto",
            "settembre", "ottobre", "novembre", "dicembre"))
        hol(1225, "natale", "giorno di natale", "il giorno di natale", "santo natale", "il natale")
        hol(1224, "vigilia di natale", "la vigilia di natale", "vigilia", "la vigilia", "notte di natale",
            "la notte di natale", "cenone di natale", "cena della vigilia")
        hol(1226, "santo stefano", "giorno di santo stefano", "s stefano")
        hol(1231, "san silvestro", "l ultimo dell anno", "ultimo dell anno", "ultimo giorno dell anno", "capodanno sera",
            "cenone di capodanno", "notte di capodanno", "la notte di capodanno", "sera di capodanno",
            "la sera di capodanno", "veglione di capodanno", "fine anno", "vigilia di capodanno", "la vigilia di capodanno")
        hol(101, "capodanno", "primo dell anno", "il primo dell anno", "anno nuovo", "giorno di capodanno",
            "primo gennaio", "il primo gennaio")
        hol(106, "epifania", "befana", "la befana", "il giorno della befana", "giorno dell epifania")
        hol(214, "san valentino", "festa degli innamorati")
        hol(1031, "halloween", "notte di halloween")
        hol(1101, "ognissanti", "tutti i santi", "festa di ognissanti", "il giorno di ognissanti")
        hol(1102, "i morti", "giorno dei morti", "il giorno dei morti", "commemorazione dei defunti", "festa dei morti")
        hol(425, "festa della liberazione", "la liberazione", "liberazione")
        hol(501, "festa dei lavoratori", "festa del lavoro", "primo maggio")
        hol(602, "festa della repubblica")
        hol(815, "ferragosto", "giorno di ferragosto")
        hol(1208, "immacolata", "l immacolata", "festa dell immacolata")
        hol(319, "festa del papa", "san giuseppe", "festa del papà", "festa dei papa")
        hol(308, "festa della donna", "giornata della donna")
        hol(Hol.EASTER, "pasqua", "domenica di pasqua", "giorno di pasqua", "la pasqua")
        hol(Hol.EASTER_MONDAY, "pasquetta", "lunedi dell angelo", "lunedi di pasqua", "lunedi dell'angelo")
        hol(Hol.GOOD_FRIDAY, "venerdi santo")
        hol(Hol.HOLY_THURSDAY, "giovedi santo")
        hol(Hol.PALM_SUNDAY, "domenica delle palme", "le palme")
        hol(Hol.PENTECOST, "pentecoste")
        hol(Hol.ASCENSION, "ascensione")
        hol(Hol.MARDI_GRAS, "martedi grasso", "carnevale")
        hol(Hol.ASH_WEDNESDAY, "mercoledi delle ceneri", "le ceneri")
        hol(Hol.MOTHERS_DAY, "festa della mamma")
        add(T.WEEKEND, "weekend", "week end", "fine settimana", "finesettimana", "il weekend", "il fine settimana",
            "nel weekend", "nel fine settimana", "fine di settimana", "wikend", "uikend", "week-end", "weekend prossimo")
        add(T.NEXT, "prossimo", "prossima", "che viene", "entrante", "seguente", "venturo", "ventura", "successivo",
            "successiva", "il prossimo", "la prossima", "questo prossimo", "quest altro")
        add(T.THIS, "questo", "questa", "quest")
        add(T.LAST, "scorso", "scorsa", "passato", "passata")
        add(T.AFTERNEXT, "dopo il prossimo", "dopo la prossima", "dopo ancora")
        unit(Un.MIN, "minuto", "minuti", "min", "minutino", "minutini", "minuto circa")
        unit(Un.HOUR, "ora", "ore", "oretta", "orette", "h")
        unit(Un.DAY, "giorno", "giorni", "giornata", "giornate", "gg", "giorno circa")
        unit(Un.WEEK, "settimana", "settimane", "settimanella", "sett")
        unit(Un.MONTH, "mese", "mesi")
        unit(Un.YEAR, "anno", "anni")
        unit(Un.SEC, "secondi", "secondo")
        add(T.IN_PRE, "tra", "fra", "entro", "nel giro di", "da qui a", "nell arco di", "in", "fra circa", "tra circa",
            "di qui a", "nel giro di circa", "tra altri", "fra altri",
            "tra altre", "fra altre", "tra non piu di", "entro i prossimi", "entro le prossime", "nei prossimi",
            "nelle prossime", "tra tipo", "fra tipo", "tra massimo", "fra massimo", "tra all incirca", "dentro",
            "ancora")
        add(T.IN_POST, "da adesso", "da ora", "a partire da adesso", "da questo momento", "da ora in poi",
            "dopo", "da adesso in poi", "piu tardi", "a partire da ora", "da qui", "da oggi", "a partire da oggi")
        add(T.AFTER, "dopo", "dopo il", "dopo la", "dopo l", "dopo di", "a partire da")
        add(T.BEFORE, "prima", "prima di", "prima del", "prima della", "prima delle", "prima dell", "prima che",
            "avanti", "in anticipo", "in anticipo su", "d anticipo", "di anticipo", "prima dello")
        add(T.FROM, "da", "dal", "dalla", "dalle", "dall", "a partire da", "a partire dalle", "a partire dal",
            "a partire dalla", "a partire dall", "dai", "dallo", "a cominciare da", "a cominciare dalle",
            "iniziando alle", "partendo dalle", "inizio alle", "comincia alle", "inizia alle")
        add(T.UNTIL, "fino a", "fino alle", "fino al", "fino alla", "fino all", "finche", "fino", "sino a",
            "sino alle", "fin a", "fino ad", "fin quando", "fino ai", "fino allo", "fin alle", "fin verso",
            "fino a verso", "fino verso", "e fino a", "fino a quando", "finisce alle", "termina alle", "fino in",
            "fino a dopo")
        add(T.TORANGE, "a", "al", "alla", "alle", "all", "ad", "fino a", "fino alle", "fino al", "fino alla",
            "-")
        add(T.AFTER, "dopo le", "dopo l")
        add(T.BETWEEN, "tra le", "fra le", "tra l", "fra l", "tra il", "fra il", "tra la", "fra la", "tra",
            "fra", "tra i", "fra i")
        add(T.FOR, "per", "per circa", "della durata di", "durata", "che dura", "dura",
            "per tipo", "per almeno", "per altri", "per altre", "per ben", "per piu di", "per un totale di",
            "per non piu di")
        add(T.LONG, "di durata", "buone", "buoni")
        add(T.SAMETIME, "a quest ora", "alla stessa ora", "stessa ora", "a questa ora", "sempre a quest ora",
            "quest ora", "alla stessa ora di oggi", "a quest ora qui", "alla stess ora", "a quest ore", "stesso orario",
            "allo stesso orario", "alla stessa ora di adesso", "a questora", "sempre alla stessa ora",
            "stessa ora di oggi", "come oggi", "all ora di adesso", "a quest ora di oggi", "di quest ora",
            "sempre a quest ora qui")
        add(T.NOW, "adesso", "subito", "in questo momento", "immediatamente", "ora", "ora come ora")
        add(T.COUPLE, "un paio di", "un paio d", "paio di", "un paio", "un paio di ore", "due o tre")
        add(T.FEW, "qualche", "alcuni", "alcune", "pochi", "poche", "un po di", "diversi", "diverse", "un paio")
        add(T.REMIND, "ricordami", "ricordamelo", "ricordarmi", "ricorda", "ricordare", "promemoria", "avvisami",
            "avvisa", "sveglia", "svegliami", "ricordati", "ricordatemi", "ricordamelo", "mi ricordi",
            "fammi ricordare", "segnati", "segna", "metti un promemoria", "imposta", "avvertimi", "notifica",
            "notificami", "dimmi", "ricorda di", "ricordarsi", "allarme", "metti la sveglia", "non dimenticare",
            "non scordare", "non scordarti", "non dimenticarti", "devo ricordarmi", "ricordamelo tu", "fammi sapere",
            "richiamami", "chiamami")
        add(T.THE, "il", "lo", "la", "l", "i", "gli", "le")
        add(T.ON, "il", "di", "per il", "per", "entro il", "nel", "nella", "per la", "di questo", "questo", "a",
            "per lo", "lo", "verso il", "intorno al", "sul", "a partire dal", "giorno")
        add(T.OF, "di", "del", "della", "dello", "d", "dei", "delle", "dell", "in")
        add(T.LATER, "piu tardi", "dopo", "fra poco", "tra poco", "tra un po", "fra un po", "a breve", "presto",
            "prima o poi", "uno di questi giorni", "un giorno", "in futuro", "prossimamente", "quanto prima",
            "appena posso", "appena possibile", "tra un attimo", "fra un attimo", "tra qualche momento",
            "in un secondo momento", "un altra volta", "piu avanti", "a dopo", "in seguito", "poi", "dopodiche",
            "tra pochissimo", "fra pochissimo", "un giorno di questi", "quando posso", "quando ho tempo")
        add(T.ENDOF, "fine", "la fine", "alla fine", "a fine", "entro fine", "entro la fine", "per fine",
            "verso fine", "verso la fine", "fine del", "fine della")
        add(T.MONTHREL, "il mese prossimo", "mese prossimo", "il prossimo mese", "prossimo mese")
        add(T.DAYW, "giorno", "il giorno", "giornata", "la giornata")
        add(T.LATE, "tardo", "tarda", "tardi", "sul tardi", "verso la fine")
        add(T.EARLY, "presto", "primo", "prima", "di buon ora")
        add(T.EVE, "vigilia", "la vigilia", "la vigilia di", "vigilia di", "la sera prima di", "la sera prima")
        add(S(T.WEEKLATER, 7), "a otto", "ad otto")
        add(S(T.WEEKLATER, 14), "a quindici")
        add(T.VOID, "fa", "ogni", "tutti i", "tutte le", "settimana scorsa", "questa settimana", "sta settimana",
            "settimana prossima scorsa", "l anno scorso", "ultimamente", "ieri")
        // the other evening, a few days ago: something that happened
        daypod(-1, Pod.EVENING, "l altra sera")
        daypod(-1, Pod.MORNING, "l altra mattina")
        daypod(-1, Pod.NIGHT, "l altra notte")
        add(S(T.DAYREL, -1), "l altro giorno", "qualche giorno fa", "giorni fa", "tempo fa")
        // amounts: a number before these is not a time ("300 euro", "for 4 people")
        add(T.MEASURE, "euro", "dollari", "sterline", "%", "per cento", "percento", "chili", "chilo", "kg", "grammi", "etti", "etto", "litri", "litro", "metri", "metro", "km", "chilometri", "centimetri", "cm", "persone", "anni", "gradi", "volte", "pezzi", "piano", "pagine", "pagina", "posti", "punti", "giri", "voti")
        add(T.CORRECT, "no", "no no no", "no aspetta", "aspetta", "anzi", "cioe", "scusa", "volevo dire", "o meglio", "no no", "no scusa", "pardon", "correggo", "anzi no", "no anzi", "aspetta no", "facciamo", "diciamo", "no facciamo", "meglio", "anzi facciamo", "no volevo dire", "ho sbagliato", "mi correggo", "no cioe")
        add(T.CLAUSE, "che", "perche", "dato che", "visto che", "siccome", "dove", "quando")
        add(T.AM, "am", "a m")
        add(T.PM, "pm", "p m")
        unit(Un.HOUR, "dore", "dora")
        add(T.LATER, "una di queste sere", "una di queste mattine", "una di queste notti", "uno di questi pomeriggi", "una sera di queste", "un giorno di questi", "prima o dopo")
        add(T.ADJ, "buona", "buon", "scarsa", "abbondante", "piccola", "piccolo", "breve", "intera", "intero", "altra", "altro")
        add(T.NOWIS, "sono le", "e l una", "è l una", "adesso sono le", "ora sono le", "che sono le", "gia le", "sono gia le")
        add(T.ABOUTNUM, "circa", "verso", "intorno", "tipo", "piu o meno", "su per giu", "all incirca", "grosso modo",
            "intorno a", "attorno a", "massimo", "al massimo", "pressappoco", "indicativamente", "approssimativamente")
    }
}
