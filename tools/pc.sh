#!/bin/sh
# Heavy runs on the Linux PC, from a session's worktree on the Mac (lever 3 of internal/PROCESS-2026-11-21.md):
#   sh tools/pc.sh [--again] test <test>...    the tests: a file of kiln/tests (name[:filter], with its #[ignore]
#                                              tests), lib (the library's), unit (cargo test, the whole workspace)
#   sh tools/pc.sh [--again] try <mod-id>[,<mod-id>...] [entries file]   mods tried in the game (try.sh)
#   sh tools/pc.sh check                       the full checks (check.sh), as the CI runs them
# It runs what is committed: it refuses uncommitted changes, pushes the current branch (never main), runs on the PC in
# one command that waits (for the PC's gate, a pool game build, the run itself), and prints a digest of at most 40
# lines: each step's result, each failed test's first error, each try's verdict and its report's path. Run it in the
# background and read the digest when it ends. It wakes the PC when it sleeps, and survives a dropped ssh or a power
# cut: the run goes on as the systemd user unit kiln-pc-<job> on the PC, the wait resumes, and a run that a power cut
# stopped starts again and skips what its markers say is done (~/kiln-runs/<sha>/: test-<name>.ok, try-<id>.ok or
# .failed, check's <step>.ok). --again plays the named tries or tests again (their markers are removed first).
# On the PC the same file is ~/kiln-runs/pc.sh (tools/ci/install-pc.sh puts it there), run as `pc.sh remote ...`.
set -u
pc=${KILN_PC:-manager@192.168.3.159}
mac=08:bf:b8:75:84:32

# ---------------------------------------------------------------------------------------------------- the PC's side
remote() {
  runs="$HOME/kiln-runs"; ci="$runs/ci"; jobs="$runs/pc-jobs"
  # KILN_CI_BIN: a folder holding pc.sh and every script of tools/ci (to try new ones before installing them).
  bin=${KILN_CI_BIN:-}; self="${bin:-$runs}/pc.sh"; gate="${bin:-$ci}/gate.sh"
  sub=$1; shift
  case $sub in
  start) # kind branch sha [--again] args...: prints the job's id
    kind=$1 branch=$2 sha=$3; shift 3
    again=""; [ "${1:-}" = --again ] && { again=1; shift; }
    [ ! -e "$runs/PC-OFF" ] || { echo "PC-OFF is set (the owner's switch): not starting" >&2; exit 1; }
    id=$(printf '%s' "$kind-$branch-$(echo "$sha" | cut -c1-10)-$(echo "$*" | cksum | cut -d' ' -f1)" | tr -c 'A-Za-z0-9._-' '-' | cut -c1-200)
    d="$jobs/$id"; mkdir -p "$d"
    if systemctl --user -q is-active "kiln-pc-$id.service"; then echo "$id"; exit 0; fi
    if [ -n "$again" ]; then
      case $kind in
        try) for m in $(echo "${1:-}" | tr ',' ' '); do rm -f "$runs/$sha/try-$m.ok" "$runs/$sha/try-$m.failed"; done;;
        test) for t in "$@"; do rm -f "$runs/$sha/test-$(tname "$t").ok"; done;;
      esac
    fi
    rm -f "$d/rc"
    printf '%s\n' "$kind" "$branch" "$sha" "$@" > "$d/args"
    systemctl --user reset-failed "kiln-pc-$id.service" 2>/dev/null
    systemd-run --user --quiet --collect --unit "kiln-pc-$id" -p WorkingDirectory="$HOME" ${bin:+--setenv=KILN_CI_BIN=$bin} sh "$self" remote run "$id" >&2 || exit 1
    echo "$id";;
  run) # id: the job itself, as a systemd user unit
    d="$jobs/$1"
    set --; while IFS= read -r l; do set -- "$@" "$l"; done < "$d/args"
    kind=$1 branch=$2 sha=$3; shift 3
    case $kind in
      try) KILN_SHA=$sha sh "${bin:-$runs}/try.sh" "$branch" "$@";;
      check) sh "${bin:-$runs}/check.sh" "$sha";;
      test) KILN_SHA=$sha sh "$gate" in-worktree "$branch" sh "$self" remote test-wt "$@";;
    esac > "$d/out" 2>&1
    echo $? > "$d/rc.new"; mv "$d/rc.new" "$d/rc"; sync "$d/rc" "$d";;
  wait) # id: until the job ends (0), or 3 when it is gone without an end (a power cut)
    d="$jobs/$1"
    while [ ! -e "$d/rc" ]; do
      if ! systemctl --user -q is-active "kiln-pc-$1.service"; then sleep 2; [ -e "$d/rc" ] || exit 3; fi
      sleep 10
    done;;
  digest) digest "$jobs/$1"; exit "$(cat "$jobs/$1/rc" 2>/dev/null || echo 1)";;
  test-wt) # tests...: in the branch's worktree; one build slot for the Java build and the tests
    exec sh "$gate" build --check --label "test $KILN_REF $*" sh "$self" remote test-slot "$@";;
  test-slot) test_slot "$@";;
  test-one) test_one "$@";;
  *) echo "pc.sh remote: start|run|wait|digest|test-wt" >&2; exit 2;;
  esac
}

