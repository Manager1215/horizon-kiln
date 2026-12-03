"""Kiln's stand-in generator (D-057): Java stand-ins for the Minecraft and Fabric API classes the given mods use that
Kiln has no hand-written stand-in for, made from the names and signatures in the game's jars (no code), into
kiln/java-gen/. It reads class files only and runs nothing.

    python3 -I tools/kiln-stubs.py MOD.jar [MOD.jar ...]
    python3 -I tools/kiln-stubs.py --game JAR:JAR:... MOD.jar ...
    python3 -I tools/kiln-stubs.py MOD.jar ... --census MOD.jar ...   (what the jars after --census use of rendering is skipped)
    python3 -I tools/kiln-stubs.py --check [--game ...] MOD.jar ...    (a whole run, then the files put back: check.sh's
                                                                       `stubs` step, so a stand-in a run would break is seen)

--game names Minecraft 26.3's and the Fabric API's jars (and Fabric Loader's and authlib's); by default, the ones
Gradle downloaded for mods/kiln-testbench. Jars a mod carries inside it are read too. Each generated class has what
the mods use of it: the fields and methods they name, all its constructors, an interface's abstract methods (a mod's
lambda implements one), an enum's constants, a record's components, and the types these name (as bare classes when
nothing more is used). What the mods' Mixin accessors and invokers name goes into their target class itself, with the game's own
access, where the class has a stand-in. A method's body logs its first call (kiln.Missing) and gives back its type's
default (null, 0, false; a builder's `this`); a constructor passes on to its parent what it can. Then javac compiles
them with Kiln's hand-written stand-ins, and whatever doesn't compile is dropped, until all of it does. The report says
what is missing that the generator can't make: members of hand-written stand-ins, classes nested in them, classes the
game hasn't, and what accessors and invokers name that can't be made.

Run sh tools/build-java.sh first: the generator needs the libraries in target/kiln/lib. It starts from the build as
it is (D-153): Kiln's hand-written stand-ins, the generated parts inside them and kiln/java-gen, compiled together.
Hand-written stand-ins may name generated classes and members: what they name, and the game's methods they override,
are made too, as for a mod. The generated parts inside hand-written stand-ins are kept as they are (hand-written code
and kiln/java-gen use them); what is new goes into a new marked part. To write a generated class or member by hand,
write it in kiln/java, delete the generated one (its file in kiln/java-gen, or its line in a marked part), then
generate again. When it fails, the files are put back as they were.
"""
import glob
import io
import json
import os
import re
import shutil
import struct
import subprocess
import sys
import tempfile
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
HAND = ROOT / "kiln" / "java"
OUT = ROOT / "kiln" / "java-gen"
BUILT = ROOT / "target" / "kiln"
WATCHED = ("net/minecraft/", "com/mojang/", "net/fabricmc/")
# (The game's GUI, net/minecraft/client/gui/, is no longer in this list (D-274): the screens, widgets and layouts the
# census jars use are made too, as the generator makes them for any mod; only what they name from rendering is left out.)
# Rendering (D-205): classes under these are never generated, and members of them are never added to a hand-written
# stand-in. Kiln draws nothing of a mod's own through them yet, and a no-op stand-in would hide that a mod's drawing
# is missing; a type named only from here is dropped from a signature as a class the game doesn't have is.
SKIP = ("com/mojang/blaze3d/", "com/mojang/renderpearl/", "net/minecraft/client/renderer/",
        "net/minecraft/client/model/", "net/minecraft/client/particle/",
        "net/minecraft/client/resources/model/", "net/fabricmc/fabric/api/client/rendering/",
        "net/fabricmc/fabric/api/client/particle/", "net/fabricmc/fabric/impl/client/rendering/")
# Rendering classes made anyway, for loading only (D-224): the most-named ones of the census, so a mod that names them
# links. Their methods log their first call (kiln.Missing) and draw nothing; what they name from SKIP is still left out.
LOADS = {"com/mojang/blaze3d/Blaze3D", "com/mojang/blaze3d/vertex/DefaultVertexFormat",
         "com/mojang/renderpearl/api/pipeline/RenderPipeline", "com/mojang/renderpearl/api/pipeline/RenderPipeline$Builder",
         "com/mojang/renderpearl/api/pipeline/RenderPipeline$Snippet",
         "net/minecraft/client/renderer/rendertype/RenderSetup",
         "net/minecraft/client/renderer/rendertype/RenderSetup$RenderSetupBuilder", "net/minecraft/client/model/EntityModel",
         "net/minecraft/client/renderer/entity/LivingEntityRenderer",
         "net/minecraft/client/renderer/entity/state/LivingEntityRenderState",
         "net/minecraft/client/renderer/entity/state/AvatarRenderState",
         # D-265: what a mod names at start (a screen class in a static field, a particle's or a renderer's parent, a
         # pipeline's layouts), and nothing of the drawing.
         "net/minecraft/client/gui/screens/AlertScreen", "net/minecraft/client/gui/screens/achievement/StatsScreen",
         "net/minecraft/client/gui/screens/advancements/AdvancementsScreen",
         "net/minecraft/client/gui/screens/inventory/HangingSignEditScreen",
         "net/minecraft/client/gui/components/debug/DebugEntryNoop",
         "net/minecraft/client/particle/RisingParticle", "net/minecraft/client/particle/SingleQuadParticle",
         "net/minecraft/client/model/geom/builders/UVPair", "net/minecraft/client/renderer/BindGroupLayouts",
         "net/minecraft/client/renderer/entity/ThrownItemRenderer",
         "net/minecraft/client/renderer/entity/EntityRenderDispatcher",
         "net/minecraft/client/renderer/blockentity/BlockEntityRenderDispatcher",
         "net/minecraft/client/renderer/blockentity/state/EnchantTableRenderState",
         "net/minecraft/client/resources/model/sprite/Material",
         # What the mods of the census that didn't start named next (their rendering and screens, loaded only).
         "com/mojang/blaze3d/platform/Transparency",
         "net/minecraft/client/gui/components/ScrollableLayout",
         "net/minecraft/client/gui/components/StringWidget$TextOverflow",
         "net/minecraft/client/gui/screens/LevelLoadingScreen",
         "net/minecraft/client/gui/screens/ProgressScreen",
         "net/minecraft/client/gui/screens/WinScreen",
         "net/minecraft/client/gui/screens/advancements/AdvancementTab",
         "net/minecraft/client/gui/screens/advancements/AdvancementWidgetType",
         "net/minecraft/client/gui/screens/inventory/BeaconScreen",
         "net/minecraft/client/gui/screens/inventory/CartographyTableScreen",
         "net/minecraft/client/gui/screens/inventory/CommandBlockEditScreen",
         "net/minecraft/client/gui/screens/inventory/DispenserScreen",
         "net/minecraft/client/gui/screens/inventory/EnchantmentNames",
         "net/minecraft/client/gui/screens/inventory/HopperScreen",
         "net/minecraft/client/gui/screens/inventory/HorseInventoryScreen",
         "net/minecraft/client/gui/screens/inventory/JigsawBlockEditScreen",
         "net/minecraft/client/gui/screens/inventory/LecternScreen",
         "net/minecraft/client/gui/screens/inventory/LoomScreen",
         "net/minecraft/client/gui/screens/inventory/MinecartCommandBlockEditScreen",
         "net/minecraft/client/gui/screens/inventory/ShulkerBoxScreen",
         "net/minecraft/client/gui/screens/inventory/StonecutterScreen",
         "net/minecraft/client/gui/screens/inventory/StructureBlockEditScreen",
         "net/minecraft/client/gui/screens/recipebook/RecipeBookComponent$TabInfo",
         "net/minecraft/client/gui/screens/recipebook/SearchRecipeBookCategory",
         "net/minecraft/client/model/HumanoidModel$ArmPose",
         "net/minecraft/client/model/Model$Simple",
         "net/minecraft/client/model/animal/parrot/ParrotModel",
         "net/minecraft/client/model/animal/parrot/ParrotModel$Pose",
         "net/minecraft/client/model/geom/builders/CubeListBuilder",
         "net/minecraft/client/model/object/book/BookModel",
         "net/minecraft/client/model/object/book/BookModel$State",
         "net/minecraft/client/renderer/blockentity/BannerRenderer",
         "net/minecraft/client/renderer/blockentity/EnchantTableRenderer",
         "net/minecraft/client/renderer/entity/EntityRenderers",
         "net/minecraft/client/renderer/entity/ItemEntityRenderer",
         "net/minecraft/client/renderer/entity/layers/LivingEntityEmissiveLayer",
         "net/minecraft/client/renderer/entity/layers/LivingEntityEmissiveLayer$AlphaFunction",
         "net/minecraft/client/renderer/entity/state/ItemEntityRenderState",
         "net/minecraft/client/renderer/entity/state/ParrotRenderState",
         "net/minecraft/client/renderer/entity/state/WolfRenderState",
         "net/minecraft/client/renderer/item/CuboidItemModelWrapper$Unbaked",
         "net/minecraft/client/renderer/item/properties/conditional/ConditionalItemModelProperties",
         "net/minecraft/client/renderer/oit/OitPipelineSet$Builder",
         "net/minecraft/client/renderer/state/level/BlockBreakingRenderState",
         "net/minecraft/client/resources/model/geometry/BakedQuad$MaterialFlags",
         "com/mojang/renderpearl/api/pipeline/BlendFunction"}
# Census mods whose rendering is made all the same (D-277): the census's "rendering core" family, which start but name
# rendering classes and members. A census jar with one of these mod ids is treated as a jar before `--census`: what it
# names of rendering is made for loading only, as LOADS is (each method logs its first call and draws nothing).
RENDERS = {"immediatelyfast", "xaeroworldmap", "continuity", "placeholder-api", "moreculling", "puzzleslib", "balm",
           "melody", "bookshelf", "iceberg", "resourcefullib", "cwb", "naturescompass", "freecam", "bobby", "fabrishot",
           "tcdcommons", "shatterlib", "bettercombat", "fusion", "ixeris", "skyboxify", "pingwheel", "gammautils",
           "resourcify", "explorerscompass", "do_a_barrel_roll", "legendarytooltips", "unilib", "noxesium",
           "forcecloseworldloadingscreen", "dsurround",
           # The census's "entity/block-entity models and renderers" family (D-316, census 2026-11-27): their render
           # states, models, model layers and block-entity renderers, for loading only as the rest.
           "entityculling", "xaerominimap", "notenoughanimations", "skinlayers3d", "geckolib", "carryon", "capes",
           "lootr", "journeymap", "betterblockentities", "viafabricplus", "tslatentitystatus", "crawl", "jeresources",
           # The census of 2026-11-27's "rendering core" family, its first 20 by rank (D-325): the renderer mods
           # (Sodium and its add-ons, Iris, Distant Horizons, Athena), Litematica, FancyMenu, Better F3, Puzzle,
           # EnhancedVisuals, Replay Mod; for loading only as the rest.
           "sodium", "iris", "sodium-extra", "fancymenu", "distanthorizons", "betterf3", "litematica", "puzzle",
           "sspb", "athena", "enhancedvisuals", "replaymod",
           # D-318 wrote one rendering member each for these by hand, in the generator's form; a full run without
           # them in RENDERS drops those members (MOJANG_LOGO, getModelBoundingBox, CapeLayer.submit,
           # isPlayerUpsideDown, FireworkParticles$Starter's users).
           "drippyloadingscreen", "visualworkbench", "waveycapes", "chat_heads", "particle_core",
           # Polytone, Subtle Effects, Friends & Foes (D-314): their rendering, for loading only as the rest.
           "polytone", "subtle_effects", "friendsandfoes",
           # The census 2026-11-27's "rendering core" family, second half by rank (render-b): loading only, as the rest.
           "notenoughcrashes", "firstperson", "imblocker", "nuit", "make_bubbles_pop", "flashback", "shouldersurfing",
           "xaeroplus", "modernfix", "naturalist", "justzoom", "nuit_interop", "enchantinginfuser", "snowrealmagic",
           "tweakeroo", "fpsreducer", "voxy", "nvidium",
           # The census of 2026-11-28's 11-and-more family (D-345): Physics Mod, Flashback, Axiom, Euphoria Patches,
           # Emotecraft, AsyncParticles, Entity Model Features, ModernFix, BetterNether; for loading only as the rest.
           "physicsmod", "flashback", "axiom", "euphoria_patcher", "emotecraft", "asyncparticles",
           "entity_model_features", "modernfix", "betternether"}


def mod_id(jar):
    """The mod id in a jar's fabric.mod.json, or None."""
    try:
        with zipfile.ZipFile(jar) as z:
            return json.loads(z.read("fabric.mod.json").decode("utf-8", "replace"), strict=False).get("id")
    except (OSError, KeyError, ValueError, zipfile.BadZipFile):
        return None


def skipped(name):
    """Whether `name` is rendering the generator leaves out (SKIP, but not LOADS)."""
    return name.startswith(SKIP) and name not in LOADS
# Members a hand-written stand-in has in its own way, which a generated one would clash with (D-205): another type
# (`ServerPlayer.gameMode` is an int there), an override in a hand-written subclass with another return type
# (`ServerLevel.recipeAccess`), or an overload a lambda couldn't tell from the hand-written one (`FriendlyByteBuf.readNullable`).
# The mods that name them get the hand-written ones, or are listed as missing.
BY_HAND_ONLY = {("net/minecraft/world/level/Level", "method", "recipeAccess"),
                ("net/minecraft/server/level/ServerPlayer", "field", "gameMode"),
                ("net/minecraft/network/FriendlyByteBuf", "method", "readNullable"),
                ("net/minecraft/network/FriendlyByteBuf", "method", "writeNullable")}
