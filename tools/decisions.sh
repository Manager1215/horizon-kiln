#!/bin/sh
# The development decisions live one file each in internal/decisions/D-<number>.md (#309), so two pull requests that
# each add a decision never touch the same file: no conflict. This script is the only thing that knows the layout.
#   sh tools/decisions.sh index        one line per decision: file:line:### D-nnn. Title (the old `grep '^### D-'`)
#   sh tools/decisions.sh show <n>     the text of D-<n>
#   sh tools/decisions.sh next         the next free number (the highest in this tree, on any branch of origin and
#                                      among the numbers reserved on this computer, plus one)
#   sh tools/decisions.sh new "Title"  reserves the next number, creates its file with the usual skeleton and prints
#                                      its path. The reservation is a folder under the git common directory, which
#                                      every worktree of this clone shares, so two sessions that start from the same
#                                      main never get the same number (D-248, D-249, D-251 and D-255 were each taken
#                                      two or three times on 2026-11-21). A number that is never used stays a gap.
#   sh tools/decisions.sh build        every decision in order, as the old single file read (to stdout)
#   sh tools/decisions.sh check        each file is named for the decision it holds; no number twice; none missing
# A section heading (`## 2026-11-18: topic`) may be the first line of the first decision under it; `build` keeps it.
set -eu
cd "$(dirname "$0")/.."
dir=internal/decisions
files() { ls "$dir" | grep -E '^D-[0-9]+\.md$' | sort -V | sed "s|^|$dir/|"; }
common=$(git rev-parse --path-format=absolute --git-common-dir 2>/dev/null) || common=
reserved=${common:+$common/kiln-decisions}
numbers() {
  { files | sed -E 's|.*/D-0*([0-9]+)\.md|\1|'
    git for-each-ref --format='%(refname)' refs/remotes/origin 2>/dev/null | while read -r r; do
      git ls-tree --name-only "$r" "$dir/" 2>/dev/null
    done | sed -nE 's|.*/D-0*([0-9]+)\.md|\1|p'
    [ -z "$reserved" ] || ls "$reserved" 2>/dev/null | grep -E '^[0-9]+$'
  } | sort -n | uniq
}
case ${1:-} in
  index) files | xargs grep -n '^### D-';;
  show) n=${2:?usage: decisions.sh show <n>}; cat "$dir/D-$(printf %03d "$n").md";;
  next) echo $(( $(numbers | tail -1) + 1 ));;
  new)
    t=${2:?usage: decisions.sh new \"Title\"}
    git fetch -q origin 2>/dev/null || true
    n=$(( $(numbers | tail -1) + 1 ))
    if [ -n "$reserved" ]; then
      mkdir -p "$reserved"
      until mkdir "$reserved/$n" 2>/dev/null; do n=$((n + 1)); done
    fi
    f="$dir/D-$(printf %03d "$n").md"
    printf '### D-%03d. %s\n- **Decision:** \n- **Why:** \n- **Who:** \n' "$n" "$t" > "$f"
    echo "$f";;
  build) for f in $(files); do cat "$f"; echo; done;;
  check)
    bad=0
    for f in $(files); do
      want=$(basename "$f" .md | sed -E 's/^D-0*//')
      got=$(grep -m1 '^### D-' "$f" | sed -E 's/^### D-0*([0-9]+).*/\1/')
      [ "$want" = "$got" ] || { echo "$f holds D-$got"; bad=1; }
      [ "$(grep -c '^### D-' "$f")" = 1 ] || { echo "$f holds more than one decision"; bad=1; }
    done
    last=$(files | wc -l)
    echo "$last decisions"; exit $bad;;
  *) sed -n '2,9p' "$0" | sed 's/^# \{0,1\}//'; exit 2;;
esac
