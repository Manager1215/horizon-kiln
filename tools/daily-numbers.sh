#!/bin/sh
# The day's numbers that a command can read without a model (internal/PROCESS-2026-11-21.md, section 4), as one line of
# tab-separated key=value fields. It reads the PC's own state, so it runs on the PC:
#   ssh manager@192.168.3.159 'sh -s' < tools/daily-numbers.sh            print the line
#   ... 'sh -s -- --append notes/daily-numbers.tsv' < tools/daily-numbers.sh    and append it to a file there
# Fields: date; works (mods with status works in catalogue/verified.json on origin/main) and works_gain (since
# midnight: against the last commit of main before today); tried_works / tried_fails / tried_untried (catalogue/tried.json);
# checks / checks_failed (the PC's CI checks that ended today: kiln-ci-job-* units' journal, else the check logs);
# jobs (each daily job's last exit: nightly:0,...); io_full_worst / io_some_worst (the day's highest five-minute pressure
# in percent, from ci/pressure.log) and cpu_some_worst; game_builds (horizon-mods*/ folders) and game_gb (those and
# game-src*/); free_gb (each disk). Token numbers are counted elsewhere (the session hooks).
# The folders' sizes cost a minute of disk reads: cached for 6 hours (~/kiln-runs/ci/daily-numbers.du); --fast skips them.
set -u
runs="$HOME/kiln-runs"
ci="$runs/ci"
clone="$runs/clone"
today=$(date +%F)
fast=""; append=""
while [ $# -gt 0 ]; do
  case $1 in --fast) fast=1;; --append) shift; append=${1:?--append <file>};; esac
  shift
done

# works and tried, from main's files (the clone is main's newest, fetched here, a failed fetch is not fatal).
timeout 30 git -C "$clone" fetch -q origin main 2>/dev/null
base=$(git -C "$clone" rev-list -1 --before="$today 00:00" origin/main 2>/dev/null)
count_works() { # <rev>: how many mods work in verified.json at that revision, or ?
  git -C "$clone" show "$1:catalogue/verified.json" 2>/dev/null | python3 -I -c \
    'import json,sys;print(sum(m.get("status")=="works" for m in json.load(sys.stdin)["mods"]))' 2>/dev/null || echo '?'
}
works=$(count_works origin/main)
before=$([ -n "$base" ] && count_works "$base" || echo '?')
case $works$before in *\?*) gain='?';; *) gain=$((works - before));; esac
tried=$(git -C "$clone" show origin/main:catalogue/tried.json 2>/dev/null | python3 -I -c '
import json, sys
w = f = u = 0
for m in json.load(sys.stdin)["mods"]:
    r = (m.get("result") or {}).get("works")
    if r is True: w += 1
    elif r is False: f += 1
    else: u += 1
print(w, f, u)' 2>/dev/null || echo '? ? ?')
set -- $tried; t_w=$1 t_f=$2 t_u=$3

# CI checks that ended today: the units' journal (job.sh says "passed", "failed at <step>", "error: ..." or "gave up").
j=$(journalctl --user --since "$today 00:00" --no-pager -o cat -u 'kiln-ci-job-*' 2>/dev/null | grep -E ': (passed|failed at|error:|gave up)')
if [ -n "$j" ] || journalctl --user -n 1 --no-pager >/dev/null 2>&1; then
  c_run=$(printf '%s\n' "$j" | grep -c .)
  c_bad=$(printf '%s\n' "$j" | grep -cE ': (failed at|error:|gave up)')
else
  c_run='?'; c_bad='?'
fi

jobs=""
for job in nightly catalogue-dev rel-proofs mod-tries gc sweep mutants hand-checks mod-checks; do
  e=$(awk '{print $NF}' "$ci/daily/$job.last" 2>/dev/null)
  jobs="$jobs,$job:${e:--}"
done
jobs=${jobs#,}

# The pressure log's day: the highest five-minute io-full, io-some and cpu-some (columns of tools/ci/pressure.sh).
worst=$(awk -F'\t' -v d="$today" 'index($1, d) == 1 {
    split($3, c, " "); split($4, i, " ")
    if (c[2] + 0 > cs) cs = c[2] + 0
    if (i[2] + 0 > is) is = i[2] + 0
    if (i[4] + 0 > ifull) ifull = i[4] + 0
    n++ } END { if (n) printf "%.2f %.2f %.2f", ifull, is, cs; else printf "? ? ?" }' "$ci/pressure.log" 2>/dev/null || echo "? ? ?")
set -- $worst; io_full=$1 io_some=$2 cpu_some=$3

builds=$(ls -d "$runs"/horizon-mods*/ 2>/dev/null | grep -c .)
du_cache="$ci/daily-numbers.du"
gb='?'
if [ -f "$du_cache" ] && [ $(( $(date +%s) - $(stat -c %Y "$du_cache") )) -lt 21600 ]; then gb=$(cat "$du_cache")
elif [ -z "$fast" ]; then
  kb=$(nice -n 19 ionice -c3 du -sk "$runs"/horizon-mods*/ "$runs"/game-src*/ 2>/dev/null | awk '{s += $1} END {print s + 0}')
  gb=$(( kb / 1048576 )); echo "$gb" > "$du_cache"
fi

free=$(df -BG --output=target,avail / /mnt/ssd1 /mnt/hdd2 /mnt/hdd3 2>/dev/null | awk 'NR > 1 {sub(/G$/, "", $2); printf "%s%s:%s", (n++ ? "," : ""), $1, $2}')

line=$(printf 'date=%s\tworks=%s\tworks_gain=%s\ttried_works=%s\ttried_fails=%s\ttried_untried=%s\tchecks=%s\tchecks_failed=%s\tjobs=%s\tio_full_worst=%s\tio_some_worst=%s\tcpu_some_worst=%s\tgame_builds=%s\tgame_gb=%s\tfree_gb=%s' \
  "$today" "$works" "$gain" "$t_w" "$t_f" "$t_u" "$c_run" "$c_bad" "$jobs" "$io_full" "$io_some" "$cpu_some" "$builds" "$gb" "$free")
echo "$line"
[ -z "$append" ] || { mkdir -p "$(dirname "$append")" && echo "$line" >> "$append"; }