REGION_START = "// Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only."
REGION_END = "// End of what tools/kiln-stubs.py generated."
HEADER = ("// Generated by tools/kiln-stubs.py from Minecraft 26.3's and the Fabric API's names and signatures: no code.\n"
          "// Don't edit it: write a stand-in by hand in kiln/java instead, and generate again.\n")

SCAN = None  # tools/kiln-scan.py, loaded by main
MODS = []  # the jars the stand-ins are made for
OWN = set()  # Kiln's own mods among them: its test, proof and hello mods (D-323)
CENSUS = set()  # of them, the jars after `--census`: what they use of rendering is left out (SKIP)
PUBLIC, PRIVATE, PROTECTED, STATIC, FINAL = 0x1, 0x2, 0x4, 0x8, 0x10
BRIDGE, VARARGS, INTERFACE, ABSTRACT, SYNTHETIC, ANNOTATION, ENUM = 0x40, 0x80, 0x200, 0x400, 0x1000, 0x2000, 0x4000
# Registered constants a generated class's static field may hold, by type: made by Kiln from their id (kiln.Constants).
CONSTANTS = {"Lnet/minecraft/core/component/DataComponentType;": "kiln.Constants.component",
             "Lnet/minecraft/sounds/SoundEvent;": "kiln.Constants.sound",
             "Lnet/minecraft/world/item/Item;": "kiln.Constants.item",
             "Lnet/minecraft/world/level/block/Block;": "kiln.Constants.block",
             "Lnet/minecraft/world/level/block/entity/BlockEntityType;": "kiln.Constants.blockEntityType",
             "Lnet/minecraft/world/level/block/state/properties/BooleanProperty;":
                 "net.minecraft.world.level.block.state.properties.BooleanProperty.create"}
# Records of keys a stand-in's static field holds, made from the field's id by a factory of the record (D-272).
BY_ID = {"Lnet/minecraft/references/BlockItemId;": "net.minecraft.references.BlockItemId.create",
         "Lnet/minecraft/tags/BlockItemTagId;": "net.minecraft.tags.BlockItemTagId.create"}
# Codecs a stand-in names, by type: one that a mod can build on and that fails only when it reads or writes a value.
CODECS = {"Lcom/mojang/serialization/Codec;": "kiln.Constants.codec",
          "Lcom/mojang/serialization/MapCodec;": "kiln.Constants.mapCodec",
          "Lnet/minecraft/network/codec/StreamCodec;": "kiln.Constants.streamCodec"}
# Collections a stand-in gives (D-254): empty, never null, so a mod can walk one or put in it at start (the game's own
# registries of this kind, `VillagerType.BY_BIOME`, are mutable maps mods fill). Guava's immutable ones stay immutable.
COLLECTIONS = {"java.util.List": "new java.util.ArrayList<>()", "java.util.Collection": "new java.util.ArrayList<>()",
               "java.util.Map": "new java.util.HashMap<>()", "java.util.Set": "new java.util.HashSet<>()",
               "com.google.common.collect.ImmutableList": "com.google.common.collect.ImmutableList.of()",
               "com.google.common.collect.ImmutableMap": "com.google.common.collect.ImmutableMap.of()",
               "com.google.common.collect.ImmutableSet": "com.google.common.collect.ImmutableSet.of()",
               # An id mapper mods put their kinds in at start (D-271: Thai Alphabet Blocks' tint source, `ItemTintSources`).
               "net.minecraft.util.ExtraCodecs.LateBoundIdMapper": "new net.minecraft.util.ExtraCodecs.LateBoundIdMapper<>()"}
PRIMITIVES = {"B": "byte", "C": "char", "D": "double", "F": "float", "I": "int", "J": "long", "S": "short",
              "Z": "boolean", "V": "void"}
DEFAULTS = {"byte": "0", "char": "'\\0'", "double": "0.0", "float": "0.0F", "int": "0", "long": "0L", "short": "0",
            "boolean": "false"}


# --- class files -------------------------------------------------------------------------------------------------

def parse(data):
    """A class file's names, flags, signatures, fields, methods, nested classes and record components."""
    if data[:4] != b"\xca\xfe\xba\xbe":
        raise ValueError("not a class file")
    count = struct.unpack(">H", data[8:10])[0]
    pool = [None] * count
    i, pos = 1, 10
    while i < count:
        tag = data[pos]
        if tag == 1:
            n = struct.unpack(">H", data[pos + 1:pos + 3])[0]
            pool[i] = ("utf8", data[pos + 3:pos + 3 + n].decode("utf-8", "replace"))
            pos += 3 + n
        elif tag == 3:
            pool[i] = ("int", struct.unpack(">i", data[pos + 1:pos + 5])[0])
            pos += 5
        elif tag == 4:
            pool[i] = ("float", struct.unpack(">f", data[pos + 1:pos + 5])[0])
            pos += 5
        elif tag == 5:
            pool[i] = ("long", struct.unpack(">q", data[pos + 1:pos + 9])[0])
            pos += 9
            i += 1
        elif tag == 6:
            pool[i] = ("double", struct.unpack(">d", data[pos + 1:pos + 9])[0])
            pos += 9
            i += 1
        elif tag in (7, 8, 16, 19, 20):
            pool[i] = (tag, struct.unpack(">H", data[pos + 1:pos + 3])[0])
            pos += 3
        elif tag in (9, 10, 11, 12, 17, 18):
            pool[i] = (tag,) + struct.unpack(">HH", data[pos + 1:pos + 5])
            pos += 5
        elif tag == 15:
            pos += 4
        else:
            raise ValueError(f"constant pool tag {tag}")
        i += 1

    def utf8(k):
        return pool[k][1]

    def cls(k):
        return utf8(pool[k][1]) if k else None

    def u2(p):
        return struct.unpack(">H", data[p:p + 2])[0]

    def attributes(p):
        """The attributes at `p` (their count first), by name: (start, length); and where they end."""
        n, p = u2(p), p + 2
        found = {}
        for _ in range(n):
            name, length = utf8(u2(p)), struct.unpack(">I", data[p + 2:p + 6])[0]
            found[name] = (p + 6, length)
            p += 6 + length
        return found, p

    access, this, sup, n = struct.unpack(">HHHH", data[pos:pos + 8])
    pos += 8
    interfaces = [cls(u2(pos + 2 * j)) for j in range(n)]
    pos += 2 * n
    members, ids, states = [], {}, None
    for kind in ("field", "method"):
        n = u2(pos)
        pos += 2
        for _ in range(n):
            flags, name, desc = struct.unpack(">HHH", data[pos:pos + 6])
            attrs, pos = attributes(pos + 6)
            if kind == "method" and utf8(name) == "<clinit>" and "Code" in attrs:
                start = attrs["Code"][0]
                length = struct.unpack(">I", data[start + 4:start + 8])[0]
                ids = clinit_ids(data[start + 8:start + 8 + length], pool, cls(this))
            if kind == "method" and utf8(name) == "createBlockStateDefinition" and utf8(desc) == STATE_BUILDER \
                    and "Code" in attrs:
                start = attrs["Code"][0]
                length = struct.unpack(">I", data[start + 4:start + 8])[0]
                states = state_properties(data[start + 8:start + 8 + length], pool)
            signature = utf8(u2(attrs["Signature"][0])) if "Signature" in attrs else None
            constant = None
            if "ConstantValue" in attrs:
                entry = pool[u2(attrs["ConstantValue"][0])]
                constant = utf8(entry[1]) if entry[0] == 8 else entry[1]
            members.append({"kind": kind, "access": flags, "name": utf8(name), "desc": utf8(desc),
                            "signature": signature, "constant": constant})
    attrs, _ = attributes(pos)
    signature = utf8(u2(attrs["Signature"][0])) if "Signature" in attrs else None
    inner = []
    if "InnerClasses" in attrs:
        p = attrs["InnerClasses"][0]
        for j in range(u2(p)):
            ic, oc, nm, fl = struct.unpack(">HHHH", data[p + 2 + 8 * j:p + 10 + 8 * j])
            inner.append({"inner": cls(ic), "outer": cls(oc), "name": utf8(nm) if nm else None, "access": fl})
    record = None
    if "Record" in attrs:
        p, record = attrs["Record"][0], []
        q = p + 2
        for _ in range(u2(p)):
            name, desc = utf8(u2(q)), utf8(u2(q + 2))
            sub, q = attributes(q + 4)
            record.append({"name": name, "desc": desc,
                           "signature": utf8(u2(sub["Signature"][0])) if "Signature" in sub else None})
    return {"name": cls(this), "access": access, "super": cls(sup), "interfaces": interfaces,
            "signature": signature, "members": members, "inner": inner, "record": record, "ids": ids,
            "states": states}


# The game's factories of an `Identifier` from strings, with how many strings each takes (D-348).
IDENTIFIER_MAKERS = {
    ("net/minecraft/resources/Identifier", "withDefaultNamespace", "(Ljava/lang/String;)Lnet/minecraft/resources/Identifier;"): 1,
    ("net/minecraft/resources/Identifier", "parse", "(Ljava/lang/String;)Lnet/minecraft/resources/Identifier;"): 1,
    ("net/minecraft/resources/Identifier", "fromNamespaceAndPath",
     "(Ljava/lang/String;Ljava/lang/String;)Lnet/minecraft/resources/Identifier;"): 2,
}


def clinit_ids(code, pool, owner):
    """What a class's static initializer says of each static field it sets, from the instructions just before: the
    last string loaded since the field before (its registry id, `Items.IRON_INGOT` is "iron_ingot"), the last class
    loaded (an enum property's values), and the static field it copies, when it sets the field straight from another
    (`RotatedPillarBlock.AXIS` is `BlockStateProperties.AXIS`). Names only: the code isn't kept."""
    found, last, klass, copied, i = {}, None, None, None, 0
    strings, made = [], None
    while i < len(code):
        op = code[i]
        just_copied = just_made = None
        if op in (0x12, 0x13):  # ldc, ldc_w
            k = code[i + 1] if op == 0x12 else struct.unpack(">H", code[i + 1:i + 3])[0]
            entry = pool[k]
            if entry and entry[0] == 8:
                last = pool[entry[1]][1]
                strings.append(last)
            elif entry and entry[0] == 7:
                klass = pool[entry[1]][1]
        elif op == 0xB2:  # getstatic
            ref = pool[struct.unpack(">H", code[i + 1:i + 3])[0]]
            nat = pool[ref[2]]
            just_copied = (pool[pool[ref[1]][1]][1], pool[nat[1]][1], pool[nat[2]][1])
        elif op == 0xB8:  # invokestatic
            ref = pool[struct.unpack(">H", code[i + 1:i + 3])[0]]
            nat = pool[ref[2]]
            call = (pool[pool[ref[1]][1]][1], pool[nat[1]][1], pool[nat[2]][1])
            # An id made of strings loaded just before (`PostChain.MAIN_TARGET_ID` is
            # `Identifier.withDefaultNamespace("main")`): the call and its strings, so the stand-in makes the same id.
            n = IDENTIFIER_MAKERS.get(call)
            if n and len(strings) >= n:
                just_made = (call[1], tuple(strings[-n:]))
        elif op == 0xB3:  # putstatic
            ref = pool[struct.unpack(">H", code[i + 1:i + 3])[0]]
            if pool[pool[ref[1]][1]][1] == owner:
                found[pool[pool[ref[2]][1]][1]] = {"id": last, "class": klass, "copies": copied, "identifier": made}
            last = klass = None
            strings = []
        copied = just_copied
        made = just_made
        i += op_length(code, i)
    return found


STATE_BUILDER = "(Lnet/minecraft/world/level/block/state/StateDefinition$Builder;)V"


def state_properties(code, pool):
    """The properties a block's `createBlockStateDefinition` gives its states (D-281): the static `Property` fields
    it loads, in order, and whether it calls its parent's first; None when it does anything else (a loop over a map of
    properties, a call of its own), so no list is guessed. Names only: the code isn't kept."""
    props, parent, i = [], False, 0
    while i < len(code):
        op = code[i]
        if op == 0xB2:  # getstatic
            ref = pool[struct.unpack(">H", code[i + 1:i + 3])[0]]
            nat = pool[ref[2]]
            field = (pool[pool[ref[1]][1]][1], pool[nat[1]][1], pool[nat[2]][1])
            if not (field[2].startswith("Lnet/minecraft/world/level/block/state/properties/")
                    and field[2].endswith("Property;")):
                return None
            if field not in props:
                props.append(field)
        elif 0xB6 <= op <= 0xB9:  # invokevirtual, invokespecial, invokestatic, invokeinterface
            ref = pool[struct.unpack(">H", code[i + 1:i + 3])[0]]
            nat = pool[ref[2]]
            owner, called = pool[pool[ref[1]][1]][1], pool[nat[1]][1]
            if called == "createBlockStateDefinition" and op == 0xB7:
                parent = True
            elif not (owner == "net/minecraft/world/level/block/state/StateDefinition$Builder" and called == "add"):
                return None
        elif op in (0xBA, 0xBB, 0xC5):  # invokedynamic, new, multianewarray: more than a list
            return None
        i += op_length(code, i)
    return {"properties": props, "parent": parent} if props or parent else None


def op_length(code, i):
    """How many bytes the instruction at `i` takes."""
    op = code[i]
    if op in (0x10, 0x12, 0x15, 0x16, 0x17, 0x18, 0x19, 0x36, 0x37, 0x38, 0x39, 0x3A, 0xA9, 0xBC):
        return 2
    if op in (0x11, 0x13, 0x14, 0x84, 0xBB, 0xBD, 0xC0, 0xC1, 0xC6, 0xC7) or 0x99 <= op <= 0xA8 or 0xB2 <= op <= 0xB8:
        return 3
    if op in (0xB9, 0xBA, 0xC8, 0xC9):
        return 5
    if op == 0xC5:
        return 4
    if op == 0xC4:  # wide
        return 6 if code[i + 1] == 0x84 else 4
    if op in (0xAA, 0xAB):  # tableswitch, lookupswitch
        p = i + 1 + (3 - i % 4)
        if op == 0xAA:
            low, high = struct.unpack(">ii", code[p + 4:p + 12])
            return p + 12 + 4 * (high - low + 1) - i
        (n,) = struct.unpack(">i", code[p + 4:p + 8])
        return p + 8 + 8 * n - i
    return 1