tname() { printf '%s' "$1" | sed 's|^kiln/tests/||; s|\.rs$||; s|\.rs:|:|' | tr -c 'A-Za-z0-9._-' '_'; }

first_error() { # log: the first error of a failed run, at most 4 lines
  { grep -E '^test .* FAILED$' "$1" | head -3
    grep -m1 -A2 -E "panicked at|^error(\[E[0-9]+\])?:|^Error:|Exception" "$1"
  } | cut -c1-200 | head -4 | sed 's/^/    /'
}

test_slot() {
  sha=$KILN_SHA wt=$KILN_WT
  out="$runs/$sha"; mkdir -p "$out"
  . "$HOME/.cargo/env"
  export LC_ALL=C.UTF-8 JAVA_HOME="$HOME/.local/jdk-25" KILN_JAVA_HOME="$HOME/.local/jdk-25"
  export PATH="$JAVA_HOME/bin:$PATH"
  export KILN_RESOURCES="$HOME/horizon-resources/26.3" KILN_COVERAGE="$HOME/kiln-stubmods"
  export KILN_TECH_REBORN="$(ls "$HOME"/kiln-stubmods/TechReborn-*.jar 2>/dev/null | head -1)"
  tmproot=$(cat "$ci/tmp-root" 2>/dev/null || echo "$runs/tmp")
  export TMPDIR="$tmproot/test-$sha"; mkdir -p "$TMPDIR"
  for f in "$wt/tools/ci/build-env.sh" "$ci/build-env.sh"; do [ -f "$f" ] && { . "$f"; break; }; done
  echo "$KILN_REF at $sha: $(git log -1 --format=%s)"
  if [ "$(cat target/.kiln-java-sha 2>/dev/null)" != "$sha" ]; then
    start=$(date +%s)
    if sh "$gate" guard "$wt/target" java sh tools/build-java.sh > "$out/test-java.log" 2>&1; then
      echo "$sha" > target/.kiln-java-sha; sync target/.kiln-java-sha; echo "java: ok in $(( $(date +%s) - start ))s"
    else
      echo "java: FAILED in $(( $(date +%s) - start ))s (log: $out/test-java.log)"; first_error "$out/test-java.log"; exit 1
    fi
  fi
  start=$(date +%s)
  if ! sh "$gate" guard "$wt/target" test-build cargo test -p horizon-kiln-mod --no-run -q > "$out/test-build.log" 2>&1; then
    echo "build: FAILED in $(( $(date +%s) - start ))s (log: $out/test-build.log)"; first_error "$out/test-build.log"; exit 1
  fi
  printf '%s\n' "$@" | sh "$gate" tests xargs -P "${KILN_TEST_JOBS:-8}" -I{} sh "$self" remote test-one "$out" {}
  failed=0
  for t in "$@"; do [ -e "$out/test-$(tname "$t").ok" ] || failed=1; done
  rm -rf "$TMPDIR"
  echo "done: $out"
  exit $failed
}

