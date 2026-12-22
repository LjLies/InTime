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

object LexEs {
    val units = listOf(
        "cero", "uno", "dos", "tres", "cuatro", "cinco", "seis", "siete", "ocho", "nueve", "diez",
        "once", "doce", "trece", "catorce", "quince", "dieciseis", "diecisiete", "dieciocho", "diecinueve",
    )
    val twenties = listOf(
        "veinte", "veintiuno", "veintidos", "veintitres", "veinticuatro", "veinticinco", "veintiseis",
        "veintisiete", "veintiocho", "veintinueve",
    )

    fun build(lx: Lex) = with(lx) {
        val n = HashMap<String, Int>()
        units.forEachIndexed { i, w -> n[w] = i }
        twenties.forEachIndexed { i, w -> n[w] = 20 + i }
        n["una"] = 1; n["un"] = 1; n["veintiun"] = 21; n["veintiuna"] = 21
        for (u in 6..9) n["diez y ${units[u]}"] = 10 + u
        for (u in 1..9) n["veinte y ${units[u]}"] = 20 + u
        val tens = mapOf("treinta" to 30, "cuarenta" to 40, "cincuenta" to 50, "sesenta" to 60, "setenta" to 70,
            "ochenta" to 80, "noventa" to 90)
        for ((w, v) in tens) {
            n[w] = v
            for (u in 1..9) { n["$w y ${units[u]}"] = v + u }
            n["$w y una"] = v + 1; n["$w y un"] = v + 1
        }
        n["cien"] = 100; n["ciento veinte"] = 120
        nums(n)
        ords(mapOf("primero" to 1, "primer" to 1, "primera" to 1, "segundo" to 2, "tercero" to 3, "tercer" to 3))
        add(T.ART, "un", "una", "uno")
        add(T.ZERO, "cero")

        add(T.HALF, "media", "medio", "y media", "y medio")
        add(T.QUARTER, "cuarto", "un cuarto", "y cuarto")
        add(T.THREEQ, "tres cuartos", "tres cuarto")
        qty(Un.MIN, 30, "media hora", "media horita", "mediahora", "una media hora")
        qty(Un.MIN, 15, "cuarto de hora", "un cuarto de hora", "cuarto de horita")
        qty(Un.MIN, 45, "tres cuartos de hora", "tres cuarto de hora")
        qty(Un.WEEK, 2, "una quincena", "quincena")
        qty(Un.HOUR, 1, "horita", "una horita")
        add(S(T.NUM, 10), "una decena", "decena")
        add(S(T.NUM, 20), "una veintena", "veintena")
        add(S(T.NUM, 30), "una treintena")
        add(T.OCLOCK, "en punto", "horas", "hrs", "hs", "h", "horas en punto", "hora")
        add(T.SHARP, "en punto", "exactas", "exactamente", "justas", "puntual", "puntuales", "clavadas")
        add(T.AT, "a las", "a la", "para las", "para la", "sobre las", "sobre la", "hacia las", "hacia la", "a eso de las",
            "a eso de la", "alrededor de las", "alrededor de la", "como a las", "como a la", "cerca de las",
            "cerca de la", "tipo", "tipo a las", "antes de las", "despues de las", "a partir de las", "de las",
            "las", "la", "por ahi de las", "por ahi de la", "a eso de")
        add(T.ARTCLOCK, "las", "la")
        add(T.AROUND, "sobre", "hacia", "a eso de", "alrededor de", "como a", "cerca de", "aproximadamente",
            "mas o menos", "tipo", "por ahi de", "como", "por eso de", "sobre las", "hacia las")
        add(T.APPROX, "aproximadamente", "mas o menos", "o asi", "mas o menos", "por ahi")
        add(T.PAST, "y")
        add(T.AND, "y", "e", "y las", "y la", "y el")
        add(T.MINUS, "menos")
        add(T.TO, "para", "para las", "para la", "antes de las", "antes de la")
        add(T.OR, "o", "u", "a")
        add(T.HOURW, "mediodia", "medianoche", "medio dia", "media noche")
        pod(Pod.MORNING, "la manana", "por la manana", "de la manana", "en la manana", "a la manana", "mananas",
            "las mananas", "temprano", "de madrugada", "la madrugada", "por la madrugada", "en la madrugada",
            "de la madrugada", "madrugada", "desayuno", "al desayuno", "a la hora del desayuno", "a primera hora",
            "a primera hora de la manana", "primera hora", "a media manana", "media manana", "mananita",
            "por la mananita", "de mananita", "al amanecer", "amanecer", "en la mananita", "manana temprano")
        pod(Pod.AFTERNOON, "la tarde", "por la tarde", "de la tarde", "en la tarde", "a la tarde", "tardes",
            "las tardes", "tarde", "media tarde", "a media tarde", "despues de comer", "despues del almuerzo",
            "a la hora de la merienda", "merienda", "la tardecita", "por la tardecita", "tardecita",
            "despues de la comida", "a ultima hora de la tarde", "ultima hora de la tarde", "en la tardecita",
            "a la salida del colegio")
        pod(Pod.EVENING, "la noche", "por la noche", "de la noche", "en la noche", "a la noche", "noche",
            "cena", "la cena", "a la hora de la cena", "para la cena", "antes de cenar", "al atardecer",
            "atardecer", "anochecer", "al anochecer", "despues del trabajo", "a ultima hora", "nochecita",
            "por la nochecita", "a la salida del trabajo", "al salir del trabajo")
        pod(Pod.NIGHT, "noches", "las noches", "despues de cenar", "despues de la cena", "antes de dormir",
            "antes de acostarme", "antes de irme a dormir", "antes de ir a la cama", "a altas horas",
            "tarde en la noche", "muy de noche", "de noche", "ya de noche")
        pod(Pod.NOON, "mediodia", "al mediodia", "a mediodia", "medio dia", "la comida", "a la hora de comer",
            "hora de comer", "a la hora de la comida", "almuerzo", "al almuerzo", "a la hora del almuerzo",
            "hora del almuerzo", "para comer", "antes de comer", "a la hora de almorzar", "del mediodia", "el mediodia")
        pod(Pod.MIDNIGHT, "medianoche", "a medianoche", "media noche", "a la medianoche", "la medianoche")
        daypod(0, Pod.MORNING, "esta manana", "esta mananita", "hoy por la manana", "hoy en la manana",
            "hoy a la manana", "hoy temprano")
        daypod(0, Pod.AFTERNOON, "esta tarde", "hoy por la tarde", "hoy en la tarde", "hoy a la tarde",
            "esta tardecita", "hoy tarde")
        daypod(0, Pod.EVENING, "esta noche", "hoy por la noche", "hoy en la noche", "hoy a la noche", "esta nochecita",
            "hoy noche", "esta noche temprano")
        daypod(0, Pod.NIGHT, "esta noche tarde", "esta madrugada")
        daypod(0, Pod.NOON, "hoy al mediodia", "este mediodia")
        daypod(1, Pod.MORNING, "manana por la manana", "manana en la manana", "manana a la manana",
            "manana temprano", "manana de manana", "manana temprano por la manana", "manana por la mananita",
            "manana a primera hora", "manana en la mananita")
        daypod(1, Pod.AFTERNOON, "manana por la tarde", "manana en la tarde", "manana a la tarde", "manana tarde",
            "manana de tarde")
        daypod(1, Pod.EVENING, "manana por la noche", "manana en la noche", "manana a la noche", "manana noche",
            "manana de noche")
        daypod(1, Pod.NOON, "manana al mediodia", "manana a mediodia")
        add(S(T.DAYREL, 0), "hoy", "el dia de hoy", "hoy mismo", "en el dia de hoy")
        add(S(T.DAYREL, 1), "manana", "manana mismo", "el dia de manana", "mannana", "maniana")
        add(S(T.DAYREL, 2), "pasado manana", "pasadomanana", "pasado manana", "pasao manana")
        add(S(T.DAYREL, -1), "ayer", "anteayer", "antier", "antes de ayer", "anoche")
        wd(listOf("lunes", "martes", "miercoles", "jueves", "viernes", "sabado|sabados", "domingo|domingos"))
        months(listOf("enero", "febrero", "marzo", "abril", "mayo", "junio", "julio", "agosto", "septiembre|setiembre",
            "octubre", "noviembre", "diciembre"))
        hol(1225, "navidad", "dia de navidad", "el dia de navidad", "la navidad", "en navidad", "navidades")
        hol(1224, "nochebuena", "la nochebuena", "noche buena", "vispera de navidad", "la vispera de navidad")
        hol(1231, "nochevieja", "la nochevieja", "noche vieja", "fin de ano", "fin de anio", "ultimo dia del ano",
            "el ultimo dia del ano", "la noche de fin de ano", "san silvestre")
        hol(101, "ano nuevo", "dia de ano nuevo", "el dia de ano nuevo", "primero de ano", "el primero de ano",
            "anio nuevo")
        hol(106, "reyes", "dia de reyes", "el dia de reyes", "los reyes", "los reyes magos", "reyes magos", "epifania")
        hol(105, "noche de reyes", "la noche de reyes")
        hol(214, "san valentin", "dia de san valentin", "el dia de san valentin", "dia de los enamorados",
            "el dia de los enamorados")
        hol(1031, "halloween")
        hol(1101, "todos los santos", "dia de todos los santos", "el dia de todos los santos")
        hol(1102, "dia de muertos", "dia de los muertos", "el dia de muertos", "el dia de los muertos",
            "dia de los difuntos")
        hol(1012, "dia de la hispanidad", "el pilar", "dia del pilar", "fiesta nacional", "dia de la raza")
        hol(501, "dia del trabajo", "dia del trabajador", "el dia del trabajo", "primero de mayo", "el primero de mayo")
        hol(1208, "la inmaculada", "inmaculada", "dia de la inmaculada")
        hol(1206, "dia de la constitucion")
        hol(624, "san juan", "noche de san juan", "dia de san juan")
        hol(707, "san fermin", "sanfermines")
        hol(319, "dia del padre", "el dia del padre", "san jose")
        hol(916, "dia de la independencia")
        hol(Hol.EASTER, "pascua", "domingo de pascua", "domingo de resurreccion", "la pascua", "pascuas")
        hol(Hol.EASTER_MONDAY, "lunes de pascua")
        hol(Hol.GOOD_FRIDAY, "viernes santo")
        hol(Hol.HOLY_THURSDAY, "jueves santo")
        hol(Hol.PALM_SUNDAY, "domingo de ramos")
        hol(Hol.PENTECOST, "pentecostes")
        hol(Hol.ASCENSION, "ascension")
        hol(Hol.MARDI_GRAS, "martes de carnaval", "carnaval")
        hol(Hol.ASH_WEDNESDAY, "miercoles de ceniza")
        hol(Hol.MOTHERS_DAY_ES, "dia de la madre", "el dia de la madre")
        add(T.WEEKEND, "fin de semana", "el fin de semana", "finde", "el finde", "fin de semana que viene",
            "este fin de semana", "este finde", "weekend")
        add(T.NEXT, "proximo", "proxima", "que viene", "siguiente", "entrante", "el proximo", "la proxima",
            "que entra")
        add(T.THIS, "este", "esta", "este mismo", "esta misma")
        add(T.LAST, "pasado", "pasada", "ultimo", "ultima", "anterior")
        add(T.AFTERNEXT, "despues del proximo", "despues de la proxima", "siguiente al proximo")
        unit(Un.MIN, "minuto", "minutos", "min", "minutitos", "minutito", "mins")
        unit(Un.HOUR, "hora", "horas", "h", "horita", "horitas", "hrs")
        unit(Un.DAY, "dia", "dias", "jornada")
        unit(Un.WEEK, "semana", "semanas")
        unit(Un.MONTH, "mes", "meses")
        unit(Un.YEAR, "ano", "anos", "anio", "anios")
        unit(Un.SEC, "segundo", "segundos")
        add(T.IN_PRE, "en", "dentro de", "de aqui a", "en unos", "en unas", "dentro de unos", "dentro de unas",
            "en cosa de", "en un plazo de", "de aca a", "en aproximadamente", "dentro de aproximadamente",
            "en mas o menos", "en como", "en otros", "en otras", "en los proximos", "en las proximas",
            "dentro de los proximos", "dentro de las proximas", "pasados", "pasadas", "de aqui en", "en tipo")
        add(T.IN_POST, "a partir de ahora", "desde ahora", "despues", "mas tarde", "a partir de hoy",
            "desde este momento", "desde ya", "luego")
        add(T.AFTER, "despues de", "despues del", "despues de la", "luego de", "tras", "despues", "pasado el")
        add(T.BEFORE, "antes de", "antes del", "antes de la", "antes de las", "antes", "previo a", "de antelacion",
            "de anticipacion", "antes que")
        add(T.FROM, "de", "desde", "del", "a partir de", "a partir del", "a partir de las", "desde las", "de las",
            "desde el", "a partir de la", "desde la", "empezando a las", "comenzando a las")
        add(T.UNTIL, "hasta", "hasta las", "hasta el", "hasta la", "hasta que", "como maximo", "a mas tardar",
            "hasta eso de", "hasta mas o menos", "hasta cerca de", "hasta pasado", "hasta despues de")
        add(T.TORANGE, "a", "al", "a las", "a la", "hasta", "hasta las", "hasta la", "hasta el", "-")
        add(T.BETWEEN, "entre", "entre las", "entre la", "entre el")
        add(T.FOR, "durante", "por", "por unos", "por unas", "durante unos", "durante unas", "por espacio de",
            "por cosa de", "que dura", "dura", "de", "durante aproximadamente", "por aproximadamente", "unos",
            "durante los proximos", "durante las proximas", "por otros", "por otras")
        add(T.LONG, "de duracion", "seguidas", "seguidos", "enteras", "enteros")
        add(T.SAMETIME, "a esta hora", "a la misma hora", "misma hora", "a estas horas", "a esta misma hora",
            "esta misma hora", "a la misma hora de hoy", "a la misma hora que hoy", "a la hora de ahora",
            "como hoy", "a la misma hora que ahora", "por estas horas", "a esta hora mas o menos")
        add(T.NOW, "ahora", "ahora mismo", "ya", "enseguida", "de inmediato", "inmediatamente", "ahorita")
        add(T.COUPLE, "un par de", "par de", "un par", "dos o tres")
        add(T.FEW, "unos cuantos", "unas cuantas", "algunos", "algunas", "unos pocos", "unas pocas", "varios",
            "varias", "pocos", "pocas")
        add(T.REMIND, "recuerdame", "recordar", "recordatorio", "avisame", "acuerdate", "no olvides", "despiertame",
            "recuerda", "recordarme", "me recuerdas", "recuerdeme", "avisar", "alarma", "pon una alarma",
            "pon un recordatorio", "apunta", "anota", "no te olvides", "no me dejes olvidar", "acordarme",
            "tengo que", "hay que", "recordame", "avisame", "llamame")
        add(T.THE, "el", "la", "los", "las", "lo")
        add(T.ON, "el", "para el", "este", "en", "para", "a", "el dia", "el proximo", "a mas tardar el")
        add(T.OF, "de", "del", "de la", "en")
        add(T.LATER, "luego", "mas tarde", "despues", "pronto", "en un rato", "dentro de un rato", "algun dia",
            "uno de estos dias", "cualquier dia", "en cuanto pueda", "lo antes posible", "cuando pueda",
            "un dia de estos", "en otro momento", "mas adelante", "ahorita", "al rato", "en un ratito",
            "en un momento", "en breve", "proximamente", "otro dia")
        add(T.ENDOF, "fin", "el fin", "finales", "a finales", "a finales de", "finales de", "fin de", "a fin de",
            "para finales de", "para fin de", "al final de", "el final de", "final de")
        add(T.MONTHREL, "el mes que viene", "el proximo mes", "mes que viene", "el mes proximo", "proximo mes")
        add(T.DAYW, "dia", "el dia", "la jornada")
        add(T.LATE, "tarde", "ultima hora", "a ultima hora")
        add(T.EARLY, "temprano", "primera hora", "a primera hora")
        add(T.EVE, "vispera", "la vispera", "la vispera de", "la noche antes de", "la noche anterior a")
                add(T.VOID, "hace", "cada", "todos los", "todas las", "esta semana", "la semana pasada")
        // the other evening, a few days ago: something that happened
        add(S(T.DAYREL, -1), "el otro dia", "la otra noche", "la otra tarde", "la otra manana", "hace unos dias", "hace poco")
        // amounts: a number before these is not a time ("300 euro", "for 4 people")
        add(T.MEASURE, "euros", "euro", "dolares", "pesos", "%", "por ciento", "kilos", "kilo", "kg", "gramos", "litros", "litro", "metros", "km", "personas", "anos", "grados", "veces", "piezas", "piso", "paginas", "puntos", "calle", "avenida")
        add(T.CORRECT, "no", "no espera", "espera", "perdon", "mejor dicho", "quiero decir", "o sea", "no no", "digo", "mejor", "no mejor", "digamos", "espera no", "no perdon", "corrijo", "me equivoque")
        add(T.CLAUSE, "que", "porque", "ya que", "donde", "cuando")
        add(T.AM, "am", "a m")
        add(T.PM, "pm", "p m")
        add(S(T.DAYREL, 2), "pasa do manana", "pasado man ana", "pasado mana")
        add(T.LATER, "uno de estos dias", "una de estas noches", "una de estas tardes", "una noche de estas", "cualquier noche")
        add(T.ADJ, "buena", "buen", "larga", "largo", "corta", "corto", "pequena", "otra", "otro", "media")
        add(T.NOWIS, "son las", "es la", "ya son las", "ahora son las")
        qty(Un.WEEK, 1, "ocho dias")
        qty(Un.WEEK, 2, "quince dias", "15 dias")
        add(T.ABOUTNUM, "unos", "unas", "aproximadamente", "como", "cerca de", "alrededor de", "sobre", "mas o menos", "tipo")
    }
}
