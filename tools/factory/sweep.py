"""The sweep (README.md): does each candidate mod start under Kiln on main? Resumable, idle priority (tools/ci/jobs/sweep.sh).

  python3 -I tools/factory/sweep.py run --wt WT --binary COVERAGE_TEST_BINARY --image IMAGE [--limit 500] [--jobs 12]
  python3 -I tools/factory/sweep.py status
"""
import argparse, concurrent.futures, datetime, hashlib, json, os, re, shutil, subprocess, sys, threading, time

# Appended, never first: tools/factory/queue.py must not shadow the standard library's queue (probe.py imports it).
sys.path.append(os.path.dirname(os.path.abspath(__file__)))
import common  # noqa: E402
from common import FACTORY, load_json, write_json, write_text  # noqa: E402

RUNNING = re.compile(r"Kiln: (\d+) of (\d+) Java mods running")
NOSTART = re.compile(r"Kiln: (.*?) didn't start: (.*)")
JAVA_ERR = re.compile(r"^(?:Exception in thread \"[^\"]*\" |Caused by: )?([\w.$]+(?:Error|Exception)(?:: .*)?)$")
PROVIDED = {"minecraft", "java", "fabricloader", "fabric-api", "fabric"}
ALIASES = {"cloth-config2": "cloth-config", "balm-fabric": "balm"}
DEP_BYTES = 250000000  # a dependency may be larger than the scan's limit for a candidate (flashback, enderscape)
KILN_SHIPS = {"mixinextras"}  # Kiln's runtime carries MixinExtras with Mixin (kiln/java/kiln/Mixins.java), as Fabric Loader does
EXTRA_DEPS = os.path.join(os.path.dirname(os.path.abspath(__file__)), "extra-deps.json")
GAME_LINE = "26."  # the game's release line: a library's newest 26.x build stands in when it has none for the exact version (D-270)
# A library whose classes a mod's code uses while its fabric.mod.json and its page never name it: the player installs it
# beside the mod, as with Fabric. The code's class-name prefix -> the library's mod id and project slug (D-273).
IMPLIED = ((b"kotlin/jvm/", "fabric-language-kotlin", "fabric-language-kotlin"),
           (b"kotlin/Metadata", "fabric-language-kotlin", "fabric-language-kotlin"),
           (b"net/minecraftforge/fml/config/", "forgeconfigapiport", "forge-config-api-port"),
           (b"net/neoforged/fml/config/", "forgeconfigapiport", "forge-config-api-port"))
lock = threading.Lock()


class Undownloadable(Exception):
    pass


