// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package intime.cli

import intime.InTime
import intime.Json
import intime.Parts
import java.io.File
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

private val FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm")

private fun fmt(t: LocalDateTime?) = t?.format(FMT)

/**
 * Command line:
 *   parse [--lang xx] [--now 2026-12-13T15:20] [--debug] "text"   parse one phrase
 *   eval file.jsonl [more.jsonl...] [--out report.jsonl] [--fails]  score test batteries
 *   stdin [--lang xx] [--now ...]   one phrase per line on stdin, one JSON per line out
 */
fun main(args: Array<String>) {
    System.setOut(java.io.PrintStream(java.io.FileOutputStream(java.io.FileDescriptor.out), true, "UTF-8"))
    if (args.isEmpty()) {
        System.err.println("usage: parse|eval|stdin ...")
        return
    }
    val opts = HashMap<String, String>()
    val flags = HashSet<String>()
    val rest = ArrayList<String>()
    var i = 1
    while (i < args.size) {
        val a = args[i]
        when {
            a == "--lang" || a == "--now" || a == "--out" || a == "--only" -> { opts[a.drop(2)] = args[i + 1]; i += 2 }
            a.startsWith("--") -> { flags.add(a.drop(2)); i++ }
            else -> { rest.add(a); i++ }
        }
    }
    val now = opts["now"]?.let { LocalDateTime.parse(it) } ?: LocalDateTime.now().withSecond(0).withNano(0)
    when (args[0]) {
        "parse" -> {
            val text = rest.joinToString(" ")
            val r = InTime.analyse(text, opts["lang"], now)
            if ("debug" in flags) {
                println("lang=${r.lang.code} score=${"%.2f".format(r.score)}")
                println("units: " + r.units.joinToString(" | "))
                println("comps: " + r.comps.joinToString("\n       "))
            }
            println(r.parts.toJson())
            r.matchedText(text)?.let { println("words: \"$it\"") }
            // every time found, in the order said
            if (r.times.size > 1 || r.times.any { it.past }) for (t in r.times) {
                println("  time: ${t.parts.toJson()}  \"${t.matchedText(text)}\"  score=${"%.2f".format(t.score)}" + if (t.past) "  (past)" else "")
            }
            val res = InTime.resolve(r.parts, now)
            println("start=${fmt(res.start)} end=${fmt(res.end)}")
        }
        "stdin" -> {
            val br = System.`in`.bufferedReader(Charsets.UTF_8)
            while (true) {
                val line = br.readLine() ?: break
                println(InTime.parseJson(line, opts["lang"], now))
            }
        }
        "eval" -> evalFiles(rest, opts, flags)
    }
}

private fun evalFiles(files: List<String>, opts: Map<String, String>, flags: Set<String>) {
    val out = opts["out"]?.let { File(it).printWriter() }
    var total = 0
    var ok = 0
    var okSame = 0
    val perLang = HashMap<String, IntArray>()
    val t0 = System.nanoTime()
    for (f in files) {
        for (line in File(f).readLines()) {
            if (line.isBlank()) continue
            @Suppress("UNCHECKED_CAST")
            val c = Json.parse(line) as Map<String, Any?>
            val id = c["id"]?.toString() ?: ""
            if (opts["only"] != null && !id.startsWith(opts["only"]!!) && c["lang"] != opts["only"]) continue
            val text = c["text"] as String
            val lang = c["lang"] as? String
            val now = LocalDateTime.parse(c["now"] as String)
            val readings = (c["readings"] as? List<*>)?.map { it.toString() } ?: emptyList()
            val endReadings = (c["end_readings"] as? List<*>)?.map { it.toString() }
            val hint = if ("nohint" in flags) null else lang
            val parts = InTime.parse(text, hint, now)
            val res = InTime.resolve(parts, now)
            val start = fmt(res.start)
            val end = fmt(res.end)
            val expectedParts = (c["expected"] as? Map<*, *>)?.let { Parts.fromMap(it) }
            val alts = (c["alts"] as? List<*>)?.map { Parts.fromMap(it as Map<*, *>) }
            val words = (c["words"] as? List<*>)?.map { it.toString().lowercase() }
            val said = InTime.analyse(text, hint, now).matchedText(text)?.lowercase() ?: ""
            val pass = if (alts != null) {
                // traps: any of the fair answers, by moment ({} also passes with no start), and the words said
                alts.any { a ->
                    // a duration alone, or a time about the past, counts as no time: when to remind is the caller's call
                    if (a.isEmpty) parts.isEmpty || res.start == null || parts.copy(duration = null).isEmpty
                    else InTime.resolve(a, now).let { it.start == res.start && it.end == res.end }
                } && (words == null || said in words || parts.copy(duration = null).isEmpty || parts.past)
            } else if (c["readings"] == null && expectedParts != null) {
                val er = InTime.resolve(expectedParts, now)
                er.start == res.start && er.end == res.end
            } else if (readings.isEmpty()) parts.isEmpty || res.start == null else {
                start != null && start in readings && (endReadings == null || endReadings.isEmpty() || (end != null && end in endReadings))
            }
            val same = expectedParts != null && InTime.resolve(expectedParts, now).let { it.start == res.start && it.end == res.end }
            total++
            if (pass) ok++
            if (pass || same) okSame++
            val pl = perLang.getOrPut(lang ?: "?") { IntArray(2) }
            pl[1]++
            if (pass) pl[0]++
            val expected = (c["expected"] as? Map<*, *>)?.let { Parts.fromMap(it) }
            val rec = StringBuilder()
            rec.append("{\"id\": ").append(Json.quote(id)).append(", \"lang\": ").append(Json.quote(lang ?: ""))
                .append(", \"pass\": ").append(pass)
                .append(", \"same_as_expected\": ").append(same)
                .append(", \"text\": ").append(Json.quote(text))
                .append(", \"now\": ").append(Json.quote(c["now"] as String))
                .append(", \"got\": ").append(parts.toJson())
                .append(", \"expected\": ").append(expected?.toJson() ?: "null")
                .append(", \"start\": ").append(start?.let { Json.quote(it) } ?: "null")
                .append(", \"end\": ").append(end?.let { Json.quote(it) } ?: "null")
                .append(", \"readings\": ").append(readings.joinToString(", ", "[", "]") { Json.quote(it) })
                .append(", \"end_readings\": ").append(endReadings?.joinToString(", ", "[", "]") { Json.quote(it) } ?: "null")
                .append("}")
            out?.println(rec)
            if (!pass && "fails" in flags) println(rec)
        }
    }
    out?.close()
    val ms = (System.nanoTime() - t0) / 1_000_000
    println("PASS OR SAME MOMENT AS EXPECTED JSON $okSame/$total")
    println("TOTAL $ok/$total = ${"%.1f".format(100.0 * ok / maxOf(1, total))}%  (${ms} ms)")
    for ((l, v) in perLang.toSortedMap()) println("  $l: ${v[0]}/${v[1]} = ${"%.1f".format(100.0 * v[0] / v[1])}%")
}
