"""Shared by the sweep, the queue and the dossiers (README.md): paths, atomic JSON, the candidate order."""
import json, os, sys, tempfile

HERE = os.path.dirname(os.path.abspath(__file__))
REPO = os.path.dirname(os.path.dirname(HERE))
HOME = os.path.expanduser("~")
FACTORY = os.environ.get("KILN_FACTORY", os.path.join(HOME, "kiln-runs", "factory"))
DEFAULT_SCAN = os.path.join(HOME, "kiln-runs", "daily", "wt", "catalogue-dev", "catalogue", "scan.json")
KINDS = ("structures", "recipes", "hud", "key", "command", "tooltip", "library", "other")


def catalogue_on_path(wt):
    """The worktree's catalogue/ modules (scan.py, probe.py, classfile.py), for their downloader and dependency map."""
    folder = os.path.join(wt, "catalogue")
    if folder not in sys.path:
        sys.path.insert(0, folder)


def load_json(path, default=None):
    try:
        with open(path, encoding="utf-8") as f:
            return json.load(f)
    except (OSError, ValueError):
        return default


def write_json(path, data, indent=None):
    """Atomic: a power cut leaves the old file or the new one, never half."""
    os.makedirs(os.path.dirname(path), exist_ok=True)
    fd, tmp = tempfile.mkstemp(dir=os.path.dirname(path), prefix=".part-")
    with os.fdopen(fd, "w", encoding="utf-8") as f:
        json.dump(data, f, indent=indent, ensure_ascii=False)
    os.replace(tmp, path)


def write_text(path, text):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    fd, tmp = tempfile.mkstemp(dir=os.path.dirname(path), prefix=".part-")
    with os.fdopen(fd, "w", encoding="utf-8") as f:
        f.write(text)
    os.replace(tmp, path)


def key_of(entry):
    """The scan's key for a project's file (its cache key)."""
    version = entry.get("version") or {}
    return (version.get("file", {}).get("sha512") or version.get("id") or "")[:40]


def tried_projects(tried_path):
    """Project ids and jar URLs of every mod in catalogue/tried.json, whatever its result: not candidates."""
    tried = load_json(tried_path, {}) or {}
    ids, urls = set(), set()
    for mod in tried.get("mods", []):
        url = (mod.get("jar") or {}).get("url", "")
        urls.add(url)
        parts = url.split("/")
        if "data" in parts:
            ids.add(parts[parts.index("data") + 1])
    return ids, urls


def layer_of(entry):
    """0 may-work, 1 code fully covered and not checked, 2 data-only with structures or data files; None: not a candidate."""
    status = entry.get("status")
    if status in ("works", "doesnt-work", "in-development"):
        return None
    summary = entry.get("summary") or {}
    kinds = summary.get("entrypoints") or {}
    code = bool(kinds.get("client") or kinds.get("main"))
    data = summary.get("data") or {}
    if status == "may-work":
        return 0
    if (entry.get("missing") or {}).get("total", 0):
        return None
    if code:
        return 1
    if data.get("structures") or data.get("data_files"):
        return 2
    return None


def candidates(scan, tried_path, include=None):
    """[(rank, layer, slug, entry)] in sweep order: layer, then the scan's own order (most downloaded first)."""
    ids, urls = tried_projects(tried_path)
    out = []
    for rank, (slug, entry) in enumerate(scan["projects"].items()):
        version = entry.get("version") or {}
        file = version.get("file") or {}
        if not file.get("url") or not file.get("sha512"):
            continue
        layer = layer_of(entry)
        if layer is None or entry.get("id") in ids or file["url"] in urls:
            continue
        if include and slug not in include:
            continue
        out.append((rank, layer, slug, entry))
    out.sort(key=lambda t: (t[1], t[0]))
    return out


def sibling(name):
    """A module of this folder under a name of its own (queue.py would shadow the standard library's queue)."""
    import importlib.util
    spec = importlib.util.spec_from_file_location("factory_" + name, os.path.join(HERE, name + ".py"))
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    return module


def ipv4_first():
    """The PC has no working IPv6 route: urllib would wait out each IPv6 address (tools/ci/py/sitecustomize.py)."""
    import socket
    real = socket.getaddrinfo
    socket.getaddrinfo = lambda *a, **k: sorted(real(*a, **k), key=lambda x: x[0] != socket.AF_INET)


ipv4_first()
