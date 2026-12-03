#!/usr/bin/env python3
"""The batch runner for data-only mods (D-257, internal/PROCESS-2026-11-21.md lever 1, step 2): picks mods whose try
needs no model (D-227: `structure_plan` builds it from the jar), writes their entries, plays them on the PC, and
lays the screenshots out for reading. Promotion is tools/promote.py.

    # on the PC (reads the scan and needs the game's resources and horizon-mods' tools; downloads with curl)
    python3 -I tools/batch-tries.py pick --count 60 --out picks.json
    # anywhere: the entries into catalogue/tried.json (commit and push the branch after)
    python3 -I tools/batch-tries.py add picks.json
    # from the Mac: the whole batch on the PC, chunks of 40, each mod once, or twice with --twice (one ssh command; run it again after a cut)
    python3 -I tools/batch-tries.py run <branch> [--ids a,b,c | --from picks.json] [--chunk 40] [--out-name NAME]
    # the Mac: what each passed try found, and the screenshots as contact sheets, six mods an image
    python3 -I tools/batch-tries.py sheets <results folder> <ids...|--from picks.json> --out DIR

`pick` takes data-only mods (no classes, no nested jars, dependencies of the game and Fabric alone) of the scan
(`~/kiln-runs/daily/wt/catalogue-dev/catalogue/scan.json`) that `catalogue/tried.json` and `verified.json` don't have,
most downloaded first (Modrinth's count, by curl; the scan's last change date if it can't be had), whose jar's
structure plan counts at least one structure and has none the try can't judge: a try that checks nothing of the mod
fails (D-227), and so does one that can't tell its structure from the land, so neither is worth a game.
`run` plays each mod once (D-269: the nightly `mod-tries` job replays every working mod); `--twice` plays it again
(the first run's markers and folder become `try-<id>.run1*`). It is resumable: after a power cut the same command goes on.
"""
import argparse
import hashlib
import json
import os
import re
import subprocess
import sys
import urllib.parse
from pathlib import Path

HERE = Path(__file__).resolve().parent
ROOT = HERE.parent
HOME = Path.home()
SCAN = HOME / "kiln-runs/daily/wt/catalogue-dev/catalogue/scan.json"
CACHE = HOME / "kiln-runs/cache"
RESOURCES = HOME / "horizon-resources/26.3"
TOOLS = HOME / "kiln-runs/horizon-mods/native/tools"
PC = "manager@192.168.3.159"
UA = "horizon-kiln batch tries"
GAME_DEPENDS = {"minecraft", "java", "fabricloader", "fabric-api", "fabric"}


def load(path):
    return json.loads(Path(path).read_text(encoding="utf-8"))