class Jars:
    """Class files by name, from jars (and the jars inside them), parsed when first asked for."""

    def __init__(self, jars, mods=False):
        self.where, self.cache, self.zips = {}, {}, []
        self.origin = {}  # class name -> the jar it came from (the top-level one, not one inside it)
        # The other copies of a class two jars both carry, (name, zip, origin): two versions of one library nested in
        # two mods (Wover 26.3.4 in worldweaver-neoforge, 26.302.2 in worldweaver) name different members of the game,
        # and what each names is made (D-275: the first copy alone dropped the other's).
        self.copies = []
        self.mods = mods  # the mods' jars: the Fabric API modules some carry are the game's, not the mod's (D-205)
        for jar in jars:
            self._index(zipfile.ZipFile(jar), str(jar))
        # The interfaces the Fabric API injects into the game's classes (its class tweakers' `inject-interface`
        # lines, D-346): a mod built with Loom calls `Item.allowComponentsUpdateAnimation` and
        # `BlockStateModel.emitQuads` on the game's class, so the stand-in implements the Fabric interface that has them.
        self.inject = {} if mods else dict(injected_interfaces(self.zips))

    def _index(self, z, origin):
        self.zips.append(z)
        for name in z.namelist():
            if name.endswith(".class") and not name.startswith("META-INF/"):
                if name[:-6] in self.where:
                    self.copies.append((name[:-6], z, origin))
                self.where.setdefault(name[:-6], z)
                self.origin.setdefault(name[:-6], origin)
            elif name.startswith("META-INF/jars/") and name.endswith(".jar"):
                if self.mods and name.rsplit("/", 1)[-1].startswith("fabric-"):
                    continue
                self._index(zipfile.ZipFile(io.BytesIO(z.read(name))), origin)

    def __contains__(self, name):
        return name in self.where

    def get(self, name):
        if name not in self.cache:
            z = self.where.get(name)
            try:
                self.cache[name] = parse(z.read(name + ".class")) if z else None
            except (ValueError, IndexError, struct.error):
                self.cache[name] = None
            info = self.cache[name]
            faces = [f for f in self.inject.get(name, ()) if info and f not in info["interfaces"] and f in self.where]
            if faces:
                info = self.cache[name] = dict(info, interfaces=info["interfaces"] + faces)
                if info["signature"]:
                    info["signature"] += "".join("L" + f + ";" for f in faces)
        return self.cache[name]

    def names(self):
        return list(self.where)

    def every_copy(self):
        """(name, zip, origin) of every class file, the copies of a class several jars carry included."""
        return [(n, self.where[n], self.origin.get(n)) for n in self.where] + self.copies

    def inherited(self, scan, owner, name, desc):
        """The game's classes above the jars' own `owner` where a member it names may be declared (kiln-scan's
        `inherited`): none when a class of the jars declares it."""
        jars = self

        class Parsed(dict):
            def get(self, key, default=None):
                if key not in self:
                    z = jars.where.get(key)
                    try:
                        self[key] = scan.parse_class(z.read(key + ".class")) if z else None
                    except (ValueError, IndexError, struct.error):
                        self[key] = None
                return dict.get(self, key) or default

        if not hasattr(self, "_parsed"):
            self._parsed = Parsed()
        return scan.inherited(self._parsed, owner, name, desc)


# --- signatures ----------------------------------------------------------------------------------------------------

def source_name(binary):
    return binary.replace("/", ".").replace("$", ".")


class Sig:
    """A descriptor or generic signature, as Java source; the classes it names collect in `used`."""

    def __init__(self, text, used, known=None):
        self.s, self.i, self.used, self.known = text, 0, used, known

    def peek(self):
        return self.s[self.i] if self.i < len(self.s) else ""

    def ident(self, stops):
        start = self.i
        while self.i < len(self.s) and self.s[self.i] not in stops:
            self.i += 1
        return self.s[start:self.i]

    def type_params(self):
        if self.peek() != "<":
            return []
        self.i += 1
        params = []
        while self.peek() != ">":
            name = self.ident(":")
            bounds = []
            self.i += 1
            if self.peek() not in (":",):
                bounds.append(self.ref())
            while self.peek() == ":":
                self.i += 1
                bounds.append(self.ref())
            params.append(name + (" extends " + " & ".join(bounds) if bounds and bounds != ["java.lang.Object"] else ""))
        self.i += 1
        return params

    def java(self):
        c = self.peek()
        if c in PRIMITIVES:
            self.i += 1
            return PRIMITIVES[c]
        return self.ref()

    def ref(self):
        c = self.peek()
        if c == "L":
            return self.class_type()
        if c == "T":
            self.i += 1
            name = self.ident(";")
            self.i += 1
            return name
        if c == "[":
            self.i += 1
            return self.java() + "[]"
        raise ValueError(f"bad signature {self.s!r} at {self.i}")

    def class_type(self):
        self.i += 1
        binary = self.ident("<.;")
        out = source_name(binary)
        if self.peek() == "<":
            out += self.type_args()
        while self.peek() == ".":
            self.i += 1
            simple = self.ident("<.;")
            binary += "$" + simple
            out += "." + simple
            if self.peek() == "<":
                out += self.type_args()
        self.i += 1
        self.used.add(binary)
        # A class there is no stand-in for (a library Kiln doesn't have): Object in its place.
        if self.known and not self.known(binary):
            return "java.lang.Object"
        return out

    def type_args(self):
        self.i += 1
        args = []
        while self.peek() != ">":
            c = self.peek()
            if c == "*":
                self.i += 1
                args.append("?")
            elif c == "+":
                self.i += 1
                args.append("? extends " + self.ref())
            elif c == "-":
                self.i += 1
                args.append("? super " + self.ref())
            else:
                args.append(self.ref())
        self.i += 1
        return "<" + ", ".join(args) + ">"

    def method(self):
        params = self.type_params()
        self.i += 1
        args = []
        while self.peek() != ")":
            args.append(self.java())
        self.i += 1
        result = self.java()
        return params, args, result


def erased(desc):
    """A descriptor's types as erased Java source names."""
    used = set()
    s = Sig(desc, used)
    if desc.startswith("("):
        _, args, result = s.method()
        return args, result
    return s.java()


# --- what to make --------------------------------------------------------------------------------------------------

class Plan:
    def __init__(self, game, kiln, libs):
        self.game, self.kiln, self.libs = game, kiln, libs
        self.classes = {}  # binary name -> set of (kind, name, desc) to include
        self.queue = []
        self.skip = False  # rendering classes (SKIP) are left out of what the mods name
        self.hand_extra = {}  # hand-written class -> members generated into it
        self.widened = set()  # (class, kind, name, desc) a mod's access widener makes public
        self.mixed = set()  # (class, kind, name, desc) a mod's Mixin accessor or invoker names: the game's own access
        self.report = {"hand_members": set(), "hand_nested": set(), "unknown": set(), "dropped": [],
                       "widened": set(), "mixin": {}, "skipped": set()}

    def hand(self, name):
        """A hand-written stand-in's class (its top-level source is in kiln/java)."""
        top = name.split("$")[0]
        return (HAND / (top + ".java")).is_file()

    def available(self, name):
        if name.startswith(("java/", "javax/", "jdk/", "sun/")):
            return True
        if name in self.libs or (self.hand(name) and name in self.kiln):
            return True
        return name in self.classes

    def want(self, name, members=()):
        """Make `name`, with `members` (expanded later, by `drain`); False when it can't be made."""
        if name.startswith(("java/", "javax/", "jdk/", "sun/")) or name in self.libs:
            return True
        if self.hand(name) and name in self.kiln:
            for m in members:
                if not (self.skip and skipped(name)):
                    self.extra(name, m)
            return True
        if self.skip and skipped(name):
            self.report["skipped"].add(name)
            return False
        if name not in self.game:
            self.report["unknown"].add(name)
            return False
        entry = self.classes.get(name)
        if entry is None:
            entry = self.classes[name] = set()
            self.queue.append(("class", name, None, self.skip))
        for m in members:
            if m not in entry:
                entry.add(m)
                self.queue.append(("member", name, m, self.skip))
        return True

    def extra(self, name, m):
        """A member the mods use that the hand-written `name` lacks: generated into it."""
        if m[1] == "<init>" or (name, m[0], m[1]) in BY_HAND_ONLY:
            self.report["hand_members"].add((name,) + m)
            return
        entry = self.hand_extra.setdefault(name, set())
        if m not in entry:
            entry.add(m)
            self.queue.append(("member", name, m, self.skip))

    def drain(self):
        """Everything the wanted classes and members need: their outer classes, parents, types; an interface's
        abstract methods, an enum's constants, a class's constructors."""
        was = self.skip
        while self.queue:
            what, name, m, self.skip = self.queue.pop()  # what a census jar named is skipped with what that names too
            info = self.game.get(name)
            if what == "member":
                found = self.member(name, *m)
                for t in self.types_of_member(found) if found else ():
                    self.want(t)
                # A static field the game sets from another class's (`RotatedPillarBlock.AXIS`): that one too.
                copies = (info or {}).get("ids", {}).get(m[1], {}).get("copies") if m[0] == "field" else None
                if copies and copies[0] != name:
                    self.use(copies[0], "field", copies[1], copies[2])
                continue
            if "$" in name:
                self.want(name.rsplit("$", 1)[0])
            for parent in [info["super"]] + info["interfaces"]:
                if parent:
                    self.want(parent)
            for t in self.types_of_class(info):
                self.want(t)
            own = []
            for x in info["members"]:
                if x["kind"] == "method" and info["access"] & INTERFACE and x["access"] & ABSTRACT:
                    own.append(("method", x["name"], x["desc"]))
                elif x["kind"] == "field" and info["access"] & ENUM and x["access"] & ENUM:
                    own.append(("field", x["name"], x["desc"]))
                elif x["kind"] == "method" and x["name"] == "<init>" and x["access"] & (PUBLIC | PROTECTED):
                    own.append(("method", "<init>", x["desc"]))
            self.want(name, own)
        self.skip = was

    def types_of_class(self, info):
        used = set()
        if info["signature"]:
            s = Sig(info["signature"], used)
            s.type_params()
            # The parents as the signature writes them: their type arguments too (`OptionsList extends
            # ContainerObjectSelectionList<OptionsList.AbstractEntry>`). Without them the writer puts Object in an
            # argument's place, out of the parent's bounds, and the class is made bare.
            while s.peek() == "L":
                s.class_type()
        for c in info["record"] or []:
            Sig(c["signature"] or c["desc"], used).java()
        return used

    def types_of_member(self, m):
        used = set()
        s = Sig(m["signature"] or m["desc"], used)
        if m["kind"] == "method":
            s.method()
        else:
            s.java()
        return used

    def member(self, owner, kind, name, desc):
        info = self.game.get(owner)
        for m in info["members"] if info else []:
            if m["kind"] == kind and m["name"] == name and m["desc"] == desc:
                return m
        return None

    def declaring(self, owner, kind, name, desc, seen=None):
        """The class in the game's hierarchy from `owner` that declares the member, or None."""
        seen = seen if seen is not None else set()
        if not owner or owner in seen:
            return None
        seen.add(owner)
        info = self.game.get(owner)
        if not info:
            return None
        if self.member(owner, kind, name, desc):
            return owner
        for parent in [info["super"]] + info["interfaces"]:
            found = self.declaring(parent, kind, name, desc, seen)
            if found:
                return found
        return None

    def use(self, owner, kind, name, desc):
        """A mod names this member: its declaring class gets it."""
        where = self.declaring(owner, kind, name, desc) or owner
        if self.skip and skipped(where):
            self.report["skipped"].add(where)
            return
        if self.hand(where) and where in self.kiln:
            if not kiln_has(self.kiln, where, kind, name, desc):
                self.extra(where, (kind, name, desc))
            return
        self.want(where, [(kind, name, desc)])

    def reach(self, owner, kind, name, desc):
        """Kiln's own code names this member (a hand-written stand-in, or one of Kiln's test and proof mods, D-323): one
        the game keeps private (`GameRule.defaultValue`, which `KilnGameRules` sets) is public in the stand-in, as an
        access widener makes it. A private member isn't made at all, and then Kiln's class that names it doesn't
        compile, whichever mods the run is for."""
        where = self.declaring(owner, kind, name, desc)
        found = self.member(where, kind, name, desc) if where and not is_hand(where) else None
        if found and found["access"] & PRIVATE:
            self.widened.add((where, kind, name, desc))

    def mixin(self, owner, kind, name, desc):
        """A mod's Mixin accessor or invoker names this member of its target (D-075). Mixin, and Kiln's Mixin, look
        for it in the target class itself, not in what it extends: it goes there, with the game's own access, when
        the game declares it there and Kiln has a stand-in for the class (one the mods name otherwise, or a
        hand-written one). Never over a member Kiln writes by hand, in the class or in what it extends: a generated
        one would hide it. Why one isn't made goes in the report."""
        key = (owner, kind, name, desc)
        info = self.game.get(owner)
        hand = self.hand(owner) and owner in self.kiln
        above = self.by_hand(owner, kind, name, desc) if info and name != "<init>" else None
        if info is None:
            why = "the game has no such class"
        elif info["access"] & INTERFACE:
            why = "an interface: Kiln's Mixin doesn't apply accessors and invokers to one yet"
        elif not self.member(owner, kind, name, desc):
            why = "the game's class doesn't declare it"
        elif not hand and owner not in self.classes:
            why = "no stand-in"  # Kiln has none for the class: nothing for the mixin to apply to.
        elif hand and (name, desc) in self.kiln[owner]["declared"]:
            why = "there"
        elif hand and kind == "field" and any(n == name and not d.startswith("(")
                                              for n, d in self.kiln[owner]["declared"]):
            why = "Kiln's hand-written stand-in has a field of that name, of another type"
        elif hand and name == "<init>":
            why = "a constructor of a hand-written stand-in: write it by hand"
        elif above:
            why = (f"Kiln's hand-written {source_name(above)} has it from what it extends" if above == owner else
                   f"Kiln writes it by hand in {source_name(above)}, which the target extends")
        else:
            self.mixed.add(key)
            if hand:
                self.extra(owner, (kind, name, desc))
            else:
                self.want(owner, [(kind, name, desc)])
            why = "made"
        self.report["mixin"][key] = why

    def by_hand(self, owner, kind, name, desc):
        """The hand-written class, `owner` or the nearest of what it extends in the game, whose stand-in has the
        member (in it or in what it extends by hand), or None."""
        if self.hand(owner) and owner in self.kiln:
            return owner if kiln_has(self.kiln, owner, kind, name, desc) else None
        info = self.game.get(owner)
        for parent in [info["super"]] + info["interfaces"] if info else []:
            found = self.by_hand(parent, kind, name, desc) if parent else None
            if found:
                return found
        return None


