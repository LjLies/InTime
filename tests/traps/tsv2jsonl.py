# SPDX-FileCopyrightText: 2026 LjL
# SPDX-License-Identifier: GPL-3.0-or-later

"""Converts a traps list to the JSONL test format.

Columns: lang, text, the fair answers as JSON separated by " || " ({} for no time), and the fair
"words said" separated by " || " (empty for none). The time is always now = 2026-12-13T18:57,
a Sunday, unless a fifth column gives another.
"""
import json, sys
src, dst, prefix = sys.argv[1], sys.argv[2], sys.argv[3]
with open(dst, "w") as out:
    n = 0
    for line in open(src, encoding="utf-8"):
        if not line.strip() or line.startswith("#"):
            continue
        cols = line.rstrip("\n").split("\t") + ["", ""]
        lang, text, alts, words = cols[0], cols[1], cols[2], cols[3]
        now = cols[4] or "2026-12-13T18:57"
        n += 1
        out.write(json.dumps({"id": f"{prefix}-{n}", "lang": lang, "text": text, "now": now,
            "alts": [json.loads(a) for a in alts.split(" || ")],
            "words": [w.strip() for w in words.split(" || ")]}, ensure_ascii=False) + "\n")
