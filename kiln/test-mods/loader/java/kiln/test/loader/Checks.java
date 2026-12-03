package kiln.test.loader;

import java.util.ArrayList;
import java.util.List;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import org.slf4j.LoggerFactory;

/**
 * The test mod's client entrypoint, shaped as a Kotlin {@code object} compiles: a private constructor and the one
 * instance in a static {@code INSTANCE}, which Fabric Language Kotlin's adapter hands Fabric (D-098). It checks what
 * mods look up as they start, and throws with what went wrong.
 */
final class Checks implements ClientModInitializer {
    public static final Checks INSTANCE = new Checks();

    private Checks() {}

    @Override
    public void onInitializeClient() {
        List<String> wrong = new ArrayList<>();
        FabricLoader loader = FabricLoader.getInstance();
        String game = loader.getModContainer("minecraft").map(m -> m.getMetadata().getVersion().getFriendlyString())
                .orElse("none");
        if (!game.equals("26.3")) {
            wrong.add("minecraft's version: " + game);
        }
        for (String id : new String[] {"java", "fabricloader", "fabric-api"}) {
            if (!loader.isModLoaded(id)) {
                wrong.add(id + " isn't listed");
            }
        }
        metadata(loader, wrong);
        // The Fabric API module the mod carries (its jar left out, D-252): still a loaded mod, at the carried version.
        String carried = loader.getModContainer("fabric-rendering-v1")
                .map(c -> c.getMetadata().getVersion().getFriendlyString()).orElse("none");
        if (!carried.equals("99.1.0+kiln-test")) {
            wrong.add("the carried Fabric API module: " + carried);
        }
        loaderNulls(loader, wrong);
        standIns(wrong);
        // Fabric runs preLaunch before the game's client: the mod added a jar to the class path there (D-270).
        if (!"ran".equals(System.getProperty("kiln.test.preLaunch"))) {
            wrong.add("the preLaunch entrypoint didn't run: " + System.getProperty("kiln.test.preLaunch"));
        }
        if (Checks.class.getClassLoader().getResource("kiln-prelaunch.txt") == null) {
            wrong.add("the jar the preLaunch entrypoint added to the class path isn't on it");
        }
        if (BuiltInRegistries.ITEM.getOptional(Identifier.fromNamespaceAndPath("kiln_test_loader", "nothing"))
                .isPresent()) {
            wrong.add("a registry's getOptional of nothing isn't empty");
        }
        // The game's options aren't made while the client entrypoints run, as in the game with Fabric's (D-347).
        if (net.minecraft.client.Minecraft.getInstance().options != null) {
            wrong.add("the options were made before the client entrypoints ran");
        }
        // A mod with mixins and no entrypoint beside it (kiln/test-mods/mixinonly): Kiln's Java applied its mixin as the
        // game's options were made (D-099), after the entrypoints: read once the client started.
        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents.CLIENT_STARTED.register(mc -> {
            org.slf4j.Logger log = LoggerFactory.getLogger("kiln_test_loader");
            if (mc.options != null && "applied".equals(System.getProperty("kiln.test.mixinOnly"))) {
                log.info("Kiln Test Loader: the mixin-only mod's mixin ran as the options were made");
            } else {
                log.error("Kiln Test Loader: the mixin-only mod's mixin didn't run: {}",
                        System.getProperty("kiln.test.mixinOnly"));
            }
        });
        if (!wrong.isEmpty()) {
            throw new IllegalStateException(String.join("; ", wrong));
        }
        LoggerFactory.getLogger("kiln_test_loader").info("Kiln Test Loader: its checks passed");
        // Log4j's API, which Minecraft gives mods beside SLF4J (Cloth Config logs through it): into the same java.log.
        org.apache.logging.log4j.LogManager.getLogger(Checks.class).info("Kiln Test Loader: Log4j says {}", "hello");
    }