def kiln_has(kiln, owner, kind, name, desc):
    """Whether Kiln's hand-written `owner`, or what it extends, has the member (kiln-scan's rule)."""
    return SCAN.has_member(kiln, owner, name, desc, kind)


# --- Java source ---------------------------------------------------------------------------------------------------

class Writer:
    def __init__(self, plan):
        self.plan, self.game = plan, plan.game
        self.drop = set()  # (class, kind, name, desc) or (class, None, None, None) for a class's supertypes
        self.shells = set()  # classes made bare: a type with nothing in it

    def known(self, binary):
        return self.plan.available(binary)

    def files(self):
        """The generated files, and the hand-written ones with their generated regions: path -> (text, lines)."""
        tops, regions = {}, set(self.plan.hand_extra)
        for name in self.plan.classes:
            top = name.split("$")[0]
            if self.plan.hand(top):
                outer = name.rsplit("$", 1)[0]
                if self.plan.hand(outer) and outer in self.plan.kiln:
                    regions.add(outer)
                continue
            tops.setdefault(top, []).append(name)
        out = {}
        for top in sorted(tops):
            buf, lines = [], {}
            package = top.rsplit("/", 1)[0].replace("/", ".")
            buf.append(HEADER)
            buf.append(f"package {package};\n")
            self.write_class(top, buf, lines, 0)
            text = "\n".join(buf) + "\n"
            out[OUT / (top + ".java")] = (text, lines)
        by_file = {}
        for h in regions:
            by_file.setdefault(h.split("$")[0], []).append(h)
        for top, classes in by_file.items():
            path = HAND / (top + ".java")
            text = self.originals[path]
            inserts = []
            for h in classes:
                at, depth = body_end(text, top, h)
                if at is None:
                    self.plan.report["hand_nested"].add(h)
                    continue
                buf, lines = [], {}
                self.write_region(h, buf, lines, depth)
                if len(buf) == 2:
                    # Nothing new for it: no empty marked part (they piled up, one a run, before D-345).
                    continue
                region = "\n".join(buf) + "\n"
                if (self.game.get(h) or {}).get("access", 0) & ENUM and not enum_has_body(text, top, h):
                    # A hand-written enum of constants only: its members need the `;` that ends them.
                    region = ";\n" + region
                inserts.append((at, region, lines))
            inserts.sort(key=lambda x: x[0])
            result, mapping, last, added = [], {}, 0, 0
            for brace, region, lines in inserts:
                # On the closing brace's line when it stands alone there, else before the brace on a line of its own.
                line_start = text.rfind("\n", 0, brace) + 1
                at, prefix = (line_start, "") if not text[line_start:brace].strip() else (brace, "\n")
                chunk = text[last:at]
                if (self.game.get(h) or {}).get("access", 0) & ENUM and text[:at].rstrip()[-1:] not in ("", ";", "{"):
                    # An enum whose constants end without ';' (Kiln's `ScreenDirection`): members come after one.
                    body = chunk.rstrip()
                    chunk = (body[:-1] if body.endswith(",") else body) + ";\n"
                result.append(chunk)
                first = text[:at].count("\n") + 1 + added + len(prefix)
                for k, owner in lines.items():
                    mapping[first + k - 1] = owner
                result.append(prefix + region)
                added += (prefix + region).count("\n")
                last = at
            result.append(text[last:])
            out[path] = ("".join(result), mapping)
        return out

    def write_region(self, h, buf, lines, depth):
        """What the hand-written class `h` lacks, inside it: members, then nested classes."""
        info = self.game.get(h)
        ind = "    " * (depth + 1)
        self.emit(buf, lines, ind + REGION_START, (h, None))
        is_interface = bool(info and info["access"] & INTERFACE)
        wanted = self.plan.hand_extra.get(h, set())
        for m in info["members"] if info else []:
            key = (m["kind"], m["name"], m["desc"])
            if key not in wanted or (h,) + key in self.drop or m["access"] & (SYNTHETIC | BRIDGE):
                continue
            if m["kind"] == "field" and m["access"] & ENUM and info["access"] & ENUM:
                # A constant a hand-written enum lacks can't be made after its `;`: write it in the enum.
                self.plan.report["hand_members"].add((h,) + key)
                continue
            if m["kind"] == "field":
                self.emit(buf, lines, ind + self.field(h, m, is_interface), (h, m))
            elif m["name"] != "<init>":
                text = self.method(h, m, is_interface, bool(info["access"] & ENUM), concrete=True)
                self.emit(buf, lines, ind + text, (h, m))
        for ic in self.nested_of(h) if info else []:
            if not (self.plan.hand(ic["inner"]) and ic["inner"] in self.plan.kiln):
                self.write_class(ic["inner"], buf, lines, depth + 1)
        self.emit(buf, lines, ind + REGION_END, (h, None))

    def nested_of(self, name):
        info = self.game.get(name)
        found = []
        for ic in info["inner"]:
            if ic["outer"] == name and ic["name"] and ic["inner"] in self.plan.classes:
                found.append(ic)
        return found

    def flags_as_nested(self, name):
        outer = name.rsplit("$", 1)[0]
        for ic in (self.game.get(outer) or {}).get("inner", []):
            if ic["inner"] == name:
                return ic["access"]
        return None

    def write_class(self, name, buf, lines, depth):
        info = self.game.get(name)
        ind = "    " * depth
        nested_flags = self.flags_as_nested(name) if "$" in name else None
        access = nested_flags if nested_flags is not None else info["access"]
        simple = name.rsplit("$", 1)[-1] if "$" in name else name.rsplit("/", 1)[-1]
        used = set()
        type_params, parent, faces = [], None, []
        if info["signature"]:
            s = Sig(info["signature"], used, self.known)
            type_params = s.type_params()
            parent = s.ref()
            while s.peek():
                faces.append(s.ref())
        else:
            parent = source_name(info["super"]) if info["super"] else None
            faces = [source_name(i) for i in info["interfaces"]]
        dropped_parents = (name, None, None, None) in self.drop
        is_interface = info["access"] & INTERFACE
        is_annotation = info["access"] & ANNOTATION
        is_enum = info["access"] & ENUM and info["super"] == "java/lang/Enum"
        is_record = info["record"] is not None and info["super"] == "java/lang/Record"
        widened = (name, "class", None, None) in self.plan.widened
        mods = "public " if access & (PUBLIC | PROTECTED) or depth == 0 or widened else ""
        if depth > 0 and (access & STATIC or is_interface or is_enum or is_record):
            mods += "static "
        tp = "<" + ", ".join(type_params) + ">" if type_params else ""
        if dropped_parents:
            faces = []
            parent = None if not is_enum and not is_record else parent
        if name in self.shells:
            kind = "interface" if is_interface else "enum" if is_enum else "abstract class" \
                if info["access"] & ABSTRACT else "class"
            self.emit(buf, lines, f"{ind}{mods}{kind} {simple}{'' if is_enum else tp} {{", (name, None))
            if is_enum:
                constants = [m["name"] for m in info["members"] if m["kind"] == "field" and m["access"] & ENUM]
                self.emit(buf, lines, f"{ind}    " + ", ".join(constants) + ";", (name, None))
            elif not is_interface:
                self.emit(buf, lines, f"{ind}    protected {simple}() {{}}", (name, None))
            for ic in self.nested_of(name):
                self.write_class(ic["inner"], buf, lines, depth + 1)
            self.emit(buf, lines, ind + "}", (name, None))
            return
        if is_annotation:
            head = f"{ind}{mods}@interface {simple} {{"
        elif is_interface:
            ext = " extends " + ", ".join(faces) if faces else ""
            head = f"{ind}{mods}interface {simple}{tp}{ext} {{"
        elif is_enum:
            impl = " implements " + ", ".join(faces) if faces else ""
            head = f"{ind}{mods}enum {simple}{impl} {{"
        elif is_record:
            comps = ", ".join(f"{Sig(c['signature'] or c['desc'], set(), self.known).java()} {c['name']}"
                              for c in info["record"])
            impl = " implements " + ", ".join(faces) if faces else ""
            head = f"{ind}{mods}record {simple}{tp}({comps}){impl} {{"
        else:
            abstract = "abstract " if info["access"] & ABSTRACT else ""
            ext = f" extends {parent}" if parent and parent != "java.lang.Object" else ""
            impl = " implements " + ", ".join(faces) if faces else ""
            head = f"{ind}{mods}{abstract}class {simple}{tp}{ext}{impl} {{"
        self.emit(buf, lines, head, (name, None))
        wanted = self.plan.classes.get(name, set())
        members = [m for m in info["members"] if (m["kind"], m["name"], m["desc"]) in wanted
                   and (name, m["kind"], m["name"], m["desc"]) not in self.drop]
        if is_enum:
            constants = [m["name"] for m in info["members"] if m["kind"] == "field" and m["access"] & ENUM]
            self.emit(buf, lines, f"{ind}    " + (", ".join(constants) or "") + ";", (name, None))
        if is_annotation:
            members = []
        has_no_arg = False
        states = None if is_interface or is_enum or is_record or is_annotation else self.block_states(name, info)
        for m in members:
            if m["access"] & (SYNTHETIC | BRIDGE) or m["name"] == "<clinit>":
                continue
            if states and m["kind"] == "method" and m["name"] == "createBlockStateDefinition" \
                    and m["desc"] == STATE_BUILDER:
                continue
            key = (name, m["kind"], m["name"], m["desc"])
            if key not in self.plan.widened and key not in self.plan.mixed and (
                    m["access"] & PRIVATE or not m["access"] & (PUBLIC | PROTECTED) and not is_interface):
                continue
            if m["kind"] == "field":
                if is_enum and m["access"] & ENUM:
                    continue
                self.emit(buf, lines, ind + "    " + self.field(name, m, is_interface), (name, m))
            elif m["name"] == "<init>":
                if is_record and m["desc"] != "(" + "".join(c["desc"] for c in info["record"]) + ")V":
                    self.emit(buf, lines, ind + "    " + self.record_constructor(info, simple, m), (name, m))
                    continue
                if is_enum or is_record or is_interface:
                    continue
                text, no_arg = self.constructor(name, simple, m, nested_flags)
                has_no_arg = has_no_arg or no_arg
                self.emit(buf, lines, ind + "    " + text, (name, m))
            else:
                if is_record and any(c["name"] == m["name"] for c in info["record"]) and m["desc"].startswith("()"):
                    continue
                if is_enum and m["name"] in ("values", "valueOf"):
                    continue
                self.emit(buf, lines, ind + "    " + self.method(name, m, is_interface, is_enum), (name, m))
        if states:
            self.emit(buf, lines, ind + "    " + states[1], (name, states[0]))
        if not (is_interface or is_enum or is_record or is_annotation or has_no_arg):
            self.emit(buf, lines, ind + "    " + self.no_arg(name, simple), (name, None))
        for ic in self.nested_of(name):
            self.write_class(ic["inner"], buf, lines, depth + 1)
        self.emit(buf, lines, ind + "}", (name, None))

    def block_states(self, name, info):
        """A game block's `createBlockStateDefinition` with the properties the game's gives its states (D-281), so a
        mod's block made on it (Lootr's shulker box, a mod's stem on `StemBlock`) can set them: (the method, its
        source); None when the game's adds properties the stand-ins can't name."""
        found = info.get("states")
        method = next((m for m in info["members"] if m["kind"] == "method"
                       and m["name"] == "createBlockStateDefinition" and m["desc"] == STATE_BUILDER), None)
        if not found or not method:
            return None
        refs = []
        for owner, field, desc in found["properties"]:
            ref = self.property_ref(owner, field, desc)
            if not ref:
                return None
            refs.append(ref)
        body = "super.createBlockStateDefinition(p0); " if found["parent"] else ""
        if refs:
            body += "p0.add(" + ", ".join(refs) + "); "
        return method, ("protected void createBlockStateDefinition(net.minecraft.world.level.block.state."
                        "StateDefinition.Builder<net.minecraft.world.level.block.Block, net.minecraft.world.level."
                        "block.state.BlockState> p0) { " + body + "}")

    def property_ref(self, owner, field, desc):
        """A static property field as source: the field itself when the stand-ins have it, else the one the game sets
        it from (`ShulkerBoxBlock.FACING` is `DirectionalBlock.FACING`, which is `BlockStateProperties.FACING`)."""
        seen = set()
        while owner and (owner, field) not in seen:
            seen.add((owner, field))
            if self.known(owner) and (
                    owner in self.plan.kiln and kiln_has(self.plan.kiln, owner, "field", field, desc)
                    or ("field", field, desc) in self.plan.classes.get(owner, set())
                    or ("field", field, desc) in self.plan.hand_extra.get(owner, set())):
                return f"{source_name(owner)}.{field}"
            info = self.game.get(owner) or {}
            if not any(m["kind"] == "field" and m["name"] == field for m in info.get("members", [])):
                owner = info.get("super")  # inherited: `EndRodBlock.FACING` is declared in `DirectionalBlock`
                continue
            ref = info.get("ids", {}).get(field, {}).get("copies")
            if not ref or ref[2] != desc:
                return None
            owner, field = ref[0], ref[1]
        return None

    def emit(self, buf, lines, text, owner):
        start = sum(b.count("\n") + 1 for b in buf) + 1
        buf.append(text)
        for k in range(text.count("\n") + 1):
            lines[start + k] = owner

    def access(self, owner, m, public):
        """A member's access as written: public, else protected; one a Mixin accessor or invoker names keeps the
        game's own (a private method stays private, so an invoker doesn't reach a mod's own method of that name)."""
        if public:
            return "public "
        if (owner, m["kind"], m["name"], m["desc"]) in self.plan.mixed:
            return "protected " if m["access"] & PROTECTED else "private " if m["access"] & PRIVATE else ""
        return "protected "

    def field(self, owner, m, in_interface):
        t = Sig(m["signature"] or m["desc"], set(), self.known).java()
        static = m["access"] & STATIC or in_interface
        public = m["access"] & PUBLIC or in_interface or (owner, "field", m["name"], m["desc"]) in self.plan.widened
        mods = self.access(owner, m, public) + ("static " if static else "")
        if static and m["access"] & FINAL or in_interface:
            mods += "final "
        value = literal(m["constant"], m["desc"]) if m["constant"] is not None else default(t)
        factory = self.factory(owner, m) if static and m["constant"] is None else None
        if factory:
            value = factory
        elif static and m["constant"] is None and self.copies(owner, m):
            value = self.copies(owner, m)
        elif static and m["constant"] is None and m["desc"] == "Lnet/minecraft/resources/Identifier;" \
                and self.clinit(owner, m).get("identifier"):
            # An id the game's static initializer makes from strings (`PostChain.MAIN_TARGET_ID`): the same call with
            # the same strings, never null, so a mod's `Set.of` of it goes on (D-348).
            call, parts = self.clinit(owner, m)["identifier"]
            value = f'net.minecraft.resources.Identifier.{call}({", ".join(json.dumps(p) for p in parts)})'
        elif static and m["desc"] == "Lnet/minecraft/world/level/block/state/properties/EnumProperty;" \
                and self.clinit(owner, m).get("class") and self.known(self.clinit(owner, m)["class"]):
            value = (f'net.minecraft.world.level.block.state.properties.EnumProperty.create("{self.constant_id(owner, m)}", '
                     f'{source_name(self.clinit(owner, m)["class"])}.class)')
        elif static and m["desc"] == "Lnet/fabricmc/fabric/api/event/Event;" and m["signature"]:
            listener = Sig(m["signature"], set(), self.known).java()
            inner = listener[listener.index("<") + 1:listener.rindex(">")] if "<" in listener else ""
            if inner and "<" not in inner and inner != "java.lang.Object":
                value = f"kiln.Constants.event({inner}.class)"
        elif static and m["desc"] == "Lnet/minecraft/world/level/block/WeatheringCopperCollection;" \
                and owner in ("net/minecraft/world/level/block/Blocks", "net/minecraft/world/item/Items"):
            # A copper block's weather states (`Blocks.CUT_COPPER`): the game's blocks or items by their ids.
            kind = "Blocks" if owner.endswith("Blocks") else "Items"
            value = f'kiln.Constants.copper{kind}("{m["name"].lower()}")'
        elif static and m["desc"] == "Lnet/minecraft/resources/ResourceKey;" and m["signature"] \
                and "Lnet/minecraft/core/Registry<" in m["signature"]:
            # A registry's key (`EquipmentAssets.ROOT_ID`): by the id the game's static initializer gives it.
            rid = self.clinit(owner, m).get("id") or m["name"].lower()
            value = ('net.minecraft.resources.ResourceKey.createRegistryKey('
                     f'net.minecraft.resources.Identifier.withDefaultNamespace("{rid}"))')
        elif static and m["constant"] is None and m["desc"] == "Lnet/minecraft/world/phys/shapes/VoxelShape;":
            # A shape (`AbstractCauldronBlock.SHAPE`): the full block, never null, so a mod's `Shapes.or` of it goes on (D-272).
            value = "net.minecraft.world.phys.shapes.Shapes.block()"
        elif static and m["constant"] is None and m["desc"] == "Ljava/util/function/Predicate;":
            # A predicate (`EntitySelector.NO_SPECTATORS`): one that lets everything through, so `and` goes on (D-272).
            value = "x -> true"
        elif static and m["constant"] is None and re.match(r"Lit/unimi/dsi/fastutil/\w+/\w+(OpenHashMap|OpenHashSet|ArrayList);", m["desc"]):
            # A fastutil map or list a static field holds (`VibrationSystem.VIBRATION_FREQUENCY_FOR_EVENT`): an empty one
            # a mod puts its entries in at start (D-272).
            value = f"new {source_name(m['desc'][1:-1])}{'<>' if '<' in t else ''}()"
        elif static and m["constant"] is None and m["desc"] in BY_ID:
            # A record of keys made from one id (`BlockItemIds.PUMPKIN`, `BlockItemTags.BUTTONS`): D-272.
            value = f'{BY_ID[m["desc"]]}("{self.constant_id(owner, m)}")'
        elif static and m["constant"] is None and m["desc"] == "Lnet/minecraft/resources/ResourceKey;" and m["signature"] \
                and self.registry_id(m["signature"]):
            # A key of an entry of a registry (`Items.X`'s item key, `Biomes.PLAINS`): the registry's id from the game's
            # `Registries`, the entry's from the static initializer (D-272). Keys are one a name, so it equals the game's.
            value = ('net.minecraft.resources.ResourceKey.create(net.minecraft.resources.ResourceKey.createRegistryKey('
                     f'net.minecraft.resources.Identifier.withDefaultNamespace("{self.registry_id(m["signature"])}")), '
                     f'net.minecraft.resources.Identifier.withDefaultNamespace("{self.constant_id(owner, m)}"))')
        elif static and m["constant"] is None and self.key_value(owner, m, t):
            value = self.key_value(owner, m, t)
        elif static and m["constant"] is None and m["desc"] in CODECS:
            value = f'{CODECS[m["desc"]]}("{source_name(owner)}.{m["name"]}")'
        elif static and m["constant"] is None and m["desc"] in CONSTANTS:
            value = f'{CONSTANTS[m["desc"]]}("{self.constant_id(owner, m)}")'
        if static and value == "null" and m["constant"] is None and empty_collection(t):
            # A collection (`ArgumentTypeInfos.BY_CLASS`, a mod's accessor puts in it): an empty one (D-254).
            value = empty_collection(t)
        elif static and value == "null" and self.made_new(m["desc"], owner):
            # A static field of a plain class anyone can make (`ItemModels.ID_MAPPER`): one, so calls on it go on.
            value = f"new {source_name(m['desc'][1:-1])}{'<>' if '<' in t else ''}()"
        elif static and value == "null" and self.empty_record(m["desc"]):
            # A record constant (`ItemAttributeModifiers.EMPTY`): one with nothing in it.
            value = self.empty_record(m["desc"])
        if not static and not m["access"] & FINAL:
            return f"{mods}{t} {m['name']};"
        if not static:
            return f"{mods}{t} {m['name']};"
        return f"{mods}{t} {m['name']} = {value};"

    def any_interface(self, desc):
        """Whether a descriptor names a public interface: java.util.function's, or the game's."""
        name = desc[1:-1] if desc.startswith("L") and desc.endswith(";") else None
        if not name:
            return False
        if name.startswith("java/util/function/"):
            return True
        info = self.game.get(name)
        if not info or not info["access"] & INTERFACE or info["access"] & ANNOTATION or name in self.shells:
            return False
        if name not in self.plan.classes and not self.plan.hand(name):
            return False
        flags = self.flags_as_nested(name) if "$" in name else info["access"]
        return bool((flags or 0) & PUBLIC)

    def empty_record(self, desc):
        """`new R(null, 0, ...)` for a record R a descriptor names, else None: a generated one, or a hand-written one
        whose canonical constructor is the game's (`BlockSetTypeBuilder.build`'s `BlockSetType`, D-153)."""
        name = desc[1:-1] if desc.startswith("L") and desc.endswith(";") else None
        info = self.game.get(name) if name else None
        if not info or info["record"] is None or info["super"] != "java/lang/Record" or name in self.shells \
                or (name, None, None, None) in self.drop:
            return None
        if self.plan.hand(name):
            canonical = "(" + "".join(c["desc"] for c in info["record"]) + ")V"
            if name not in self.plan.kiln or ("<init>", canonical) not in self.plan.kiln[name]["declared"]:
                return None
        elif name not in self.plan.classes:
            return None
        if "$" in name and not (self.flags_as_nested(name) or 0) & STATIC:
            return None
        generic = info["signature"] and info["signature"].startswith("<")
        return f"new {source_name(name)}{'<>' if generic else ''}({self.record_args(info, [])})"

    def made_new(self, desc, owner):
        """Whether `owner` can write `new X()` for the class a descriptor names: one generated here, concrete, with a
        public constructor without arguments, or the generated protected one in `owner`'s own package."""
        if not desc.startswith("L") or not desc.endswith(";"):
            return False
        name = desc[1:-1]
        if "$" in name and not (self.flags_as_nested(name) or 0) & STATIC:
            return False
        info = self.game.get(name)
        if not info or name not in self.plan.classes or self.plan.hand(name) or name in self.shells:
            return False
        if info["access"] & (INTERFACE | ABSTRACT | ENUM) or info["record"] is not None:
            return False
        if (name, None, None, None) in self.drop:
            return False
        if name.rsplit("/", 1)[0] == owner.rsplit("/", 1)[0]:
            return True
        return any(m["name"] == "<init>" and m["desc"] == "()V" and m["access"] & PUBLIC
                   and (name, "method", "<init>", "()V") not in self.drop for m in info["members"])

    def own_params(self, owner):
        """The class's own type parameters as a use writes them: `<B, V>`, or nothing."""
        info = self.game.get(owner)
        if not info or not info["signature"] or not info["signature"].startswith("<"):
            return ""
        params = Sig(info["signature"], set(), self.known).type_params()
        return "<" + ", ".join(p.split(" ")[0] for p in params) + ">"

    def record_args(self, info, args):
        """A record's components from a factory's arguments: each by its type, in order; a default where none fits."""
        mine = [a.split("<")[0].replace("...", "[]") for a in args]
        used, out = set(), []
        for c in info["record"]:
            t = Sig(c["desc"], set(), self.known).java()
            full = Sig(c["signature"] or c["desc"], set(), self.known).java()
            # A component of a type variable (`InclusiveRange<T>`'s): an argument of its bound or of the variable fits,
            # cast to it, and is used again when there is no other (`InclusiveRange(T)` is the range of one value,
            # D-317).
            var = re.fullmatch(r"[A-Z][A-Za-z0-9_]*", full) is not None
            k = next((i for i, a in enumerate(mine) if (a == t or var and a == full) and i not in used), None)
            if k is None and var:
                k = next((i for i, a in enumerate(mine) if a in (t, full)), None)
            if k is not None:
                used.add(k)
                if var:
                    out.append(f"p{k}" if args[k] == full else f"({full}) p{k}")
                    continue
                # The same class with other type arguments (`MapCodec<P>` for `MapCodec<UnbakedSwitch<P, T>>`): raw.
                out.append(f"p{k}" if args[k].replace("...", "[]") == full or "<" not in full else f"({t}) p{k}")
            elif c["desc"] in CODECS:
                out.append(f'{CODECS[c["desc"]]}("{source_name(info["name"])}.{c["name"]}")')
            else:
                out.append(f"({t}) {default(t)}")
        return ", ".join(out)

    def clinit(self, owner, m):
        return (self.game.get(owner) or {}).get("ids", {}).get(m["name"], {})

    def registry_id(self, signature):
        """The id of the registry a `ResourceKey<X>` signature is for ("item", "worldgen/biome"), from the game's
        `Registries`: the field there whose type is `ResourceKey<Registry<X>>`; None when no registry has X."""
        if not hasattr(self, "_registry_ids"):
            self._registry_ids = {}
            info = self.game.get("net/minecraft/core/registries/Registries") or {}
            for f in info.get("members", []):
                sig = f.get("signature") or ""
                hit = re.match(r"Lnet/minecraft/resources/ResourceKey<Lnet/minecraft/core/Registry<L([^;<]+)", sig)
                rid = info.get("ids", {}).get(f["name"], {}).get("id")
                if f["kind"] == "field" and hit and rid and hit.group(1) not in self._registry_ids:
                    self._registry_ids[hit.group(1)] = rid
        hit = re.match(r"Lnet/minecraft/resources/ResourceKey<L([^;<]+)", signature)
        return self._registry_ids.get(hit.group(1)) if hit else None

    def registry_ids(self):
        """The game's registries by the class of what they hold (`net/minecraft/world/level/block/Block` is "block"):
        the id the game's `Registries` class gives each of its keys."""
        if getattr(self, "_registry_ids", None) is None:
            info = self.game.get("net/minecraft/core/registries/Registries") or {}
            found = {}
            for x in info.get("members", []):
                mm = x["kind"] == "field" and x["signature"] and re.match(
                    r"Lnet/minecraft/resources/ResourceKey<Lnet/minecraft/core/Registry<L([^<;]+)", x["signature"])
                rid = info.get("ids", {}).get(x["name"], {}).get("id")
                if mm and rid:
                    found.setdefault(mm.group(1), rid)
            self._registry_ids = found
        return self._registry_ids

    def key_value(self, owner, m, t):
        """A tag's key (`EntityTypeTags.UNDEAD`) or a registry entry's (`PoiTypes.ARMORER`), made by the id the game's
        static initializer gives it, in the registry of what it names: never `new TagKey<>(null, null)`, one value
        for every key, which a mod's map of them refuses (Apoli, D-275). None when the id or the registry isn't known."""
        if m["desc"] not in ("Lnet/minecraft/tags/TagKey;", "Lnet/minecraft/resources/ResourceKey;") or not m["signature"]:
            return None
        mm = re.match(r"Lnet/minecraft/(?:tags/TagKey|resources/ResourceKey)<L([^<;]+)", m["signature"])
        key = self.clinit(owner, m).get("id")
        rid = self.registry_ids().get(mm.group(1)) if mm else None
        if not rid or not key or mm.group(1) == "net/minecraft/core/Registry":
            return None
        registry = ("(net.minecraft.resources.ResourceKey) net.minecraft.resources.ResourceKey.createRegistryKey("
                    f'net.minecraft.resources.Identifier.parse("{rid}"))')
        make = "net.minecraft.tags.TagKey.create" if m["desc"].endswith("TagKey;") else "net.minecraft.resources.ResourceKey.create"
        return f'({t}) {make}({registry}, net.minecraft.resources.Identifier.parse("{key}"))'

    def constant_id(self, owner, m):
        """A registered constant's id: the string the game's static initializer loaded last before setting it, if it
        ends with the constant's name ("block.anvil.use" for ANVIL_USE, not "empty" before FLUID), else the name."""
        loaded = self.clinit(owner, m).get("id") or ""
        flat = re.sub(r"[^a-z0-9]", "", loaded.lower())
        name = m["name"].lower()
        return loaded if flat and flat.endswith(name.replace("_", "")) else name

    def copies(self, owner, m):
        """The static field the game sets this one from (`RotatedPillarBlock.AXIS = BlockStateProperties.AXIS`), as
        source, when that one is there too and of the same type."""
        ref = self.clinit(owner, m).get("copies")
        if not ref or ref[2] != m["desc"] or ref[0] == owner or not self.known(ref[0]):
            return None
        there = ref[0] in self.plan.kiln and kiln_has(self.plan.kiln, ref[0], "field", ref[1], ref[2]) or \
            ("field", ref[1], ref[2]) in self.plan.classes.get(ref[0], set()) or \
            ("field", ref[1], ref[2]) in self.plan.hand_extra.get(ref[0], set())
        return f"{source_name(ref[0])}.{ref[1]}" if there else None

    def factory(self, owner, m):
        """A hand-written registry class's constant made as its others are: its factory (`Items.register(String)`)
        with the id the game's static initializer gives it, or its name in lower case."""
        if not self.plan.hand(owner) or owner not in self.plan.kiln:
            return None
        made = [n for n, d in self.plan.kiln[owner]["declared"] if d == "(Ljava/lang/String;)" + m["desc"]]
        if not made:
            return None
        return f'{made[0]}("{self.constant_id(owner, m)}")'

    def params(self, m, skip_outer=False):
        params, args, result = Sig(m["signature"] or m["desc"], set(), self.known).method()
        if skip_outer and not m["signature"]:
            args = args[1:]
        if m["access"] & VARARGS and args and args[-1].endswith("[]"):
            args[-1] = args[-1][:-2] + "..."
        return params, args, result

    def method(self, owner, m, in_interface, in_enum, concrete=False):
        """A method with a body that logs and gives back a default; `concrete` (in a hand-written class, whose own
        subclasses don't have it) gives an abstract one a body too."""
        tps, args, result = self.params(m)
        tp = "<" + ", ".join(tps) + "> " if tps else ""
        decl = ", ".join(f"{a} p{i}" for i, a in enumerate(args))
        static = m["access"] & STATIC
        if in_interface:
            if m["access"] & ABSTRACT and not concrete:
                return f"{tp}{result} {m['name']}({decl});"
            mods = "static " if static else "default "
        else:
            public = m["access"] & PUBLIC or (owner, "method", m["name"], m["desc"]) in self.plan.widened
            mods = self.access(owner, m, public)
            if static:
                mods += "static "
            if m["access"] & ABSTRACT and not in_enum and not concrete:
                return f"{mods}abstract {tp}{result} {m['name']}({decl});"
        call = f'kiln.Missing.called("{source_name(owner)}.{m["name"]}");'
        if result == "void":
            return f"{mods}{tp}void {m['name']}({decl}) {{ {call} }}"
        own = source_name(owner)
        info = self.game.get(owner)
        plain = info and not info["access"] & (INTERFACE | ABSTRACT | ENUM) and info["record"] is None \
            and owner not in self.shells and not self.plan.hand(owner)
        nested = self.flags_as_nested(owner) if "$" in owner else None
        if not static and result in (own, own + self.own_params(owner)):
            # A builder's method: itself, so the chain goes on (only when the type is its own, parameters and all).
            value = "this"
        elif not static and m["name"] == "build" and not args_present(m) and self.made_new(m["desc"].split(")")[-1], owner):
            # A builder's `build()` of a class it can make (`AttributeSupplier.Builder`): a new one, never null, so
            # the mod's code that takes it (`ModEntityAttributes`) goes on (D-271).
            value = f"new {result.split('<')[0]}{'<>' if '<' in result else ''}()"
        elif static and plain and result.split("<")[0] == own and (nested is None or nested & STATIC):
            # A static factory of its own class (a builder's start): a new one, so the chain goes on.
            value = f"new {own}{'<>' if '<' in result else ''}()"
        elif static and self.made_new(m["desc"].split(")")[-1], owner):
            # A static factory of another class it can make (`ItemAttributeModifiers.builder()`): a new one.
            value = f"new {result.split('<')[0]}{'<>' if '<' in result else ''}()"
        elif static and self.any_interface(m["desc"].split(")")[-1]):
            # A static factory of an interface (`BiomeSelectors.tag(...)`, a `Predicate`): one that does nothing.
            value = f"kiln.Constants.nothing({result.split('<')[0]}.class)"
        elif self.empty_record(m["desc"].split(")")[-1]):
            # A generated record (a builder's `build()`): one with nothing in it, so calls on it go on.
            value = self.empty_record(m["desc"].split(")")[-1])
        elif static and info and info["access"] & INTERFACE and not info["access"] & ANNOTATION \
                and result.split("<")[0] == own and not self.plan.hand(owner) and (nested is None or nested & STATIC):
            # An interface's static factory (`getDefaultInstance()`): an instance that does nothing, so calls go on.
            value = f"kiln.Constants.nothing({own}.class)"
        elif static and info and info["record"] is not None and result.split("<")[0] == own \
                and owner not in self.shells:
            # A record's factory (`UniformInt.of(0, 2)`): the record itself, from the arguments that fit.
            value = f"new {own}{'<>' if '<' in result else ''}({self.record_args(info, args)})"
        elif m["desc"].split(")")[-1] in CODECS:
            # A codec (`Codec.dispatch(...)`, `codec()`): one a mod can build on, failing only on a value.
            value = f'{CODECS[m["desc"].split(")")[-1]]}("{source_name(owner)}.{m["name"]}")'
        elif empty_collection(result):
            # A collection (`TagBuilder.build()`): an empty one, as the game gives for nothing, never null (D-254).
            value = empty_collection(result)
        elif result.split("<")[0] == "java.util.Optional":
            # An Optional: empty, as the game gives one for what it hasn't, never null (a mod calls orElse on it).
            value = "java.util.Optional.empty()"
        elif static and result.startswith("net.fabricmc.fabric.api.event.Event<") and "." in result[len("net.fabricmc.fabric.api.event.Event<"):] \
                and "?" not in result:
            # A Fabric event a static method gives (`RegistryEntryAddedCallback.event(registry)`): one that takes its
            # listeners, never null (D-272); raw, as its type arguments are only the listener's own.
            inner = result[len("net.fabricmc.fabric.api.event.Event<"):-1].split("<")[0]
            value = f"(net.fabricmc.fabric.api.event.Event) kiln.Constants.event({inner}.class)"
        elif not static and m["name"] == "toString" and not args_present(m) and result == "java.lang.String":
            # A `toString` of the game's (`ExtraCodecs.TagOrElementLocation`): the object's own text, never null, so a mod
            # that joins it into a config line doesn't fail (D-272).
            value = "kiln.Constants.stringOf(this)"
        elif static and result == "net.minecraft.world.phys.shapes.VoxelShape":
            value = "net.minecraft.world.phys.shapes.Shapes.block()"
        elif static and re.match(r"com\.mojang\.datafixers\.Products\.P\d+<", result) \
                and any(a.startswith("com.mojang.serialization.codecs.RecordCodecBuilder.Instance<") for a in args):
            # The fields of a codec built from an `Instance` (`TrunkPlacer.trunkPlacerParts`): that many, so a mod's codec
            # can be built on them in a static field (D-272).
            n = int(re.match(r"com\.mojang\.datafixers\.Products\.P(\d+)<", result).group(1))
            k = next(i for i, a in enumerate(args) if a.startswith("com.mojang.serialization.codecs.RecordCodecBuilder.Instance<"))
            value = f"p{k}.group(" + ", ".join(["kiln.Constants.field()"] * n) + ")"
        elif result.endswith("[]") and "<" not in result and "?" not in result \
                and ("." in result or result[:-2] in DEFAULTS):
            # An array (`FabricLoader.getLaunchArguments`): an empty one, as for nothing, never null (D-272).
            value = f"new {result[:-2]}[0]"
        else:
            value = default(result)
        if value not in ("this", "null") and value not in DEFAULTS.values() \
                and not value.startswith(("new ", "kiln.", "java.util.Optional.", "com.google.common.collect.",
                                          "net.minecraft.world.phys.shapes.Shapes.", "(net.fabricmc.fabric.api.event.Event) kiln.")) \
                and not re.match(r"p\d+\.group\(", value):
            value = "null"
        return f"{mods}{tp}{result} {m['name']}({decl}) {{ {call} return {value}; }}"

    def constructor(self, owner, simple, m, nested_flags):
        inner = nested_flags is not None and not nested_flags & STATIC
        tps, args, _ = self.params(m, skip_outer=inner)
        tp = "<" + ", ".join(tps) + "> " if tps else ""
        decl = ", ".join(f"{a} p{i}" for i, a in enumerate(args))
        public = m["access"] & PUBLIC or (owner, "method", "<init>", m["desc"]) in self.plan.widened
        mods = "public " if public else "protected "
        return f"{mods}{tp}{simple}({decl}) {{ {self.super_call(owner, args)} }}", not args

    def record_constructor(self, info, simple, m):
        """A record's other constructor: its arguments passed on to the canonical one, each by its type."""
        tps, args, _ = self.params(m)
        tp = "<" + ", ".join(tps) + "> " if tps else ""
        decl = ", ".join(f"{a} p{i}" for i, a in enumerate(args))
        return f"public {tp}{simple}({decl}) {{ this({self.record_args(info, args)}); }}"

    def no_arg(self, owner, simple):
        return f"protected {simple}() {{ {self.super_call(owner, [])} }}"

    def super_call(self, owner, args):
        """`super(...)` with what the parent's best constructor takes: this constructor's arguments where the types
        match, else defaults."""
        info = self.game.get(owner)
        parent = info["super"]
        if not parent or parent == "java/lang/Object" or (owner, None, None, None) in self.drop:
            return ""
        if info["access"] & ENUM or info["record"] is not None:
            return ""
        options = []
        if self.plan.hand(parent):
            c = self.plan.kiln.get(parent)
            for name, desc in (c["declared"] if c else []):
                if name == "<init>" and (parent, desc) in self.plan.kiln_ctor_access:
                    options.append(erased(desc)[0])
        elif parent in self.shells:
            options = [[]]
        elif parent in self.plan.classes:
            options = [[]]
            for m in self.game.get(parent)["members"]:
                if m["name"] == "<init>" and m["access"] & (PUBLIC | PROTECTED) and \
                        (parent, "method", "<init>", m["desc"]) not in self.drop:
                    flags = self.flags_as_nested(parent)
                    inner = flags is not None and not flags & STATIC
                    options.append(erased(m["desc"])[0][1 if inner else 0:])
        if not options:
            return ""
        mine = [a.split("<")[0].replace("...", "[]") for a in args]

        def score(option):
            return (sum(1 for t in option if t in mine), -len(option))

        best = max(options, key=score)
        passed, used = [], set()
        for t in best:
            k = next((i for i, a in enumerate(mine) if a == t and i not in used), None)
            if k is not None:
                used.add(k)
                passed.append(f"p{k}")
            else:
                if t == "net.minecraft.world.item.Item.Properties":
                    # An item's properties with an id: Item's constructor refuses none (`new SmithingTemplateItem()` of a
                    # generated factory, D-272).
                    passed.append("kiln.Constants.itemProperties()")
                    continue
                passed.append(f"({t}) {default(t)}" if t in DEFAULTS else f"({t}) null")
        return f"super({', '.join(passed)});"


