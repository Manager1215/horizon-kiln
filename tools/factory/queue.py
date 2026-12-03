"""The queue (README.md): folds the sweep's markers into queue.json and queue.md, and writes the cause report.

  python3 -I tools/factory/queue.py [--commit SHA8] [--note internal/notes/sweep-DATE.md]

Run as a script, or loaded by sweep.py under another name (this file's name would shadow the standard library's queue)."""
import collections, datetime, json, os, re, sys

sys.path.append(os.path.dirname(os.path.abspath(__file__)))
import common  # noqa: E402
from common import FACTORY, load_json, write_json, write_text  # noqa: E402

INIT = re.compile(r"Could not initialize class ([\w.$]+)")
CLASS = re.compile(r"(?:NoClassDefFoundError|ClassNotFoundException): ([\w$]+(?:[./][\w$]+)+)")
FIELD = re.compile(r"NoSuchFieldError: Class ([\w.$]+) does not have member field '(?:\S+ )?(\S+)'")
METHOD = re.compile(r"NoSuchMethodError: '(?:\S+ )?([\w.$]+)\.([\w<>$]+)\(")
NPE_RET = re.compile(r'NullPointerException: .*?return value of "([\w.$]+)\.([\w<>$]+)\(')
NPE_AT = re.compile(r"NullPointerException:.* at ([\w.$]+)\.([\w<>$]+):\d+")
TYPED = re.compile(r"^(?:java\.lang\.)?([\w.$]*(?:Error|Exception))\b")
AT = re.compile(r" at ([\w.$]+)\.([\w<>$]+):\d+")


def cause_of(r):
    """The cause group of a record's first error: a stable key several mods share."""
    s, e = r.get("starts"), r.get("error", "")
    if s is True or s == "data-only":
        return ""
    if not e:
        return "unknown"
    dep = ""
    m = re.match(r"dependency [^:]+: (.*)", e)
    if m:
        dep, e = "dependency: ", m.group(1)
    if e.startswith("missing dependency"):
        return "missing dependency (not on Modrinth's list): " + e.split(": ", 1)[-1]
    if e.startswith("dependency not downloadable"):
        return "dependency not downloadable"
    if e.startswith("timed out"):
        return "timed out"
    if e.startswith("file too big"):
        return "file too big"
    for rx, fmt in ((INIT, lambda m: "static initializer failed: " + m.group(1)), (CLASS, lambda m: "missing class " + m.group(1).replace(".", "/")),
                    (FIELD, lambda m: "missing field %s.%s" % (m.group(1), m.group(2))),
                    (METHOD, lambda m: "missing method %s.%s" % (m.group(1), m.group(2))),
                    (NPE_RET, lambda m: "null from stand-in %s.%s" % (m.group(1), m.group(2))),
                    (NPE_AT, lambda m: "null at %s.%s" % (m.group(1), m.group(2)))):
        m = rx.search(e)
        if m:
            return dep + fmt(m)
    if "mixin" in e.lower():
        return dep + "mixin: " + re.sub(r"[\w.$/]*mixins?[\w.$/]*", "<mixin>", e, flags=re.I)[:90]
    t = TYPED.match(e)
    where = AT.search(e)
    if t:
        return dep + t.group(1) + (" at %s.%s" % where.groups() if where else "")
    return dep + re.sub(r"\d+", "N", e)[:90]


def family_of(cause):
    """A coarser group: what the cause is about, for the rollup."""
    c = cause.split(": ", 1)[-1] if cause.startswith("dependency: ") else cause
    m = re.match(r"missing (class|field|method) ([\w/.$]+)", c)
    if m:
        name = m.group(2).replace("/", ".")
        for prefix, label in (("net.minecraft.client.gui", "Minecraft client GUI"), ("net.minecraft.client", "Minecraft client"),
                              ("net.minecraft", "Minecraft"), ("net.fabricmc", "Fabric API / loader"),
                              ("org.apache.logging", "log4j"), ("com.mojang", "Mojang libraries"),
                              ("org.lwjgl", "LWJGL"), ("io.netty", "Netty")):
            if name.startswith(prefix):
                return "missing " + m.group(1) + ": " + label
        return "missing %s: other (%s...)" % (m.group(1), ".".join(name.split(".")[:3]))
    for key in ("static initializer failed", "null from stand-in", "null at", "mixin", "missing dependency", "timed out", "dependency not downloadable"):
        if c.startswith(key):
            return key
    return c.split(" at ")[0][:60]


def load_records(commit8):
    folder = os.path.join(FACTORY, "state", commit8)
    out = {}
    for f in sorted(os.listdir(folder)):
        if f.endswith(".json"):
            r = load_json(os.path.join(folder, f))
            if r:
                out[r["slug"]] = r
    return out


def latest_commit():
    base = os.path.join(FACTORY, "state")
    ds = sorted(os.listdir(base), key=lambda d: os.path.getmtime(os.path.join(base, d)), reverse=True)
    return ds[0] if ds else ""


