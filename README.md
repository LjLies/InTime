# InTime

A small library that finds and parses the time in a reminder note — the transcript of a voice
note, with digits or number words, little punctuation and the odd misheard word — in Italian,
English, German, French, Spanish and Mandarin Chinese.

It takes either just the words for the time ("dopodomani verso le otto") or the whole note
("Uhm, okay, tomorrow at six remind me that I have to send the photos to Marta"), and returns
one JSON object with the parts of the time that were said:

```json
{"day": "tomorrow", "clock": "6"}
```

It also says which words of the note were the time ("tomorrow at six"), and `resolve()` turns
the parts into a date and time.

- Pure Kotlin, no dependencies besides the Kotlin standard library; the jar is about 200 KB.
- Rule-based: lexicons and a hand-written grammar. No model, no download, no network. Parsing a
  note takes about a millisecond.
- Licence: GPL-3.0-or-later (see `LICENSE`).

## Output

Every field is left out when it wasn't said. Words are normalised: English words and digits only.

| field | meaning | examples |
|---|---|---|
| `in` | a time counted from now (or from `anchor`), as `weeks`, `days`, `hours`, `minutes` | "tra mezz'ora" → `{"minutes": 30}`, "in a fortnight" → `{"weeks": 2}` |
| `day` | `today`, `tomorrow`, `the day after tomorrow`, a weekday (`friday`), `next week`, or a date `DD/MM` | "il 20 dicembre" → `20/12`, "Heiligabend" → `24/12` |
| `clock` | the time of day, `H` or `H:MM`, hour as said (12- or 24-hour) | "alle sette meno dieci" → `6:50`, "um halb neun" → `8:30`, "7 pm" → `19` |
| `part_of_day` | `morning`, `afternoon`, `evening`, `night`, `noon`, `midnight` | "tonight" → `evening` (with `day: today`) |
| `same_time` | `true` for "same time"/"this time" | "domani a quest'ora" |
| `anchor` | the moment `in` counts from, as its own object | "two weeks after tomorrow" → `{"anchor": {"day": "tomorrow"}, "in": {"weeks": 2}}` |
| `duration` | how long it lasts | "per mezz'ora" → `{"duration": {"minutes": 30}}` |
| `until` | when it ends, as its own object | "fino a stasera" → `{"until": {"day": "today", "part_of_day": "evening"}}` |
| `past` | `true` for a time said about the past; it resolves to no moment | "ieri alle 5 ho visto Marco" → `{"clock": "5", "past": true}` |

