"""Scores every test file and writes tests/RESULTS.md and tests/results/<name>.report.jsonl.

Run from the repository root after `gradle :cli:installDist`:  python3 tests/report.py
"""
import glob, json, os, subprocess, collections

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
os.chdir(ROOT)
os.makedirs("tests/results", exist_ok=True)

GROUPS = [
    ("Final batteries (held out, written by three subagents after the library worked)", "tests/final/*.jsonl"),
    ("Development sets (written by subagents, used while developing)", "tests/dev/*.jsonl"),
    ("Probe lists (written by hand, compared by the moment of the expected JSON)", "tests/probes/*.jsonl"),
]

lines = ["# Results", "",
         "A case passes when the moment our JSON resolves to (with `resolve`, at the case's \"now\") is one of the",
         "fair readings listed (and, with a duration or an end, the end is one of the fair end readings); a case",
         "with nothing usable passes on `{}`. Probe lists have no readings: they pass when our moment equals the",
         "moment of the expected JSON. Per-case reports with our output are in `tests/results/`.", ""]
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
open("tests/RESULTS.md", "w", encoding="utf-8").write("\n".join(lines) + "\n")
print("\n".join(lines))