def body_end(text, top, name):
    """Where the closing brace of class `name`'s body is in its top-level source `text` (the start of its line), and
    how deep it is nested; (None, 0) when the source doesn't have it."""
    start, end, depth = 0, len(text), 0
    for simple in name[len(top) + 1:].split("$") if name != top else []:
        m = re.compile(r"\b(class|interface|enum|record)\s+" + re.escape(simple) + r"\b").search(text, start, end)
        if not m:
            return None, 0
        open_at = text.index("{", m.end())
        start, end = open_at + 1, matching(text, open_at)
        depth += 1
    close = text.rindex("}", 0, len(text)) if name == top else end
    return close, depth


def enum_has_body(text, top, name):
    """Whether the hand-written enum `name` already has the `;` that ends its constants."""
    start, end = 0, len(text)
    for simple in name[len(top) + 1:].split("$") if name != top else []:
        m = re.compile(r"\b(class|interface|enum|record)\s+" + re.escape(simple) + r"\b").search(text, start, end)
        open_at = text.index("{", m.end())
        start, end = open_at + 1, matching(text, open_at)
    if name == top:
        start = text.index("{", re.search(r"\benum\s+" + re.escape(top.rsplit("/", 1)[-1]) + r"\b", text).end()) + 1
        end = text.rindex("}")
    level, i = 0, start
    while i < end:
        c = text[i]
        if text.startswith("//", i):
            i = text.index("\n", i)
        elif text.startswith("/*", i):
            i = text.index("*/", i) + 1
        elif c in "\"'":
            j = i + 1
            while text[j] != c:
                j += 2 if text[j] == "\\" else 1
            i = j
        elif c in "{(":
            level += 1
        elif c in "})":
            level -= 1
        elif c == ";" and level == 0:
            return True
        i += 1
    return False


