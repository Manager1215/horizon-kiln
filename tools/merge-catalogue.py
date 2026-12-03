"""Merges catalogue-only branches (the try slices) into one: catalogue/tried.json, verified.json and checks.json by mod id.

Several sessions each try a slice of mods and each append to the same three files (and to the snapshot Kiln ships,
kiln/java/kiln/catalogue.json), so every branch after the first conflicts with main. A text merge can't tell the
entries apart; this tool merges by id, three ways (the branch's fork point, the current commit, the branch):

    git merge --no-commit --no-ff origin/<branch>      # conflicts only in the catalogue files
    python3 -I tools/merge-catalogue.py origin/<branch>  # reads HEAD and the branch, writes the 3 files + snapshot
    git add catalogue kiln/java/kiln/catalogue.json && git commit --no-edit

or for several branches at once (each one is merged with `git merge`, the catalogue files resolved, one commit each):

    python3 -I tools/merge-catalogue.py --merge BRANCH [BRANCH...]

A real clash (below) is decided with `--keep ID=ours|theirs` (ours = the commit you are on), given again for each id.

Per mod id: an entry only one side changed (against the fork point) is taken as that side has it. Both sides changed it
differently: the entry that works wins over one recorded as not working (tried.json's result.works, verified.json's
status); two with the same verdict (two slices tried the same mod) keep the one already here; anything else (a verdict
neither side can win, say two different statuses) is a real clash: the tool lists them and exits 1 without writing
anything. checks.json follows tried.json's winner (verified.json's for a mod with no tried entry). The snapshot is regenerated with
tools/catalogue-snapshot.py (it is derived, never merged), and new ids keep the order the branches had them in.

    python3 -I tools/merge-catalogue.py --test      runs tools/merge-catalogue-test.py
"""
import json
import os
import subprocess
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
FILES = ("tried", "verified", "checks")
SNAPSHOT = "kiln/java/kiln/catalogue.json"


NOTES = []  # entries both sides had tried with the same verdict (kept: the current commit's)


class Clash(Exception):
    pass


def works(kind, entry):
    if entry is None:
        return False
    if kind == "tried":
        return bool((entry.get("result") or {}).get("works"))
    if kind == "verified":
        return entry.get("status") == "works"
    return False


def merge_entry(kind, base, ours, theirs, prefer=None, keep=None):
    """-> (entry or None for deleted, "ours" | "theirs"); Clash when neither side can be preferred."""
    if ours == theirs:
        return ours, "ours"
    if theirs == base:
        return ours, "ours"
    if ours == base:
        return theirs, "theirs"
    if keep in ("ours", "theirs"):  # the person merging has decided (--keep ID=ours|theirs)
        return (ours if keep == "ours" else theirs), keep
    if kind == "checks" and prefer in ("ours", "theirs"):
        return (ours if prefer == "ours" else theirs), prefer
    wo, wt = works(kind, ours), works(kind, theirs)
    if wt and not wo:
        return theirs, "theirs"
    if wo and not wt:
        return ours, "ours"
    both_results = kind == "tried" and ours and theirs and ours.get("result") and theirs.get("result")
    if both_results and wo == wt or kind == "verified" and wo and wt:
        # tried twice with the same verdict (two slices overlapped): nothing is lost by keeping the first
        NOTES.append(f"{kind}: {(ours or theirs)['id']}: same verdict on both sides, kept the current commit's")
        return ours, "ours"
    raise Clash("changed on both sides with different verdicts, or neither has one")


def merge_doc(kind, base, ours, theirs, prefer=None, keep=None):
    """Three documents ({..., "mods": [entries with "id"]}); -> (merged document, {id: side}). Raises Clash(list of text)."""
    clashes = []
    for key in sorted(set(ours) | set(theirs) | set(base)):
        if key == "mods":
            continue
        b, o, t = base.get(key), ours.get(key), theirs.get(key)
        if o != t and t != b and o != b:
            clashes.append(f"{kind}: top-level '{key}' changed on both sides")
    index = lambda doc: {m["id"]: m for m in doc.get("mods", [])}
    b_idx, o_idx, t_idx = index(base), index(ours), index(theirs)
    order = [m["id"] for m in ours.get("mods", [])]
    order += [m["id"] for m in theirs.get("mods", []) if m["id"] not in o_idx]
    sides, mods = {}, []
    for mod_id in order:
        try:
            entry, side = merge_entry(kind, b_idx.get(mod_id), o_idx.get(mod_id), t_idx.get(mod_id),
                                      (prefer or {}).get(mod_id), (keep or {}).get(mod_id))
        except Clash as e:
            clashes.append(f"{kind}: {mod_id}: {e}")
            continue
        sides[mod_id] = side
        if entry is not None:
            mods.append(entry)
    if clashes:
        raise Clash(clashes)
    merged = {}
    for key in list(ours) + [k for k in theirs if k not in ours]:
        if key == "mods":
            merged["mods"] = mods
        else:
            o, t, b = ours.get(key), theirs.get(key), base.get(key)
            merged[key] = t if (o == b and key in theirs) else o
    return merged, sides


