#!/bin/sh
# SPDX-FileCopyrightText: 2026 LjL
# SPDX-License-Identifier: GPL-3.0-or-later
# Builds, then scores the given test files and prints the failures compactly.
cd "$(dirname "$0")"
gradle --console=plain -q :cli:installDist 2>&1 | grep -v "^w:\|Picked up"
./run.sh eval "$@" --fails 2>&1 | grep -v "Picked up" | python3 -c "
import sys,json
for l in sys.stdin:
  if l.startswith('{'):
    r=json.loads(l); print(r['id'],r['lang'],'|',r['text'],'| now',r['now'][5:],'\n   got',json.dumps(r['got'],ensure_ascii=False),r['start'],r['end'],'\n   exp',json.dumps(r['expected'],ensure_ascii=False),r['readings'][:3],r['end_readings'])
  else: print(l,end='')"
