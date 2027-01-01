// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package intime

import java.time.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals

class InTimeTest {
    private val now = LocalDateTime.of(2026, 12, 13, 15, 20) // a Sunday

    private fun check(text: String, lang: String?, json: String) =
        assertEquals(json, InTime.parse(text, lang, now).toJson(), text)

    @Test
    fun chineseAdvanceOffsetsWorkBeforeAndAfterTheCue() {
        val examples = listOf(
            "明天下午三点看牙医。提前一小时提醒我。" to "提前一小时",
            "明天下午三點看牙醫，提醒我提早一小時。" to "提早一小時",
            "明天下午三点看牙医，一小时前提醒我。" to "一小时前",
        )
        for ((text, offset) in examples) {
            val request = InTime.analyse(text, "zh", now).advanceReminders.single()
            assertEquals(offset, request.matchedText(text))
            assertEquals(Span(hours = -1), request.offset)
            assertEquals(LocalDateTime.of(2026, 12, 14, 15, 0), InTime.resolve(request.anchor!!.parts, now).start)
        }
        val day = InTime.analyse("一个星期后去理发，提前一天提醒我。", "zh", now).advanceReminders.single()
        assertEquals(Span(days = -1), day.offset)
        assertEquals(LocalDateTime.of(2026, 12, 20, 15, 20), InTime.resolve(day.anchor!!.parts, now).start)
        assertEquals(emptyList(), InTime.analyse("明天下午三点看牙医，我会提前一小时到。", "zh", now).advanceReminders)
    }

    @Test
    fun advanceRequestsKeepTheUnshiftedAnchorAndBothSpans() {
        val said = LocalDateTime.of(2026, 12, 1, 10, 0)
        val italian = "Devo andare dal dentista domani alle 3 del pomeriggio, ricordamelo un'ora prima"
        val it = InTime.analyse(italian, "it", said).advanceReminders.single()
        assertEquals(Span(hours = -1), it.offset)
        assertEquals("un'ora prima", it.matchedText(italian))
        assertEquals("domani alle 3 del pomeriggio", it.anchor?.matchedText(italian))
        assertEquals(LocalDateTime.of(2026, 12, 2, 15, 0), InTime.resolve(it.anchor!!.parts, said).start)

        val english = "I have a dentist appointment on December 10 at 12:30 AM. Remind me an hour before."
        val en = InTime.analyse(english, "en", said).advanceReminders.single()
        assertEquals(Span(hours = -1), en.offset)
        assertEquals("an hour before", en.matchedText(english))
        assertEquals(LocalDateTime.of(2026, 12, 10, 0, 30), InTime.resolve(en.anchor!!.parts, said).start)
    }

    @Test
    fun advanceRequestsKeepDateOnlyMissingAndAmbiguousAnchorsDistinct() {
        val date = "Devo andare dal dentista il 10 Dicember. Ricordamelo un'ora prima."
        val relative = InTime.analyse(date, "it", now).advanceReminders.single()
        assertEquals(Parts(day = "10/12"), relative.anchor?.parts)
        val week = "Tra una settimana devo andare dal parrucchiere, ricordamelo il giorno prima."
        val dayBefore = InTime.analyse(week, "it", now).advanceReminders.single()
        assertEquals(Span(days = -1), dayBefore.offset)
        assertEquals(Parts(inSpan = Span(weeks = 1)), dayBefore.anchor?.parts)
        assertEquals(null, InTime.analyse("Remind me an hour before", "en", now).advanceReminders.single().anchor)
        val twoEvents = "The dentist is tomorrow at 9. The haircut is on Friday at 11. Remind me an hour before."
        assertEquals(null, InTime.analyse(twoEvents, "en", now).advanceReminders.single().anchor)
    }

    @Test
    fun anOffsetOutsideTheReminderRequestDoesNotBindAnAdvanceReminder() {
        val examples = listOf(
            "Remind me at 8. I get there an hour before.",
            "Remind me at 8 to bring the form I filled out an hour before.",
            "The meeting is tomorrow at 11. I need to be there an hour before.",
            "Remind me in an hour.",
        )
        for (text in examples) assertEquals(emptyList(), InTime.analyse(text, "en", now).advanceReminders, text)
    }

    @Test
    fun examplesFromTheBrief() {
        check("domani alle sei di sera", "it", """{"day": "tomorrow", "clock": "6", "part_of_day": "evening"}""")
        check("tra un'ora e mezza", "it", """{"in": {"hours": 1, "minutes": 30}}""")
        check("alle sette meno dieci", "it", """{"clock": "6:50"}""")
        check("um halb neun", "de", """{"clock": "8:30"}""")
        check("at ten to twelve", "en", """{"clock": "11:50"}""")
        check("domani a quest'ora", "it", """{"day": "tomorrow", "same_time": true}""")
        check("Monday week", "en", """{"in": {"weeks": 1}, "anchor": {"day": "monday"}}""")
        check("fino a stasera", "it", """{"until": {"day": "today", "part_of_day": "evening"}}""")
        check("later", "en", "{}")
    }

    @Test
    fun aboutWithACountedThingIsAnAmount() {
        check("Later today you remind me to merge about two changes into Euclido and release.", "en", "{}")
        check("Remind me to buy about two or three plants", "en", "{}")
        check("Ricordami di comprare circa due piante", "it", "{}")
        check("Remind me to call Bea about two", "en", """{"clock": "2"}""")
        check("Call mum around six if it stops raining", "en", """{"clock": "6"}""")
        check("Saturday morning around ten car boot sale", "en", """{"day": "saturday", "clock": "10", "part_of_day": "morning"}""")
        check("Chiama Bea verso le due per la festa", "it", """{"clock": "2"}""")
    }

