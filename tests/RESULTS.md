# Results

A case passes when the moment our JSON resolves to (with `resolve`, at the case's "now") is one of the
fair readings listed (and, with a duration or an end, the end is one of the fair end readings); a case
with nothing usable passes on `{}`. Probe lists have no readings: they pass when our moment equals the
moment of the expected JSON. Per-case reports with our output are in `tests/results/`.

## Development sets (written by subagents, used while developing)

| file | cases | passed | % | it | en | de | fr | es | zh |
|---|---|---|---|---|---|---|---|---|---|
| dev_a | 172 | 170 | 98.8 | 50/50 | 42/43 | 26/27 | 20/20 | 20/20 | 12/12 |
| dev_b | 174 | 173 | 99.4 | 29/30 | 31/31 | 31/31 | 30/30 | 32/32 | 20/20 |
| dev_c | 201 | 201 | 100.0 | 52/52 | 52/52 | 27/27 | 26/26 | 27/27 | 17/17 |
| dev_d | 200 | 198 | 99.0 | 48/50 | 50/50 | 28/28 | 28/28 | 28/28 | 16/16 |
| **total** | 747 | 742 | 99.3 | 179/182 | 175/176 | 112/113 | 104/104 | 107/107 | 65/65 |

## Probe lists (written by hand, compared by the moment of the expected JSON)

| file | cases | passed | % | it | en | de | fr | es | zh |
|---|---|---|---|---|---|---|---|---|---|
| probes | 322 | 322 | 100.0 | 78/78 | 88/88 | 48/48 | 38/38 | 40/40 | 30/30 |
| probes2 | 147 | 146 | 99.3 | 31/31 | 31/32 | 26/26 | 21/21 | 21/21 | 16/16 |
| probes3 | 85 | 84 | 98.8 | 25/25 | 23/23 | 12/12 | 9/10 | 9/9 | 6/6 |
| **total** | 554 | 552 | 99.6 | 134/134 | 142/143 | 86/86 | 68/69 | 70/70 | 52/52 |