Vague amounts take a number ("a couple of hours" → 2, "two or three days" → 2, "a few" → 3);
"around", "sharp" and "-ish" are dropped; nothing usable gives `{}`. When a note has several
times, all are listed (`times`), and the one the reminder is most likely for is `parts`: the
one right after "remind me"/"ricordami"/"erinnere mich"…, the corrected one after "no,
wait"/"anzi"/"nein"…, otherwise the most complete one. The choice is by score alone, so the best
can be a duration alone, or a time said about the past ("ieri alle 5", "last Monday at 3"),
which carries `"past": true` and resolves to no moment (its day isn't worked out yet). A caller
that wants a moment to come can take the best of `times` that suits it.

A few outputs are chosen so that they resolve to the right moment under the rules below:
"3 di notte" gives `{"clock": "3", "part_of_day": "morning"}` (3:00, not 15:00), "12 at night"
gives `{"clock": "0"}`, "tonight at 1" gives tomorrow at 1 in the morning, and "an hour before
5" gives `{"clock": "4"}`.

### Resolution rules (`resolve`)

- A day with no clock is at 9:00.
- Parts of the day: morning 9:00, afternoon 15:00, evening 19:00, night 21:00, noon 12:00,
  midnight 0:00.
- A clock hour from 1 to 11 is in the afternoon/evening if `part_of_day` is afternoon, evening or
  night; with no `part_of_day`, an hour of 6 or less is in the afternoon/evening.
- A weekday is the next one, never today. `next week` is next Monday.
- A `DD/MM` already past is next year's.
- A time of day already past today, with no day said, is tomorrow.
- `in` with no clock is added to now (or to the anchor); with a clock, `in` gives the day.
- With `duration` or `until`, there is also an end: the start plus the duration, or `until`
  resolved by the same rules (a clock-only `until` on the start's day), never before the start.

## Using it from Kotlin (Android)

The library is the Gradle module `intime/`, a plain Kotlin/JVM library (Java 8 bytecode). It uses
`java.time`, which Android has from API 26; for older `minSdk`, enable core library desugaring.

Either include the module in the app's build:

```kotlin
// settings.gradle.kts of the app
include(":intime")
project(":intime").projectDir = file("../InTime/intime")   // or a git submodule

// app/build.gradle.kts
dependencies { implementation(project(":intime")) }
```

or build the jar (`gradle :intime:jar` → `intime/build/libs/intime-0.1.0.jar`) and put it in the
app's `libs/` (`implementation(files("libs/intime-0.1.0.jar"))`). Both build from source with
nothing prebuilt, so F-Droid can build it.

```kotlin
import intime.InTime
import java.time.LocalDateTime

val now = LocalDateTime.now()

// Just the parts, as an object or as JSON
val parts = InTime.parse("domani alle sei di sera", lang = "it", now = now)
parts.day          // "tomorrow"
parts.clock        // "6"
parts.partOfDay    // "evening"
parts.toJson()     // {"day": "tomorrow", "clock": "6", "part_of_day": "evening"}

// A whole note: the parts, the language used and where the time words are
val note = "Uhm, okay, tomorrow at six remind me that I have to send the photos to Marta"
val r = InTime.analyse(note, "en", now)
r.parts.toJson()        // {"day": "tomorrow", "clock": "6"}
r.matchedText(note)     // "tomorrow at six"   (r.start, r.end are character offsets)

// Every time in the note, in the order said, each with its own words and score
val r2 = InTime.analyse("Ieri alle 5 ho visto Marco, ricordami domani alle 10 di richiamarlo", "it", now)
r2.times.map { it.parts.toJson() }   // [{"clock": "5", "past": true}, {"day": "tomorrow", "clock": "10"}]
r2.times[0].past                     // true: said about yesterday; it resolves to no moment
r2.times[1].start          // where "domani alle 10" begins

// The moment
val moment = InTime.resolve(parts, now)
moment.start            // LocalDateTime of tomorrow 18:00
moment.end              // set only with duration or until

// From JSON made elsewhere (e.g. by the language model)
InTime.resolveJson("""{"in": {"hours": 1, "minutes": 30}}""", now).start
```

### The range a question is about

```kotlin
val q = InTime.range("What did I write last week?", "en", now)
q?.range                   // from Monday 0:00 until the next Monday 0:00 (not included)
```

`range()` reads questions about a stretch of time, which unlike a reminder's time can be past:
"yesterday", "last week", "three days ago", "in the next two weeks", "in November", "before now",
"since Monday". A day, week, month or part of the day is a whole stretch; a clock time alone is
the half hour either side of it; an open side is null. Two times or more are taken as the ends of
a range ("between tomorrow and next week"). "Monday" or "10 December" can be the next one or the
last one, and "before Friday" from now until then or any time before now: `range` is the one to
come and `earlier` the one in the past, for the caller to choose or use both. It is null when the question names no time. Chinese covers only the plain cases.

`lang` is a hint (`"it"`, `"en"`, `"de"`, `"fr"`, `"es"`, `"zh"`), never a constraint: the note
is read in every language and the best reading wins, the hinted language getting a small bonus.
`now` matters only for the few expressions that are dates by nature ("the 20th", "Easter", "end
of the month", "in a month"); pass the same moment to `parse` and `resolve`.

The functions are `@JvmStatic`, so Java can call `InTime.parse(text, "it", now)` too.

## Building and testing

Requirements: a JDK (17 or newer to run Gradle; the output targets Java 8) and Gradle 8.

```bash
gradle :intime:jar            # the library
gradle :intime:test           # unit tests
gradle :cli:installDist       # the command-line tool used by the test scripts
```

Command line:

```bash
./run.sh parse --lang it --now 2026-12-13T15:20 --debug "domani alle sei di sera"
./run.sh eval tests/dev/dev_a.jsonl --out report.jsonl
echo "tra un'ora e mezza" | ./run.sh stdin --lang it
```

`./ev.sh FILES…` rebuilds, scores and prints the failures compactly.

## Test data and results

Every phrase gathered is in `tests/`, one JSON object per line: the text, its language, the
"now" it was said at, the expected JSON and, where the writer gave them, every fair reading as a
date and time (`readings`, `end_readings`). A case passes when the moment our JSON resolves to is
one of the fair readings (or, for the probe lists without readings, the moment the expected JSON
resolves to); `{}` is expected for notes with nothing usable.

- `tests/final/`: three batteries (651 cases) written by three subagents, each briefed differently,
  after the library worked. They never saw the code.
- `tests/dev/`: four sets (747 cases) written the same way earlier and used while developing.
- `tests/probes/`: 554 phrases written by hand (`*.tsv`, converted with `tsv2jsonl.py`).
- `tests/traps/`: 279 notes where a time-like word is not the reminder's time (amounts, past
  events, ordinals, names), scored on the time and on the words said; see `tests/traps/RESULTS.md`.
- `tests/results/`: our output for every case (`*.report.jsonl`), including the first run of each
  final battery before anything was changed for it (`*.first-run.report.jsonl`).

Headline: on the final batteries' first run, held out, **95.1%** of cases resolve to a fair
reading (96.3% counting the cases where our JSON equals the expected JSON but the battery's
readings assume a different start for "until"-only notes). After fixing what they showed: 98.8%
on the final batteries, 99.5% on the development sets, 99.6% on the probes.
On the traps the original library got 49 of 98 held-out notes right; after the rules for them, 86.
`python3 tests/report.py` regenerates `tests/RESULTS.md`, which has every table and the cases that
still fail.

## How it works

1. **Tokenizer** (`Text.kt`): folds case and accents, splits words, and recognises digit forms
   (`18:30`, `18.30`, `6h30`, `17h`, `20/12`, `20.12.`, `1st`, `6pm`, `a.m.`), keeping character
   offsets. Chinese text is split by character.
2. **Lexicons** (`LexIt.kt`, `LexEn.kt`, …): words and phrases of each language, mapped to
   language-independent tags (`AT`, `HALF`, `MINUS`, `POD(evening)`, `WEEKDAY(5)`, `QTY(30 min)`…),
   including number words, holidays, idioms ("oggi a otto", "lundi en huit", "in acht Tagen") and
   common misrecognitions. Unknown long words one edit away from a day, month or unit word are
   matched too; German compounds like "Montagabend" are split.
3. **Grammar** (`Grammar.kt`): recognisers for clock times (hour-first, minute-first, "meno",
   "halb", "差"…), days and dates, parts of the day, quantities, "in"/"tra"/"dans", anchors,
   durations, ranges and "until", applied left to right, longest match first.
4. **Assembly** (`Assemble.kt`): merges compatible pieces into candidate times, applies
   self-corrections, picks the one the reminder is for, and normalises it.
5. **Resolver** (`Resolver.kt`): the rules above.

## Advance reminders in a whole note

`InTime.analyse(...).advanceReminders` exposes requests such as “the dentist is
tomorrow at three. Remind me an hour before.” Each result retains the signed
offset, the source span for that phrase, and the event's unshifted time when the
note has one possible anchor. The anchor span points to the appointment words.
A caller can resolve the full event date and subtract the offset across midnight,
or ask for clarification when the appointment or its clock time is missing.
This is available alongside the existing `parts` and `times` readings.

For Chinese, the lead time can come before or after the request, such as
“明天下午三点看牙医。提前一小时提醒我。” and “提醒我提早一小時”.
