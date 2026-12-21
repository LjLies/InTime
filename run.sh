#!/bin/sh
# SPDX-FileCopyrightText: 2026 LjL
# SPDX-License-Identifier: GPL-3.0-or-later
# Runs the command-line tool (build it first with: gradle :cli:installDist)
export LC_ALL=C.UTF-8
export JAVA_OPTS="${JAVA_OPTS:-} -Dfile.encoding=UTF-8 -Dsun.jnu.encoding=UTF-8"
exec "$(dirname "$0")/cli/build/install/cli/bin/cli" "$@"
