import com.google.gson.JsonObject;
import io.netty.buffer.Unpooled;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.StringSplitter;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.PathPackResources;
import net.minecraft.server.players.IpBanListEntry;
import net.minecraft.world.level.dimension.DimensionType;

/**
 * The stand-ins of the census's small families (D-328), a line each for kiln/tests/server_misc.rs: a pack's id and
 * location answer each other and a folder pack reads its files, ban entries read the ban file's JSON, a buffer writes
 * and reads nullable and optional values, a slider's range maps to a mod's own values, the splitter measures by its
 * width provider, and a dimension's folder is the game's. It runs as a source file with kiln-runtime.jar and the
 * libraries on the class path.
 */
public class ServerMisc {
    static Class<?> c(String name) throws Exception {
        return Class.forName(name, false, ServerMisc.class.getClassLoader());
    }

    public static void main(String[] args) throws Exception {
        // A pack that says only its id, and a folder pack that says only its location.
        PackResources builtIn = new PackResources() {
            @Override
            public String packId() {
                return "kiln";
            }
        };
        Path folder = Files.createTempDirectory("kiln-pack");
        Files.createDirectories(folder.resolve("assets/demo/lang"));
        Files.writeString(folder.resolve("assets/demo/lang/en_us.json"), "{}");
        PathPackResources pack = new PathPackResources(
                new PackLocationInfo("file/demo", Component.literal("Demo"), null, Optional.empty()), folder);
        System.out.println("packs " + builtIn.location().id() + " " + pack.packId() + " "
                + pack.getNamespaces(PackType.CLIENT_RESOURCES) + " "
                + (pack.getResource(PackType.CLIENT_RESOURCES, Identifier.parse("demo:lang/en_us.json")) != null));

        // A ban file's entry: an IP banned until a date long gone, by the console.
        JsonObject json = new JsonObject();
        json.addProperty("ip", "10.0.0.1");
        json.addProperty("created", "2020-01-01 00:00:00 +0000");
        json.addProperty("source", "Server");
        json.addProperty("expires", "2021-01-01 00:00:00 +0000");
        IpBanListEntry ban = new IpBanListEntry(json);
        System.out.println("ban " + ban.getUser() + " " + ban.getSource() + " " + ban.hasExpired() + " "
                + new IpBanListEntry("10.0.0.2").hasExpired());

        // Nullable and optional values through a buffer.
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        buf.writeNullable(7, (b, v) -> b.writeVarInt(v));
        buf.writeNullable(null, (b, v) -> b.writeVarInt((Integer) v));
        buf.writeOptional(Optional.of(9), (b, v) -> b.writeVarInt(v));
        System.out.println("buffer " + buf.readNullable(FriendlyByteBuf::readVarInt) + " "
                + buf.readNullable(FriendlyByteBuf::readVarInt) + " " + buf.readOptional(FriendlyByteBuf::readVarInt));

        // A slider from 0 to 10, and the same as a mod's own strings.
        OptionInstance.IntRange range = new OptionInstance.IntRange(0, 10);
        OptionInstance.SliderableValueSet<String> named = range.xmap(i -> "v" + i, s -> Integer.parseInt(s.substring(1)), true);
        System.out.println("slider " + range.toSliderValue(5) + " " + range.fromSliderValue(0.99) + " "
                + named.fromSliderValue(0.5) + " " + named.toSliderValue("v10") + " " + named.validateValue("v11"));

        // The splitter by a width provider of 2 per character.
        StringSplitter splitter = new StringSplitter((codePoint, style) -> 2.0f);
        System.out.println("splitter " + splitter.stringWidth("abcd") + " " + splitter.plainHeadByWidth("abcdef", 5, Style.EMPTY));

        // A dimension's folder, and the constructors and members the mods name.
        ResourceKey<net.minecraft.world.level.Level> dimension = ResourceKey.create(
                ResourceKey.createRegistryKey(Identifier.withDefaultNamespace("dimension")), Identifier.parse("demo:moon"));
        String mc = "net.minecraft.";
        System.out.println("folder " + DimensionType.getStorageFolder(dimension, Path.of("world")).toString().replace('\\', '/'));
        System.out.println("members "
                + (c(mc + "client.gui.components.EditBox").getConstructor(c(mc + "client.gui.Font"), Component.class) != null) + " "
                + (c(mc + "world.item.component.CookingFuel").getConstructors().length > 0) + " "
                + (c(mc + "client.gui.screens.inventory.ItemCombinerScreen").getConstructor(c(mc + "world.inventory.ItemCombinerMenu"),
                        c(mc + "world.entity.player.Inventory"), Component.class, Identifier.class) != null));
        // The anvil's screen is the game's item combiner's, and the device gives an encoder whose commands do nothing.
        System.out.println("screens " + (c(mc + "client.gui.screens.inventory.AnvilScreen").getSuperclass()
                == c(mc + "client.gui.screens.inventory.ItemCombinerScreen")) + " "
                + (com.mojang.blaze3d.systems.RenderSystem.getDevice().createCommandEncoder() != null));
    }
}
