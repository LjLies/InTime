#!/bin/sh
# SPDX-FileCopyrightText: 2026 LjL
# SPDX-License-Identifier: GPL-3.0-or-later
# Builds the command-line tool and scores all batteries (the held-out traps only with "held")
cd "$(dirname "$0")/../.."
gradle -q :cli:installDist 2>&1 | grep -v Picked
./run.sh eval tests/dev/*.jsonl tests/final/*.jsonl tests/probes/*.jsonl 2>/dev/null | grep "^TOTAL"
./run.sh eval tests/traps/traps_dev.jsonl 2>/dev/null | grep "^TOTAL"
./run.sh eval tests/traps/traps_about.jsonl 2>/dev/null | grep "^TOTAL"
[ "$1" = held ] && ./run.sh eval tests/traps/traps_held.jsonl 2>/dev/null | grep "^TOTAL"
true
