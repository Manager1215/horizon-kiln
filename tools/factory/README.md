# The try factory's sweep (D-262, lever 1 of `internal/PROCESS-2026-11-21.md`)

A standing, model-free sweep: for every candidate mod it says whether the mod **starts under Kiln on main**, with its
first error, and writes a short **dossier** for whoever writes the mod's try. It runs on the Linux PC at idle priority
(`chrt -i 0`, `ionice -c3`), so it uses only the processor time nobody else wants. No model, and no network beyond
Modrinth (the scan's URLs, each file checked against the scan's SHA-512).

```
sh ~/kiln-runs/ci/daily.sh run sweep [--limit 500] [--jobs 12] [--only a,b]   # or in tmux: sh ~/kiln-runs/ci/jobs/sweep.sh ...
                                                                  # syncs main, builds it, sweeps (tools/ci/jobs/sweep.sh)
python3 -I tools/factory/queue.py --wt <worktree>              # queue.json, queue.md, the cause report
tmux attach -t sweep   ;   python3 -I tools/factory/sweep.py status      # progress in one command
```

| File | What |
|---|---|
| `sweep.py` | `run` (the sweep), `status` (counts, rate per hour, what is running). Resumable by a marker per mod. |
| `queue.py` | Folds the markers into `~/kiln-runs/factory/queue.json` (+ `queue.md`) and the cause report. |
| `dossier.py` | The 2 KB dossier of a jar (`dossier/<id>.txt`) and the kind guess. |
| `container-java` | The `java` of a fake Java home (`KILN_JAVA_HOME`): runs the mod's JVM in the Podman container. |
| `common.py` | Paths, the candidate order, atomic JSON. |
| `../ci/jobs/sweep.sh` | Syncs a worktree to main, builds the Java side and the coverage test, runs the sweep at idle priority. |

## What "starts" means, and why it is safe

The census's start check: the jar and the jars it depends on (three levels deep; `fabric-*` modules and MixinExtras are
Kiln's own) in a folder. A required mod id is looked up in the scan's mod ids, then in Modrinth's list of the version's
required projects (any project with a file for the game version and loader, scanned or not), then in a project named
like the id or a stem of it (`polymer-core` → `polymer`); a dependency counts only for the ids its jar answers to (its
id, its `provides`, its nested jars'). Modrinth's answers are kept in `modrinth/`; a dependency may be up to 250 MB.
A required project with no file for the game version shows in `no_version_deps`. Then the folder runs under `kiln/tests/coverage.rs`'s
`working_mods_work` (`KILN_COVERAGE`). **Starts** =
Kiln says "N of N Java mods running" and no mod "didn't start". A mod with no Java is `data-only`.

**Unknown jars run only in the probe's container (D-139).** The Rust test binary is Kiln's code and runs on the host;
`KILN_JAVA_HOME` points at a fake Java home whose `bin/java` (`container-java`) runs the real `java kiln.Host` in
`podman run` with `--network=none`, `--read-only`, `--cap-drop=all`, no home folder, the image of
`tools/ci/probe/Containerfile`, 3 GB, 2 CPUs, 512 processes and a time limit. Only the run's own scratch folder is
mounted writable. `KILN_JVM=process`: Java is a process of its own (the game's default is in the game's process; the
start verdict is the same, the heap is sized the same way).

## State (`~/kiln-runs/factory/`)

```
wt/ (the main checkout)        state/<commit8>/<slug>.json   one marker per mod and commit (written last, atomically)
jars/<sha512[:40]>.jar         reports/<commit8>/<slug>.log  the tail of the test's and Java's log of a failure
dossier/<id>.txt               queue.json, queue.md          the queue (below)   ../../internal/notes/sweep-<date>.md
```

A rerun skips every mod with a marker of the same commit; killed runs leave no marker (it is written last). Leftover
containers (label `kiln-factory=1`) and run folders are removed at the start.

## The queue (`queue.json`): the format session 53 reads

```json
{"schema": 1, "commit": "<main's sha swept>", "updated": "2026-11-21T18:00:00Z", "counts": {"swept": 500, "starts": 310, "...": 0},
 "mods": [{
   "slug": "appleskin", "id": "appleskin", "project_id": "EsAfCjCV", "title": "AppleSkin", "version": "3.0.1",
   "jar": {"url": "https://cdn.modrinth.com/...", "sha256": "...", "sha512": "...", "size": 123456},
   "rank": 42,                      // position in the scan = by downloads, most first (0 = most downloaded)
   "layer": "may-work|covered|data",
   "kind": "hud", "kinds": ["hud", "tooltip"],  // a guess: structures, recipes, hud, key, command, tooltip, library, other
   "starts": true,                  // true | false | "data-only"
   "error": "", "cause": "",        // the first error line; its cause group (queue.py normalises)
   "deps": ["fabric-language-kotlin"], "missing_deps": [],
   "dossier": "dossier/appleskin.txt", "swept": "2026-11-21", "seconds": 4.1, "retries": 0
 }]}
```

`starts: true` and `starts: "data-only"` entries are the ones worth a try spec; `false` entries go to the cause
ranking. `queue.md` is the same as a table. Entries already in `catalogue/tried.json` or `works` in the scan are
never candidates.

## Candidates, in order

1. `may-work` (structure mods the scan found nothing lacking in), 2. code fully covered (`missing` = 0) and not
checked, 3. data-only mods with structures or data files; each by downloads, most first, skipping what
`catalogue/tried.json` has and what `works`. The source is the development layer's scan on the PC,
`~/kiln-runs/daily/wt/catalogue-dev/catalogue/scan.json` (`--scan` moves it).

## The cause report

`queue.py` groups the failures by the normalised first error (missing class or member, a null from a stand-in,
a dependency that is not on Modrinth's list, a Mixin that fails ...) and ranks the groups by mods:
`internal/notes/sweep-<date>.md`. That is the long tail's census, for free, on every rerun.