def now():
    return datetime.datetime.now(datetime.timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ")


def git_sha(wt):
    return subprocess.run(["git", "-C", wt, "rev-parse", "HEAD"], capture_output=True, text=True, check=True).stdout.strip()


def tmp_base():
    for d in (os.environ.get("KILN_FACTORY_TMP"), "/mnt/hdd2/kiln-factory-tmp", os.path.join(FACTORY, "tmp")):
        if not d:
            continue
        try:
            os.makedirs(d, exist_ok=True)
            if os.access(d, os.W_OK):
                return d
        except OSError:
            continue
    raise SystemExit("no writable scratch folder")


def leftovers():
    """What a cut run left: containers of ours, run folders."""
    if shutil.which("podman"):
        ids = subprocess.run(["podman", "ps", "--all", "--quiet", "--filter", "label=kiln-factory=1"],
                             capture_output=True, text=True).stdout.split()
        if ids:
            print("removing %d leftover containers" % len(ids), flush=True)
            subprocess.run(["podman", "rm", "--force", "--time", "0"] + ids, capture_output=True)
    base = tmp_base()
    for d in os.listdir(base):
        shutil.rmtree(os.path.join(base, d), ignore_errors=True)
    shutil.rmtree(os.path.join(FACTORY, "in"), ignore_errors=True)


def code_of(jar):
    """True when the jar's fabric.mod.json has a main or client entry point (the ones Kiln runs)."""
    import zipfile
    try:
        with zipfile.ZipFile(jar) as z:
            manifest = json.loads(z.read("fabric.mod.json").decode("utf-8", "replace"), strict=False)
    except (OSError, KeyError, ValueError, zipfile.BadZipFile):
        return False
    eps = manifest.get("entrypoints") or {}
    return any(eps.get(k) for k in ("main", "client"))


def manifest_of(z):
    try:
        m = json.loads(z.read("fabric.mod.json").decode("utf-8", "replace"), strict=False)
        return m if isinstance(m, dict) else {}
    except (KeyError, ValueError):
        return {}


def extra_entries(path=EXTRA_DEPS):
    """The pinned libraries of extra-deps.json as {mod id: (slug, entry)}, entries shaped like the scan's."""
    out = {}
    for mod_id, spec in (load_json(path, {}) or {}).items():
        if mod_id.startswith("_") or not isinstance(spec, dict) or not (spec.get("file") or {}).get("url"):
            continue
        slug = spec.get("slug") or mod_id
        out[mod_id] = (slug, {"id": "extra-" + slug, "slug": slug, "title": spec.get("title", slug), "library": True,
                              "version": {"number": spec.get("number", ""), "id": "", "file": dict(spec["file"])}})
    return out


def older_build(versions, line=GAME_LINE):
    """The newest version in Modrinth's list (newest first) built for a game version of `line` (26.x) with a primary
    file, in the scan's shape; None when there is none. For a library that has no file for the exact game version."""
    for version in versions or []:
        game = [g for g in version.get("game_versions", []) if g.startswith(line)]
        files = version.get("files") or []
        chosen = next((f for f in files if f.get("primary")), None) or next((f for f in files if f.get("filename", "").endswith(".jar")), None)
        if not game or not chosen:
            continue
        return {"number": version.get("version_number", ""), "id": version.get("id", ""), "built_for": sorted(game)[-1],
                "published": (version.get("date_published") or "")[:10],
                "file": {"name": chosen.get("filename", ""), "size": int(chosen.get("size") or 0),
                         "sha512": (chosen.get("hashes") or {}).get("sha512", ""), "url": chosen.get("url", "")}}
    return None


def implied_libraries(jar):
    """[(mod id, slug)] of the libraries the classes of `jar` use (IMPLIED) that the jar does not carry inside it."""
    import zipfile
    found = {}
    try:
        with zipfile.ZipFile(jar) as z:
            names = z.namelist()
            carried = {p for p, _m, _s in IMPLIED if any(n.startswith(p.decode()) for n in names)}
            for n in names:
                if not n.endswith(".class"):
                    continue
                data = z.read(n)
                for prefix, mod_id, slug in IMPLIED:
                    if prefix not in carried and prefix in data:
                        found[mod_id] = slug
    except (OSError, zipfile.BadZipFile):
        return []
    return sorted(found.items())


def jar_facts(jar):
    """(the mod ids a jar answers to: its id, its `provides` and those of its nested jars, at any depth; its depends)."""
    import io, zipfile
    ids = set()

    def walk(z, depth):
        m = manifest_of(z)
        if m.get("id"):
            ids.add(str(m["id"]))
        provides = m.get("provides") or []
        ids.update(str(p) for p in provides if isinstance(provides, list) and isinstance(p, str))
        if depth >= 4:
            return
        for nested in m.get("jars") or []:
            name = nested.get("file") if isinstance(nested, dict) else None
            if not name:
                continue
            try:
                walk(zipfile.ZipFile(io.BytesIO(z.read(name))), depth + 1)
            except (KeyError, OSError, zipfile.BadZipFile):
                continue

    try:
        with zipfile.ZipFile(jar) as z:
            walk(z, 0)
            depends = manifest_of(z).get("depends") or {}
    except (OSError, zipfile.BadZipFile):
        return set(), []
    return ids, sorted(str(k) for k in depends) if isinstance(depends, dict) else []


class Sweep:
    def __init__(self, a):
        self.a = a
        self.wt = os.path.abspath(a.wt)
        common.catalogue_on_path(self.wt)
        import scan, probe  # noqa: E402  the worktree's own, trusted
        self.scan, self.probe = scan, probe
        self.sha = a.commit or git_sha(self.wt)
        self.state = os.path.join(FACTORY, "state", self.sha[:8])
        self.reports = os.path.join(FACTORY, "reports", self.sha[:8])
        self.jars = os.path.join(FACTORY, "jars")
        for d in (self.state, self.reports, self.jars, os.path.join(FACTORY, "dossier")):
            os.makedirs(d, exist_ok=True)
        data = load_json(a.scan)
        if not data or not data.get("projects"):
            raise SystemExit("scan.json is missing or empty: " + a.scan)
        self.data = data
        needs = os.path.join(os.path.dirname(os.path.abspath(a.scan)), "cache", "needs")  # catalogue-dev.sh: scan.py --cache catalogue/cache/needs
        self.by_mod_id = probe.dependency_map(data, needs)
        for mod_id, hit in extra_entries().items():
            self.by_mod_id.setdefault(mod_id, hit)
        self.older_deps = {}  # slug -> the 26.x build used for a library with no file for the game version
        # Projects Kiln stands in for (Fabric API, the loader, MixinExtras): never put in the folder, though Modrinth
        # lists them as required.
        self.kiln_slugs = {s for mid, (s, _e) in self.by_mod_id.items() if probe.provided_by_kiln(mid) or mid in KILN_SHIPS} | {"fabric-api"}
        self.by_project = {e["id"]: (s, e) for s, e in data["projects"].items() if e.get("id") and (e.get("version") or {}).get("file", {}).get("url")}
        self.rules = load_json(os.path.join(self.wt, "catalogue", "rules.json"), {}) or {}
        self.max_bytes = self.rules.get("max_jar_bytes", 60000000)
        self.modrinth = scan.Modrinth()
        self.modrinth_lock = threading.Lock()
        self.answers = os.path.join(FACTORY, "modrinth")
        os.makedirs(self.answers, exist_ok=True)
        import dossier  # noqa: E402
        self.dossier = dossier
        self.java_home = os.path.join(FACTORY, "javahome")
        os.makedirs(os.path.join(self.java_home, "bin"), exist_ok=True)
        wrapper = os.path.join(self.java_home, "bin", "java")
        tmp = wrapper + ".new"
        shutil.copyfile(os.path.join(common.HERE, "container-java"), tmp)
        os.chmod(tmp, 0o755)
        os.replace(tmp, wrapper)
        write_text(os.path.join(self.java_home, "release"), 'JAVA_VERSION="25.0.0"\n')

    def fetch(self, entry, max_bytes=0):
        version = entry["version"]
        limit = max(max_bytes, self.max_bytes)
        path = os.path.join(self.jars, common.key_of(entry) + ".jar")
        if not os.path.isfile(path):
            if version["file"].get("size", 0) > limit:
                raise self.scan.TooBig("%d MB" % (version["file"]["size"] // 1000000))
            got, _digest = self.scan.download(version["file"]["url"], limit, version["file"]["sha512"])
            shutil.move(got, path + ".part")
            os.replace(path + ".part", path)
        return path

    def ask(self, name, call):
        """A Modrinth answer, kept in factory/modrinth/ (a dependency's newest file changes rarely; delete to refresh)."""
        path = os.path.join(self.answers, name + ".json")
        kept = load_json(path, None)
        if kept is not None:
            return kept.get("answer")
        with self.modrinth_lock:
            answer = call()
        write_json(path, {"answer": answer, "asked": now()})
        return answer

    def required_projects(self, entry):
        """Modrinth's required dependencies of the entry's version, as [(slug, entry)], and the ones with no file for
        the game version and loader, as slugs. Modrinth names projects, not mod ids: this finds a library whose mod id
        differs from what mods declare (polymer-bundled for polymer-core, voicechat for voicechat_api)."""
        version_id = (entry.get("version") or {}).get("id")
        if not version_id:
            return [], []
        version = self.ask("version-" + version_id, lambda: self.modrinth.get("/version/" + version_id)) or {}
        found, without = [], []
        for dep in version.get("dependencies") or []:
            pid = dep.get("project_id")
            if dep.get("dependency_type") != "required" or not pid:
                continue
            if pid in self.by_project:
                found.append(self.by_project[pid])
                continue
            project = self.ask("project-" + pid, lambda: self.modrinth.get("/project/" + pid)) or {}
            slug = project.get("slug") or pid
            newest = self.ask("newest-%s-%s-%s" % (pid, self.rules.get("game_version"), self.rules.get("loader")),
                              lambda: self.modrinth.newest_version(pid, self.rules))
            if newest and newest.get("file", {}).get("url"):
                found.append((slug, {"id": pid, "slug": slug, "title": project.get("title", ""), "version": newest}))
                continue
            older = self.ask("older-%s-%s" % (pid, self.rules.get("loader")), lambda: older_build(
                self.modrinth.get("/project/%s/version" % pid, {"loaders": json.dumps([self.rules.get("loader")])})))
            if older and older.get("file", {}).get("url"):
                self.older_deps[slug] = older.get("built_for", "")
                found.append((slug, {"id": pid, "slug": slug, "title": project.get("title", ""), "version": older}))
            else:
                without.append(slug)
        return found, without

    def dependencies(self, entry, jar, slug):
        """The jars `entry` needs (three levels; the scan's mod ids first, then Modrinth's own dependency list), the
        required mod ids nothing provides, and the dependency projects with no file for this game version."""
        own_ids, depends = jar_facts(jar)
        provided = set(own_ids)
        for mod_id, lib in implied_libraries(jar):  # the code uses a library the manifest does not name
            if mod_id not in depends and mod_id not in provided:
                hit = self.by_mod_id.get(mod_id) or (self.data["projects"].get(lib) and (lib, self.data["projects"][lib]))
                if hit and (hit[1].get("version") or {}).get("file", {}).get("url"):
                    self.by_mod_id.setdefault(mod_id, hit)
                    depends = depends + [mod_id]
        have = {}  # slug -> path
        wanted = set()
        without = []
        frontier = [(entry, depends)]
        for _ in range(3):
            nxt = []
            for current, ids in frontier:
                ids = [d for d in ids if not (self.probe.provided_by_kiln(d) or d in KILN_SHIPS)]
                wanted.update(ids)
                gaps = False
                for d in ids:
                    if d in provided:
                        continue
                    hit = self.by_mod_id.get(d) or self.by_mod_id.get(ALIASES.get(d, ""))
                    if not hit:
                        gaps = True
                        continue
                    nxt += self.take(hit, have, provided, slug)
                # The candidate's own page lists its required projects even when its fabric.mod.json does not name them
                # (a patch for a library lists the library's own dependencies: Polymer Patch for Extended Drawers, D-270).
                needed = gaps and any(d not in provided for d in ids)
                if needed or current is entry:
                    found, none = self.required_projects(current)
                    without += none if needed else []
                    for hit in found:
                        try:
                            nxt += self.take(hit, have, provided, slug)
                        except Undownloadable:
                            if needed:  # one the manifest does not ask for is left out when it cannot be fetched
                                raise
                for d in ids:
                    if d not in provided:  # the last try: a project named like the id, kept only if its jar provides it
                        for hit in self.guesses(d):
                            if hit[0] in have:
                                continue
                            got = self.take(hit, {}, set(), slug, quiet=True)
                            if got and d in jar_facts(self.fetch(hit[1]))[0]:
                                nxt += self.take(hit, have, provided, slug)
                                break
            frontier = nxt
        missing = sorted(d for d in wanted if d not in provided)
        return have, missing, sorted(set(without))

    def guesses(self, mod_id):
        """Scanned projects that may carry `mod_id` as a nested module or a `provides`: the project of that slug, then
        of each shorter stem (polymer-resource-pack -> polymer-resource -> polymer), by slug, mod id, or a mod id that
        starts with the stem (polymer-bundled). At most four; the caller keeps one only if its jar provides the id."""
        parts = re.split(r"([-_])", mod_id)
        stems = ["".join(parts[:i]) for i in range(len(parts), 0, -2)]
        out = []
        for stem in stems:
            for cand in (self.data["projects"].get(stem) and (stem, self.data["projects"][stem]),
                         self.by_mod_id.get(stem),
                         *[v for k, v in sorted(self.by_mod_id.items()) if k.startswith(stem + "-")][:2]):
                if cand and cand[0] not in [o[0] for o in out] and (cand[1].get("version") or {}).get("file", {}).get("url"):
                    out.append(cand)
        return out[:4]

    def take(self, hit, have, provided, slug, quiet=False):
        """Fetches a dependency once; returns it for the next level. A file that cannot be fetched raises Undownloadable
        (with quiet, returns nothing)."""
        dslug, dentry = hit
        if dslug in have or dslug == slug or dslug in self.kiln_slugs:
            return []
        try:
            path = self.fetch(dentry, DEP_BYTES)
        except Exception as err:
            if quiet:
                return []
            raise Undownloadable("%s (%s)" % (dslug, str(err)[:80] or type(err).__name__))
        have[dslug] = path
        ids, depends = jar_facts(path)
        provided |= ids
        return [(dentry, depends)]

    def one(self, item):
        rank, layer, slug, entry = item
        marker = os.path.join(self.state, slug + ".json")
        if os.path.exists(marker):
            return slug, "kept"
        started = time.monotonic()
        file = entry["version"]["file"]
        rec = {"slug": slug, "id": slug, "project_id": entry.get("id", ""), "title": entry.get("title", ""),
               "version": entry["version"].get("number", ""), "rank": rank, "layer": ["may-work", "covered", "data"][layer],
               "jar": {"url": file["url"], "sha512": file["sha512"], "size": file.get("size", 0)},
               "kind": "other", "kinds": [], "starts": False, "error": "", "deps": [], "missing_deps": [],
               "swept": datetime.date.today().isoformat(), "commit": self.sha, "retries": 0}
        try:
            jar = self.fetch(entry)
            h = hashlib.sha256()
            with open(jar, "rb") as f:
                for block in iter(lambda: f.read(1 << 20), b""):
                    h.update(block)
            rec["jar"]["sha256"] = h.hexdigest()
            facts = self.dossier.facts(jar)
            mod_id = facts["manifest"].get("id") or slug
            rec["id"] = mod_id
            rec["kind"], rec["kinds"] = self.dossier.kind_of(facts, bool(entry.get("library")), entry.get("description", "") + " " + entry.get("title", ""))
            text = self.dossier.render(facts, slug, entry.get("description", ""), bool(entry.get("library")))
            write_text(os.path.join(FACTORY, "dossier", mod_id + ".txt"), text)
            rec["dossier"] = "dossier/%s.txt" % mod_id
            rec["_name"] = facts["manifest"].get("name") or entry.get("title", "")
            try:
                have, unresolved, without = self.dependencies(entry, jar, slug)
            except Undownloadable as err:  # a dependency that cannot be fetched is absent, as in a player's folder
                have, unresolved, without = {}, [], []
                rec["error"] = "dependency not downloadable: %s" % err
            rec["deps"] = sorted(have)
            older = {d: self.older_deps[d] for d in have if d in self.older_deps}
            if older:  # a library's newest 26.x build, not one for the exact game version: the start verdict says so
                rec["older_deps"] = older
            rec["missing_deps"] = unresolved
            if without:
                rec["no_version_deps"] = without
            if unresolved and not rec["error"]:
                rec["error"] = "missing dependency: " + ", ".join(unresolved)
                if without:  # Modrinth has the project, not for this game version and loader
                    rec["error"] += " (no %s %s file: %s)" % (self.rules.get("loader", ""), self.rules.get("game_version", ""), ", ".join(without))
            if not rec["error"]:
                dep_jars = sorted(have.values())
                if not any(code_of(p) for p in [jar] + dep_jars):
                    # Kiln runs main and client entry points only: with none in the mod or its dependencies there is
                    # nothing to start, and the start check would wait out its 90 s for a "Java mods running" line.
                    rec["starts"] = "data-only"
                    rec["note"] = "no main or client entry point"
                else:
                    self.run(rec, jar, dep_jars, slug)
        except self.scan.TooBig:
            rec["error"] = "file too big to run"
        except Exception as err:  # one mod must not stop the sweep
            rec["error"] = "sweep error: %s" % str(err)[:200]
            rec["sweep_error"] = True
        rec.pop("_name", None)
        rec["seconds"] = round(time.monotonic() - started, 1)
        if rec["error"] and rec["starts"] is not True and rec["starts"] != "data-only":
            rec["starts"] = False
        if rec.get("sweep_error"):
            return slug, "error"  # no marker: the next run tries it again
        write_json(marker, rec)
        return slug, "starts" if rec["starts"] else "fails"

    def run(self, rec, jar, dep_jars, slug):
        folder = os.path.join(FACTORY, "in", slug)
        tmp = os.path.join(tmp_base(), "%s-%d" % (slug, os.getpid()))
        for d in (folder, tmp):
            shutil.rmtree(d, ignore_errors=True)
            os.makedirs(d)
        for p in [jar] + dep_jars:
            os.symlink(p, os.path.join(folder, os.path.basename(p)))
        env = dict(os.environ, KILN_COVERAGE=folder, TMPDIR=tmp, HOME=tmp, KILN_JAVA_HOME=self.java_home,
                   KILN_JVM="process", KILN_FACTORY_IMAGE=self.a.image, KILN_FACTORY_RUN=tmp, KILN_FACTORY_HOME=common.HOME,
                   KILN_FACTORY_SECONDS=str(self.a.timeout + 30), RUST_BACKTRACE="0")
        env.pop("KILN_RESOURCES", None)
        timed_out = False
        try:
            p = subprocess.run([self.a.binary, "--ignored", "--nocapture", "--test-threads=1", "working_mods_work"],
                               cwd=os.path.join(self.wt, "kiln"), env=env, capture_output=True, text=True,
                               errors="replace", timeout=self.a.timeout)
            out = p.stdout + p.stderr
        except subprocess.TimeoutExpired as e:
            timed_out = True
            raw = e.stdout or b""
            out = raw.decode("utf-8", "replace") if isinstance(raw, bytes) else raw
        # Kiln's end of the test kills `podman run`, not the container: this run's containers are removed here.
        ids = subprocess.run(["podman", "ps", "--all", "--quiet", "--filter", "label=kiln-factory-run=" + os.path.basename(tmp)],
                             capture_output=True, text=True).stdout.split()
        if ids:
            subprocess.run(["podman", "rm", "--force", "--time", "0"] + ids, capture_output=True)
        java_log = ""
        for root, _, files in os.walk(tmp):
            if "java.log" in files and root.endswith("/kiln"):
                java_log = open(os.path.join(root, "java.log"), errors="replace").read()
        shutil.rmtree(folder, ignore_errors=True)
        shutil.rmtree(tmp, ignore_errors=True)
        verdict(rec, out, java_log, timed_out, self.a.timeout)
        if rec["starts"] is False:
            write_text(os.path.join(self.reports, slug + ".log"), "== test output (tail)\n%s\n== java.log (tail)\n%s\n"
                       % (out[-30000:], java_log[-20000:]))


def verdict(rec, out, java_log, timed_out, timeout):
    """starts: true, false or "data-only"; error: the first error line. (The census's reading of the start check.)"""
    lines = out.splitlines()
    not_started = NOSTART.findall(out)
    name = rec.get("_name", "")
    running = RUNNING.findall(out)
    data_only = "starting Java" not in out and "is data only" in out
    if data_only:
        rec["starts"] = "data-only"
        return
    own = [(n, r) for n, r in not_started if n == name or n == rec["id"] or n == rec["slug"]]
    if own:
        rec["error"] = own[0][1]
    elif not_started:
        rec["error"] = "dependency %s: %s" % not_started[0]
    elif timed_out:
        rec["error"] = "timed out after %d s (the machine was busy, or the mod never answers)" % timeout
        rec["timeout"] = True
    elif "check start: passed" in out and running:
        rec["starts"] = True
        return
    else:
        first = ""
        for l in lines:
            if "Java stopped:" in l and "closed its output" not in l or "fails in Kiln" in l or "failed in Java" in l or "threw" in l:
                first = l.strip()
                break
        if not first:
            for l in lines:
                if "panicked at" in l or "the mods never all started" in l or "the game didn't start" in l:
                    first = l.strip()
                    break
        for l in java_log.splitlines():  # Java's own words say more than "it closed its output"
            m = JAVA_ERR.match(l.strip())
            if m:
                first = m.group(1)
                break
        if not first and java_log.strip() and "Java stopped" in out:
            first = "Java stopped: " + java_log.strip().splitlines()[0]
        rec["error"] = first or "no \"N of N Java mods running\" line: " + (lines[-1].strip() if lines else "no output")
    rec["error"] = re.sub(r"\s+", " ", rec["error"])[:400]


def status(a):
    states = sorted(((os.path.getmtime(os.path.join(FACTORY, "state", d)), d)
                     for d in os.listdir(os.path.join(FACTORY, "state"))), reverse=True) if os.path.isdir(os.path.join(FACTORY, "state")) else []
    if not states:
        print("no state yet in", FACTORY)
        return
    d = states[0][1]
    folder = os.path.join(FACTORY, "state", d)
    recs = [load_json(os.path.join(folder, f), {}) for f in os.listdir(folder) if f.endswith(".json")]
    times = sorted(os.path.getmtime(os.path.join(folder, f)) for f in os.listdir(folder) if f.endswith(".json"))
    c = {"starts": 0, "data-only": 0, "fails": 0}
    for r in recs:
        c["starts" if r.get("starts") is True else "data-only" if r.get("starts") == "data-only" else "fails"] += 1
    print("commit %s: %d swept: %d start, %d data-only, %d fail" % (d, len(recs), c["starts"], c["data-only"], c["fails"]))
    if len(times) > 1:
        hour = [t for t in times if t > time.time() - 3600]
        print("rate: %.0f mods/hour (last hour: %d; overall: %.0f)" % (len(hour), len(hour), len(times) / max((times[-1] - times[0]) / 3600, 1e-9)))
        print("last result %d min ago" % ((time.time() - times[-1]) / 60))
    run = load_json(os.path.join(FACTORY, "run.json"), {})
    if run:
        print("run: %s" % json.dumps(run))
    if shutil.which("podman"):
        n = len(subprocess.run(["podman", "ps", "--quiet", "--filter", "label=kiln-factory=1"], capture_output=True, text=True).stdout.split())
        print("containers running now: %d" % n)


def run(a):
    sw = Sweep(a)
    leftovers()
    tried = os.path.join(sw.wt, "catalogue", "tried.json")
    only = {s for s in a.only.split(",") if s}
    todo = common.candidates(sw.data, tried, only or None)
    total = len(todo)
    todo = todo[:a.limit] if a.limit else todo
    pending = [t for t in todo if not os.path.exists(os.path.join(sw.state, t[2] + ".json"))]
    print("commit %s: %d candidates, sweeping the first %d, %d to do" % (sw.sha[:8], total, len(todo), len(pending)), flush=True)
    counts = {"starts": 0, "fails": 0, "kept": 0, "error": 0}
    t0 = time.monotonic()
    write_json(os.path.join(FACTORY, "run.json"), {"commit": sw.sha[:8], "started": now(), "to_do": len(pending), "jobs": a.jobs})
    done = 0
    with concurrent.futures.ThreadPoolExecutor(a.jobs) as ex:
        for slug, result in ex.map(sw.one, pending):
            done += 1
            counts[result] = counts.get(result, 0) + 1
            if done % 10 == 0 or done == len(pending):
                rate = done / max((time.monotonic() - t0) / 3600, 1e-9)
                print("%d/%d  %s  (%.0f mods/hour)  %s" % (done, len(pending), json.dumps(counts), rate, slug), flush=True)
                write_json(os.path.join(FACTORY, "run.json"), {"commit": sw.sha[:8], "started": now(), "to_do": len(pending),
                                                                "done": done, "per_hour": round(rate), "jobs": a.jobs, **counts})
            if done % 100 == 0:
                refresh(a, sw)
    # Timeouts are tried once more, alone-ish, when the machine had no room for them.
    again = [os.path.join(sw.state, t[2] + ".json") for t in todo]
    again = [p for p in again if os.path.exists(p) and (load_json(p, {}).get("timeout") and not load_json(p, {}).get("retries"))]
    if again:
        print("%d timeouts again" % len(again), flush=True)
        for p in again:
            r = load_json(p, {})
            os.unlink(p)
            item = next(t for t in todo if t[2] == r["slug"])
            sw.one(item)
            r2 = load_json(p, {})
            r2["retries"] = 1
            write_json(p, r2)
    refresh(a, sw)
    print("done in %.0f min" % ((time.monotonic() - t0) / 60), json.dumps(counts), flush=True)


def refresh(a, sw):
    try:
        common.sibling("queue").build(sw.sha[:8], note=False)
    except Exception as err:  # the queue is derived: never stop the sweep for it
        print("queue refresh failed:", err, flush=True)


if __name__ == "__main__":
    p = argparse.ArgumentParser()
    sub = p.add_subparsers(dest="cmd", required=True)
    r = sub.add_parser("run")
    r.add_argument("--wt", required=True)
    r.add_argument("--binary", required=True)
    r.add_argument("--image", required=True)
    r.add_argument("--scan", default=common.DEFAULT_SCAN)
    r.add_argument("--commit", default="")
    r.add_argument("--limit", type=int, default=500)
    r.add_argument("--jobs", type=int, default=12)
    r.add_argument("--timeout", type=int, default=300)
    r.add_argument("--only", default="")
    sub.add_parser("status")
    a = p.parse_args()
    run(a) if a.cmd == "run" else status(a)
