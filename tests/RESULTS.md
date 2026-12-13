# Results

A case passes when the moment our JSON resolves to (with `resolve`, at the case's "now") is one of the
fair readings listed (and, with a duration or an end, the end is one of the fair end readings); a case
with nothing usable passes on `{}`. Probe lists have no readings: they pass when our moment equals the
moment of the expected JSON. Per-case reports with our output are in `tests/results/`.

## Final batteries, first run (held out)

Each battery scored with the library as it was when the battery arrived, before any change made
after seeing it. "Same JSON moment" also counts cases where our JSON resolves to the same moment as
the battery's own expected JSON although its listed readings differ (mostly a note with only
"until"/"for", whose start the spec leaves open: one battery assumed tomorrow at 9:00, we use now).

| battery | cases | passed | % | passed or same JSON moment | % |
|---|---|---|---|---|---|
| final_1 | 217 | 208 | 95.9 | 216 | 99.5 |
| final_2 | 225 | 212 | 94.2 | 212 | 94.2 |
| final_3 | 209 | 199 | 95.2 | 199 | 95.2 |
| **total** | 651 | 619 | 95.1 | 627 | 96.3 |

## Final batteries, now (after fixing what they showed)

| file | cases | passed | % | it | en | de | fr | es | zh |
|---|---|---|---|---|---|---|---|---|---|
| final_1 | 217 | 210 | 96.8 | 50/51 | 55/58 | 31/32 | 26/27 | 27/28 | 21/21 |
| final_2 | 225 | 224 | 99.6 | 35/35 | 37/38 | 37/37 | 37/37 | 37/37 | 41/41 |
| final_3 | 209 | 209 | 100.0 | 36/36 | 41/41 | 37/37 | 37/37 | 38/38 | 20/20 |
| **total** | 651 | 643 | 98.8 | 121/122 | 133/137 | 105/106 | 100/101 | 102/103 | 82/82 |

## Development sets (written by subagents, used while developing)

| file | cases | passed | % | it | en | de | fr | es | zh |
|---|---|---|---|---|---|---|---|---|---|
| dev_a | 172 | 171 | 99.4 | 50/50 | 43/43 | 26/27 | 20/20 | 20/20 | 12/12 |
| dev_b | 174 | 173 | 99.4 | 29/30 | 31/31 | 31/31 | 30/30 | 32/32 | 20/20 |
| dev_c | 201 | 200 | 99.5 | 52/52 | 52/52 | 26/27 | 26/26 | 27/27 | 17/17 |
| dev_d | 200 | 198 | 99.0 | 48/50 | 50/50 | 28/28 | 28/28 | 28/28 | 16/16 |
| **total** | 747 | 742 | 99.3 | 179/182 | 176/176 | 111/113 | 104/104 | 107/107 | 65/65 |

## Probe lists (written by hand, compared by the moment of the expected JSON)

| file | cases | passed | % | it | en | de | fr | es | zh |
|---|---|---|---|---|---|---|---|---|---|
| probes | 322 | 322 | 100.0 | 78/78 | 88/88 | 48/48 | 38/38 | 40/40 | 30/30 |
| probes2 | 147 | 146 | 99.3 | 31/31 | 31/32 | 26/26 | 21/21 | 21/21 | 16/16 |
| probes3 | 85 | 84 | 98.8 | 25/25 | 23/23 | 12/12 | 9/10 | 9/9 | 6/6 |
| **total** | 554 | 552 | 99.6 | 134/134 | 142/143 | 86/86 | 68/69 | 70/70 | 52/52 |

## Cases still failing

| id | text | ours | expected |
|---|---|---|---|
| da-120 | heute um halb sechs | `{"day": "today", "clock": "5:30"}` | `{"day": "today", "clock": "5:30"}` |
| b-33 | oggi a otto | `{"in": {"weeks": 1}}` | `{"day": "today", "clock": "8"}` |
| c-118 | eine Viertelstunde lang Medikamente einwirken lassen, in zehn Minuten spülen | `{"duration": {"minutes": 15}}` | `{"in": {"minutes": 10}}` |
| d-49 | una di queste sere dovremmo uscire a cena | `{"part_of_day": "evening"}` | `{}` |
| d-50 | mi sono svegliato alle sette e il caffè era già freddo | `{"clock": "7"}` | `{}` |
| f1-19 | fino a stasera tieni il telefono in silenzioso | `{"until": {"day": "today", "part_of_day": "evening"}}` | `{"until": {"day": "today", "part_of_day": "evening"}}` |
| f1-72 | until friday I'm working from home so remind me to switch the lights | `{"until": {"day": "friday"}}` | `{"until": {"day": "friday"}}` |
| f1-96 | for the next ten minutes keep the tea steeping | `{"duration": {"minutes": 10}}` | `{"duration": {"minutes": 10}}` |
| f1-109 | until six this evening keep the file open | `{"until": {"day": "today", "clock": "6", "part_of_day": "evening"}}` | `{"until": {"day": "today", "clock": "6", "part_of_day": "evening"}}` |
| f1-123 | bis Freitag muss die Arbeit fertig sein | `{"until": {"day": "friday"}}` | `{"until": {"day": "friday"}}` |
| f1-155 | jusqu'à vendredi je suis en télétravail | `{"until": {"day": "friday"}}` | `{"until": {"day": "friday"}}` |
| f1-184 | hasta el viernes estoy teletrabajando | `{"until": {"day": "friday"}}` | `{"until": {"day": "friday"}}` |
| f2-50 | same time next week book the court | `{"in": {"weeks": 1}}` | `{"day": "next week", "same_time": true}` |
| p-61 | the morning after tomorrow | `{"day": "tomorrow", "part_of_day": "morning"}` | `{"day": "the day after tomorrow", "part_of_day": "morning"}` |
| p-67 | le lendemain | `{"day": "tomorrow"}` | `{}` |

