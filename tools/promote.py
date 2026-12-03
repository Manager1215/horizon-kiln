#!/usr/bin/env python3
"""Promotes mods tried in the game, by a script, so that the three catalogue records are never written by hand
(D-257, internal/PROCESS-2026-11-21.md lever 6).

    python3 -I tools/promote.py <id>[,<id>...] --results DIR --review FILE [--evidence TEXT]
    python3 -I tools/promote.py --repair

`DIR` is a results folder of `try.sh` (~/kiln-runs/<sha>/, copied beside); `tools/batch-tries.py run` leaves each mod
there once: `try-<id>.ok` (or `.failed`) with `try-<id>/report.json` and the screenshots (a second run, if one was
asked for, is `try-<id>.run1*` and is not looked at: the nightly `mod-tries` job replays every working mod, D-269). For
each id:

- the try failed: `catalogue/tried.json` gets `works: false` with the first error line of its report (`why`);
- it passed, with at least one screenshot, and the review file has the id's line: the three records are written
  together: the `tried.json` result (date, the commit tried, Horizon's build, the evidence), the `verified.json` entry
  (`status: works`, `checked.kiln: main`) and the `checks.json` entry (the feature, the pinned jar with its SHA-256,
  its checks, the try); then the catalogue's snapshot for Kiln (kiln/java/kiln/catalogue.json) is generated again and
  `catalogue/hand-checks.py --check` runs;
- anything else (no verdict, no screenshot, no review line, no entry in tried.json) is
  refused: nothing is written for that id, and the exit status is 1.

The review file is JSON, written by whoever looked at the screenshots: {"<id>": "<what was seen>"} or
{"<id>": {"evidence": "...", "works": "...", "note": "..."}}. `evidence` goes to `tried.json` (what the try showed
and the screenshot read), `works` is the one or two sentences the site shows (default: the entry's `feature`), `note`
is the site's note (default: "From Modrinth, unchanged; data only ..." by the entry's kind).

The commit written is the one Kiln was built from: the report's commit; when that is a branch's (it is gone with the
branch once the pull request is squashed), the commit of main it grew from, if Kiln's own files are the same on both (the generated catalogue snapshot aside).
It is never "PENDING".

`--decline FILE` records mods whose try passed but does not show the mod's own feature (works: false, with the reason).

`--repair` fixes what a hand edit left wrong, for every mod: a "PENDING" commit becomes the commit of main that
merged the record (found in the history of tried.json); a `checked.kiln` that is not "main" or a released version
hand-checks.py can stand behind becomes "main"; a mod marked working with no entry in checks.json gets it from
tried.json. Then the same snapshot and hand-checks run, and it fails while any file still says "PENDING".
"""
import argparse
import datetime
import json
import re
import subprocess
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
ROOT = HERE.parent
# What a player of a release runs (catalogue/hand-checks.py's RUNTIME): the same at two commits, the same Kiln.
RUNTIME = ["kiln/src", "kiln/java", "kiln/java-gen", "kiln/lib", "kiln/mixins", "kiln/Cargo.toml",
           "kiln/compatibility.json", "Cargo.lock"]
FILES = ("tried", "verified", "checks")
BY = "kiln/proof.py on the Linux PC"


class Refused(Exception):
    pass


def load(path):
    return json.loads(Path(path).read_text(encoding="utf-8"))


