"""A short dossier of a mod's jar for whoever writes its try (at most 2 KB, no model, no network), and the kind guess.

  python3 -I tools/factory/dossier.py JAR [--slug S --description TEXT]      prints the dossier
"""
import json, os, re, struct, sys, zipfile

sys.path.insert(0, os.path.join(os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__)))), "catalogue"))
from classfile import parse_class  # noqa: E402

LIMIT = 2048
MARKERS = {  # kind -> names a class refers to when the mod does that
    "hud": ("HudRenderCallback", "HudElementRegistry", "HudLayerRegistrationCallback", "IdentifiedLayer"),
    "key": ("KeyBindingHelper", "KeyMapping", "KeyBinding"),
    "command": ("CommandRegistrationCallback", "ClientCommandRegistrationCallback", "ClientCommandManager",
                "LiteralArgumentBuilder", "ClientCommands"),
    "tooltip": ("ItemTooltipCallback", "TooltipComponent", "TooltipFlag"),
}
CONFIG = ("ModMenuApi", "AutoConfig", "me/shedaniel", "dev/isxander/yacl", "ConfigScreen")


def manifest_of(jar):
    try:
        return json.loads(jar.read("fabric.mod.json").decode("utf-8", "replace"), strict=False)
    except (KeyError, ValueError):
        return {}


def entrypoints_of(manifest):
    out = {}
    for kind, items in (manifest.get("entrypoints") or {}).items():
        names = []
        for item in items if isinstance(items, list) else [items]:
            names.append(item.get("value", "") if isinstance(item, dict) else str(item))
        out[kind] = names
    return out


def depends_of(manifest):
    d = manifest.get("depends") or {}
    return sorted(d) if isinstance(d, dict) else sorted(str(x) for x in d)


def own_classes(jar, limit=1500):
    n = 0
    for info in jar.infolist():
        if info.filename.endswith(".class") and not info.filename.startswith("META-INF/") and info.file_size < 2_000_000:
            try:
                yield info.filename, parse_class(jar.read(info))
            except (ValueError, struct.error, IndexError):
                continue
            n += 1
            if n >= limit:
                return


def literals(data):
    """The strings given to a `literal(...)` call (Brigadier's command names), read from the class's bytecode:
    `ldc "name"` right before an invoke of a method called literal. [] for a class with none."""
    if data[:4] != b"\xca\xfe\xba\xbe":
        return []
    count = struct.unpack_from(">H", data, 8)[0]
    utf8, string, member, nat = {}, {}, {}, {}
    pos, i = 10, 1
    try:
        while i < count:
            tag = data[pos]
            pos += 1
            if tag == 1:
                n = struct.unpack_from(">H", data, pos)[0]
                utf8[i] = data[pos + 2:pos + 2 + n].decode("utf-8", "replace")
                pos += 2 + n
            elif tag == 8:
                string[i] = struct.unpack_from(">H", data, pos)[0]
                pos += 2
            elif tag in (9, 10, 11):
                member[i] = struct.unpack_from(">HH", data, pos)[1]
                pos += 4
            elif tag == 12:
                nat[i] = struct.unpack_from(">H", data, pos)[0]
                pos += 4
            elif tag in (3, 4, 17, 18):
                pos += 4
            elif tag in (5, 6):
                pos += 8
                i += 1
            elif tag in (7, 16, 19, 20):
                pos += 2
            elif tag == 15:
                pos += 3
            else:
                return []
            i += 1
    except (struct.error, IndexError):
        return []
    literal = {k for k, n in member.items() if utf8.get(nat.get(n, 0)) == "literal"}
    if not literal:
        return []
    out = []
    for m in re.finditer(rb"\x12(.)([\xb6\xb8])(..)|\x13(..)([\xb6\xb8])(..)", data[pos:], re.S):
        idx = m.group(1)[0] if m.group(1) is not None else struct.unpack(">H", m.group(4))[0]
        call = m.group(3) if m.group(3) is not None else m.group(6)
        if struct.unpack(">H", call)[0] in literal and idx in string:
            out.append(utf8.get(string[idx], ""))
    return out


def lang_of(jar):
    for name in jar.namelist():
        if re.fullmatch(r"assets/[^/]+/lang/en_us\.json", name):
            try:
                data = json.loads(jar.read(name).decode("utf-8", "replace"), strict=False)
                return data if isinstance(data, dict) else {}
            except ValueError:
                return {}
    return {}


