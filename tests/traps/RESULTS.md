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

The rules added (all general, in every language that has the words):

- A phrase is read as a bare time only when all its words are time words ("half six", "20 minuti");
  before, any note of up to 8 words was, so "comprare un iPhone 15" gave 15:00.
- With a language hint, another language reads the note only when more of its words are that
  language's: "a 5" in an Italian note is not the French "à 5".
- A lone number is not a time after Italian "a" or for/für/pour ("3 a 1", "dinner for 2"), as
  compact digits after just an article ("il 214"), or before an amount word ("300 euro", "20%",
  "4 persone"), unless o'clock, am or pm follows. An article ("un pranzo") is never an hour.
- A spelled ordinal is a day only as "il quarto"/"the fourth" ending the phrase; after "on", a
  digit ordinal is a day with words after it ("on the 25th we have lunch").
- A time in the same clause as "ieri", "yesterday", "the other evening", "lunedì scorso" is
  dropped. (A time said as today that is already over is still returned: the caller decides.)
- A lone duration is still read ("for the next ten minutes" gives ten minutes), but it is the
  answer only when nothing in the note says when ("eine Viertelstunde lang einwirken lassen, in
  zehn Minuten spülen" is in ten minutes). The traps count a duration alone as no time: whether
  it can be a reminder's time is the caller's call.
- Across a comma or full stop only points join ("domani, alle 9"); a duration or "until" from the
  next clause does not, and a piece that adds nothing ("il 25 dicembre è Natale") doesn't stretch
  the words said. Italian "è" is no longer read as "e" (and).

Still wrong, and not fixable by rule without knowing the words: names and titles that are time
words ("chiamare Natale", "Domenico", "ask Sunday", "Otto e mezzo", "Mezzanotte a Parigi",
"Friday's chapter"), idioms ("dall'oggi al domani", "24/7"), addresses ("at 12 Main Street"),
working hours stated as a fact ("lavora dalle 9 alle 5" gives 9 until 5), and "cut the cake in
eight" (read as in 8 minutes).

Score them with `tests/traps/score.sh` (add `held` for the held-out set); the lists are
`traps_*.tsv` (language, text, fair answers, fair words, optional now), converted with
`tsv2jsonl.py`.
