import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import java.io.FileDescriptor;
import java.io.FileOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.random.WeightedList;
import net.minecraft.util.valueproviders.FloatProviders;
import net.minecraft.util.valueproviders.IntProviders;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.blockpredicates.BlockPredicate;

/**
 * The codecs of WorldWeaver's block definitions (D-343), for kiln/tests/block_predicates.rs: block predicates as a
 * world's data writes them (read, then written back), the offset, the int and float providers, a weighted list and a
 * non-empty list. A line on stdout per case, "ok ..." or "FAILED ..."; it exits 1 if any failed. Runs as a source file
 * with kiln-runtime.jar on the class path and {@code -Dkiln.resources} naming a folder with a {@code facts.json}.
 */
public class BlockPredicates {
    static int failed;

    public static void main(String[] args) throws Exception {
        var out = Class.forName("kiln.Host").getDeclaredField("out");
        out.setAccessible(true);
        out.set(null, new PrintStream(new FileOutputStream(FileDescriptor.err), true, StandardCharsets.UTF_8));

        round("matching_blocks, a list", "{\"type\":\"minecraft:matching_blocks\",\"blocks\":[\"minecraft:stone\",\"minecraft:air\"]}",
                "{\"type\":\"minecraft:matching_blocks\",\"blocks\":[\"minecraft:stone\",\"minecraft:air\"]}");
        round("matching_blocks, one block and an offset", "{\"type\":\"minecraft:matching_blocks\",\"offset\":[0,-1,0],\"blocks\":\"minecraft:stone\"}",
                "{\"type\":\"minecraft:matching_blocks\",\"offset\":[0,-1,0],\"blocks\":\"minecraft:stone\"}");
        round("matching_block_tag", "{\"type\":\"minecraft:matching_block_tag\",\"tag\":\"minecraft:base_stone_overworld\"}",
                "{\"type\":\"minecraft:matching_block_tag\",\"tag\":\"minecraft:base_stone_overworld\"}");
        round("matching_fluids", "{\"type\":\"minecraft:matching_fluids\",\"fluids\":\"minecraft:water\"}",
                "{\"type\":\"minecraft:matching_fluids\",\"fluids\":\"minecraft:water\"}");
        round("any_of with not and true", "{\"type\":\"minecraft:any_of\",\"predicates\":[{\"type\":\"minecraft:not\",\"predicate\":{\"type\":\"minecraft:solid\"}},{\"type\":\"minecraft:true\"}]}",
                "{\"type\":\"minecraft:any_of\",\"predicates\":[{\"type\":\"minecraft:not\",\"predicate\":{\"type\":\"minecraft:solid\"}},{\"type\":\"minecraft:true\"}]}");
        check("an unknown type is refused", BlockPredicate.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString("{\"type\":\"minecraft:kiln_not_a_type\"}")).result().isPresent(), false);
        check("an unknown block is refused", BlockPredicate.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString("{\"type\":\"minecraft:matching_blocks\",\"blocks\":\"minecraft:kiln_not_a_block\"}")).result().isPresent(), false);
        check("the predicate constants", BlockPredicate.ONLY_IN_AIR_PREDICATE.type() != null, true);
        check("a factory's type", BlockPredicate.matchesTag(net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.BLOCK,
                net.minecraft.resources.Identifier.parse("minecraft:dirt"))).type() != null, true);

        check("the offset", Vec3i.offsetCodec(16).parse(JsonOps.INSTANCE, JsonParser.parseString("[1,-2,3]")).result().orElseThrow(), new Vec3i(1, -2, 3));
        check("an offset too far", Vec3i.offsetCodec(16).parse(JsonOps.INSTANCE, JsonParser.parseString("[1,-20,3]")).result().isPresent(), false);

        check("an int provider, a number", IntProviders.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString("5")).result().orElseThrow().maxInclusive(), 5);
        check("an int provider, uniform", IntProviders.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString("{\"type\":\"minecraft:uniform\",\"min_inclusive\":2,\"max_inclusive\":7}")).result().orElseThrow().minInclusive(), 2);
        check("a positive int provider refuses 0", IntProviders.POSITIVE_CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString("0")).result().isPresent(), false);
        check("a float provider, a number", FloatProviders.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString("1.5")).result().orElseThrow().max(), 1.5F);
        check("a float provider's range", FloatProviders.codec(0.0F, 1.0F).parse(JsonOps.INSTANCE, JsonParser.parseString("2.0")).result().isPresent(), false);

        WeightedList<String> list = WeightedList.<String>builder().add("a", 3).add("b").build();
        check("a weighted list's entries", list.unwrap().size(), 2);
        JsonElement written = WeightedList.codec(com.mojang.serialization.Codec.STRING).encodeStart(JsonOps.INSTANCE, list).result().orElseThrow();
        check("a weighted list round trips", WeightedList.codec(com.mojang.serialization.Codec.STRING).parse(JsonOps.INSTANCE, written).result().orElseThrow().unwrap(), list.unwrap());
        check("an empty weighted list is refused", WeightedList.nonEmptyCodec(com.mojang.serialization.Codec.STRING).parse(JsonOps.INSTANCE, JsonParser.parseString("[]")).result().isPresent(), false);
        check("a non-empty list refuses none", ExtraCodecs.nonEmptyList(com.mojang.serialization.Codec.STRING.listOf()).parse(JsonOps.INSTANCE, JsonParser.parseString("[]")).result().isPresent(), false);
        check("a non-empty list takes one", ExtraCodecs.nonEmptyList(com.mojang.serialization.Codec.STRING.listOf()).parse(JsonOps.INSTANCE, JsonParser.parseString("[\"x\"]")).result().orElseThrow(), List.of("x"));
        // WorldWeaver's block classifier reads these of every block (D-343): none may be null.
        check("a block's instrument", Blocks.STONE.defaultBlockState().instrument() != null, true);
        check("a block occludes", Blocks.STONE.defaultBlockState().canOcclude(), true);
        check("noOcclusion", new net.minecraft.world.level.block.Block(net.minecraft.world.level.block.state.BlockBehaviour.Properties.of().noOcclusion()
                .setId(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.BLOCK, net.minecraft.resources.Identifier.parse("kiln:glass_like"))))
                .defaultBlockState().canOcclude(), false);
        System.out.flush();
        System.exit(failed == 0 ? 0 : 1);
    }

    /** {@code json} read and written back is {@code expected}. */
    static void round(String name, String json, String expected) {
        var parsed = BlockPredicate.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(json));
        if (parsed.result().isEmpty()) {
            check(name, parsed.error().map(e -> e.message()).orElse("?"), "read");
            return;
        }
        check(name, BlockPredicate.CODEC.encodeStart(JsonOps.INSTANCE, parsed.result().get()).result().orElseThrow()
                .equals(JsonParser.parseString(expected)), true);
    }

    static void check(String name, Object got, Object expected) {
        if (java.util.Objects.equals(got, expected)) {
            System.out.println("ok " + name);
        } else {
            failed++;
            System.out.println("FAILED " + name + ": got " + got + ", expected " + expected);
        }
    }
}