def merge_all(base, ours, theirs, keep=None):
    """base/ours/theirs: {"tried": doc, "verified": doc, "checks": doc} -> merged, same shape. Raises Clash(list)."""
    clashes, merged, prefer = [], {}, {}
    for kind in FILES:
        try:
            merged[kind], sides = merge_doc(kind, base[kind], ours[kind], theirs[kind],
                                         prefer if kind == "checks" else None, keep)
            if kind in ("tried", "verified"):  # checks.json follows tried.json's winner, else verified.json's
                prefer = {**sides, **prefer} if kind == "verified" else sides
        except Clash as e:
            clashes += e.args[0]
    if clashes:
        raise Clash(clashes)
    return merged


def git(*args, check=True):
    return subprocess.run(["git", *args], cwd=ROOT, capture_output=True, text=True, check=check).stdout


def show(ref, kind):
    return json.loads(git("show", f"{ref}:catalogue/{kind}.json"))


def write(kind, doc):
    (ROOT / "catalogue" / f"{kind}.json").write_text(json.dumps(doc, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")


def merge_ref(ref, keep=None):
    """Merges `ref`'s catalogue files into the working tree (ours = HEAD); -> summary line. Raises Clash."""
    base_ref = git("merge-base", "HEAD", ref).strip()
    NOTES.clear()
    merged = merge_all({k: show(base_ref, k) for k in FILES}, {k: show("HEAD", k) for k in FILES},
                       {k: show(ref, k) for k in FILES}, keep)
    for kind in FILES:
        write(kind, merged[kind])
    code = subprocess.run([sys.executable, "-I", "tools/catalogue-snapshot.py"], cwd=ROOT).returncode
    if code:
        raise SystemExit(f"catalogue-snapshot.py failed ({code})")
    print(f"  {len(NOTES)} entries tried on both sides with the same verdict (kept the first)")
    NOTES.clear()
    return "merged " + ref + ": " + ", ".join(f"{k} {len(merged[k]['mods'])}" for k in FILES)


def main(argv):
    if argv[:1] == ["--test"]:
        return subprocess.run([sys.executable, "-I", str(ROOT / "tools" / "merge-catalogue-test.py")]).returncode
    keep = {}
    while "--keep" in argv:  # --keep ID=ours|theirs: decides a clash for that id (ours = the current commit)
        i = argv.index("--keep")
        mod_id, _, side = argv[i + 1].partition("=")
        keep[mod_id] = side
        del argv[i:i + 2]
    merge = argv[:1] == ["--merge"]
    refs = argv[1:] if merge else argv
    if not refs:
        print(__doc__)
        return 2
    for ref in refs:
        if merge:
            if git("status", "--porcelain", "--untracked-files=no").strip():
                print("uncommitted changes: commit or stash first", file=sys.stderr)
                return 1
            subprocess.run(["git", "merge", "--no-commit", "--no-ff", ref], cwd=ROOT, capture_output=True, text=True)
            other = [f for f in git("diff", "--name-only", "--diff-filter=U").split()
                     if f not in {f"catalogue/{k}.json" for k in FILES} | {SNAPSHOT}]
            if other:
                print(f"{ref}: conflicts outside the catalogue: {other}; merge aborted", file=sys.stderr)
                git("merge", "--abort", check=False)
                return 1
        try:
            print(merge_ref(ref, keep))
        except Clash as e:
            print(f"{ref}: real clashes, nothing written:", *e.args[0], sep="\n  ", file=sys.stderr)
            if merge:
                git("merge", "--abort", check=False)
            return 1
        if merge:
            git("add", "catalogue", SNAPSHOT)
            trailer = os.environ.get("MERGE_CATALOGUE_TRAILER", "")  # e.g. an attribution trailer
            git("commit", "-m", f"Merge {ref} (catalogue merged by id, tools/merge-catalogue.py)" + (f"\n\n{trailer}" if trailer else ""))
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