def matching(text, open_at):
    """The index of the brace closing the one at `open_at`, past strings, characters and comments."""
    level, i = 0, open_at
    while i < len(text):
        c = text[i]
        if text.startswith("//", i):
            i = text.index("\n", i)
        elif text.startswith("/*", i):
            i = text.index("*/", i) + 1
        elif c in "\"'":
            j = i + 1
            while text[j] != c:
                j += 2 if text[j] == "\\" else 1
            i = j
        elif c == "{":
            level += 1
        elif c == "}":
            level -= 1
            if level == 0:
                return i
        i += 1
    raise ValueError("unbalanced braces")


def default(t):
    return DEFAULTS.get(t, "null")


def args_present(m):
    """Whether a method takes arguments (its descriptor's parentheses aren't empty)."""
    return not m["desc"].startswith("()")


def empty_collection(t):
    """An empty collection of the type a stand-in writes (`java.util.List<X>`), or None for any other type."""
    return COLLECTIONS.get(t.split("<")[0].strip())


def literal(value, desc):
    if desc == "Ljava/lang/String;":
        return '"' + value.replace("\\", "\\\\").replace('"', '\\"').replace("\n", "\\n") + '"'
    if desc == "Z":
        return "true" if value else "false"
    if desc == "C":
        return f"(char) {value}"
    if desc == "J":
        return f"{value}L"
    if desc in ("F", "D"):
        suffix = "F" if desc == "F" else "D"
        box = "Float" if desc == "F" else "Double"
        if value != value:
            return f"{box}.NaN"
        if value in (float("inf"), float("-inf")):
            return f"{box}.{'POSITIVE' if value > 0 else 'NEGATIVE'}_INFINITY"
        return repr(float(value)) + suffix
    if desc in ("B", "S"):
        return f"({PRIMITIVES[desc]}) {value}"
    return str(value)


