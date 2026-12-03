package kiln;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.io.Reader;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Enumeration;
import java.util.List;
import java.util.function.BooleanSupplier;

/**
 * Kiln's run before the game (D-305): a short Java of its own that the game starts before it reads {@code options.txt}
 * ({@code gaps <file>}), with the mods that need it. It makes the mods' language adapters, as Fabric Loader makes them
 * before anything else (a modpack's defaults copied into place: YOSBR, Config Manager), then runs the game's methods
 * whose questions Horizon asks in Rust, with the mods' mixins in them, and writes what they did as horizon-gaps
 * {@code questions}' answers (gaps/questions): false where the mods' code doesn't ask.
 */
public final class Gaps {
    private Gaps() {}

    static void run(String out) {
        Mixins.started();
        adapters();
        JsonObject answers = new JsonObject();
        answer(answers, "unstable_world",
                net.minecraft.client.gui.screens.worldselection.WorldOpenFlows::kiln$asksUnstable);
        answer(answers, "experimental_packs",
                net.minecraft.client.gui.screens.worldselection.CreateWorldScreen::kiln$asksExperimentalPacks);
        answer(answers, "incompatible_pack",
                net.minecraft.client.gui.screens.packs.TransferableSelectionList.PackEntry::kiln$asksIncompatible);
        packs(answers);
        JsonObject probes = new JsonObject();
        varInt(probes);
        addressResolver(probes);
        if (probes.size() > 0) {
            answers.add("probes", probes);
        }
        Path file = Path.of(out);
        try {
            Path written = file.resolveSibling(file.getFileName() + ".new");
            Files.writeString(written, answers.toString(), StandardCharsets.UTF_8);
            Files.move(written, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (Exception e) {
            System.err.println("Kiln: the answers couldn't be written to " + out + ": " + e);
        }
        System.err.println("Kiln: answers " + answers);
    }

    /** Only a question a mod's mixin takes away is answered (false); one asked as the game asks stays Horizon's. */
    private static void answer(JsonObject answers, String key, BooleanSupplier asks) {
        try {
            if (!asks.getAsBoolean()) {
                answers.addProperty(key, false);
            }
        } catch (Throwable t) {
            System.err.println("Kiln: the question " + key + " couldn't be run: " + t);
        }
    }

    /**
     * The data packs the mods' own pack sources add to every world (Global Packs, D-305): a world's repository made as
     * the game makes it, with the mods' mixins in its construction and in {@code discoverAvailable}, asked for its
     * packs. Each becomes {@code {"path", "required"}} in {@code data_packs}, for horizon-gaps {@code packs}. Nothing
     * when no mod's mixin goes there.
     */
    static void packs(JsonObject answers) {
        List<net.minecraft.server.packs.repository.Pack> packs = modPacks();
        if (packs == null) {
            return;
        }
        com.google.gson.JsonArray found = new com.google.gson.JsonArray();
        for (net.minecraft.server.packs.repository.Pack pack : packs) {
            Path path = net.minecraft.server.packs.repository.Pack.kiln$path(pack.resources);
            if (path == null) {
                System.err.println("Kiln: a mod's data pack " + pack.getId() + " isn't a folder or a zip: left out");
                continue;
            }
            JsonObject entry = new JsonObject();
            entry.addProperty("path", path.toAbsolutePath().normalize().toString());
            entry.addProperty("required", pack.isRequired());
            found.add(entry);
        }
        answers.add("data_packs", found);
    }

    /**
     * The packs of a world's repository made as the game makes it, with the mods' mixins in its construction (the
     * repository's own constructor too: VeinMiner adds its source at its RETURN, D-313) and in
     * {@code discoverAvailable}: null when no mod's mixin goes there, or when they can't be listed. Kiln reads the
     * mods' enchantments from them too (VeinMiner's generated Veinmine enchantment, D-313).
     */
    static List<net.minecraft.server.packs.repository.Pack> modPacks() {
        String repository = "net.minecraft.server.packs.repository.PackRepository";
        String source = "net.minecraft.server.packs.repository.ServerPacksSource";
        String made = "(Lnet/minecraft/world/level/storage/LevelStorageSource$LevelStorageAccess;)"
                + "Lnet/minecraft/server/packs/repository/PackRepository;";
        if (Mixins.mixinsInto(source, "createPackRepository", made).isEmpty()
                && Mixins.mixinsInto(repository, "discoverAvailable", "()Ljava/util/Map;").isEmpty()
                && Mixins.mixinsInto(repository, "<init>", null).isEmpty()) {
            return null;
        }
        try {
            net.minecraft.server.packs.repository.PackRepository packs =
                    net.minecraft.server.packs.repository.ServerPacksSource.createPackRepository(null);
            packs.reload();
            return List.copyOf(packs.getAvailablePacks());
        } catch (Throwable t) {
            System.err.println("Kiln: the mods' data packs couldn't be listed: " + t);
            return null;
        }
    }

    /**
     * Krypton's probe (D-305): Horizon's network is Rust, so a mod's faster {@code VarInt} and {@code Utf8String} never
     * carry the game's packets; the run calls them with the mods' mixins in them and checks each answer against Kiln's
     * own count and a round trip. {@code varint}: the mixins, how many values, and whether every one agreed.
     */
    static void varInt(JsonObject probes) {
        java.util.Set<String> mixins = new java.util.TreeSet<>();
        mixins.addAll(Mixins.mixinsInto("net.minecraft.network.VarInt", "getByteSize", "(I)I"));
        mixins.addAll(Mixins.mixinsInto("net.minecraft.network.VarInt", "write",
                "(Lio/netty/buffer/ByteBuf;I)Lio/netty/buffer/ByteBuf;"));
        mixins.addAll(Mixins.mixinsInto("net.minecraft.network.Utf8String", "write",
                "(Lio/netty/buffer/ByteBuf;Ljava/lang/CharSequence;I)V"));
        if (mixins.isEmpty()) {
            return;
        }
        JsonObject probe = new JsonObject();
        com.google.gson.JsonArray names = new com.google.gson.JsonArray();
        mixins.forEach(names::add);
        probe.add("mixins", names);
        int[] values = {0, 1, 2, 127, 128, 255, 300, 16_383, 16_384, 2_097_151, 2_097_152, 268_435_455, 268_435_456,
                Integer.MAX_VALUE, -1, Integer.MIN_VALUE};
        boolean agrees = true;
        String first = null;
        try {
            for (int value : values) {
                io.netty.buffer.ByteBuf buf = io.netty.buffer.Unpooled.buffer();
                net.minecraft.network.VarInt.write(buf, value);
                int size = net.minecraft.network.VarInt.getByteSize(value);
                int written = buf.readableBytes();
                int read = net.minecraft.network.VarInt.read(buf);
                if (size != varIntSize(value) || written != size || read != value) {
                    agrees = false;
                    first = first != null ? first : value + ": size " + size + ", wrote " + written + ", read " + read;
                }
            }
            for (String text : new String[] {"", "kiln", "\u00e9t\u00e9 \u2713", "\ud83d\udd25 fire"}) {
                io.netty.buffer.ByteBuf buf = io.netty.buffer.Unpooled.buffer();
                net.minecraft.network.Utf8String.write(buf, text, 32_767);
                String back = net.minecraft.network.Utf8String.read(buf, 32_767);
                if (!text.equals(back) || buf.readableBytes() != 0) {
                    agrees = false;
                    first = first != null ? first : "the string \"" + text + "\" came back as \"" + back + "\"";
                }
            }
        } catch (Throwable t) {
            agrees = false;
            first = first != null ? first : t.toString();
        }
        probe.addProperty("checked", values.length + 4);
        probe.addProperty("agrees", agrees);
        if (first != null) {
            probe.addProperty("first_difference", first);
        }
        probes.add("varint", probe);
    }

    /** The protocol's count of a VarInt's bytes, Kiln's own (the probe's reference): 7 bits a byte, 1 to 5. */
    static int varIntSize(int value) {
        long v = value & 0xffff_ffffL;
        int bytes = 1;
        while (v >= 0x80) {
            v >>>= 7;
            bytes++;
        }
        return bytes;
    }

    /**
     * Fast IP Ping's probe (D-305): Horizon resolves a server's address in Rust and never looks a literal address up
     * backwards, which is what the mod does for the game. The run resolves {@code 127.0.0.1} with the mods' mixins in
     * the system resolver and says whether the address kept its literal as its host name ({@code InetAddress}'s text is
     * then {@code 127.0.0.1/127.0.0.1}; the game's own leaves it empty, {@code /127.0.0.1}, until a reverse lookup).
     * No lookup is made here.
     */
    static void addressResolver(JsonObject probes) {
        java.util.Set<String> mixins = Mixins.mixinsInto(
                "net.minecraft.client.multiplayer.resolver.ServerAddressResolver", "lambda$static$0",
                "(Lnet/minecraft/client/multiplayer/resolver/ServerAddress;)Ljava/util/Optional;");
        if (mixins.isEmpty()) {
            return;
        }
        JsonObject probe = new JsonObject();
        com.google.gson.JsonArray names = new com.google.gson.JsonArray();
        mixins.forEach(names::add);
        probe.add("mixins", names);
        try {
            var resolved = net.minecraft.client.multiplayer.resolver.ServerAddressResolver.SYSTEM
                    .resolve(new net.minecraft.client.multiplayer.resolver.ServerAddress("127.0.0.1", 25565));
            String text = resolved.map(r -> r.asInetSocketAddress().getAddress().toString()).orElse("");
            probe.addProperty("address", text);
            probe.addProperty("literal_host_kept", text.startsWith("127.0.0.1/"));
        } catch (Throwable t) {
            probe.addProperty("literal_host_kept", false);
            probe.addProperty("error", t.toString());
        }
        probes.add("address_resolver", probe);
    }

    /**
     * Every mod's language adapters ({@code languageAdapters} in fabric.mod.json), made as Fabric Loader makes them at
     * its start, before any entrypoint: some mods do their work in the constructor. A failure is said; the rest go on.
     */
    static void adapters() {
        ClassLoader loader = Loader.class.getClassLoader();
        Enumeration<URL> manifests;
        try {
            manifests = loader.getResources("fabric.mod.json");
        } catch (Exception e) {
            System.err.println("Kiln: the mods' fabric.mod.json couldn't be read: " + e);
            return;
        }
        while (manifests.hasMoreElements()) {
            URL url = manifests.nextElement();
            JsonObject json;
            try (Reader r = new InputStreamReader(url.openStream(), StandardCharsets.UTF_8)) {
                json = JsonParser.parseReader(r).getAsJsonObject();
            } catch (Exception e) {
                continue;
            }
            if (!json.has("languageAdapters") || !json.get("languageAdapters").isJsonObject()) {
                continue;
            }
            String mod = json.has("id") ? json.get("id").getAsString() : url.toString();
            for (var adapter : json.getAsJsonObject("languageAdapters").entrySet()) {
                JsonElement value = adapter.getValue();
                if (!value.isJsonPrimitive()) {
                    continue;
                }
                String className = value.getAsString();
                int depth = Breadcrumb.enter(mod, "languageAdapter " + className);
                try {
                    Class.forName(className, true, loader).getDeclaredConstructor().newInstance();
                    System.err.println("Kiln: " + mod + "'s language adapter " + adapter.getKey() + " made");
                } catch (Throwable t) {
                    Throwable cause = t instanceof java.lang.reflect.InvocationTargetException && t.getCause() != null
                            ? t.getCause() : t;
                    System.err.println("Kiln: " + mod + "'s language adapter " + className + " failed: " + cause);
                } finally {
                    Breadcrumb.leave(depth);
                }
            }
        }
    }

    /**
     * An object of {@code c} made without running a constructor (as serialization makes one): the game's screens and
     * rows want a running client to be made, and the questions read none of their fields.
     */
    @SuppressWarnings("unchecked")
    public static <T> T bare(Class<T> c) {
        try {
            Class<?> factory = Class.forName("sun.reflect.ReflectionFactory");
            Object f = factory.getMethod("getReflectionFactory").invoke(null);
            java.lang.reflect.Constructor<?> made = (java.lang.reflect.Constructor<?>) factory
                    .getMethod("newConstructorForSerialization", Class.class, java.lang.reflect.Constructor.class)
                    .invoke(f, c, Object.class.getDeclaredConstructor());
            return (T) made.newInstance();
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Kiln can't make a " + c.getName() + ": " + e, e);
        }
    }
}
