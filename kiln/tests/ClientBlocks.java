import com.mojang.blaze3d.platform.InputConstants;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.Property;

/**
 * The stand-ins of the census's client-core and block families (census 2026-11-27, D-327), a line each for
 * kiln/tests/client_blocks.rs: each symbol is there with the game's signature, and what Kiln answers by hand is right
 * (a number key's digit, a nullable value's flag, a state's values by name). It runs as a source file with
 * kiln-runtime.jar and the libraries on the class path.
 */
public class ClientBlocks {
    static Class<?> c(String name) throws Exception {
        return Class.forName(name, false, ClientBlocks.class.getClassLoader());
    }

    static boolean has(String owner, String... params) throws Exception {
        Class<?>[] types = new Class<?>[params.length];
        for (int i = 0; i < params.length; i++) {
            types[i] = params[i].equals("int") ? int.class : params[i].equals("long") ? long.class
                    : params[i].endsWith("[]") ? c(params[i].substring(0, params[i].length() - 2)).arrayType() : c(params[i]);
        }
        c(owner).getDeclaredConstructor(types);
        return true;
    }

    /** A state class of a mod's own, as a mixin's base names the game's constructor. */
    static class Probe extends net.minecraft.world.level.block.state.StateHolder<String, Probe> {
        Probe(Property<?>[] properties, Comparable<?>[] values) {
            super("probe", properties, values);
        }

        @Override
        protected Probe kiln$with(java.util.SortedMap<String, String> values) {
            return this;
        }

        @Override
        protected java.util.List<Property<?>> kiln$declared() {
            return java.util.List.of();
        }
    }

    public static void main(String[] args) throws Exception {
        String mc = "net.minecraft.";
        // InputConstants.Key.getNumericKeyValue: the top row's 7 and the keypad's 3 are digits, J is not.
        System.out.println("digits " + InputConstants.Type.KEYBOARD.getOrCreate(InputConstants.KEY_1 + 6).getNumericKeyValue() + " "
                + InputConstants.Type.KEYBOARD.getOrCreate(InputConstants.KEY_NUMPAD1 + 2).getNumericKeyValue() + " "
                + InputConstants.Type.KEYBOARD.getOrCreate(InputConstants.KEY_J).getNumericKeyValue());
        // FriendlyByteBuf.writeNullable(ByteBuf, value, StreamEncoder): a flag, then the value.
        ByteBuf buf = Unpooled.buffer();
        FriendlyByteBuf.writeNullable(buf, 7, (ByteBuf b, Integer v) -> b.writeInt(v));
        FriendlyByteBuf.writeNullable(buf, (Integer) null, (ByteBuf b, Integer v) -> b.writeInt(v));
        System.out.println("nullable " + buf.readBoolean() + " " + buf.readInt() + " " + buf.readBoolean() + " "
                + buf.readableBytes());
        // StateHolder's constructor of the game: values kept by name.
        BooleanProperty lit = BooleanProperty.create("lit");
        Probe probe = new Probe(new Property<?>[] {lit}, new Comparable<?>[] {true});
        System.out.println("state " + probe.kiln$values());
        System.out.println("constructors "
                + has(mc + "client.gui.GuiGraphicsExtractor", mc + "client.Minecraft", "org.joml.Matrix3x2fStack",
                        mc + "client.renderer.state.gui.GuiRenderState", "int", "int")
                + " " + has(mc + "world.level.chunk.LevelChunk", mc + "world.level.Level", mc + "world.level.ChunkPos",
                        mc + "world.level.chunk.UpgradeData", mc + "world.ticks.LevelChunkTicks",
                        mc + "world.ticks.LevelChunkTicks", "long", mc + "world.level.chunk.LevelChunkSection[]",
                        mc + "world.level.chunk.LevelChunk$PostLoadProcessor",
                        mc + "world.level.levelgen.blending.BlendingData"));
        System.out.println("fields "
                + (c(mc + "world.level.block.entity.BrushableBlockEntity").getDeclaredField("coolDownEndsAtTick")
                        .getType() == long.class)
                + " " + net.minecraft.world.level.storage.loot.predicates.ConditionUserBuilder.class.isAssignableFrom(
                        c(mc + "world.level.storage.loot.entries.UniformContainerBase$Builder")));
    }
}
