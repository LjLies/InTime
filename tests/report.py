# SPDX-FileCopyrightText: 2026 LjL
# SPDX-License-Identifier: GPL-3.0-or-later

"""Scores every test file and writes tests/RESULTS.md and tests/results/<name>.report.jsonl.

Run from the repository root after `gradle :cli:installDist`:  python3 tests/report.py
"""
import glob, json, os, subprocess, collections

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
os.chdir(ROOT)
os.makedirs("tests/results", exist_ok=True)

GROUPS = [
    ("Final batteries, now (after fixing what they showed)", "tests/final/*.jsonl"),
    ("Development sets (written by subagents, used while developing)", "tests/dev/*.jsonl"),
    ("Probe lists (written by hand, compared by the moment of the expected JSON)", "tests/probes/*.jsonl"),
]

def score(path):
    n = ok = same = 0
    for l in open(path, encoding="utf-8"):
        r = json.loads(l); n += 1; ok += r["pass"]; same += bool(r["pass"] or r.get("same_as_expected", False) or r["got"] == r["expected"])
    return n, ok, same

lines = ["# Results", "",
         "A case passes when the moment our JSON resolves to (with `resolve`, at the case's \"now\") is one of the",
         "fair readings listed (and, with a duration or an end, the end is one of the fair end readings); a case",
         "with nothing usable passes on `{}`. Probe lists have no readings: they pass when our moment equals the",
         "moment of the expected JSON. Per-case reports with our output are in `tests/results/`.", ""]
firsts = sorted(glob.glob("tests/results/*.first-run.report.jsonl"))
if firsts:
    lines += ["## Final batteries, first run (held out)", "",
              "Each battery scored with the library as it was when the battery arrived, before any change made",
              "after seeing it. \"Same JSON moment\" also counts cases where our JSON resolves to the same moment as",
              "the battery's own expected JSON although its listed readings differ (mostly a note with only",
              "\"until\"/\"for\", whose start the spec leaves open: one battery assumed tomorrow at 9:00, we use now).", "",
              "| battery | cases | passed | % | passed or same JSON moment | % |", "|---|---|---|---|---|---|"]
    T = [0, 0, 0]
    for f in firsts:
        n, ok, same = score(f)
        T[0] += n; T[1] += ok; T[2] += same
        lines.append(f"| {os.path.basename(f).split('.')[0]} | {n} | {ok} | {100*ok/n:.1f} | {same} | {100*same/n:.1f} |")
    lines.append(f"| **total** | {T[0]} | {T[1]} | {100*T[1]/T[0]:.1f} | {T[2]} | {100*T[2]/T[0]:.1f} |")
    lines.append("")

for title, pattern in GROUPS:
    files = sorted(glob.glob(pattern))
    if not files:
        continue
    lines += [f"## {title}", "", "| file | cases | passed | % | it | en | de | fr | es | zh |", "|---|---|---|---|---|---|---|---|---|---|"]
    tot = [0, 0]; totl = collections.defaultdict(lambda: [0, 0])
    for f in files:
        name = os.path.basename(f).replace(".jsonl", "")
        out = f"tests/results/{name}.report.jsonl"
        subprocess.run(["./run.sh", "eval", f, "--out", out], capture_output=True, check=True)
        n = ok = 0; per = collections.defaultdict(lambda: [0, 0])
        for l in open(out, encoding="utf-8"):
            r = json.loads(l); n += 1; ok += r["pass"]
            per[r["lang"]][1] += 1; per[r["lang"]][0] += r["pass"]
            totl[r["lang"]][1] += 1; totl[r["lang"]][0] += r["pass"]
        tot[0] += ok; tot[1] += n
        cell = lambda l: f"{per[l][0]}/{per[l][1]}" if per[l][1] else "-"
        lines.append(f"| {name} | {n} | {ok} | {100*ok/n:.1f} | " + " | ".join(cell(l) for l in ["it", "en", "de", "fr", "es", "zh"]) + " |")
    cell = lambda l: f"{totl[l][0]}/{totl[l][1]}" if totl[l][1] else "-"
    lines.append(f"| **total** | {tot[1]} | {tot[0]} | {100*tot[0]/tot[1]:.1f} | " + " | ".join(cell(l) for l in ["it", "en", "de", "fr", "es", "zh"]) + " |")
    lines.append("")
lines += ["## Cases still failing", "", "| id | text | ours | expected |", "|---|---|---|---|"]
for f in sorted(glob.glob("tests/results/*.report.jsonl")):
    if "first-run" in f:
        continue
    for l in open(f, encoding="utf-8"):
        r = json.loads(l)
        if not r["pass"]:
            esc = lambda x: x.replace("|", "\\|")
            lines.append(f"| {r['id']} | {esc(r['text'])} | `{json.dumps(r['got'], ensure_ascii=False)}` | `{json.dumps(r['expected'], ensure_ascii=False)}` |")
lines.append("")
open("tests/RESULTS.md", "w", encoding="utf-8").write("\n".join(lines) + "\n")
print("\n".join(lines))