def facts(jar_path):
    """Everything the dossier says and the kind guess needs, as a dict."""
    out = {"manifest": {}, "kinds": [], "commands": [], "keys": [], "data": {}, "lang": {}, "classes": 0, "mixins": [],
           "config": False}
    try:
        jar = zipfile.ZipFile(jar_path)
    except (OSError, zipfile.BadZipFile):
        return out
    with jar:
        manifest = manifest_of(jar)
        out["manifest"] = manifest
        out["entrypoints"] = entrypoints_of(manifest)
        out["depends"] = depends_of(manifest)
        mixins = manifest.get("mixins") or []
        out["mixins"] = [m.get("config", "") if isinstance(m, dict) else str(m) for m in mixins]
        names = jar.namelist()
        data = {}
        for n in names:
            m = re.match(r"data/[^/]+/(worldgen/[^/]+|recipes?|structures?|loot_tables?|advancements?|tags|"
                         r"enchantment|damage_type|dimension|trim_\w+|banner_pattern|painting_variant)/", n)
            if m and not n.endswith("/"):
                data[m.group(1)] = data.get(m.group(1), 0) + 1
        out["data"] = data
        out["assets"] = {"textures": sum(1 for n in names if n.startswith("assets/") and "/textures/" in n),
                         "sounds": sum(1 for n in names if n.endswith(".ogg")),
                         "models": sum(1 for n in names if "/models/" in n and n.endswith(".json"))}
        out["lang"] = lang_of(jar)
        refs, commands, keys = set(), set(), set()
        for name, c in own_classes(jar):
            out["classes"] += 1
            if any(m[1] == "literal" for m in c["member_refs"]):
                try:
                    commands.update(x for x in literals(jar.read(name)) if re.fullmatch(r"[\w.-]{1,32}", x))
                except (KeyError, zipfile.BadZipFile):
                    pass
            refs |= c["class_refs"]
            for owner, member, _desc in c["member_refs"]:
                refs.add(owner)
                refs.add(owner + "." + member)
            for u in c["utf8s"]:
                if u.startswith("key.") and " " not in u and len(u) < 80:
                    keys.add(u)
        text = " ".join(refs)
        kinds = [k for k, marks in MARKERS.items() if any(m in text for m in marks)]
        out["config"] = any(m in text for m in CONFIG)
        if commands and "command" not in kinds:
            kinds.append("command")
        out["commands"] = sorted(commands)[:14]
        out["keys"] = sorted(keys)[:10]
        if keys and "key" not in kinds:
            kinds.append("key")
        if out["data"].get("recipe") or out["data"].get("recipes"):
            kinds.append("recipes")
        if any(k.startswith("worldgen/") or k.startswith("structure") for k in out["data"]):
            kinds.append("structures")
        out["kinds"] = kinds
    return out


HINTS = (("structures", r"structure|village|dungeon|temple|castle|biome|world ?gen|generat"), ("recipes", r"recipe|crafting|craft\b"),
         ("hud", r"\bhud\b|overlay|on-screen|crosshair|minimap"), ("key", r"key ?bind|hotkey|keybind|press"),
         ("command", r"command"), ("tooltip", r"tooltip"))


def kind_of(f, library=False, description=""):
    """(kind, kinds): the first of structures, recipes, hud, key, command, tooltip, library, other that applies.
    The jar's own markers first; the mod's description adds what the code does not show."""
    kinds = list(f.get("kinds", []))
    for kind, rx in HINTS:
        if kind not in kinds and re.search(rx, description or "", re.I) and (f.get("classes", 0) or kind in ("structures", "recipes")):
            kinds.append(kind)
    code = f.get("classes", 0) > 0
    if library and not kinds:
        return "library", ["library"]
    if not code and not kinds:
        return ("other", [])
    for k in ("structures", "recipes", "hud", "key", "command", "tooltip"):
        if k in kinds:
            return k, kinds
    return ("library" if library else "other"), kinds


def render(f, slug="", description="", library=False):
    m = f["manifest"]
    kind, kinds = kind_of(f, library, description)
    lines = ["%s: %s %s" % (m.get("id", slug), m.get("name", slug), m.get("version", "")),
             "kind (guess): %s%s" % (kind, " (also " + ", ".join(k for k in kinds if k != kind) + ")" if len(kinds) > 1 else "")]
    if description:
        lines.append("about: " + " ".join(description.split())[:260])
    ep = f.get("entrypoints") or {}
    if ep:
        lines.append("entrypoints: " + "; ".join("%s: %s" % (k, ", ".join(x for x in v if x)[:90]) for k, v in ep.items() if any(v)))
    deps = [d for d in f.get("depends", []) if d not in ("minecraft", "java", "fabricloader")]
    if deps:
        lines.append("depends: " + ", ".join(deps)[:150])
    if f["mixins"]:
        lines.append("mixins: " + ", ".join(f["mixins"])[:100])
    if f["commands"]:
        lines.append("commands (literal() in code): " + ", ".join(f["commands"]))
    if f["keys"]:
        lines.append("key bindings: " + ", ".join(f["keys"]))
    if f["config"]:
        lines.append("has a config screen (Mod Menu, Cloth, YACL)")
    if f["data"]:
        lines.append("data: " + ", ".join("%s %d" % (k, v) for k, v in sorted(f["data"].items(), key=lambda x: -x[1])[:8]))
    a = f.get("assets") or {}
    if any(a.values()):
        lines.append("assets: %d textures, %d models, %d sounds" % (a["textures"], a["models"], a["sounds"]))
    lang = f["lang"]
    if lang:
        pick = [(k, v) for k, v in lang.items() if isinstance(v, str)]
        pick.sort(key=lambda kv: (0 if re.search(r"key\.|command|tooltip|hud|\.desc", kv[0]) else 1, len(kv[1]) > 80))
        lines.append("language keys (%d): " % len(lang) + " | ".join("%s=%s" % (k[:36], v[:40]) for k, v in pick[:7]))
    text = "\n".join(lines)
    while len(text.encode("utf-8")) > LIMIT:
        lines.pop(-1 if len(lines) > 3 else 2)
        text = "\n".join(lines)
    return text + "\n"


if __name__ == "__main__":
    import argparse
    p = argparse.ArgumentParser()
    p.add_argument("jar")
    p.add_argument("--slug", default="")
    p.add_argument("--description", default="")
    a = p.parse_args()
    print(render(facts(a.jar), a.slug, a.description), end="")
