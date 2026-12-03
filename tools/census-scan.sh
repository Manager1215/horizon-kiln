#!/bin/sh
# The coverage scan of the top-300 jars on the Linux PC, in the branch's worktree (run through the gate):
#   sh ~/kiln-runs/ci/gate.sh in-worktree <branch> sh tools/census-scan.sh <out-dir>
# Builds the Java runtime, scans every jar of ~/kiln-runs/census-0.5/jars, writes <out-dir>/scan.json.
set -eu
. "$HOME/kiln-runs/census-0.5/env.sh"
O=${1:?out dir}; mkdir -p "$O"
export TMPDIR=/mnt/hdd2/kiln-tmp/census-scan; mkdir -p "$TMPDIR"
sh tools/build-java.sh > "$O/java.log" 2>&1 || { tail -30 "$O/java.log"; exit 1; }
git log --oneline -1 > "$O/sha.txt"
python3 -I "$HOME/kiln-runs/census-0.5/scanall2.py" "$PWD" "$HOME/kiln-runs/census-0.5/jars" "$O/scan.json" > "$O/scan.log" 2>&1
tail -1 "$O/scan.log"