    /**
     * What the loader gave null for (D-313): its object share (whenAvailable before and after a put), the game's
     * instance, its implementation's folders; and a server player made by the game's constructor, with the game mode
     * part mods break blocks through.
     */
    private static void loaderNulls(FabricLoader loader, List<String> wrong) {
        net.fabricmc.loader.api.ObjectShare share = loader.getObjectShare();
        if (share == null) {
            wrong.add("getObjectShare is null");
        } else {
            List<Object> heard = new ArrayList<>();
            share.whenAvailable("kiln_test_loader:shared", (k, v) -> heard.add(v));
            Object old = share.put("kiln_test_loader:shared", "one");
            share.whenAvailable("kiln_test_loader:shared", (k, v) -> heard.add(v + "!"));
            Object kept = share.putIfAbsent("kiln_test_loader:shared", "two");
            if (old != null || !"one".equals(kept) || !heard.equals(List.of("one", "one!"))
                    || !"one".equals(share.get("kiln_test_loader:shared"))) {
                wrong.add("the object share: " + old + " " + kept + " " + heard);
            }
        }
        if (!(loader.getGameInstance() instanceof net.minecraft.client.Minecraft)) {
            wrong.add("getGameInstance: " + loader.getGameInstance());
        }
        if (!loader.getGameDir().equals(net.fabricmc.loader.impl.FabricLoaderImpl.INSTANCE.getGameDir())
                || net.fabricmc.loader.impl.FabricLoaderImpl.INSTANCE.getConfigDir() == null) {
            wrong.add("FabricLoaderImpl's folders: " + net.fabricmc.loader.impl.FabricLoaderImpl.INSTANCE.getGameDir());
        }
        java.util.UUID id = new java.util.UUID(1, 2);
        net.minecraft.server.level.ServerPlayer player = new net.minecraft.server.level.ServerPlayer(null, null,
                new com.mojang.authlib.GameProfile(id, "Tester"), null);
        if (!id.equals(player.getUUID()) || player.gameMode == null || !player.gameMode.isSurvival()
                || player.gameMode.isCreative()) {
            wrong.add("a server player by the game's constructor: " + player.getUUID() + " " + player.gameMode);
        }
    }

    /**
     * Stand-ins a mod's static initializer reads at once (D-273): a null from one stopped Lithostitched, Tooltip Insights
     * and the mods built on them before they started.
     */
    private static void standIns(List<String> wrong) {
        net.minecraft.core.Vec3i origin = net.minecraft.core.Vec3i.ZERO;
        if (origin == null || origin.getX() != 0) {
            wrong.add("Vec3i.ZERO");
        }
        // A mod's own predicate builds its codec on StateTestingPredicate's group, as Lithostitched's does.
        com.mojang.serialization.MapCodec<StatePredicate> codec = com.mojang.serialization.codecs.RecordCodecBuilder
                .mapCodec(i -> StatePredicate.group(i).apply(i, StatePredicate::new));
        if (codec == null) {
            wrong.add("a StateTestingPredicate codec");
        }
        net.minecraft.world.attribute.EnvironmentAttribute<Boolean> attribute = net.minecraft.world.attribute
                .EnvironmentAttribute.<Boolean>builder(new net.minecraft.world.attribute.AttributeType<>(
                        com.mojang.serialization.Codec.BOOL, java.util.Map.of(), null, null, null, null, null, null, null))
                .defaultValue(true).syncable().build();
        if (attribute == null) {
            wrong.add("EnvironmentAttribute's builder");
        }
        if (net.minecraft.network.chat.contents.objects.ObjectInfos.ID_MAPPER == null) {
            wrong.add("ObjectInfos.ID_MAPPER is null");
        }
        java.util.concurrent.atomic.AtomicBoolean ran = new java.util.concurrent.atomic.AtomicBoolean();
        try {
            net.minecraft.util.Util.backgroundExecutor().service().submit(() -> ran.set(true)).get(5,
                    java.util.concurrent.TimeUnit.SECONDS);
            net.minecraft.util.Util.ioPool().execute(() -> {});
        } catch (java.util.concurrent.TimeoutException | java.util.concurrent.ExecutionException | InterruptedException
                | RuntimeException e) {
            wrong.add("Util's background pools: " + e);
        }
        if (!ran.get()) {
            wrong.add("a task given to Util.backgroundExecutor() didn't run");
        }
        if (net.minecraft.world.level.block.SoundType.STONE.volume != net.minecraft.world.level.block.SoundType.STONE.getVolume()) {
            wrong.add("SoundType.volume");
        }
    }