# --- the run -------------------------------------------------------------------------------------------------------

def wideners(zips):
    """Each jar's access widener lines for fields and methods: (transitive, kind, owner, name, descriptor)."""
    for z in zips:
        try:
            manifest = json.loads(z.read("fabric.mod.json").decode("utf-8", "replace"), strict=False)
            widener = z.read(manifest["accessWidener"]).decode("utf-8", "replace") if manifest.get("accessWidener") else ""
        except (KeyError, ValueError):
            continue
        for line in widener.splitlines():
            parts = line.split("#")[0].split()
            if len(parts) == 3 and parts[1] == "class":
                parts += [None, None]
            if len(parts) != 5 or parts[1] not in ("class", "field", "method"):
                continue
            transitive = parts[0].startswith("transitive-")
            if parts[0].removeprefix("transitive-") in ("accessible", "extendable", "mutable"):
                yield transitive, parts[1], parts[2], parts[3], parts[4]


def injected_interfaces(zips):
    """The Fabric API's injected interfaces, (game class, [interface]): its modules' class tweakers' `inject-interface`
    lines. Generic ones (`FabricModel<TS;>`) are left out: the stand-in would need the type argument the game's
    class has."""
    found = {}
    for z in zips:
        try:
            manifest = json.loads(z.read("fabric.mod.json").decode("utf-8", "replace"), strict=False)
            tweaker = z.read(manifest["accessWidener"]).decode("utf-8", "replace") if manifest.get("accessWidener") else ""
        except (KeyError, ValueError):
            continue
        for line in tweaker.splitlines():
            parts = line.split("#")[0].split()
            if len(parts) == 3 and parts[0].removeprefix("transitive-") == "inject-interface" and "<" not in parts[2]:
                found.setdefault(parts[1], [])
                if parts[2] not in found[parts[1]]:
                    found[parts[1]].append(parts[2])
    return found.items()


def mixin_named(jars):
    """What the mods' Mixin accessors and invokers name, member by member, as Mixin looks for it in their targets
    (its AccessorInfo; kiln/java/kiln/MixinStandIns.java too): (target, kind, name, descriptor). From the common and
    client lists of their mixin configs, read as the census reads them (kiln-scan.py --mixins); a dedicated server's
    never apply."""
    found = set()
    for jar in jars:
        # Each jar's mods by themselves (`seen` per jar): two jars nesting one library's two versions both count (D-275).
        with zipfile.ZipFile(jar) as z:
            mods = SCAN.read_jar_mixins(z, Path(jar).name, set(), [])
        for x in (x for mod in mods for x in mod["mixins"]):
            if x.get("unreadable") or x["side"] == "server" or x["environment"] == "server":
                continue
            for m in x["members"]:
                member = mixin_target(m)
                if member:
                    found.update((t,) + member for t in x["targets"])
    return found


def mixin_target(m):
    """The member of its target an accessor or invoker names, (kind, name, descriptor), or None: an accessor's field
    by name and type (what the getter gives back, the setter's one argument), an invoker's method by name and
    descriptor, a constructor invoker's `<init>` by its arguments."""
    if m["kind"] not in ("accessor", "invoker") or not m.get("target"):
        return None
    args, returns = descriptor_types(m["desc"])
    if m["kind"] == "invoker":
        if m["target"] == "<init>":
            return "method", "<init>", "(" + "".join(args) + ")V"
        return "method", m["target"], m["desc"]
    if m["setter"]:
        return ("field", m["target"], args[0]) if len(args) == 1 else None
    return ("field", m["target"], returns) if not args else None


def descriptor_types(desc):
    """A method descriptor's argument descriptors, and what it gives back."""
    args, i = [], 1
    while desc[i] != ")":
        j = i
        while desc[j] == "[":
            j += 1
        j = desc.index(";", j) + 1 if desc[j] == "L" else j + 1
        args.append(desc[i:j])
        i = j
    return args, desc[i + 1:]


def gradle_jars():
    home = Path.home() / ".gradle" / "caches"
    jars = sorted(glob.glob(str(home / "fabric-loom/minecraftMaven/net/minecraft/minecraft-*-deobf/26.3/*.jar")))
    properties = (ROOT / "mods/kiln-testbench/gradle.properties").read_text()
    version = re.search(r"fabric_api_version=(\S+)", properties)
    if version:
        api = glob.glob(str(home / f"modules-2/files-2.1/net.fabricmc.fabric-api/fabric-api/{version[1]}/*/*.jar"))
        for jar in api:
            if not jar.endswith(("-sources.jar", "-javadoc.jar")):
                jars.append(jar)
    # The Fabric API's modules (`AttackBlockCallback`, `TriState`): the jar above is only their list. The newest of each.
    modules = {}
    for jar in sorted(glob.glob(str(home / "modules-2/files-2.1/net.fabricmc.fabric-api/*/*/*/*.jar"))):
        if not jar.endswith(("-sources.jar", "-javadoc.jar")) and "/fabric-api/" not in jar:
            modules[Path(jar).parts[-4]] = jar
    jars += list(modules.values())
    # Fabric Loader's API (`EntrypointContainer`) and Mojang's authlib (`GameProfile`), which mods name too.
    loader = re.search(r"loader_version=(\S+)", properties)
    if loader:
        jars += sorted(glob.glob(str(home / f"modules-2/files-2.1/net.fabricmc/fabric-loader/{loader[1]}/*/*.jar")))
    authlib = sorted(glob.glob(str(home / "modules-2/files-2.1/com.mojang/authlib/*/*/authlib-*.jar")))
    jars += authlib[-1:]
    return [j for j in jars if not j.endswith(("-sources.jar", "-javadoc.jar"))]


def main(args):
    game_jars = None
    check = args[:1] == ["--check"]
    if check:
        args = args[1:]
    if args[:1] == ["--game"]:
        game_jars, args = args[1].split(os.pathsep), args[2:]
    if not args:
        sys.exit(__doc__)
    game_jars = game_jars or gradle_jars()
    if "--census" in args:
        CENSUS.update(jar for jar in args[args.index("--census") + 1:] if mod_id(jar) not in RENDERS)
        args = args[:args.index("--census")] + args[args.index("--census") + 1:]
    # Kiln's own mods that tools/build-java.sh compiles against the stand-ins (its test mods, proof mods and the hello
    # mod) are made for in every run (D-323): a run for some mods kept nothing of what they name that no mod did
    # (Fabric Loader's `PreLaunchEntrypoint`), and the build broke after it.
    given = {os.path.realpath(a) for a in args}
    own = sorted(str(p) for d in ("test", "proof") for p in (BUILT / d).glob("*.jar")) + [str(BUILT / "mods" / "kiln-hello.jar")]
    OWN.update(j for j in own if os.path.isfile(j))
    args = args + [j for j in sorted(OWN) if os.path.realpath(j) not in given]
    MODS.extend(args)
    if not game_jars:
        sys.exit("no Minecraft 26.3 jars: build mods/kiln-testbench with Gradle first, or name them with --game")
    if not list((BUILT / "lib").glob("*.jar")):
        sys.exit("run sh tools/build-java.sh first: the generator needs the libraries in target/kiln/lib")
    global SCAN
    spec = __import__("importlib.util").util.spec_from_file_location("scan", ROOT / "tools" / "kiln-scan.py")
    scan = SCAN = __import__("importlib.util").util.module_from_spec(spec)
    spec.loader.exec_module(scan)
    # The build as it is: the hand-written stand-ins with what earlier runs generated into them, and kiln/java-gen,
    # compiled together (D-153). The hand-written stand-ins name generated classes and members, and their generated
    # parts are used by both, so none of it can be compiled without the rest. The hand-written ones' class files are
    # what is by hand; the generated parts inside them count as there.
    originals = {path: path.read_text() for path in HAND.rglob("*.java")}
    hand_classes = [d for d in compile_baseline() if is_hand(parse(d)["name"])]
    kiln = {c["name"]: c for c in (scan.parse_class(d) for d in hand_classes)}
    backup = Path(tempfile.mkdtemp(prefix="kiln-stubs-"))
    if OUT.is_dir():
        shutil.copytree(OUT, backup / "java-gen")
    def put_back():
        for path, text in originals.items():
            if path.read_text() != text:
                path.write_text(text)
        shutil.rmtree(OUT, ignore_errors=True)
        if (backup / "java-gen").is_dir():
            shutil.copytree(backup / "java-gen", OUT)
    try:
        generate(scan, game_jars, args, originals, kiln, hand_classes)
        if check:
            put_back()
            print("check: the generator ran through; kiln/java and kiln/java-gen put back as they were", file=sys.stderr)
    except BaseException:
        # Whatever stopped it (an error, ^C): the files as they were.
        print("stopped: kiln/java and kiln/java-gen put back as they were", file=sys.stderr)
        put_back()
        raise
    finally:
        shutil.rmtree(backup, ignore_errors=True)


def is_hand(name):
    """A class of Kiln's hand-written stand-ins (its top-level source is in kiln/java)."""
    return (HAND / (name.split("$")[0] + ".java")).is_file()


