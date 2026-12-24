// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package intime

import java.time.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class RangeTest {
    private val now = LocalDateTime.of(2026, 12, 23, 15, 20) // a Wednesday

    /** "MM-DD" or "MM-DDTHH:MM", this December or the January after; "" is an open side. */
    private fun show(r: TimeRange?): String? {
        fun end(t: LocalDateTime?) = when {
            t == null -> ""
            t.hour == 0 && t.minute == 0 -> "%02d-%02d".format(t.monthValue, t.dayOfMonth)
            else -> "%02d-%02dT%02d:%02d".format(t.monthValue, t.dayOfMonth, t.hour, t.minute)
        }
        return r?.let { end(it.from) + ".." + end(it.to) }
    }

    private fun check(lang: String, text: String, range: String?, earlier: String? = null, at: LocalDateTime = now) {
        val r = InTime.range(text, lang, at)
        assertEquals(range, show(r?.range), text)
        assertEquals(earlier, show(r?.earlier), "$text (earlier)")
    }

    @Test
    fun daysWeeksAndMonthsAreWhole() {
        check("en", "What did I write yesterday?", "12-22..12-23")
        check("en", "What are my reminders for tomorrow?", "12-24..12-25")
        check("en", "What did I write last week?", "12-14..12-21")
        check("en", "What do I have to do this week?", "12-21..12-28")
        check("en", "What do I have to do next week?", "12-28..01-04")
        check("en", "What did I note this month?", "12-01..01-01")
        check("en", "What did I say last weekend?", "12-19..12-21")
        check("en", "Which notes did I write three days ago?", "12-20..12-21")
        check("it", "Quali note ho scritto la settimana scorsa?", "12-14..12-21")
        check("it", "Cosa ho detto l'altro ieri?", "12-21..12-22")
        check("it", "Cosa devo fare il mese prossimo?", "01-01..02-01")
        check("de", "Was habe ich letzte Woche geschrieben?", "12-14..12-21")
        check("de", "Was habe ich vor drei Tagen gesagt?", "12-20..12-21")
        check("fr", "Qu'est-ce que j'ai écrit la semaine dernière?", "12-14..12-21")
        check("fr", "Qu'est-ce que j'ai dit il y a trois jours?", "12-20..12-21")
        check("es", "¿Qué escribí la semana pasada?", "12-14..12-21")
        check("es", "¿Qué dije hace dos días?", "12-21..12-22")
        check("zh", "我上周写了什么？", "12-14..12-21")
    }

    @Test
    fun aNumberOfUnitsRunsUpToOrFromNow() {
        check("en", "What did I say in the last two weeks?", "12-09..12-23T15:20")
        check("it", "Cosa ho scritto nelle ultime due settimane?", "12-09..12-23T15:20")
        check("en", "What do I have in the next three days?", "12-23T15:20..12-27")
        check("it", "Cosa ho da fare nei prossimi tre giorni?", "12-23T15:20..12-27")
        check("fr", "Quels rendez-vous ai-je ces deux prochaines semaines?", "12-23T15:20..01-07")
    }

    @Test
    fun partsOfADayAndClockTimes() {
        check("en", "What do I have to do tonight?", "12-23T17:00..12-24T02:00")
        check("it", "Che impegni ho domani pomeriggio?", "12-24T12:00..12-24T18:00")
        check("it", "Cosa ho detto ieri sera?", "12-22T17:00..12-23T02:00")
        check("en", "What did I say last night?", "12-22T18:00..12-23T06:00")
        check("en", "What did I say yesterday between 9 and 12?", "12-22T09:00..12-22T12:00")
        check("it", "Che promemoria ho dalle 9 alle 12 di domani?", "12-24T09:00..12-24T12:00")
        // In the morning, "stanotte" is the night to come or the one just gone
        check("it", "Cosa ho detto stanotte?", "12-23T20:00..12-24T06:00", "12-22T20:00..12-23T06:00", at = now.withHour(8))
        check("en", "What are my appointments at 5?", "12-23T16:30..12-23T17:30", "12-22T16:30..12-22T17:30")
    }

    @Test
    fun twoTimesAreTheEndsOfARange() {
        // LjL's phone, 20 December
        check("en", "I would like to know my appointments between tomorrow and the next week.", "12-24..01-04")
        check("it", "Che appuntamenti ho tra domani e la prossima settimana?", "12-24..01-04")
        check("de", "Welche Termine habe ich zwischen morgen und nächster Woche?", "12-24..01-04")
        check("es", "¿Qué tengo entre mañana y el viernes?", "12-24..12-26")
        check("en", "What did I say from last Monday to yesterday?", "12-21..12-23")
        check("en", "What do I have between now and Friday?", "12-23T15:20..12-26")
        check("en", "What do I have tomorrow and on Friday?", "12-24..12-26")
        check("en", "My plans for the last days of December, from the 28th to the 31st.", "12-28..01-01", "11-28..12-01")
    }

    @Test
    fun aDayThatComesBackHasAnEarlierReading() {
        check("en", "What did I say between Monday and Thursday?", "12-28..01-01", "12-21..12-25")
        check("en", "What did I record from 10 December to 15 December?", "12-10..12-16", "12-10..12-16")
        val dates = InTime.range("What did I record from 10 December to 15 December?", "en", now)!!
        assertEquals(listOf(2027, 2026), listOf(dates.range.from!!.year, dates.earlier!!.from!!.year))
        check("en", "What did I do on the 20th?", "01-20..01-21", "12-20..12-21")
        check("it", "Cosa devo fare nel weekend?", "12-26..12-28", "12-19..12-21")
        // The words say which
        check("it", "Ho qualcosa da fare mercoledì prossimo?", "12-30..12-31")
        check("en", "What did I say last Monday?", "12-21..12-22")
        check("it", "Cosa ho detto lunedì scorso?", "12-21..12-22")
    }

    @Test
    fun aDayBesideAWeekIsTheOneInIt() {
        check("en", "What did I say between Monday and Wednesday last week?", "12-14..12-17")
        check("en", "What do I have on Friday next week?", "01-01..01-02")
        check("it", "Cosa ho detto martedì della settimana scorsa?", "12-15..12-16")
        check("it", "Che impegni ho venerdì della prossima settimana?", "01-01..01-02")
        check("de", "Was habe ich am Freitag nächster Woche?", "01-01..01-02")
        // but not across the words that join two ends
        check("en", "What do I have between Friday and next week?", "12-25..01-04")
    }

    @Test
    fun oneSideCanBeOpen() {
        // LjL's phone, 20 December
        check("en", "What appointments did I have before now?", "..12-23T15:20")
        check("it", "Che appuntamenti ho avuto prima di adesso?", "..12-23T15:20")
        check("en", "What did I say so far?", "..12-23T15:20")
        check("en", "What do I have after tomorrow?", "12-25..")
        check("it", "Che impegni ho da domani?", "12-24..")
        check("en", "What did I write since Monday?", "12-28..", "12-21..12-23T15:20")
        check("en", "What do I have until Friday?", "12-23T15:20..12-26", "..12-23T15:20")
        check("it", "Che impegni ho entro venerdì?", "12-23T15:20..12-26", "..12-23T15:20")
        // "from yesterday" is yesterday's
        check("en", "What are the notes from yesterday?", "12-22..12-23")
    }

    @Test
    fun questionsWithoutATimeHaveNoRange() {
        for (q in listOf("When is the dentist?", "May I see the notes about cooking?", "What did I say about the two recipes?",
            "How long does the lentil soup cook?", "What's the vet's phone number?")) check("en", q, null)
        for (q in listOf("Quali note parlano di cucina?", "A che ora devo andare dal dentista?", "Cosa ho detto dell'ultima riunione?")) check("it", q, null)
    }

    @Test
    fun theLanguageNeedNotBeKnown() {
        val yesterday = listOf("What did I write yesterday?", "Cosa ho scritto ieri?", "Was habe ich gestern gesagt?", "Qu'est-ce que j'ai dit hier?", "¿Qué dije ayer?")
        for (q in yesterday) assertEquals("12-22..12-23", show(InTime.range(q, null, now)?.range), q)
        for (q in listOf("What did I write last week?", "¿Qué escribí la semana pasada?")) assertEquals("12-14..12-21", show(InTime.range(q, null, now)?.range), q)
        assertEquals("12-19..12-21", show(InTime.range("Did I mention any presents last weekend?", null, now)?.range))
        for (q in listOf("When is the dentist?", "Quali note parlano di cucina?", "How much was the flight to Lisbon?", "May I see the notes about cooking?")) assertEquals(null, InTime.range(q, null, now), q)
    }

    @Test
    fun aDateComesBackEveryYear() {
        // LjL's phone, 24 December: "November" is close enough to "novembre" to be read as Italian, and the last one was 3 December
        for (q in listOf("Which notes do I have for 3 November?", "Which notes do I have for November 3?", "3 November", "Quali note ho del 3 novembre?", "Welche Notizen habe ich vom 3. November?")) {
            val r = InTime.range(q, null, now)!!
            assertEquals("2027-11-03..2027-11-04", "${r.range.from!!.toLocalDate()}..${r.range.to!!.toLocalDate()}", q)
            assertEquals("11-03..11-04", show(r.earlier), q)
        }
        // a day alone comes back every month
        for (q in listOf("What did I write on the 3rd?", "Cosa ho scritto il 3?")) assertEquals("12-03..12-04", show(InTime.range(q, null, now)!!.earlier), q)
        // and with the year said, never
        for (q in listOf("What did I say on 3 November 2026?", "Cosa ho detto il 3 novembre 2026?", "¿Qué dije el 3 de noviembre de 2026?")) {
            val r = InTime.range(q, null, now)!!
            assertEquals("11-03..11-04", show(r.range), q)
            assertEquals(null, r.earlier, q)
        }
    }

    @Test
    fun theEndIsNotIncludedAndTheWordsAreFound() {
        val text = "What did I write last week?"
        val r = InTime.range(text, "en", now)!!
        assertEquals("last week", text.substring(r.start, r.end))
        assertTrue(LocalDateTime.of(2026, 12, 14, 0, 0) in r.range)
        assertFalse(LocalDateTime.of(2026, 12, 21, 0, 0) in r.range)
        assertTrue(LocalDateTime.of(1999, 1, 1, 0, 0) in TimeRange(null, now))
    }
}