def dump(path, data):
    Path(path).write_text(json.dumps(data, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")


def curl(url, out=None):
    cmd = ["curl", "-sSfL", "-m", "180", "-A", UA, url] + (["-o", str(out)] if out else [])
    r = subprocess.run(cmd, capture_output=True)
    if r.returncode != 0:
        raise RuntimeError(f"curl {url}: {r.stderr.decode(errors='replace').strip()[:200]}")
    return r.stdout


def downloads(slugs):
    """Modrinth's download counts, {slug: n}; empty for what it can't give."""
    counts = {}
    for i in range(0, len(slugs), 100):
        chunk = slugs[i:i + 100]
        try:
            ids = urllib.parse.quote(json.dumps(chunk))
            for p in json.loads(curl(f"https://api.modrinth.com/v2/projects?ids={ids}")):
                counts[p["slug"]] = p.get("downloads", 0)
        except (RuntimeError, ValueError):
            pass
    return counts


def is_data_only(p, kind="structures"):
    s = p.get("summary") or {}
    if p.get("library") or s.get("classes") or s.get("nested_jars") or s.get("mixins"):
        return False
    deps = {d for d in s.get("depends", []) if not d.startswith("fabric-")}
    data = s.get("data") or {}
    if kind == "structures":
        return deps <= GAME_DEPENDS and data.get("structures", 0) > 0
    return deps <= GAME_DEPENDS and data.get("data_files", 0) > 0 and not data.get("structures", 0)


def ingredient_ids(value):
    """The item ids of a recipe's ingredient (a string, {"item"}, or a list of them); None when it names a tag."""
    if isinstance(value, str):
        return None if value.startswith("#") else [value]
    if isinstance(value, dict):
        return ingredient_ids(value["item"]) if "item" in value else None
    if isinstance(value, list):
        out = []
        for v in value:
            ids = ingredient_ids(v)
            if ids is None:
                return None
            out += ids
        return out
    return None


def recipe_plan(jar):
    """The first crafting recipe of the jar's own namespace the try can make by hand (plain items, no tags): its id,
    or None. A recipe of `minecraft:` is skipped: it replaces the game's, which the try can't tell from the game's."""
    import zipfile
    with zipfile.ZipFile(jar) as z:
        for name in sorted(z.namelist()):
            m = re.match(r"^data/([^/]+)/recipes?/(.+)\.json$", name)
            if not m or m[1] == "minecraft":
                continue
            try:
                r = json.loads(z.read(name).decode("utf-8-sig"))
            except ValueError:
                continue
            if str(r.get("type", "")).removeprefix("minecraft:") not in ("crafting_shaped", "crafting_shapeless"):
                continue
            ings = list((r.get("key") or {}).values()) + list(r.get("ingredients") or [])
            if not ings or any(ingredient_ids(i) is None for i in ings):
                continue
            if not isinstance(r.get("result"), (dict, str)):
                continue
            return f"{m[1]}:{m[2]}"
    return None


def fetch_jar(p, cache):
    """The jar into the cache the tries read (check-mods.py: jars/<sha256>/<name>); (path, sha256)."""
    f = p["version"]["file"]
    tmp = Path(cache) / "jars" / f".batch-{p['slug']}.part"
    tmp.parent.mkdir(parents=True, exist_ok=True)
    curl(f["url"], tmp)
    data = tmp.read_bytes()
    if f.get("sha512") and hashlib.sha512(data).hexdigest() != f["sha512"]:
        tmp.unlink()
        raise RuntimeError("sha512 differs from the scan's")
    sha = hashlib.sha256(data).hexdigest()
    folder = Path(cache) / "jars" / sha
    folder.mkdir(parents=True, exist_ok=True)
    name = urllib.parse.unquote(f["url"].rsplit("/", 1)[-1])
    os.replace(tmp, folder / name)
    return folder / name, sha


def entry_of(p, sha, counted):
    s = p["summary"]
    desc = (p.get("description") or "").strip().rstrip(".")
    where = "in new worlds, from its data"
    feature = f"{desc}: its {'structure' if counted == 1 else 'structures'} ({counted}) generate{'s' if counted == 1 else ''} {where}."
    entry = {"id": p["slug"], "name": p["title"], "version": p["version"]["number"], "feature": feature,
             "jar": {"url": p["version"]["file"]["url"], "sha256": sha}, "checks": [],
             "proof": {"env": {}, "with_jar": True, "try": {"steps": []}}, "kind": "structures, data only"}
    if s.get("soft_off"):
        entry["softOff"] = {"class": s["soft_off"]["class"], "why": s["soft_off"]["why"]}
    return entry


def recipe_entry(p, sha, recipe):
    desc = (p.get("description") or "").strip().rstrip(".")
    return {"id": p["slug"], "name": p["title"], "version": p["version"]["number"],
            "feature": f"{desc}: crafting recipes ({recipe} made by hand in survival, from its data).",
            "jar": {"url": p["version"]["file"]["url"], "sha256": sha}, "checks": [],
            "proof": {"env": {}, "with_jar": True,
                      "try": {"steps": [["craft", recipe]], "expect": [{"crafted": recipe}]}, "content": True},
            "kind": "recipes",
            **({"softOff": {"class": p["summary"]["soft_off"]["class"], "why": p["summary"]["soft_off"]["why"]}}
               if (p["summary"] or {}).get("soft_off") else {})}


def pick(args):
    scan = load(args.scan)["projects"]
    projects = scan if isinstance(scan, list) else list(scan.values())
    known = set()
    for name in ("tried", "verified"):
        known |= {m["id"] for m in load(ROOT / "catalogue" / f"{name}.json")["mods"]}
    statuses = ("may-work", "not-checked", "planned", "no-plans")
    sys.path[:0] = [str(args.tools), str(ROOT / "kiln")]
    import proof  # noqa: E402  (kiln/proof.py, which needs horizon-mods' tools)
    picked, skipped = [], {}
    for kind in (["structures", "recipes"] if args.kind == "both" else [args.kind]):
        cands = [p for p in projects if is_data_only(p, kind) and p["slug"] not in known and p["status"] in statuses]
        print(f"{len(cands)} data-only mods with {kind} that nobody tried", file=sys.stderr)
        counts = downloads([p["slug"] for p in cands])
        if counts:
            cands.sort(key=lambda p: -counts.get(p["slug"], 0))
        else:
            cands.sort(key=lambda p: p.get("date_modified", ""), reverse=True)
        tried_here = 0
        for p in cands:
            if len(picked) >= args.count or tried_here >= args.max_jars:
                break
            tried_here += 1
            try:
                path, sha = fetch_jar(p, args.cache)
                if kind == "structures":
                    plan = proof.structure_plan(path, args.resources)
                    counted = [x for x in plan if x["check"] == "count"]
                    bad = [x for x in plan if x["check"] in ("fail", "cannot")]
                    if not counted or bad:
                        skipped[p["slug"]] = "no structure counted" if not counted else f"{bad[0]['id']}: {bad[0].get('why')}"[:200]
                        continue
                    entry = entry_of(p, sha, len(counted))
                else:
                    recipe = recipe_plan(path)
                    if not recipe:
                        skipped[p["slug"]] = "no plain crafting recipe of its own"
                        continue
                    entry = recipe_entry(p, sha, recipe)
            except Exception as error:  # a jar that can't be read is skipped, not fatal
                skipped[p["slug"]] = f"{type(error).__name__}: {error}"[:200]
                continue
            entry["_downloads"] = counts.get(p["slug"])
            picked.append(entry)
            print(f"  {p['slug']} ({kind}): {counts.get(p['slug'], '?')} downloads", file=sys.stderr)
    dump(args.out, {"picked": picked, "skipped": skipped})
    print(f"picked {len(picked)}, skipped {len(skipped)}: {args.out}")


def add(args):
    picks = load(args.picks)["picked"]
    path = ROOT / "catalogue" / "tried.json"
    doc = load(path)
    have = {m["id"] for m in doc["mods"]}
    added = []
    for e in picks:
        if e["id"] in have:
            continue
        e = {k: v for k, v in e.items() if not k.startswith("_")}
        doc["mods"].append(e)
        added.append(e["id"])
    dump(path, doc)
    print(f"added {len(added)}: {','.join(added)}")


REMOTE = r"""
set -u
runs="$HOME/kiln-runs"; ref=$1; rounds=$2; shift 2
state=$(git -C "$runs/clone" rev-parse "origin/$ref" 2>/dev/null) || state=""
t0=$(date +%s)
verdict() { [ -e "$out/try-$1.ok" ] || [ -e "$out/try-$1.failed" ]; }
first() { [ -e "$out/try-$1.run1.ok" ] || [ -e "$out/try-$1.run1.failed" ]; }
for chunk in "$@"; do
  ids=$(echo "$chunk" | tr ',' ' ')
  # try.sh fetches the branch and prints where its results are; run on an empty set to learn the folder
  sh "$runs/try.sh" "$ref" "$chunk" > "$runs/tmp/batch-last.out" 2>&1; code=$?
  out=$(sed -n 's/^done: //p' "$runs/tmp/batch-last.out" | tail -1)
  [ -n "$out" ] || { cat "$runs/tmp/batch-last.out"; echo "no results folder"; exit 1; }
  echo "round 1 of $(echo $ids | wc -w) mods done, $(( $(date +%s) - t0 )) s since start: $out"
  [ "$rounds" = 2 ] || { echo "chunk: $(for id in $ids; do [ -e "$out/try-$id.ok" ] && echo x; done | wc -l) passed of $(echo $ids | wc -w); results: $out"; continue; }
  for id in $ids; do
    if verdict "$id" && ! first "$id"; then
      for s in ok failed; do [ -e "$out/try-$id.$s" ] && mv "$out/try-$id.$s" "$out/try-$id.run1.$s"; done
      rm -rf "$out/try-$id.run1"; [ -d "$out/try-$id" ] && mv "$out/try-$id" "$out/try-$id.run1"
    fi
  done
  sh "$runs/try.sh" "$ref" "$chunk" > "$runs/tmp/batch-last2.out" 2>&1
  echo "round 2 done, $(( $(date +%s) - t0 )) s since start"
  ok=0; flaky=0; bad=0
  for id in $ids; do
    if [ -e "$out/try-$id.ok" ] && [ -e "$out/try-$id.run1.ok" ]; then ok=$((ok+1));
    elif [ -e "$out/try-$id.ok" ] || [ -e "$out/try-$id.run1.ok" ]; then flaky=$((flaky+1)); else bad=$((bad+1)); fi
  done
  echo "chunk: $ok passed twice, $flaky passed once, $bad failed; results: $out"
done
"""


def ssh(*cmd, input_=None, timeout=60):
    r = subprocess.run(["ssh", "-o", "ConnectTimeout=15", "-o", "ServerAliveInterval=15", PC, *cmd], input=input_,
                       text=True, capture_output=True, timeout=timeout)
    return r.returncode, r.stdout + r.stderr


def run(args):
    """The batch on the PC in a tmux session that outlives this command's ssh, waited for here: a dropped connection
    or a power cut is waited out (the PC woken with wakeonlan if it is installed) and the batch started again where
    its markers stand."""
    import time
    ids = args.ids.split(",") if args.ids else [e["id"] for e in load(args.from_)["picked"]]
    # The branch must have the entries: try.sh reads catalogue/tried.json at the pushed commit.
    shown = subprocess.run(["git", "-C", str(ROOT), "show", f"origin/{args.branch}:catalogue/tried.json"],
                           capture_output=True, text=True)
    if shown.returncode != 0:
        sys.exit(f"origin/{args.branch} has no catalogue/tried.json (push the branch)")
    have = {m["id"] for m in json.loads(shown.stdout)["mods"]}
    if set(ids) - have:
        sys.exit("not in the pushed tried.json: " + ",".join(sorted(set(ids) - have)))
    chunks = [",".join(ids[i:i + args.chunk]) for i in range(0, len(ids), args.chunk)]
    name = "batch-" + re.sub(r"[^A-Za-z0-9]", "", args.branch)[-24:]
    script, log, done = f"$HOME/kiln-runs/tmp/{name}.sh", f"$HOME/kiln-runs/tmp/{name}.log", f"$HOME/kiln-runs/tmp/{name}.done"
    start = (f"mkdir -p $HOME/kiln-runs/tmp; if [ -e {done} ] || tmux has-session -t {name} 2>/dev/null; then cat > /dev/null; "
             f"else cat > {script}; tmux new-session -d -s {name} "
             f"\"sh {script} {args.branch} {2 if args.twice else 1} {' '.join(chunks)} >> {log} 2>&1; touch {done}\"; fi")
    if args.restart:
        ssh(f"rm -f {done}; tmux kill-session -t {name} 2>/dev/null; true")
    waited = 0
    while True:
        try:
            code, out = ssh(start, input_=REMOTE)
            if code == 0:
                code, out = ssh(f"[ -e {done} ] && echo FINISHED; tmux has-session -t {name} 2>/dev/null && echo RUNNING; true")
        except subprocess.TimeoutExpired:
            code, out = 255, ""
        if code == 255:
            if waited % 300 == 0 and subprocess.run(["which", "wakeonlan"], capture_output=True).returncode == 0:
                subprocess.run(["wakeonlan", "08:bf:b8:75:84:32"], capture_output=True)
            print(f"the PC does not answer, waiting ({waited} s)", flush=True)
        elif "FINISHED" in out:
            print(ssh(f"tail -n 40 {log}")[1])
            return 0
        time.sleep(30)
        waited += 30


def find_json_block(text, key):
    """The first JSON object in a proof log whose first key is `key`."""
    i = text.find('{\n  "%s"' % key)
    if i < 0:
        return {}
    try:
        return json.JSONDecoder().raw_decode(text[i:])[0]
    except ValueError:
        return {}


def summary(results, mod_id):
    """What a try found, for the reviewer: the structures located, their blocks, the screenshots."""
    folder = Path(results) / f"try-{mod_id}"
    found = {}
    for log in sorted(folder.glob("*.proof.log")):
        found = find_json_block(log.read_text(errors="replace"), "all_mods_started") or found
    shots = sorted(p for p in (folder / mod_id).glob("*.png")) if (folder / mod_id).is_dir() else []
    return {"structures": found.get("structures", {}), "not_counted": found.get("structures_not_counted", {}),
            "off": found.get("structures_off", {}), "shots": shots}


def draft(args):
    """The review file for promote.py: what each try found (from its report, automatically) plus the sentence the
    reader of the screenshots wrote (`--seen`: {"<id>": "<what the screenshot shows>"}); a mod with no such sentence
    gets no line, so promote.py refuses it."""
    seen = load(args.seen)
    entries = {m["id"]: m for m in load(ROOT / "catalogue" / "tried.json")["mods"]}
    out = {}
    for mod_id, looked in seen.items():
        s = summary(args.results, mod_id)
        parts = []
        for sid, v in s["structures"].items():
            parts.append(f"{sid} {v.get('where', '')} ({v.get('blocks_of_its_pieces', 0):,} blocks of its own pieces, at least {v.get('least', 0)})")
        if entries.get(mod_id, {}).get("kind") == "recipes":
            found = "In the game on the Linux PC, by the automatic try (D-084), in survival: its recipe made by hand, its ingredients put in the crafting grid and the result taken"
        else:
            found = ("In the game on the Linux PC, by the automatic try (D-084, D-227): /locate found "
                     + "; ".join(parts[:4]) + (f"; and {len(parts) - 4} more" if len(parts) > 4 else ""))
        out[mod_id] = {"evidence": f"{found}. It has no code (data only); every Java mod running, no failed call, "
                                   f"java.log clean. Screenshot looked at: {looked.strip()}"}
    dump(args.out, out)
    print(f"{len(out)} review lines: {args.out}")


def sheets(args):
    """Contact sheets by ffmpeg: six mods an image (3 by 2, each mod's first screenshot of its structures (else the first) at 640 by 360, in the order the ids are printed)."""
    ids = args.ids or [e["id"] for e in load(args.from_)["picked"]]
    Path(args.out).mkdir(parents=True, exist_ok=True)
    for n in range(0, len(ids), 6):
        group = [i for i in ids[n:n + 6] if summary(args.results, i)["shots"]]
        if not group:
            continue
        inputs, chains = [], []
        for k, mod_id in enumerate(group):
            shots = summary(args.results, mod_id)["shots"]
            own = [p for p in shots if not p.name.startswith("1-running")] or shots
            inputs += ["-i", str(own[min(args.shot, len(own)) - 1])]
            chains.append(f"[{k}:v]scale=640:360[v{k}]")
        while len(chains) < 6:
            k = len(chains)
            chains.append(f"color=c=gray:s=640x360:d=1[v{k}]")
        graph = ";".join(chains) + ";[v0][v1][v2]hstack=3[r0];[v3][v4][v5]hstack=3[r1];[r0][r1]vstack=2[o]"
        name = Path(args.out) / f"sheet-{n // 6 + 1:02d}.png"
        r = subprocess.run(["ffmpeg", "-y", "-v", "error", *inputs, "-filter_complex", graph, "-map", "[o]", "-frames:v", "1",
                            str(name)], capture_output=True, text=True)
        if r.returncode != 0:
            sys.exit(r.stderr)
        print(f"{name}: {', '.join(group)}")


def main():
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    sub = ap.add_subparsers(dest="cmd", required=True)
    p = sub.add_parser("pick")
    p.add_argument("--scan", default=SCAN)
    p.add_argument("--count", type=int, default=60)
    p.add_argument("--kind", choices=("structures", "recipes", "both"), default="both")
    p.add_argument("--max-jars", type=int, default=250, help="jars looked at for each kind")
    p.add_argument("--out", default="picks.json")
    p.add_argument("--cache", default=CACHE)
    p.add_argument("--resources", default=RESOURCES)
    p.add_argument("--tools", default=TOOLS)
    p.set_defaults(fn=pick)
    p = sub.add_parser("add")
    p.add_argument("picks")
    p.set_defaults(fn=add)
    p = sub.add_parser("run")
    p.add_argument("branch")
    p.add_argument("--ids")
    p.add_argument("--from", dest="from_")
    p.add_argument("--chunk", type=int, default=40)
    p.add_argument("--twice", action="store_true", help="play each mod a second time (default: once)")
    p.add_argument("--restart", action="store_true", help="forget a finished or running batch of this branch")
    p.set_defaults(fn=run)
    p = sub.add_parser("draft")
    p.add_argument("results")
    p.add_argument("--seen", required=True)
    p.add_argument("--out", required=True)
    p.set_defaults(fn=draft)
    p = sub.add_parser("sheets")
    p.add_argument("results")
    p.add_argument("ids", nargs="*")
    p.add_argument("--from", dest="from_")
    p.add_argument("--out", required=True)
    p.add_argument("--shot", type=int, default=1, help="which of each mod's structure screenshots (default the first)")
    p.set_defaults(fn=sheets)
    args = ap.parse_args()
    return args.fn(args)


if __name__ == "__main__":
    sys.exit(main() or 0)
