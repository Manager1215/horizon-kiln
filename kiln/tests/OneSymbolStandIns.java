// What kiln/tests/one_symbol_stand_ins.rs checks (D-315): the one member each of fifteen top-300 mods named that Kiln
// lacked (census 2026-11-27), present with the game's exact signature, and what the written ones answer.
// One line per check, "ok <what>" or "WRONG <what>: <got>".
import java.lang.reflect.Modifier;
import java.util.List;
import net.minecraft.client.OptionInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.contents.PlainTextContents;

public class OneSymbolStandIns {
    enum Season implements net.minecraft.util.StringRepresentable {
        SPRING, SUMMER;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    static class SeasonArgument extends net.minecraft.commands.arguments.StringRepresentableArgument<Season> {
        SeasonArgument() {
            super(null, Season::values);
        }
    }
    static void check(String what, Object got, Object expected) {
        System.out.println((String.valueOf(got).equals(String.valueOf(expected)) ? "ok " : "WRONG ") + what + ": " + got);
    }

    static Class<?> c(String name) throws Exception {
        switch (name) {
            case "int": return int.class;
            case "long": return long.class;
            case "boolean": return boolean.class;
            default: break;
        }
        return Class.forName(name, false, OneSymbolStandIns.class.getClassLoader());
    }

    /** Whether {@code owner} has the method {@code name} of these parameter types and this return type. */
    static boolean method(String owner, String name, String returns, String... params) {
        try {
            Class<?>[] types = new Class<?>[params.length];
            for (int i = 0; i < params.length; i++) {
                types[i] = c(params[i]);
            }
            Class<?> cls = c(owner);
            java.lang.reflect.Method m;
            try {
                m = cls.getMethod(name, types);
            } catch (NoSuchMethodException e) {
                m = cls.getDeclaredMethod(name, types);
            }
            return m.getReturnType().getName().equals(returns);
        } catch (Exception e) {
            return false;
        }
    }

    static boolean constructor(String owner, String... params) {
        try {
            Class<?>[] types = new Class<?>[params.length];
            for (int i = 0; i < params.length; i++) {
                types[i] = c(params[i]);
            }
            return !Modifier.isPrivate(c(owner).getDeclaredConstructor(types).getModifiers());
        } catch (Exception e) {
            return false;
        }
    }

    static String field(String owner, String name) {
        try {
            return c(owner).getField(name).getType().getName();
        } catch (Exception e) {
            return "none";
        }
    }

    public static void main(String[] args) throws Exception {
        String mc = "net.minecraft.client.Minecraft";
        check("ToastManager(Minecraft, Options)", constructor("net.minecraft.client.gui.components.toasts.ToastManager",
                mc, "net.minecraft.client.Options"), true);
        check("completeTask(ConfigurationTask$Type)", method("net.minecraft.server.network.ServerConfigurationPacketListenerImpl",
                "completeTask", "void", "net.minecraft.server.network.ConfigurationTask$Type"), true);
        check("StateHolder(Object, Property[], Comparable[])", constructor("net.minecraft.world.level.block.state.StateHolder",
                "java.lang.Object", "[Lnet.minecraft.world.level.block.state.properties.Property;", "[Ljava.lang.Comparable;"), true);
        check("WorldGenRegion.getChunk(II ChunkStatus)", method("net.minecraft.server.level.WorldGenRegion", "getChunk",
                "net.minecraft.world.level.chunk.ChunkAccess", "int", "int", "net.minecraft.world.level.chunk.status.ChunkStatus"), true);
        check("WorldGenRegion.getChunk(BlockPos)", method("net.minecraft.server.level.WorldGenRegion", "getChunk",
                "net.minecraft.world.level.chunk.ChunkAccess", "net.minecraft.core.BlockPos"), true);
        check("ChunkAccess's 7-argument constructor", constructor("net.minecraft.world.level.chunk.ChunkAccess",
                "net.minecraft.world.level.ChunkPos", "net.minecraft.world.level.chunk.UpgradeData",
                "net.minecraft.world.level.LevelHeightAccessor", "net.minecraft.world.level.chunk.PalettedContainerFactory",
                "long", "[Lnet.minecraft.world.level.chunk.LevelChunkSection;",
                "net.minecraft.world.level.levelgen.blending.BlendingData"), true);
        check("WorldGenRegion.getBiome(BlockPos)", method("net.minecraft.server.level.WorldGenRegion", "getBiome",
                "net.minecraft.core.Holder", "net.minecraft.core.BlockPos"), true);
        check("IntRange.xmap", method("net.minecraft.client.OptionInstance$IntRange", "xmap",
                "net.minecraft.client.OptionInstance$SliderableValueSet", "java.util.function.IntFunction",
                "java.util.function.ToIntFunction", "boolean"), true);
        check("BiomeColors.getAverageWaterColor", method("net.minecraft.client.renderer.BiomeColors", "getAverageWaterColor",
                "int", "net.minecraft.client.renderer.block.BlockAndTintGetter", "net.minecraft.core.BlockPos"), true);
        check("Minecraft.createWorldOpenFlows", method(mc, "createWorldOpenFlows",
                "net.minecraft.client.gui.screens.worldselection.WorldOpenFlows"), true);
        check("Minecraft.levelExtractor", field(mc, "levelExtractor"), "net.minecraft.client.renderer.extract.LevelExtractor");
        check("Minecraft.levelRenderer", field(mc, "levelRenderer"), "net.minecraft.client.renderer.LevelRenderer");
        check("ItemCombinerScreen(menu, inventory, title, Identifier)", constructor(
                "net.minecraft.client.gui.screens.inventory.ItemCombinerScreen", "net.minecraft.world.inventory.ItemCombinerMenu",
                "net.minecraft.world.entity.player.Inventory", "net.minecraft.network.chat.Component",
                "net.minecraft.resources.Identifier"), true);
        check("TitleScreen(boolean, LogoRenderer)", constructor("net.minecraft.client.gui.screens.TitleScreen", "boolean",
                "net.minecraft.client.gui.components.LogoRenderer"), true);
        check("MutableComponent(contents, siblings, style)", constructor("net.minecraft.network.chat.MutableComponent",
                "net.minecraft.network.chat.ComponentContents", "java.util.List", "net.minecraft.network.chat.Style"), true);

        // What the written ones answer.
        OptionInstance.IntRange range = new OptionInstance.IntRange(0, 10);
        check("range's slider place of 5", range.toSliderValue(5), 0.5);
        check("range's number at 0.75", range.fromSliderValue(0.75), 7);
        OptionInstance.SliderableValueSet<Integer> tens = range.xmap(i -> i * 10, r -> r / 10, false);
        check("mapped number at 0.5", tens.fromSliderValue(0.5), 50);
        check("mapped slider place of 100", tens.toSliderValue(100), 1.0);
        check("mapped 200 refused", tens.validateValue(200).isPresent(), false);
        MutableComponent made = new MutableComponent(PlainTextContents.create("chat "),
                List.of(Component.literal("patches")), Style.EMPTY);
        check("component made of contents and siblings", made.getString(), "chat patches");
        check("enum argument reads summer", new SeasonArgument().parse(new com.mojang.brigadier.StringReader("summer x")),
                "SUMMER");
        boolean refused;
        try {
            new SeasonArgument().parse(new com.mojang.brigadier.StringReader("winter"));
            refused = false;
        } catch (com.mojang.brigadier.exceptions.CommandSyntaxException e) {
            refused = true;
        }
        check("enum argument refuses winter", refused, true);
        check("toast manager made", new net.minecraft.client.gui.components.toasts.ToastManager(null, null) != null, true);
    }
}
