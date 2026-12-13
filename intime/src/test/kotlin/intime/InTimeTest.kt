package intime

import java.time.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals

class InTimeTest {
    private val now = LocalDateTime.of(2026, 12, 13, 15, 20) // a Sunday

    private fun check(text: String, lang: String?, json: String) =
        assertEquals(json, InTime.parse(text, lang, now).toJson(), text)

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