    /** A block predicate of a mod, shaped as Lithostitched's {@code BlockStatePredicate}. */
    private static final class StatePredicate extends net.minecraft.world.level.levelgen.blockpredicates.StateTestingPredicate {
        StatePredicate(net.minecraft.core.Vec3i offset) {
            super(offset);
        }

        static com.mojang.datafixers.Products.P1<com.mojang.serialization.codecs.RecordCodecBuilder.Mu<StatePredicate>,
                net.minecraft.core.Vec3i> group(com.mojang.serialization.codecs.RecordCodecBuilder.Instance<StatePredicate> i) {
            return stateTestingCodec(i);
        }

        @Override
        public net.minecraft.world.level.levelgen.blockpredicates.BlockPredicateType<?> type() {
            return null;
        }
    }

    /**
     * The rest of the mod's fabric.mod.json, as mods read it (D-253): its authors (Fancy Menu), provides (Mod Menu),
     * custom values (FerriteCore, Voxy), dependencies; the game's version semantic (Carpet casts it), Fabric's
     * version order, the raw game version (Veinminer) and the game's version.json on the class path (Axiom's Lattice).
     */
    private static void metadata(FabricLoader loader, List<String> wrong) {
        net.fabricmc.loader.api.metadata.ModMetadata m = loader.getModContainer("kiln_test_loader").orElseThrow()
                .getMetadata();
        if (!m.getDescription().contains(".\nA line break")) {
            wrong.add("the description's line break: " + m.getDescription());
        }
        List<String> authors = m.getAuthors().stream().map(p -> p.getName()).toList();
        if (!authors.equals(List.of("Kiln", "Kiln's tests"))
                || !m.getAuthors().stream().skip(1).findFirst().orElseThrow().getContact().get("homepage").isPresent()) {
            wrong.add("authors: " + authors);
        }
        if (!m.getContributors().isEmpty() || !m.getContact().get("sources").isPresent()
                || !m.getLicense().contains("GPL-3.0-only") || !m.getType().equals("fabric")
                || m.getEnvironment() != net.fabricmc.loader.api.metadata.ModEnvironment.UNIVERSAL) {
            wrong.add("contributors, contact, license, type or environment");
        }
        if (!m.getProvides().contains("kiln_test_alias") || !loader.isModLoaded("kiln_test_alias")) {
            wrong.add("provides: " + m.getProvides());
        }
        net.fabricmc.loader.api.metadata.CustomValue flags = m.getCustomValue("kiln:flags");
        if (flags == null || !m.containsCustomValue("kiln:name") || m.getCustomValues().size() != 2
                || !flags.getAsObject().get("on").getAsBoolean()
                || flags.getAsObject().get("list").getAsArray().get(0).getAsNumber().intValue() != 1
                || !flags.getAsObject().get("list").getAsArray().get(1).getAsString().equals("two")
                || !m.getCustomValue("kiln:name").getAsString().equals("loader") || m.getCustomValue("none") != null) {
            wrong.add("custom values: " + m.getCustomValues());
        }
        net.fabricmc.loader.api.metadata.ModMetadata game = loader.getModContainer("minecraft").orElseThrow()
                .getMetadata();
        int met = 0;
        for (net.fabricmc.loader.api.metadata.ModDependency d : m.getDependencies()) {
            net.fabricmc.loader.api.Version v = loader.getModContainer(d.getModId())
                    .map(c -> c.getMetadata().getVersion()).orElse(null);
            if (v != null && d.getKind() == net.fabricmc.loader.api.metadata.ModDependency.Kind.DEPENDS && d.matches(v)) {
                met++;
            }
        }
        if (met != 3 || m.getDependencies().size() != 4) {
            wrong.add("dependencies met: " + met + " of " + m.getDependencies());
        }
        if (!(game.getVersion() instanceof net.fabricmc.loader.api.SemanticVersion sv) || sv.getVersionComponent(0) != 26
                || sv.getVersionComponent(1) != 3 || sv.getVersionComponent(2) != 0
                || !"26.3".equals(loader.getRawGameVersion())
                || !"26.3".equals(net.minecraft.DetectedVersion.tryDetectVersion().name())
                || net.minecraft.DetectedVersion.BUILT_IN == null) {
            wrong.add("the game's version isn't semantic 26.3: " + game.getVersion());
        }
        try {
            net.fabricmc.loader.api.SemanticVersion a = net.fabricmc.loader.api.SemanticVersion.parse("1.2.3-beta.2+b7");
            net.fabricmc.loader.api.Version b = net.fabricmc.loader.api.Version.parse("1.2.3");
            net.fabricmc.loader.api.Version c = net.fabricmc.loader.api.Version.parse("1.10");
            net.fabricmc.loader.api.Version odd = net.fabricmc.loader.api.Version.parse("build 7");
            if (a.compareTo(b) >= 0 || b.compareTo(c) >= 0 || !a.getBuildKey().equals(java.util.Optional.of("b7"))
                    || !a.getPrereleaseKey().equals(java.util.Optional.of("beta.2"))
                    || odd instanceof net.fabricmc.loader.api.SemanticVersion
                    || !odd.getFriendlyString().equals("build 7")) {
                wrong.add("versions' order or parts");
            }
        } catch (net.fabricmc.loader.api.VersionParsingException e) {
            wrong.add("a version: " + e);
        }
        try {
            net.fabricmc.loader.api.SemanticVersion.parse("not a version");
            wrong.add("a semantic version of 'not a version'");
        } catch (net.fabricmc.loader.api.VersionParsingException e) {
            // Right: it isn't one.
        }
        try {
            // A mod asks which game it runs on with a predicate (Dirtmond: ">=26.1-"); false sends it down another game's code.
            net.fabricmc.loader.api.Version game263 = game.getVersion();
            if (!net.fabricmc.loader.api.metadata.version.VersionPredicate.parse(">=26.1-").test(game263)
                    || !net.fabricmc.loader.api.metadata.version.VersionPredicate.parse(">=26.3 <26.4").test(game263)
                    || !net.fabricmc.loader.api.metadata.version.VersionPredicate.parse("*").test(game263)
                    || net.fabricmc.loader.api.metadata.version.VersionPredicate.parse(">=27.1-").test(game263)
                    || net.fabricmc.loader.api.metadata.version.VersionPredicate.parse("<26.3-").test(game263)) {
                wrong.add("a VersionPredicate on the game's version");
            }
        } catch (net.fabricmc.loader.api.VersionParsingException e) {
            wrong.add("a VersionPredicate: " + e);
        }
        try (java.io.InputStream in = Checks.class.getResourceAsStream("/version.json")) {
            if (in == null || com.google.gson.JsonParser.parseReader(new java.io.InputStreamReader(in)).getAsJsonObject()
                    .get("world_version").getAsInt() != net.minecraft.SharedConstants.getCurrentVersion().dataVersion()
                    .version()) {
                wrong.add("the game's version.json");
            }
        } catch (java.io.IOException | RuntimeException e) {
            wrong.add("the game's version.json: " + e);
        }
    }}
