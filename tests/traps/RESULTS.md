# Traps: notes where a time-like word is not the reminder's time

The batteries above check that times are read; almost every case has one. These check the opposite:
numbers that are amounts ("300 euro", "stanza 214", "per 4 persone"), times that already happened
("ieri alle 5"), ordinals that are not dates ("al quarto piano"), durations that are not when
("dura un'ora"), and times next to unrelated words, whose "words said" must not run on. A case
passes when the time is one of the fair answers (`{}` for none) and the words said are one of the
fair ones. `traps_dev` was used to make the fixes; `traps_held` was written before them and scored
once, after them.

| file | cases | original library | after the fixes |
|---|---|---|---|
| traps_dev | 105 | 61 | 96 |
| traps_held (first run) | 98 | 49 | 81 |
| traps_held (now) | 98 | 49 | 86 |

`traps_about` (76 cases, all six languages) is about "about" before a number: "about two changes",
"circa due piante" are amounts; "call Bea about two", "around six if it rains" are times. Its first
58 cases were written before the rule for them and scored 32 without it; the others were added
after it. All 76 pass now. They were used to make the rule, so they are not held out.

The rules added (all general, in every language that has the words):

- A phrase is read as a bare time only when all its words are time words ("half six", "20 minuti");
  before, any note of up to 8 words was, so "comprare un iPhone 15" gave 15:00.
- With a language hint, another language reads the note only when more of its words are that
  language's: "a 5" in an Italian note is not the French "à 5".
- A lone number is not a time after Italian "a" or for/für/pour ("3 a 1", "dinner for 2"), as
  compact digits after just an article ("il 214"), or before an amount word ("300 euro", "20%",
  "4 persone"), unless o'clock, am or pm follows. An article ("un pranzo") is never an hour.
- A bare number after "about", "around", "maybe", "circa", "etwa", "environ"… is an amount when a
  word that could be the thing counted follows. It stays a time at the end of a phrase, before a
  small word ("if", "with", "per"), after a day or part of day ("Saturday around ten car boot
  sale"), and with words that are only for times ("at about", "verso le", "gegen").
  In Italian and Spanish, whose times need the article ("circa alle due"), "circa due" is never a time.
- A spelled ordinal is a day only as "il quarto"/"the fourth" ending the phrase; after "on", a
  digit ordinal is a day with words after it ("on the 25th we have lunch").
- A time said as today that is already over is still returned: the caller decides.
- Every time found is listed (`Reading.times`), the best as before in `parts`. A time in the same
  clause as "ieri", "yesterday", "the other evening", "lunedì scorso" carries `"past": true` and
  resolves to no moment. The best is chosen by score alone, so it can be a past time or a
  duration alone; the traps count either as no time, since whether it can be a reminder's time
  is the caller's call.
- Across a comma or full stop only points join ("domani, alle 9"); a duration or "until" from the
  next clause does not, and a piece that adds nothing ("il 25 dicembre è Natale") doesn't stretch
  the words said. Italian "è" is no longer read as "e" (and).

Still wrong, and not fixable by rule without knowing the words: names and titles that are time
words ("chiamare Natale", "Domenico", "ask Sunday", "Otto e mezzo", "Mezzanotte a Parigi",
"Friday's chapter"), idioms ("dall'oggi al domani", "24/7"), addresses ("at 12 Main Street"),
working hours stated as a fact ("lavora dalle 9 alle 5" gives 9 until 5), and "cut the cake in
eight" (read as in 8 minutes). "Call mum around six cook dinner", with nothing between the time and
the next request, now loses the time, since "cook" could be a thing counted; and Chinese "大概三本书"
(about three books) is still 3 o'clock, as 本 is also "this". Italian "alle", "sulle", "per le" and "verso le" before a counted thing ("dai acqua
alle due piante") are still read as times.

Score them with `tests/traps/score.sh` (add `held` for the held-out set); the lists are
`traps_*.tsv` (language, text, fair answers, fair words, optional now), converted with
`tsv2jsonl.py`.