def generate(scan, game_jars, args, originals, kiln, hand_classes):
    libs = set()
    for jar in sorted((BUILT / "lib").glob("*.jar")):
        libs.update(c["name"] for c in scan.classes_in(jar))
    game = Jars(game_jars)
    plan = Plan(game, kiln, libs)
    plan.kiln_ctor_access = set()
    for data in hand_classes:
        info = parse(data)
        for m in info["members"]:
            if m["name"] == "<init>" and m["access"] & (PUBLIC | PROTECTED):
                plan.kiln_ctor_access.add((info["name"], m["desc"]))
    mods = Jars(args, mods=True)
    # The Fabric API's transitive access wideners: what it makes public for every mod (`TreeDecoratorType`'s
    # constructor) is public in the stand-ins, when a mod uses it.
    for transitive, kind, owner, mname, desc in wideners(game.zips):
        if transitive:
            plan.widened.add((owner, kind, mname, desc))
    # What Kiln's hand-written stand-ins name (D-153): they are made for these as for a mod, so a generated class
    # or member hand-written code uses is there whichever mods the run is for. And the game's methods a hand-written
    # stand-in overrides in a generated parent (an `@Override` names its parent's method nowhere in a class file).
    for data in hand_classes:
        refs = scan.parse_class(data)
        for c in refs["classes"]:
            if c.startswith(WATCHED) and not is_hand(c):
                plan.want(c)
        for owner, mname, desc, kind in refs["members"]:
            if owner.startswith(WATCHED):
                plan.use(owner, kind, mname, desc)
                plan.reach(owner, kind, mname, desc)
        # The types only its signatures and descriptors name (`Predicate<PacketContext>`, a field's type): they aren't classes in its pool.
        info = parse(data)
        named = plan.types_of_class(info)
        for m in info["members"]:
            named |= plan.types_of_member(m)  # a field's or a method's own types, which are no class in the pool
            # Its own members' types as they are written (`ClientConfigurationPacketListenerImpl packetListener()`):
            # a descriptor names a class the constant pool has no class entry for when nothing in the class uses it.
            named |= set(re.findall(r"L([^;<]+);", m["desc"]))
        for c in named:
            if c.startswith(WATCHED) and not is_hand(c):
                plan.want(c)
        parents = [p for p in [refs["super"]] + refs["interfaces"] if p and p.startswith(WATCHED)]
        for parent in parents:
            if not is_hand(parent):
                plan.want(parent)
        for mname, desc in refs["declared"]:
            if not desc.startswith("(") or mname in ("<init>", "<clinit>"):
                continue
            for parent in parents:
                where = plan.declaring(parent, "method", mname, desc)
                if where and not is_hand(where):
                    plan.want(where, [("method", mname, desc)])
    plan.drain()
    # What the mods name, but not what is rendering (D-205): what the hand-written stand-ins named above stays.
    # The mods' access wideners: what they make public in the game's classes is public in the stand-ins.
    plan.skip = False
    for _, kind, owner, mname, desc in wideners(mods.zips):
        plan.widened.add((owner, kind, mname, desc))
        if kind == "class":
            plan.want(owner)
        elif plan.hand(owner) and owner in plan.kiln:
            if kiln_has(plan.kiln, owner, kind, mname, desc):
                plan.report["widened"].add((owner, kind, mname, desc))
            else:
                plan.extra(owner, (kind, mname, desc))
        else:
            plan.want(owner, [(kind, mname, desc)])
    for name, z, origin in mods.every_copy():
        plan.skip = origin in CENSUS
        try:
            refs = scan.parse_class(z.read(name + ".class"))
        except (ValueError, IndexError, struct.error):
            continue
        for c in refs["classes"]:
            if c.startswith(WATCHED) and c not in mods:
                plan.want(c)
        for owner, mname, desc, kind in refs["members"]:
            if owner.startswith(WATCHED) and owner not in mods:
                plan.use(owner, kind, mname, desc)
                if origin in OWN:
                    plan.reach(owner, kind, mname, desc)
            elif owner in mods:
                # Named on a mod's own class but declared in the game's above it (D-235: Bookshelf's
                # `LootItemStack.uniformFields`): made where the game declares it, as if the mod had named it there.
                for parent in mods.inherited(scan, owner, mname, desc):
                    if plan.declaring(parent, kind, mname, desc):
                        plan.use(parent, kind, mname, desc)
                        break
        for parent in [refs["super"]] + refs["interfaces"]:
            if parent and parent.startswith(WATCHED) and parent not in mods:
                plan.want(parent)
    plan.drain()
    # What the mods' Mixin accessors and invokers name (D-075): `@Accessor("foo")` names its field only by a string in
    # an annotation, which the constant pool above doesn't have. Into the stand-ins the mods have now, and then what
    # those members name.
    plan.skip = False
    for owner, kind, mname, desc in sorted(mixin_named(args)):
        if owner.startswith(WATCHED) and owner not in mods:
            plan.mixin(owner, kind, mname, desc)
    plan.drain()
    writer = Writer(plan)
    writer.originals = originals
    shutil.rmtree(OUT, ignore_errors=True)
    seen = {}
    for attempt in range(1, 40):
        files = writer.files()
        for path, (text, _) in files.items():
            path.parent.mkdir(parents=True, exist_ok=True)
            path.write_text(text)
        for path, text in originals.items():
            if path not in files and path.read_text() != text:
                path.write_text(text)
        errors = compile_all([p for p in files if OUT in p.parents])
        print(f"round {attempt}: {len(files)} files, {len(errors)} errors")
        if not errors:
            break
        changed = False
        for path, line, message in errors:
            entry = files.get(path)
            owner = entry[1].get(line) if entry else None
            missing = re.search(r"(\w+) is not abstract and does not override abstract method (\w+)\(([^)]*)\)", message)
            if not owner and missing and HAND in path.parents:
                # A hand-written class that extends a generated one lacks the game's implementation of an
                # abstract method there (`ItemContainerContents.Mutable`, `modifySlots`): it goes into the parent.
                top = path.relative_to(HAND).with_suffix("").as_posix()
                for cls in [c for c in plan.kiln if c.split("$")[0] == top and
                            c.rsplit("/", 1)[-1].rsplit("$", 1)[-1] == missing[1]]:
                    changed = add_vanilla_method(plan, writer, cls, missing[2], missing[3]) or changed
                continue
            if not owner:
                continue
            cls, m = owner
            if m is None and plan.hand(cls) and cls in plan.kiln:
                continue
            seen[(cls, message)] = seen.get((cls, message), 0) + 1
            if m is None and seen[(cls, message)] > 2 and cls not in writer.shells:
                # The same error at a class's head, round after round: the class becomes bare.
                writer.shells.add(cls)
                plan.report["dropped"].append(((cls, None, None, None), "made bare: " + message))
                changed = True
                continue
            missing = re.search(r"does not override abstract method (\w+)\(([^)]*)\)", message)
            if m is None and missing:
                added = add_vanilla_method(plan, writer, cls, missing[1], missing[2])
                changed = changed or added
                if not added and (cls, None, None, None) not in writer.drop:
                    writer.drop.add((cls, None, None, None))
                    plan.report["dropped"].append(((cls, None, None, None), "parents dropped: " + message))
                    changed = True
                continue
            key = (cls, None, None, None) if m is None else (cls, m["kind"], m["name"], m["desc"])
            if key not in writer.drop:
                writer.drop.add(key)
                plan.report["dropped"].append((key, message))
                changed = True
        if not changed:
            for key, message in plan.report["dropped"]:
                if os.environ.get("KILN_STUBS_DEBUG"):
                    print("dropped:", key, message[:200])
            print("errors left that the generator can't place:")
            for e in errors[:40]:
                print("  ", e)
            sys.exit(f"{len(errors)} errors left")
    else:
        sys.exit("still errors after 39 rounds")
    write_report(plan, writer)


def javac_params(text):
    """The parameter types of javac's "does not override abstract method m(int,Inventory,Player)", as simple names
    with their type arguments left out (`List<T>` is `List`)."""
    out, depth, cur = [], 0, ""
    for ch in text:
        if ch == "<":
            depth += 1
        elif ch == ">":
            depth -= 1
        elif ch == "," and depth == 0:
            out.append(cur.strip())
            cur = ""
        elif depth == 0:
            cur += ch
    if cur.strip():
        out.append(cur.strip())
    return [p.replace("...", "[]").rsplit(".", 1)[-1] for p in out]


def same_params(desc, params):
    """Whether a method descriptor takes the parameters javac names (`params`, from javac_params; None takes any).
    A type variable javac names (`T`, `E`: no class of that simple name in the descriptor) matches any object type,
    as the game's erased descriptor has its bound there."""
    if params is None:
        return True
    args, _ = descriptor_types(desc)
    if len(args) != len(params):
        return False
    for arg, want in zip(args, params):
        dims = len(arg) - len(arg.lstrip("["))
        base = arg[dims:]
        prim = {"I": "int", "J": "long", "Z": "boolean", "B": "byte", "S": "short", "C": "char", "F": "float",
                "D": "double"}.get(base)
        simple = prim or base[1:-1].rsplit("/", 1)[-1].rsplit("$", 1)[-1]
        if simple + "[]" * dims == want:
            continue
        variable = re.fullmatch(r"[A-Z][A-Z0-9]?((\[\])*)", want)
        if variable and prim is None and len(variable[1]) // 2 <= dims:
            continue
        return False
    return True


def add_vanilla_method(plan, writer, cls, name, params=None):
    """The game's own implementation of `name` for `cls`: in the class, else in the nearest of what it extends or
    implements that has one (an interface's default method, as a fence's waterlogging has `getPickupSound`). With the
    parameters javac named, only a method that takes them: `ChestBlockEntity`'s own `createMenu(int, Inventory)` is
    not the `createMenu(int, Inventory, Player)` its parent `BaseContainerBlockEntity` implements (D-264)."""
    params = javac_params(params) if params is not None else None
    order, seen, added = [cls], set(), False
    while order and not added:
        c = order.pop(0)
        if c in seen or not c:
            continue
        seen.add(c)
        info = plan.game.get(c)
        if not info:
            continue
        if not (plan.hand(c) and c in plan.kiln):
            for m in info["members"]:
                if m["kind"] == "method" and m["name"] == name and not m["access"] & (ABSTRACT | SYNTHETIC | BRIDGE) \
                        and same_params(m["desc"], params):
                    key = ("method", m["name"], m["desc"])
                    if key not in plan.classes.get(c, set()):
                        plan.want(c, [key])
                        added = True
                    elif (c,) + key not in writer.drop:
                        # Already there, or coming with this round's changes (for another class's error).
                        added = True
        order.extend(p for p in [info["super"]] + info["interfaces"] if p)
    plan.drain()
    return added


def compile_baseline():
    """The build as it is, Kiln's hand-written stand-ins and kiln/java-gen compiled together: their class files."""
    libs = sorted((BUILT / "lib").glob("*.jar"))
    sources = list(HAND.rglob("*.java")) + (list(OUT.rglob("*.java")) if OUT.is_dir() else [])
    with tempfile.TemporaryDirectory() as out:
        argfile = Path(out) / "sources.txt"
        # Forward slashes: javac reads a backslash in an argument file as an escape (Windows' paths).
        argfile.write_text("\n".join(f'"{s.as_posix()}"' for s in sources))
        run = subprocess.run(["javac", "--release", "21", "-nowarn", "-encoding", "UTF-8", "-cp",
                              os.pathsep.join(map(str, libs)), "-d", str(Path(out) / "classes"), f"@{argfile}"],
                             capture_output=True, text=True)
        if run.returncode != 0:
            sys.exit("Kiln's stand-ins (kiln/java and kiln/java-gen) don't compile as they are; fix that first:\n"
                     + run.stderr[-3000:])
        return [p.read_bytes() for p in (Path(out) / "classes").rglob("*.class")]


def compile_all(files):
    """javac on Kiln's hand-written stand-ins and the generated ones; the errors as (file, line, message)."""
    libs = sorted((BUILT / "lib").glob("*.jar"))
    sources = [str(p) for p in HAND.rglob("*.java")] + [str(p) for p in files]
    with tempfile.TemporaryDirectory() as out:
        argfile = Path(out) / "sources.txt"
        argfile.write_text("\n".join(f'"{Path(s).as_posix()}"' for s in sources))
        run = subprocess.run(["javac", "--release", "21", "-nowarn", "-Xmaxerrs", "100000", "-encoding", "UTF-8",
                              "-cp", os.pathsep.join(map(str, libs)), "-d", str(Path(out) / "classes"),
                              f"@{argfile}"], capture_output=True, text=True)
    errors = []
    for line in run.stderr.splitlines():
        m = re.match(r"(.+\.java):(\d+): error: (.*)", line)
        if m:
            errors.append((Path(m[1]), int(m[2]), m[3]))
    if run.returncode != 0 and not errors:
        sys.exit(run.stderr[-3000:])
    return errors


def write_report(plan, writer):
    r = plan.report
    lines = ["# What the generator couldn't make (tools/kiln-stubs.py)", ""]
    lines.append(f"Generated: {len(plan.classes)} classes in kiln/java-gen, and what {len(plan.hand_extra)} hand-written "
                 f"stand-ins lacked, inside them. Made for: {', '.join(sorted(Path(j).name for j in MODS))}.")
    lines.append("")
    lines.append(f"## Members the mods use that Kiln's hand-written stand-ins lack ({len(r['hand_members'])})")
    for owner, kind, name, desc in sorted(r["hand_members"]):
        lines.append(f"- `{source_name(owner)}.{name}` `{desc}`")
    lines.append("")
    lines.append(f"## Hand-written members the mods' access wideners make public: check they are ({len(r['widened'])})")
    for owner, kind, name, desc in sorted(r["widened"]):
        lines.append(f"- `{source_name(owner)}.{name}` `{desc}`")
    lines.append("")
    if r["mixin"]:
        whys = r["mixin"].values()
        left = sorted((k, why) for k, why in r["mixin"].items() if why not in ("made", "there", "no stand-in"))
        lines.append(f"## What the mods' Mixin accessors and invokers name that the stand-ins can't have ({len(left)})")
        lines.append(f"They name {len(r['mixin'])} members of the game's classes: {sum(w == 'made' for w in whys)} "
                     f"generated (unless dropped below), {sum(w == 'there' for w in whys)} written by hand, "
                     f"{sum(w == 'no stand-in' for w in whys)} in classes Kiln has no stand-in for.")
        for (owner, kind, name, desc), why in left:
            lines.append(f"- `{source_name(owner)}.{name}` `{desc}`: {why}")
        lines.append("")
    lines.append(f"## Classes nested in hand-written stand-ins ({len(r['hand_nested'])})")
    lines.extend(f"- `{source_name(n)}`" for n in sorted(r["hand_nested"]))
    lines.append("")
    lines.append(f"## Rendering classes not made (D-205: {len(r['skipped'])})")
    lines.extend(f"- `{source_name(n)}`" for n in sorted(r["skipped"]))
    lines.append("")
    lines.append(f"## Classes the game's jars don't have ({len(r['unknown'])})")
    lines.extend(f"- `{source_name(n)}`" for n in sorted(r["unknown"]))
    lines.append("")
    lines.append(f"## Dropped because they didn't compile ({len(r['dropped'])})")
    for (cls, kind, name, desc), message in r["dropped"]:
        lines.append(f"- `{source_name(cls)}{'.' + name if name else ''}` {desc or ''}: {message}")
    (OUT / "REPORT.md").write_text("\n".join(lines) + "\n")
    print(f"{len(plan.classes)} classes; report in {OUT / 'REPORT.md'}")


if __name__ == "__main__":
    main(sys.argv[1:])
