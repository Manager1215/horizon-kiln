import java.io.FileDescriptor;
import java.io.FileOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.Objects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LecternBlock;
import net.minecraft.world.level.block.RepeaterBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * The game's blocks' states through Kiln's stand-ins (D-247), for kiln/tests/game_block_states.rs: a game's block keeps
 * the game's property values its stand-in class doesn't declare (Note Block Assistant's repeater, Villager Trade
 * Reroll's lectern), the turns and distances those mods lay their blocks out with, and the villager the second
 * makes (its profession, data, brain and place). A line on stdout per case, "ok
 * ..." or "FAILED ..."; it exits 1 if any failed. Runs as a source file with kiln-runtime.jar on the class path and
 * {@code -Dkiln.resources} naming a folder with a {@code facts.json}.
 */
public class GameBlockStates {
    static int failed;

    public static void main(String[] args) throws Exception {
        var out = Class.forName("kiln.Host").getDeclaredField("out");
        out.setAccessible(true);
        out.set(null, new PrintStream(new FileOutputStream(FileDescriptor.err), true, StandardCharsets.UTF_8));

        // Note Block Assistant's template: a repeater facing the way the template runs, with its delay.
        BlockState repeater = Blocks.REPEATER.defaultBlockState();
        check("repeater: the game's default", repeater.kiln$text(),
                "minecraft:repeater[delay=1,facing=north,locked=false,powered=false]");
        check("repeater: facing and delay set", repeater.setValue(RepeaterBlock.FACING, Direction.EAST)
                .setValue(RepeaterBlock.DELAY, 3).kiln$text(),
                "minecraft:repeater[delay=3,facing=east,locked=false,powered=false]");
        check("repeater: read back", repeater.setValue(RepeaterBlock.FACING, Direction.WEST)
                .getValue(BlockStateProperties.HORIZONTAL_FACING), Direction.WEST);
        check("repeater: the game's text is the same state",
                BlockState.kiln$parse("minecraft:repeater") == repeater, true);
        // Villager Trade Reroll's booth: the lectern faces the villager.
        check("lectern: facing set", Blocks.LECTERN.defaultBlockState().setValue(LecternBlock.FACING, Direction.SOUTH)
                .kiln$text(), "minecraft:lectern[facing=south,has_book=false,powered=false]");
        check("lectern: has its book property", Blocks.LECTERN.defaultBlockState().hasProperty(LecternBlock.HAS_BOOK),
                true);
        // A block without properties, and one the game's data doesn't have, stay as they were.
        check("stone: no properties", Blocks.STONE.defaultBlockState().kiln$text(), "minecraft:stone");
        check("unknown: no properties", Block.kiln$byId("minecraft:kiln_not_a_block").defaultBlockState().kiln$text(),
                "minecraft:kiln_not_a_block");
        // A property the game's block hasn't is still refused, as the game's.
        try {
            Blocks.STONE.defaultBlockState().setValue(LecternBlock.FACING, Direction.EAST);
            check("stone: facing refused", "set", "refused");
        } catch (IllegalArgumentException e) {
            check("stone: facing refused", "refused", "refused");
        }

        // The turns about an axis (the template's rows run clockwise about Y from the player's facing).
        check("clockwise about Y", Direction.NORTH.getClockWise(Direction.Axis.Y), Direction.EAST);
        check("counter-clockwise about Y", Direction.NORTH.getCounterClockWise(Direction.Axis.Y), Direction.WEST);
        check("clockwise about X", Direction.UP.getClockWise(Direction.Axis.X), Direction.NORTH);
        check("clockwise about Z", Direction.UP.getClockWise(Direction.Axis.Z), Direction.EAST);
        check("along the axis stays", Direction.UP.getClockWise(Direction.Axis.Y), Direction.UP);
        check("four turns go round", Direction.SOUTH.getClockWise(Direction.Axis.X).getClockWise(Direction.Axis.X)
                .getClockWise(Direction.Axis.X).getClockWise(Direction.Axis.X), Direction.SOUTH);
        check("distance along the axes", new BlockPos(1, 2, 3).distManhattan(new BlockPos(-1, 5, 3)), 5);
        check("short text", new BlockPos(1, -2, 3).toShortString(), "1, -2, 3");

        // Villager Trade Reroll's villager: the profession's key and holder, the data and brain the mod sets.
        var librarian = net.minecraft.core.RegistryAccess.KILN
                .lookupOrThrow(net.minecraft.core.registries.Registries.VILLAGER_PROFESSION)
                .getOrThrow(VillagerProfession.LIBRARIAN);
        check("profession: the game's key", VillagerProfession.LIBRARIAN.identifier().toString(), "minecraft:librarian");
        check("profession: its holder", librarian.key(), VillagerProfession.LIBRARIAN);
        check("profession: fifteen", BuiltInRegistries.VILLAGER_PROFESSION.keySet().size(), 15);
        Villager villager = new Villager(null, null);
        check("villager: no profession first", villager.getVillagerData().profession().is(VillagerProfession.NONE),
                true);
        villager.setVillagerData(villager.getVillagerData().withProfession(librarian));
        check("villager: the profession set", villager.getVillagerData().profession().is(VillagerProfession.LIBRARIAN),
                true);
        check("villager: its brain", villager.getBrain() != null && villager.getBrain() == villager.getBrain(), true);
        villager.setPos(3.5, 64, -2.5);
        villager.setYHeadRot(90);
        check("villager: where the mod put it", villager.position(), new net.minecraft.world.phys.Vec3(3.5, 64, -2.5));
        check("villager: its head's yaw", villager.getYHeadRot(), 90.0F);

        // The villager goes to the game (ServerLevel.addFreshEntity's summon): its type named, its rotation and data.
        check("EntityTypes: the game's villager type", net.minecraft.world.entity.EntityTypes.VILLAGER,
                net.minecraft.world.entity.EntityType.VILLAGER);
        Villager booth = new Villager(net.minecraft.world.entity.EntityTypes.VILLAGER, null);
        check("villager: its type named", String.valueOf(net.minecraft.world.entity.EntityType.getKey(booth.kiln$madeAs())),
                "minecraft:villager");
        booth.setYRot(90);
        booth.setVillagerData(booth.getVillagerData().withProfession(librarian));
        check("villager: what goes to the game", booth.kiln$freshNbt(),
                "{Rotation:[90.0f,0.0f],VillagerData:{profession:\"minecraft:librarian\",level:1}}");
        // Adventure's serializers ask the game's data version; its own component class is serialized from its copy.
        check("the game's data version", net.minecraft.SharedConstants.getCurrentVersion().dataVersion().version(), 5023);
        net.minecraft.network.chat.Component foreign = new net.minecraft.network.chat.Component() {
            @Override
            public String getString() {
                return "hi";
            }

            @Override
            public java.util.List<net.minecraft.network.chat.Component> getSiblings() {
                return java.util.List.of(net.minecraft.network.chat.Component.literal("!"));
            }
        };
        check("a mod's own component as JSON", foreign.kiln$json().toString(), "{\"text\":\"hi\",\"extra\":[{\"text\":\"!\"}]}");

        System.exit(failed == 0 ? 0 : 1);
    }

    static void check(String name, Object got, Object want) {
        if (Objects.equals(got, want)) {
            System.out.println("ok " + name);
        } else {
            failed++;
            System.out.println("FAILED " + name + ": " + got + ", not " + want);
        }
    }
}
