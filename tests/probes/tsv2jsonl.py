# SPDX-FileCopyrightText: 2026 LjL
# SPDX-License-Identifier: GPL-3.0-or-later

"""Converts a probe list (lang, text, expected JSON, optional now) to the JSONL test format."""
import json, sys
src, dst = sys.argv[1], sys.argv[2]
with open(dst, "w") as out:
    n = 0
    for line in open(src, encoding="utf-8"):
        if not line.strip() or line.startswith("#"):
            continue
        cols = line.rstrip("\n").split("\t")
        lang, text, exp = cols[0], cols[1], json.loads(cols[2])
        exp = {k: v for k, v in exp.items() if v is not None}
        now = cols[3] if len(cols) > 3 else "2026-12-13T15:20"
        n += 1
        out.write(json.dumps({"id": f"p-{n}", "lang": lang, "text": text, "now": now, "expected": exp}, ensure_ascii=False) + "\n")