    @Test
    fun italianAboutNeedsTheArticleToBeATime() {
        for (w in listOf("circa", "tipo", "più o meno", "all'incirca", "massimo", "intorno a")) {
            check("Chiama Bea $w due", "it", "{}")
            check("Ricordami di comprare $w due se ci sono", "it", "{}")
        }
        check("Ricordami di comprarne domani circa 8", "it", """{"day": "tomorrow"}""")
        check("Chiama Bea circa alle due", "it", """{"clock": "2"}""")
        check("Chiama Bea alle due circa", "it", """{"clock": "2"}""")
        check("Chiama Bea circa a mezzogiorno", "it", """{"part_of_day": "noon"}""")
        check("Ricordami di stampare un 10 copie grandi", "it", "{}")
    }

    @Test
    fun oddDatesAndLongNumbersDoNotThrow() {
        val leap = LocalDateTime.of(2028, 2, 1, 9, 0) // Mardi Gras is on 29 February
        val eves = mapOf("en" to "the eve of mardi gras", "it" to "la vigilia di carnevale", "de" to "am vorabend veilchendienstag",
            "fr" to "la veille du mardi gras", "es" to "la vispera de carnaval")
        for ((l, text) in eves) assertEquals("28/02", InTime.parse(text, l, leap).day, text)
        for (l in Lang.values()) for (sep in listOf(":", ".", ",", "/", "-", " ")) {
            for (text in listOf("333123456789${sep}5", "5${sep}333123456789", "20${sep}12${sep}333123456789")) InTime.parse(text, l.code, now)
        }
    }

    @Test
    fun aNoteCanEndOnAbout() {
        check("What was this about", "en", "{}")
        // nor does any other word of the lexicons make it throw at the end of a note
        for (l in Lang.values()) for (w in Lexicons.get(l).map.keys) InTime.parse("Bea $w", l.code, now)
        check("Chiama Bea alle due circa", "it", """{"clock": "2"}""")
        check("Appelle Bea vers six heures environ", "fr", """{"clock": "6"}""")
    }

    @Test
    fun whatTimeItIsAndWhenSomethingIs() {
        fun check(text: String, lang: String, json: String) =
            assertEquals(json, InTime.parse(text, lang, now).toJson(), text)
        // The time now isn't a time to remember something at
        check("It's 4 pm.", "en", "{}")
        check("Sono le 4.", "it", "{}")
        check("Es ist 4 Uhr.", "de", "{}")
        // When something is
        check("It's at 4 pm.", "en", """{"clock": "16"}""")
        check("No, it's Thursday at 4 pm.", "en", """{"day": "thursday", "clock": "16"}""")
        check("Es ist um 16 Uhr.", "de", """{"clock": "16"}""")
        check("Il est à 16 heures.", "fr", """{"clock": "16"}""")
    }

    @Test
    fun wholeNote() {
        val text = "Uhm, okay, tomorrow at six remind me that I have to send the photos to Marta"
        val r = InTime.analyse(text, "en", now)
        assertEquals("""{"day": "tomorrow", "clock": "6"}""", r.parts.toJson())
        assertEquals("tomorrow at six", r.matchedText(text))
    }

    @Test
    fun resolveRules() {
        fun at(json: String) = InTime.resolveJson(json, now).start.toString()
        assertEquals("2026-12-14T18:00", at("""{"day": "tomorrow", "clock": "6"}"""))
        assertEquals("2026-12-14T07:00", at("""{"clock": "7"}"""))          // 7:00 today is past
        assertEquals("2026-12-14T09:00", at("""{"day": "monday"}"""))
        assertEquals("2026-12-20T09:00", at("""{"day": "sunday"}"""))       // never today
        assertEquals("2026-12-24T09:00", at("""{"day": "24/12"}"""))
        assertEquals("2027-12-01T09:00", at("""{"day": "01/12"}"""))        // already past
        assertEquals("2026-12-13T15:40", at("""{"in": {"minutes": 20}}"""))
        assertEquals("2026-12-28T09:00", at("""{"anchor": {"day": "tomorrow"}, "in": {"weeks": 2}}"""))
        val r = InTime.resolveJson("""{"clock": "3", "part_of_day": "afternoon", "until": {"clock": "5", "part_of_day": "afternoon"}}""", now)
        assertEquals("2026-12-14T15:00", r.start.toString())
        assertEquals("2026-12-14T17:00", r.end.toString())
    }

    @Test
    fun everyTimeIsListedAndPastOnesSaySo() {
        val now = LocalDateTime.of(2026, 12, 13, 18, 57)
        val note = "Ieri alle 5 ho visto Marco, ricordami domani alle 10 di richiamarlo."
        val r = InTime.analyse(note, "it", now)
        assertEquals(listOf("""{"clock": "5", "past": true}""", """{"day": "tomorrow", "clock": "10"}"""), r.times.map { it.parts.toJson() })
        assertEquals(listOf(true, false), r.times.map { it.past })
        assertEquals("domani alle 10", r.times[1].matchedText(note))
        assertEquals("""{"day": "tomorrow", "clock": "10"}""", r.parts.toJson())
        // only a past time: it is the best, and resolves to no moment
        val p = InTime.analyse("Ieri alle 5 ho visto Marco.", "it", now)
        assertEquals("""{"clock": "5", "past": true}""", p.parts.toJson())
        assertEquals(null, InTime.resolve(p.parts, now).start)
    }
}