def build(commit8="", note=False, date=None):
    commit8 = commit8 or latest_commit()
    recs = load_records(commit8)
    mods = []
    for r in sorted(recs.values(), key=lambda r: (["may-work", "covered", "data"].index(r["layer"]), r["rank"])):
        r = dict(r)
        r["cause"] = cause_of(r)
        mods.append(r)
    c = collections.Counter("starts" if m["starts"] is True else "data-only" if m["starts"] == "data-only" else "fails" for m in mods)
    by_layer = collections.defaultdict(collections.Counter)
    for m in mods:
        by_layer[m["layer"]]["starts" if m["starts"] is True else "data-only" if m["starts"] == "data-only" else "fails"] += 1
    by_kind = collections.Counter((m["kind"], "starts" if m["starts"] in (True, "data-only") else "fails") for m in mods)
    queue = {"schema": 1, "commit": (mods[0]["commit"] if mods else commit8), "updated": common_now(),
             "counts": {"swept": len(mods), "starts": c["starts"], "data-only": c["data-only"], "fails": c["fails"]},
             "by_layer": {k: dict(v) for k, v in by_layer.items()}, "mods": mods}
    write_json(os.path.join(FACTORY, "queue.json"), queue)
    write_text(os.path.join(FACTORY, "queue.md"), summary(queue, by_kind))
    report = cause_report(queue, date)
    write_text(os.path.join(FACTORY, "causes.md"), report)
    if note:
        write_text(note, report)
    return queue


def common_now():
    return datetime.datetime.now(datetime.timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ")


def summary(q, by_kind):
    n = q["counts"]
    out = ["# The sweep's queue (generated)", "",
           "Commit `%s`, updated %s: %d swept, **%d start**, %d data-only, %d fail." % (q["commit"][:8], q["updated"], n["swept"], n["starts"], n["data-only"], n["fails"]), "",
           "| layer | start | data-only | fail |", "|---|---:|---:|---:|"]
    for layer, v in q["by_layer"].items():
        out.append("| %s | %d | %d | %d |" % (layer, v.get("starts", 0), v.get("data-only", 0), v.get("fails", 0)))
    out += ["", "| kind | start | fail |", "|---|---:|---:|"]
    for kind in common.KINDS:
        if by_kind[(kind, "starts")] or by_kind[(kind, "fails")]:
            out.append("| %s | %d | %d |" % (kind, by_kind[(kind, "starts")], by_kind[(kind, "fails")]))
    out += ["", "## Start, by kind (the try specs' work)", ""]
    for kind in common.KINDS:
        names = [m["slug"] for m in q["mods"] if m["kind"] == kind and m["starts"] in (True, "data-only")]
        if names:
            out.append("- **%s** (%d): %s" % (kind, len(names), ", ".join(names[:80]) + (" ..." if len(names) > 80 else "")))
    return "\n".join(out) + "\n"


def cause_report(q, date=None):
    mods = [m for m in q["mods"] if m["starts"] is False]
    groups = collections.defaultdict(list)
    fams = collections.defaultdict(list)
    for m in mods:
        groups[m["cause"]].append(m)
        fams[family_of(m["cause"])].append(m)
    n = q["counts"]
    out = ["# The sweep: why mods do not start (%s)" % (date or datetime.date.today().isoformat()), "",
           "Generated by `tools/factory/queue.py` from the sweep's markers (`~/kiln-runs/factory/`), no model. Main's commit `%s`; "
           "%d candidates swept: **%d start**, %d are data-only, **%d fail**. Each failure is grouped by its first error line "
           "(`cause`), ranked by mods; one mod is counted once, under the first error Kiln reported for it. The start check is "
           "the census's (`kiln/tests/coverage.rs`, Java in a Podman container, D-139)." % (q["commit"][:8], n["swept"], n["starts"], n["data-only"], n["fails"]), "",
           "| layer | start | data-only | fail |", "|---|---:|---:|---:|"]
    for layer, v in q["by_layer"].items():
        out.append("| %s | %d | %d | %d |" % (layer, v.get("starts", 0), v.get("data-only", 0), v.get("fails", 0)))
    out += ["", "## Families (what the cause is about)", "", "| # | Family | Mods | Causes | Examples |", "|---:|---|---:|---:|---|"]
    for i, (fam, ms) in enumerate(sorted(fams.items(), key=lambda kv: -len(kv[1])), 1):
        out.append("| %d | %s | %d | %d | %s |" % (i, fam, len(ms), len({m["cause"] for m in ms}), ", ".join(m["slug"] for m in ms[:5])))
    out += ["", "## Causes, ranked by mods", "", "| # | Cause | Mods | Examples (by downloads) |", "|---:|---|---:|---|"]
    for i, (cause, ms) in enumerate(sorted(groups.items(), key=lambda kv: (-len(kv[1]), kv[0])), 1):
        if i > 60:
            break
        out.append("| %d | `%s` | %d | %s |" % (i, cause.replace("|", "\\|")[:110], len(ms), ", ".join(m["slug"] for m in ms[:6])))
    rest = len(groups) - 60
    if rest > 0:
        singles = sum(len(ms) for c, ms in sorted(groups.items(), key=lambda kv: (-len(kv[1]), kv[0]))[60:])
        out.append("| | %d more causes | %d | |" % (rest, singles))
    return "\n".join(out) + "\n"


if __name__ == "__main__":
    import argparse
    p = argparse.ArgumentParser()
    p.add_argument("--commit", default="")
    p.add_argument("--note", default="")
    a = p.parse_args()
    q = build(a.commit, a.note or False)
    print(json.dumps(q["counts"]), "->", os.path.join(FACTORY, "queue.json"))