def dump(path, data):
    Path(path).write_text(json.dumps(data, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")


class Catalogue:
    """tried.json, verified.json and checks.json of a checkout, written back together."""

    def __init__(self, root):
        self.root = Path(root)
        self.docs = {name: load(self.root / "catalogue" / f"{name}.json") for name in FILES}

    def mods(self, name):
        return self.docs[name]["mods"]

    def find(self, name, mod_id):
        return next((m for m in self.mods(name) if m["id"] == mod_id), None)

    def put(self, name, entry):
        mods = self.mods(name)
        for i, m in enumerate(mods):
            if m["id"] == entry["id"]:
                mods[i] = entry
                return
        mods.append(entry)

    def save(self):
        for name in FILES:
            dump(self.root / "catalogue" / f"{name}.json", self.docs[name])

    def pending(self):
        return [name for name in FILES if "PENDING" in json.dumps(self.docs[name])]


def git(root, *args):
    return subprocess.run(["git", "-C", str(root), *args], capture_output=True, text=True)


def full_commit(root, short):
    """The commit Kiln was built from, for the records: `short` (a report's), or, if it is a branch's, the commit of
    main it grew from when Kiln's own files are the same on both (the branch's own commits don't outlive it)."""
    r = git(root, "rev-parse", "--verify", "--quiet", short + "^{commit}")
    if r.returncode != 0:
        raise Refused(f"{short} is not a commit of this repository (fetch the branch the try ran on)")
    full = r.stdout.strip()
    for main in ("origin/main", "main"):
        if git(root, "rev-parse", "--verify", "--quiet", main).returncode != 0:
            continue
        if git(root, "merge-base", "--is-ancestor", full, main).returncode == 0:
            return full
        base = git(root, "merge-base", full, main).stdout.strip()
        if base and git(root, "diff", "--quiet", base, full, "--", *RUNTIME,
                                              ":(exclude)kiln/java/kiln/catalogue.json").returncode == 0:
            return base
        break
    return full


def expectation_error(folder, mod_id):
    """What a failed expectation said, from the try's proof log (its AssertionError carries the whole result): the
    first expectation that was not met, in a line; None when the log has none."""
    import ast
    for log in sorted(Path(folder).glob("*.proof.log")) if folder and Path(folder).is_dir() else []:
        for line in log.read_text(errors="replace").splitlines():
            if not line.startswith("AssertionError: {"):
                continue
            try:
                results = ast.literal_eval(line[len("AssertionError: "):])
            except (ValueError, SyntaxError):
                continue
            for e in results.get("expected", []):
                if e.get("ok"):
                    continue
                craft = e.get("craft")
                if craft:
                    why = craft.get("error") or ("the grid is set and the result slot stays empty: the game does not "
                                                 "match the recipe" if craft.get("result_slot") is None
                                                 else f"the result slot shows {craft['result_slot']}, not {craft.get('makes')}")
                    return f"crafting {e.get('crafted')}: {why}"
                return "an expectation was not met: " + json.dumps({k: v for k, v in e.items() if k != "ok"})[:200]
            for name, v in (results.get("structures_not_counted") or {}).items():
                return f"{name} was not counted: {v.get('why')}"[:300]
    return None


def first_error(report, mod_id, folder=None):
    """The first error line of a failed try's report (what an unmet expectation said, when the log has it)."""
    detail = expectation_error(folder, mod_id)
    if detail:
        return detail
    mod = (report.get("mods") or {}).get(mod_id) or {}
    candidates = [(mod.get("proof") or {}).get("error"), (mod.get("game") or {}).get("error")]
    candidates += list((mod.get("proof") or {}).get("crashes") or []) + list((mod.get("game") or {}).get("crashes") or [])
    candidates += list(report.get("problems") or [])
    for c in candidates:
        if c:
            line = str(c).strip().splitlines()[0]
            return line[:300]
    return "the try failed (no error line in its report)"


def read_run(results, mod_id, suffix=""):
    """('ok'|'failed'|None, the report) of one run of a mod in a results folder."""
    base = Path(results)
    state = "ok" if (base / f"try-{mod_id}{suffix}.ok").is_file() else \
        "failed" if (base / f"try-{mod_id}{suffix}.failed").is_file() else None
    report = {}
    path = base / f"try-{mod_id}{suffix}" / "report.json"
    if path.is_file():
        report = load(path)
    return state, report


def screenshots(results, mod_id, report):
    folder = Path(results) / f"try-{mod_id}"
    names = ((report.get("mods") or {}).get(mod_id, {}).get("proof") or {}).get("screenshots") or []
    return [n for n in names if (folder / n).is_file()]


def review_of(review, mod_id):
    line = (review or {}).get(mod_id)
    if isinstance(line, str):
        line = {"evidence": line}
    if not isinstance(line, dict) or not str(line.get("evidence", "")).strip():
        return None
    return line


def horizon_of(cat, override):
    if override:
        return override
    dated = [(m["result"].get("date") or "", m["result"]["horizon"]) for m in cat.mods("tried")
             if (m.get("result") or {}).get("horizon") and "PENDING" not in m["result"].get("commit", "")]
    return max(dated)[1] if dated else ""


def default_note(entry):
    kind = entry.get("kind") or ""
    if "structures" in kind:
        return "From Modrinth, unchanged; a new world needed (structures generate with new chunks)"
    if kind == "recipes":
        return "From Modrinth, unchanged; data only (recipes)"
    if "data only" in kind:
        return "From Modrinth, unchanged; data only (%s)" % kind.replace(", data only", "")
    return "From Modrinth, unchanged"


def site_id(mod_id):
    """The catalogue's id (lowercase letters, digits, dashes: hand-checks.py): a Modrinth slug's underscores become dashes."""
    return mod_id.replace("_", "-")


def verified_entry(entry, line, commit, date, horizon):
    slug = entry.get("modrinth") or entry["id"]
    out = {"id": site_id(entry["id"]), "modrinth": slug, "name": entry.get("name", entry["id"]), "version": entry.get("version", ""),
           "status": "works", "works": line.get("works") or entry["feature"],
           "url": f"https://modrinth.com/mod/{slug}",
           "checked": {"kiln": "main", "commit": commit, "date": date, "horizon": horizon, "by": BY}}
    if entry.get("softOff"):
        out["softOff"] = entry["softOff"]
    out["note"] = line.get("note") or default_note(entry)
    return out


def checks_entry(entry):
    out = {k: entry[k] for k in ("id", "feature", "jar", "checks", "proof") if k in entry}
    out["id"] = site_id(entry["id"])
    return out


def promote_one(cat, mod_id, results, review, root, horizon, today):
    """Writes the records of one mod, or raises Refused. Returns 'works' or 'failed'."""
    entry = cat.find("tried", mod_id)
    if entry is None:
        raise Refused("no entry in catalogue/tried.json (tools/batch-tries.py adds them)")
    state, report = read_run(results, mod_id)
    if state is None:
        raise Refused(f"no try-{mod_id}.ok or .failed in {results} (the try did not reach a verdict)")
    date = today
    if str(report.get("time", ""))[:8].isdigit():
        t = report["time"][:8]
        date = f"{t[:4]}-{t[4:6]}-{t[6:8]}"
    if state == "failed":
        result = {"tried": True, "date": date, "kiln": "main", "commit": full_commit(root, report.get("commit") or "HEAD"),
                  "horizon": horizon, "works": False,
                  "why": "Tried in the game by the batch: "
                  + first_error(report, mod_id, Path(results) / f"try-{mod_id}")}
        entry["result"] = result
        cat.put("tried", entry)
        return "failed"
    if not screenshots(results, mod_id, report):
        raise Refused("no screenshot in its report to have been read")
    line = review_of(review, mod_id)
    if line is None:
        raise Refused("no review line (the screenshot read's sentence) for it")
    commit = full_commit(root, report.get("commit") or "")
    entry["result"] = {"tried": True, "date": date, "kiln": "main", "commit": commit, "horizon": horizon,
                       "works": True, "evidence": line["evidence"].strip()}
    cat.put("tried", entry)
    cat.put("verified", verified_entry(entry, line, commit, date, horizon))
    cat.put("checks", checks_entry(entry))
    return "works"


def run(cmd, root):
    r = subprocess.run(cmd, cwd=root, capture_output=True, text=True)
    return r.returncode, (r.stdout + r.stderr).strip()


def finish(cat, root, verify=True):
    """Writes the files, the snapshot and the hand checks' verdict; False (with the reasons printed) when not clean."""
    cat.save()
    clean = True
    if cat.pending():
        print("PENDING is still written in: " + ", ".join(f"catalogue/{n}.json" for n in cat.pending()), file=sys.stderr)
        clean = False
    if verify:
        for cmd in (["python3", "-I", "tools/catalogue-snapshot.py"], ["python3", "-I", "catalogue/hand-checks.py", "--check"]):
            code, out = run(cmd, root)
            print(out)
            if code != 0:
                print(f"FAILED: {' '.join(cmd)} exited {code}", file=sys.stderr)
                clean = False
    return clean


def repair_pending(cat, root):
    """A "PENDING" commit becomes the commit of main that merged the record, from the history of tried.json."""
    wanted = {m["id"] for m in cat.mods("tried") if "PENDING" in json.dumps(m.get("result") or {})}
    wanted |= {m["id"] for m in cat.mods("verified") if "PENDING" in json.dumps(m.get("checked") or {})}
    if not wanted:
        return 0
    found = {}
    log = git(root, "log", "--first-parent", "--reverse", "--format=%H", "-n", "60", "--", "catalogue/tried.json").stdout.split()
    for sha in log:
        shown = git(root, "show", f"{sha}:catalogue/tried.json")
        if shown.returncode != 0:
            continue
        try:
            mods = json.loads(shown.stdout)["mods"]
        except ValueError:
            continue
        for m in mods:
            if m["id"] in wanted and m["id"] not in found and "PENDING" in json.dumps(m.get("result") or {}):
                found[m["id"]] = sha
    for mod_id, sha in found.items():
        t = cat.find("tried", mod_id)
        if t and "PENDING" in json.dumps(t.get("result") or {}):
            t["result"]["commit"] = sha
            if t["result"].get("kiln", "").startswith("main") or t["result"].get("kiln", "").startswith("kiln/"):
                t["result"]["kiln"] = "main"
        v = cat.find("verified", mod_id)
        if v and "PENDING" in json.dumps(v.get("checked") or {}):
            v["checked"]["commit"] = sha
            v["checked"]["kiln"] = "main"
    missing = sorted(wanted - set(found))
    if missing:
        print("no commit found for: " + ", ".join(missing), file=sys.stderr)
    return len(found)


def repair_layers(cat, root):
    """checked.kiln that hand-checks.py can't stand behind (not main, not a release's own commit) becomes main."""
    code, out = run(["python3", "-I", "catalogue/hand-checks.py", "--check"], root)
    ids = set(re.findall(r"^problem: (\S+): checked\.kiln ", out, re.M))
    for mod_id in ids:
        v = cat.find("verified", mod_id)
        if v and v.get("checked"):
            v["checked"]["kiln"] = "main"
    return len(ids)


def repair_checks(cat):
    have = {m["id"] for m in cat.mods("checks")}
    added = []
    for v in cat.mods("verified"):
        if v.get("status") in ("works", "in-development") and not v.get("queued") and v["id"] not in have:
            t = cat.find("tried", v["id"]) or cat.find("tried", v.get("modrinth") or "")
            if t and t.get("jar"):
                cat.put("checks", checks_entry(t))
                added.append(v["id"])
    return added


def main(argv=None, root=ROOT):
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("ids", nargs="?", help="mod ids, comma separated")
    ap.add_argument("--results", help="the results folder of try.sh (with the runs batch-tries.py left)")
    ap.add_argument("--review", help="JSON file: the screenshot read's sentence of each mod")
    ap.add_argument("--evidence", help="the sentence for the one id given (instead of --review)")
    ap.add_argument("--horizon", help="Horizon's build (default: the newest record's)")
    ap.add_argument("--date", help="YYYY-MM-DD when the report has no time (default: today)")
    ap.add_argument("--decline", help="JSON file {id: reason}: a try that passed but whose mod's feature it does not "
                    "show (the recipe of a data pack whose feature is more): tried.json gets works: false and the reason")
    ap.add_argument("--repair", action="store_true", help="fix PENDING commits, layers and missing checks")
    ap.add_argument("--no-verify", action="store_true", help="skip the snapshot and hand-checks (tests)")
    args = ap.parse_args(argv)
    root = Path(root)
    cat = Catalogue(root)
    today = args.date or datetime.date.today().isoformat()
    if args.repair:
        print("PENDING resolved: %d" % repair_pending(cat, root))
        print("layers set to main: %d" % repair_layers(cat, root))
        print("checks entries added: %s" % ", ".join(repair_checks(cat)))
        return 0 if finish(cat, root, not args.no_verify) else 1
    if args.decline:
        for mod_id, reason in load(args.decline).items():
            entry = cat.find("tried", mod_id)
            if entry is None:
                print(f"{mod_id}: no entry in tried.json", file=sys.stderr)
                return 1
            state, report = read_run(args.results, mod_id) if args.results else (None, {})
            entry["result"] = {"tried": True, "date": today, "kiln": "main",
                               "commit": full_commit(root, report.get("commit") or "HEAD"),
                               "horizon": horizon_of(cat, args.horizon), "works": False, "why": reason}
            cat.put("tried", entry)
        return 0 if finish(cat, root, not args.no_verify) else 1
    if not args.ids or not args.results:
        ap.error("ids and --results (or --repair)")
    ids = [i for i in args.ids.split(",") if i]
    review = load(args.review) if args.review else {}
    if args.evidence:
        if len(ids) != 1:
            ap.error("--evidence is for one id; use --review")
        review[ids[0]] = args.evidence
    horizon = horizon_of(cat, args.horizon)
    done, refused = {}, {}
    for mod_id in ids:
        try:
            done[mod_id] = promote_one(cat, mod_id, args.results, review, root, horizon, today)
        except Refused as why:
            refused[mod_id] = str(why)
    for mod_id, state in done.items():
        print(f"{mod_id}: {state}")
    for mod_id, why in refused.items():
        print(f"{mod_id}: REFUSED, {why}", file=sys.stderr)
    clean = finish(cat, root, not args.no_verify and bool(done))
    print("promoted %d, failed %d, refused %d" % (list(done.values()).count("works"), list(done.values()).count("failed"), len(refused)))
    return 0 if clean and not refused else 1


if __name__ == "__main__":
    sys.exit(main())
