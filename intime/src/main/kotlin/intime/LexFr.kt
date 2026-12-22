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

object LexFr {
    val units = listOf(
        "zero", "un", "deux", "trois", "quatre", "cinq", "six", "sept", "huit", "neuf", "dix",
        "onze", "douze", "treize", "quatorze", "quinze", "seize", "dix sept", "dix huit", "dix neuf",
    )

    fun build(lx: Lex) = with(lx) {
        val n = HashMap<String, Int>()
        units.forEachIndexed { i, w -> n[w] = i }
        n["une"] = 1; n["dixsept"] = 17; n["dixhuit"] = 18; n["dixneuf"] = 19
        val tens = mapOf("vingt" to 20, "trente" to 30, "quarante" to 40, "cinquante" to 50, "soixante" to 60)
        for ((w, v) in tens) {
            n[w] = v
            n["$w et un"] = v + 1; n["$w et une"] = v + 1; n["$w un"] = v + 1
            for (u in 2..9) n["$w ${units[u]}"] = v + u
        }
        for (u in 0..19) n["soixante " + units[u]] = 60 + u
        n["soixante et onze"] = 71
        n["quatre vingt"] = 80; n["quatre vingts"] = 80
        for (u in 1..19) n["quatre vingt " + units[u]] = 80 + u
        for ((w, v) in mapOf("septante" to 70, "huitante" to 80, "octante" to 80, "nonante" to 90)) {
            n[w] = v; n["$w et un"] = v + 1; for (u in 2..9) n["$w ${units[u]}"] = v + u
        }
        n["cent"] = 100; n["cent vingt"] = 120
        nums(n)
        ords(mapOf("premier" to 1, "premiere" to 1, "1er" to 1, "1re" to 1, "deuxieme" to 2, "second" to 2,
            "troisieme" to 3, "quatrieme" to 4, "cinquieme" to 5))
        add(T.ART, "un", "une")
        add(T.ZERO, "zero")

        add(T.HALF, "demie", "demi", "et demie", "et demi")
        add(T.QUARTER, "quart", "le quart", "un quart", "et quart", "et le quart", "et un quart")
        add(T.THREEQ, "trois quarts", "trois quart")
        qty(Un.MIN, 30, "demi heure", "demie heure", "une demi heure", "une demie heure", "demi heures")
        qty(Un.MIN, 15, "quart d heure", "un quart d heure", "quart dheure", "quart d heures")
        qty(Un.MIN, 45, "trois quarts d heure", "trois quart d heure", "trois quarts dheure")
        qty(Un.WEEK, 1, "huit jours", "8 jours", "une huitaine", "huitaine", "une huitaine de jours")
        qty(Un.WEEK, 2, "quinze jours", "15 jours", "une quinzaine", "quinzaine", "une quinzaine de jours")
        add(S(T.NUM, 10), "une dizaine", "dizaine")
        add(S(T.NUM, 20), "une vingtaine", "vingtaine")
        add(S(T.NUM, 30), "une trentaine", "trentaine")
        add(T.OCLOCK, "heure", "heures", "h", "heure pile", "heures pile", "heure precise", "heures precises",
            "heures pile poil", "heur", "heures justes")
        add(T.SHARP, "pile", "precises", "precise", "tapantes", "tapante", "petantes", "pile poil", "juste",
            "justes", "exactement", "pile a l heure")
        add(T.AT, "a", "vers", "pour", "des", "aux alentours de", "autour de", "sur le coup de", "sur les coups de",
            "aux environs de", "pour les", "a partir de", "au plus tard a", "avant", "a peu pres a", "environ a")
        add(T.AROUND, "vers", "environ", "aux alentours de", "autour de", "a peu pres", "approximativement",
            "sur le coup de", "sur les coups de", "aux environs de", "dans les", "genre", "a peu pres vers",
            "plus ou moins", "grosso modo", "vers les")
        add(T.APPROX, "environ", "a peu pres", "plus ou moins", "ou par la", "ou a peu pres")
        add(T.PAST, "et")
        add(T.AND, "et")
        add(T.MINUS, "moins", "moins le")
        add(T.OR, "ou", "a")
        add(T.HOURW, "midi", "minuit")
        pod(Pod.MORNING, "matin", "du matin", "le matin", "dans la matinee", "matinee", "en matinee", "au matin",
            "de bon matin", "tot le matin", "en debut de matinee", "en fin de matinee", "au petit matin",
            "petit dejeuner", "au petit dejeuner", "le matin tot", "tot", "a l aube", "aube", "en matinee",
            "matins", "de la matinee", "dans la matine")
        pod(Pod.AFTERNOON, "apres midi", "l apres midi", "de l apres midi", "dans l apres midi", "aprem", "l aprem",
            "cet aprem", "en debut d apres midi", "en fin d apres midi", "en milieu d apres midi", "apres le dejeuner",
            "apres manger", "au gouter", "a l heure du gouter", "gouter", "apresmidi", "apres midis", "a la sortie de l ecole")
        pod(Pod.EVENING, "soir", "du soir", "le soir", "dans la soiree", "soiree", "en soiree", "au soir",
            "en debut de soiree", "diner", "au diner", "a l heure du diner", "pour le diner", "avant le diner",
            "a l apero", "apero", "a l heure de l apero", "en fin de journee", "fin de journee", "apres le travail",
            "apres le boulot", "coucher du soleil", "au coucher du soleil", "soirs", "de la soiree")
        pod(Pod.NIGHT, "nuit", "la nuit", "de la nuit", "dans la nuit", "en fin de soiree", "tard le soir",
            "apres le diner", "avant de dormir", "avant de me coucher", "avant d aller au lit", "avant d aller dormir",
            "au coucher", "nuits", "en pleine nuit", "tard dans la soiree", "tard ce soir")
        pod(Pod.NOON, "midi", "a midi", "dejeuner", "au dejeuner", "a l heure du dejeuner", "pour le dejeuner",
            "a l heure du midi", "pause dejeuner", "pendant la pause dejeuner", "vers midi", "le midi", "ce midi")
        pod(Pod.MIDNIGHT, "minuit", "a minuit")
        daypod(0, Pod.MORNING, "ce matin", "ce matin tot", "cette matinee", "ce matin la")
        daypod(0, Pod.AFTERNOON, "cet apres midi", "cette apres midi", "cet aprem", "cette aprem", "cet apresmidi")
        daypod(0, Pod.EVENING, "ce soir", "cette soiree", "ce soir la", "se soir", "ce soir tard")
        daypod(0, Pod.NIGHT, "cette nuit", "tard ce soir", "ce soir tard")
        daypod(0, Pod.NOON, "ce midi", "a midi aujourd hui")
        add(S(T.DAYREL, 0), "aujourd hui", "aujourdhui", "aujourd hui meme", "au jour d aujourd hui", "aujourd'hui")
        add(S(T.DAYREL, 1), "demain", "demin", "le lendemain", "demain meme")
        add(S(T.DAYREL, 2), "apres demain", "apres-demain", "apresdemain", "le surlendemain")
        add(S(T.DAYREL, -1), "hier", "avant hier", "hier soir")
        wd(listOf("lundi|lundis", "mardi|mardis", "mercredi|mercredis", "jeudi|jeudis", "vendredi|vendredis",
            "samedi|samedis", "dimanche|dimanches"))
        months(listOf("janvier", "fevrier", "mars", "avril", "mai", "juin", "juillet", "aout|aou", "septembre",
            "octobre", "novembre", "decembre"))
        hol(1225, "noel", "jour de noel", "le jour de noel", "a noel", "pour noel", "la noel", "noel matin")
        hol(1224, "veille de noel", "la veille de noel", "reveillon de noel", "le reveillon de noel", "nuit de noel",
            "le soir de noel", "soir de noel")
        hol(1226, "lendemain de noel", "le lendemain de noel", "saint etienne")
        hol(1231, "saint sylvestre", "la saint sylvestre", "reveillon du nouvel an", "le reveillon du nouvel an",
            "veille du nouvel an", "la veille du nouvel an", "dernier jour de l annee",
            "le 31", "nuit du nouvel an", "soir du nouvel an")
        hol(101, "nouvel an", "jour de l an", "le jour de l an", "premier de l an", "le premier de l an",
            "le nouvel an", "premier janvier", "le premier janvier")
        hol(106, "epiphanie", "fete des rois", "les rois", "jour des rois")
        hol(214, "saint valentin", "la saint valentin")
        hol(1031, "halloween")
        hol(1101, "toussaint", "la toussaint")
        hol(1102, "jour des morts", "fete des morts")
        hol(714, "fete nationale", "quatorze juillet", "le quatorze juillet", "le 14 juillet")
        hol(501, "fete du travail", "premier mai", "le premier mai")
        hol(508, "huit mai", "victoire 1945")
        hol(1111, "armistice", "onze novembre", "le onze novembre")
        hol(815, "assomption", "l assomption", "quinze aout", "le quinze aout")
        hol(621, "fete de la musique")
        hol(Hol.EASTER, "paques", "dimanche de paques", "jour de paques", "a paques")
        hol(Hol.EASTER_MONDAY, "lundi de paques")
        hol(Hol.GOOD_FRIDAY, "vendredi saint")
        hol(Hol.HOLY_THURSDAY, "jeudi saint")
        hol(Hol.PALM_SUNDAY, "dimanche des rameaux", "les rameaux", "rameaux")
        hol(Hol.PENTECOST, "pentecote", "la pentecote", "dimanche de pentecote")
        hol(Hol.WHIT_MONDAY, "lundi de pentecote")
        hol(Hol.ASCENSION, "ascension", "l ascension", "jeudi de l ascension")
        hol(Hol.MARDI_GRAS, "mardi gras", "carnaval")
        hol(Hol.ASH_WEDNESDAY, "mercredi des cendres")
        hol(Hol.MOTHERS_DAY_FR, "fete des meres")
        add(T.WEEKEND, "weekend", "week end", "le weekend", "le week end", "ce weekend", "ce week end", "fin de semaine",
            "la fin de semaine", "wikend")
        add(T.NEXT, "prochain", "prochaine", "qui vient", "suivant", "suivante", "a venir", "le prochain", "la prochaine")
        add(T.THIS, "ce", "cette", "cet")
        add(T.LAST, "dernier", "derniere", "passe", "passee")
        add(T.AFTERNEXT, "d apres", "apres", "suivante", "suivant")
        unit(Un.MIN, "minute", "minutes", "min", "mn", "minutes environ")
        unit(Un.HOUR, "heure", "heures", "h", "heur")
        unit(Un.DAY, "jour", "jours", "journee", "journees", "jours ouvres")
        unit(Un.WEEK, "semaine", "semaines", "sem")
        unit(Un.MONTH, "mois")
        unit(Un.YEAR, "an", "ans", "annee", "annees")
        unit(Un.SEC, "seconde", "secondes", "sec")
        add(T.IN_PRE, "dans", "d ici", "d ici a", "en", "dans environ", "dans a peu pres", "d ici environ",
            "dans les", "d ici les", "dans un peu moins de", "dans un peu plus de", "dans pas plus de",
            "dans genre", "dans tout juste", "dans juste", "dans pile", "dans exactement", "dans moins de", "sous")
        add(T.IN_POST, "a partir de maintenant", "plus tard", "a compter de maintenant", "a partir d aujourd hui",
            "apres", "a partir de now", "d ici")
        add(T.AFTER, "apres", "apres le", "apres la", "apres l", "suivant", "apres les")
        add(T.BEFORE, "avant", "avant le", "avant la", "avant l", "avant les", "plus tot", "d avance", "en avance")
        add(T.FROM, "de", "du", "des", "a partir de", "a partir du", "a partir des", "depuis", "des le", "a compter de",
            "a compter du", "de la", "a partir d")
        add(T.UNTIL, "jusqu a", "jusqu au", "jusque", "jusqu", "jusqu aux", "jusqu a la", "jusqu a l", "au plus tard",
            "jusqu a ce que", "jusqu en", "jusqu vers", "jusqu a vers", "au plus tard a", "jusque vers", "jusqu apres")
        add(T.TORANGE, "a", "au", "aux", "jusqu a", "jusqu au", "-", "a la")
        add(T.BETWEEN, "entre")
        add(T.FOR, "pendant", "pour", "durant", "pour une duree de", "pendant environ", "pendant a peu pres",
            "pendant pres de", "pour environ", "pendant genre", "pendant au moins", "qui dure", "dure", "de",
            "pendant les", "pour les", "sur")
        add(T.LONG, "de long", "durant")
        add(T.SAMETIME, "a la meme heure", "meme heure", "a cette heure ci", "a cette heure la", "a cette heure",
            "a la meme heure qu aujourd hui", "a la meme heure que maintenant", "cette heure ci", "a pareille heure",
            "a l heure qu il est", "comme maintenant", "meme heure qu aujourd hui", "a la meme heure qu aujourd hui")
        add(T.NOW, "maintenant", "tout de suite", "immediatement", "des maintenant", "de suite", "illico")
        add(T.COUPLE, "deux trois", "une paire de", "un couple de", "deux ou trois")
        add(T.FEW, "quelques", "plusieurs", "quelque", "un peu de")
        add(T.REMIND, "rappelle", "rappelle moi", "rappel", "rappeler", "fais moi penser", "fais moi penser a",
            "n oublie pas", "previens", "previens moi", "reveille", "reveille moi", "rappelez moi", "rappelez",
            "pense a", "faut que je", "il faut que je", "note", "note moi", "mets un rappel", "programme",
            "alerte moi", "avertis moi", "dis moi", "rapelle moi", "rapel", "rapelle")
        add(T.THE, "le", "la", "les", "l")
        add(T.ON, "le", "pour le", "d ici le", "au", "en", "ce", "pour", "a", "des le", "dans la journee de")
        add(T.OF, "de", "du", "des", "d", "en", "de la")
        add(T.LATER, "plus tard", "bientot", "tout a l heure", "tantot", "un de ces jours", "un jour",
            "un de ces quatre", "prochainement", "sous peu", "dans un moment", "dans un instant", "des que possible",
            "quand j aurai le temps", "dans pas longtemps", "tout a l heure", "a l occasion", "apres", "ensuite",
            "dans peu de temps", "d ici peu", "en fin de compte", "un autre jour", "plus tard dans la journee")
        add(T.ENDOF, "fin", "la fin", "a la fin", "en fin", "fin de", "a la fin de", "d ici la fin", "d ici fin",
            "pour la fin", "vers la fin", "fin du")
        add(T.MONTHREL, "le mois prochain", "mois prochain", "le mois suivant")
        add(T.DAYW, "jour", "le jour", "la journee", "journee")
        add(T.LATE, "tard", "en fin", "fin")
        add(T.EARLY, "tot", "en debut", "debut", "de bonne heure")
        add(T.EVE, "veille", "la veille", "la veille de", "la veille du", "le soir avant")
        add(S(T.WEEKLATER, 7), "en huit")
        add(S(T.WEEKLATER, 14), "en quinze")
        add(T.VOID, "il y a", "chaque", "tous les", "toutes les", "cette semaine", "la semaine derniere")
        // the other evening, a few days ago: something that happened
        add(S(T.DAYREL, -1), "l autre jour", "l autre soir", "l autre matin", "il y a quelques jours", "recemment")
        // amounts: a number before these is not a time ("300 euro", "for 4 people")
        add(T.MEASURE, "euros", "euro", "dollars", "%", "pour cent", "pourcent", "kilos", "kilo", "kg", "grammes", "litres", "litre", "metres", "km", "personnes", "ans", "degres", "fois", "pieces", "etage", "pages", "points", "rue", "avenue")
        add(T.CORRECT, "non", "non non", "non attends", "attends", "pardon", "je veux dire", "plutot", "ou plutot", "non non", "euh non", "non pardon", "disons", "non plutot", "attends non", "je me trompe", "correction", "enfin non")
        add(T.CLAUSE, "que", "qu", "parce que", "car", "puisque", "ou", "quand")
        add(T.AM, "am", "a m")
        add(T.PM, "pm", "p m")
        add(T.LATER, "un de ces soirs", "un de ces matins", "un soir", "un de ces quatre matins")
        add(T.ADJ, "petite", "petit", "bonne", "bon", "grosse", "gros", "courte", "court", "autre", "bonnes", "petites")
        hol(Hol.REVEILLON, "reveillon", "le reveillon", "soir du reveillon", "le soir du reveillon", "nuit du reveillon")
        add(T.NOWIS, "il est", "il est deja", "il est maintenant")
        add(T.UNTIL, "jusqua", "jusqu a", "jusquau", "jusque a", "jusqu’a")
        add(T.ABOUTNUM, "environ", "a peu pres", "vers", "approximativement", "genre", "plus ou moins", "grosso modo", "autour de")
    }
}