test_one() { # out test
  out=$1 t=$2 n=$(tname "$2")
  [ -e "$out/test-$n.ok" ] && { echo "test $t: ok before (log: $out/test-$n.log)"; return 0; }
  file=${t%%:*}; file=${file#kiln/tests/}; file=${file%.rs}
  filter=""; case $t in *:*) filter=${t#*:};; esac
  case $file in
    unit) set -- cargo test;;
    lib) set -- cargo test -p horizon-kiln-mod --lib -- --include-ignored --nocapture $filter;;
    *) set -- cargo test -p horizon-kiln-mod --test "$file" -- --include-ignored --nocapture $filter;;
  esac
  start=$(date +%s)
  if "$@" > "$out/test-$n.log" 2>&1; then r=ok
  elif grep -q "stuck for 10 s in tick" "$out/test-$n.log"; then
    # a stuck call under load (#306): once more, and said
    mv "$out/test-$n.log" "$out/test-$n.stuck.log"
    if "$@" > "$out/test-$n.log" 2>&1; then r="ok (the second time: stuck for 10 s the first)"; else r="FAILED (stuck for 10 s the first time too)"; fi
  else r=FAILED
  fi
  echo "test $t: $r in $(( $(date +%s) - start ))s (log: $out/test-$n.log)"
  case $r in ok*) touch "$out/test-$n.ok"; sync "$out/test-$n.ok" "$out";; *) first_error "$out/test-$n.log"; return 1;; esac
}

digest() { # job folder
  d=$1; o="$d/out"
  kind=$(head -1 "$d/args" 2>/dev/null)
  [ -e "$o" ] || { echo "no output"; return; }
  case $kind in
  check)
    grep -E '^[a-z-]+: (ok|FAILED|done before)|^only |^done:|PC-OFF|pushed\?|GB free|Kiln: [0-9]|stuck call|^FAILED|^test .*FAILED$|the sweep' "$o" > "$d/digest"
    for s in $(sed -n 's/^\([a-z-]*\): FAILED.*/\1/p' "$o"); do
      log=$(sed -n "s/^$s: FAILED.*(log: \(.*\))$/\1/p" "$o" | head -1)
      [ -n "$log" ] && [ -f "$log" ] && { echo "  $s's first error:"; first_error "$log"; } >> "$d/digest"
    done;;
  try)
    grep -E '^try-|^java:|^game|^done:|busy|PC-OFF|pushed\?|FAILED|gate:' "$o" | grep -v '^\s*$' > "$d/digest"
    for f in $(sed -n 's/^try-\([^:]*\): FAILED.*/\1/p' "$o"); do
      r=$(sed -n "s/^try-$f: FAILED.*(report: \(.*\)report.txt)$/\1report.json/p" "$o" | head -1)
      [ -n "$r" ] && [ -f "$r" ] && grep -o '"error": "[^"]\{3,\}' "$r" | head -1 | cut -c11-170 | sed "s/^/    $f: /" >> "$d/digest"
    done;;
  *) grep -vE '^\s*$' "$o" > "$d/digest";;
  esac
  n=$(wc -l < "$d/digest")
  head -39 "$d/digest"
  [ "$n" -le 39 ] || echo "... $((n - 39)) more lines: $d/digest on the PC"
}

if [ "${1:-}" = remote ]; then shift; remote "$@"; exit $?; fi

# ---------------------------------------------------------------------------------------------------- the Mac's side
usage() { echo "usage: sh tools/pc.sh [--again] test <test>... | try <mod-id>[,...] [entries file] | check" >&2; exit 2; }
again=""; [ "${1:-}" = --again ] && { again=--again; shift; }
kind=${1:-}; [ $# -gt 0 ] && shift
case $kind in
  test) [ $# -ge 1 ] || usage;;
  try) [ $# -ge 1 ] && [ $# -le 2 ] || usage;;
  check) [ $# -eq 0 ] || usage;;
  *) usage;;
