#!/bin/sh
# Runs the command-line tool (build it first with: gradle :cli:installDist)
exec "$(dirname "$0")/cli/build/install/cli/bin/cli" "$@"