esac
for a in "$@"; do case $a in *"'"*|*' '*) echo "pc.sh: no quotes or spaces in arguments: $a" >&2; exit 2;; esac; done
cd "$(git rev-parse --show-toplevel)" || exit 2
branch=$(git symbolic-ref --short -q HEAD) || { echo "pc.sh: not on a branch (detached HEAD)" >&2; exit 2; }
[ "$branch" != main ] || { echo "pc.sh: on main; work on a branch of your own" >&2; exit 2; }
if [ -n "$(git status --porcelain --untracked-files=no)" ]; then
  echo "pc.sh: uncommitted changes; commit them first (the PC runs what is pushed):" >&2
  git status --short --untracked-files=no | head -10 >&2; exit 2
fi
u=$(git status --porcelain | grep -c '^??')
[ "$u" = 0 ] || echo "pc.sh: note: $u untracked files are not part of the run"
sha=$(git rev-parse HEAD)
git push -q origin "HEAD:refs/heads/$branch" 2>&1 || { echo "pc.sh: the push of $branch failed" >&2; exit 2; }

r() { ssh -o ConnectTimeout=10 -o ServerAliveInterval=30 -o ServerAliveCountMax=4 -o BatchMode=yes "$pc" "$@"; }
wake() {
  r true 2>/dev/null && return 0
  if command -v wakeonlan >/dev/null 2>&1; then wakeonlan "$mac" >/dev/null
  else python3 -I -c 'import socket, sys
m = bytes.fromhex(sys.argv[1].replace(":", "")); s = socket.socket(socket.AF_INET, socket.SOCK_DGRAM)
s.setsockopt(socket.SOL_SOCKET, socket.SO_BROADCAST, 1); s.sendto(b"\xff" * 6 + m * 16, ("255.255.255.255", 9))' "$mac"
  fi
  i=0; while [ $i -lt 18 ]; do sleep 10; r true 2>/dev/null && return 0; i=$((i + 1)); done
  return 1
}
# One remote command, again after a dropped ssh (exit 255, or the ssh killed: above 128) or a PC that is asleep, for
# at most about an hour.
rr() {
  n=0
  while :; do
    r "$@"; rc=$?
    [ "$rc" != 255 ] && [ "$rc" -le 128 ] && return "$rc"
    n=$((n + 1)); [ $n -le 20 ] || { echo "pc.sh: the PC does not answer" >&2; return 255; }
    sleep 20; wake || true
  done
}
wake || { echo "pc.sh: the PC does not answer (woken, waited 3 minutes)" >&2; exit 3; }
args=""; for a in "$@"; do args="$args '$a'"; done
# KILN_CI_BIN (a folder on the PC with pc.sh and tools/ci's scripts): new scripts tried before they are installed.
rpc="${KILN_CI_BIN:+KILN_CI_BIN=$KILN_CI_BIN }sh ${KILN_CI_BIN:-~/kiln-runs}/pc.sh"
start="$rpc remote start $kind '$branch' $sha $again$args"
id=$(rr "$start") || exit 3
echo "pc.sh: $kind of $branch at $(echo "$sha" | cut -c1-10) runs on the PC as kiln-pc-$id"
starts=1
while :; do
  rr "$rpc remote wait '$id'"; rc=$?
  case $rc in
    0) break;;
    3) starts=$((starts + 1))
       [ $starts -le 3 ] || { echo "pc.sh: the run stopped 3 times without an end (ssh $pc cat ~/kiln-runs/pc-jobs/$id/out)" >&2; exit 3; }
       echo "pc.sh: the run stopped without an end (a power cut?): starting it again; it skips what is done"
       id=$(rr "$rpc remote start $kind '$branch' $sha$args") || exit 3;;
    *) exit 3;;
  esac
done
rr "$rpc remote digest '$id'"
