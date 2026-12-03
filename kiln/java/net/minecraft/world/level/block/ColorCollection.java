package net.minecraft.world.level.block;

import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.function.Function;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.state.BlockBehaviour;
import org.apache.commons.lang3.function.TriFunction;

/** Kiln's stand-in for {@code ColorCollection}: one thing for each of the sixteen dye colours, in their order. */
public record ColorCollection<T>(T white, T orange, T magenta, T lightBlue, T yellow, T lime, T pink, T gray,
        T lightGray, T cyan, T purple, T blue, T brown, T green, T red, T black) {
    public T pick(DyeColor color) {
        return switch (color) {
            case WHITE -> white;
            case ORANGE -> orange;
            case MAGENTA -> magenta;
            case LIGHT_BLUE -> lightBlue;
            case YELLOW -> yellow;
            case LIME -> lime;
            case PINK -> pink;
            case GRAY -> gray;
            case LIGHT_GRAY -> lightGray;
            case CYAN -> cyan;
            case PURPLE -> purple;
            case BLUE -> blue;
            case BROWN -> brown;
            case GREEN -> green;
            case RED -> red;
            case BLACK -> black;
        };
    }

    /** Kiln's own: the collection made from each colour's name ({@code light_blue}). */
    public static <T> ColorCollection<T> kiln$of(Function<String, T> make) {
        return new ColorCollection<>(make.apply("white"), make.apply("orange"), make.apply("magenta"),
                make.apply("light_blue"), make.apply("yellow"), make.apply("lime"), make.apply("pink"),
                make.apply("gray"), make.apply("light_gray"), make.apply("cyan"), make.apply("purple"),
                make.apply("blue"), make.apply("brown"), make.apply("green"), make.apply("red"), make.apply("black"));
    }
    /** The sixteen colours, in their order. */
    public static final ColorCollection<DyeColor> VALUES = new ColorCollection<>(DyeColor.WHITE, DyeColor.ORANGE,
            DyeColor.MAGENTA, DyeColor.LIGHT_BLUE, DyeColor.YELLOW, DyeColor.LIME, DyeColor.PINK, DyeColor.GRAY,
            DyeColor.LIGHT_GRAY, DyeColor.CYAN, DyeColor.PURPLE, DyeColor.BLUE, DyeColor.BROWN, DyeColor.GREEN,
            DyeColor.RED, DyeColor.BLACK);
    /** Their names ({@code light_blue}). */
    public static final ColorCollection<String> NAMES = kiln$of(name -> name);

    /** The same value for each colour. */
    public static <T> ColorCollection<T> create(T value) {
        return new ColorCollection<>(value, value, value, value, value, value, value, value, value, value, value,
                value, value, value, value, value);
    }

    /** Each name with its colour in front ({@code light_blue_wool} from {@code wool}). */
    public static ColorCollection<String> prefixWithColor(ColorCollection<String> names) {
        return zipMap(NAMES, names, (color, name) -> color + "_" + name);
    }

    public List<T> asList() {
        return java.util.Collections.unmodifiableList(java.util.Arrays.asList(white, orange, magenta, lightBlue, yellow,
                lime, pink, gray, lightGray, cyan, purple, blue, brown, green, red, black));
    }

    public void forEach(Consumer<T> action) {
        asList().forEach(action);
    }

    public <U> ColorCollection<U> map(Function<T, U> f) {
        return new ColorCollection<>(f.apply(white), f.apply(orange), f.apply(magenta), f.apply(lightBlue),
                f.apply(yellow), f.apply(lime), f.apply(pink), f.apply(gray), f.apply(lightGray), f.apply(cyan),
                f.apply(purple), f.apply(blue), f.apply(brown), f.apply(green), f.apply(red), f.apply(black));
    }

    public static <T, U> void zipApply(ColorCollection<T> a, ColorCollection<U> b, BiConsumer<T, U> f) {
        List<T> x = a.asList();
        List<U> y = b.asList();
        for (int i = 0; i < 16; i++) {
            f.accept(x.get(i), y.get(i));
        }
    }

    public static <T, U, R> ColorCollection<R> zipMap(ColorCollection<T> a, ColorCollection<U> b,
            BiFunction<T, U, R> f) {
        List<T> x = a.asList();
        List<U> y = b.asList();
        return new ColorCollection<>(f.apply(x.get(0), y.get(0)), f.apply(x.get(1), y.get(1)),
                f.apply(x.get(2), y.get(2)), f.apply(x.get(3), y.get(3)), f.apply(x.get(4), y.get(4)),
                f.apply(x.get(5), y.get(5)), f.apply(x.get(6), y.get(6)), f.apply(x.get(7), y.get(7)),
                f.apply(x.get(8), y.get(8)), f.apply(x.get(9), y.get(9)), f.apply(x.get(10), y.get(10)),
                f.apply(x.get(11), y.get(11)), f.apply(x.get(12), y.get(12)), f.apply(x.get(13), y.get(13)),
                f.apply(x.get(14), y.get(14)), f.apply(x.get(15), y.get(15)));
    }

    /**
     * A block for each colour: {@code registrar} (id, the block's constructor from its properties, the properties)
     * makes and registers it, as the game's own blocks are.
     */
    public static <B extends Block, Id> ColorCollection<Block> registerBlocks(ColorCollection<Id> ids,
            TriFunction<Id, Function<BlockBehaviour.Properties, Block>, BlockBehaviour.Properties, Block> registrar,
            BiFunction<DyeColor, BlockBehaviour.Properties, B> constructor,
            Function<DyeColor, BlockBehaviour.Properties> properties) {
        List<Id> names = ids.asList();
        List<DyeColor> colors = VALUES.asList();
        List<Block> out = new java.util.ArrayList<>();
        for (int i = 0; i < 16; i++) {
            DyeColor color = colors.get(i);
            out.add(registrar.apply(names.get(i), props -> constructor.apply(color, props), properties.apply(color)));
        }
        return fromList(out);
    }

    /** An item for each colour's block. */
    public static <Id> ColorCollection<Item> registerBlockItems(ColorCollection<Id> ids, ColorCollection<Block> blocks,
            TriFunction<Id, Block, DyeColor, Item> factory) {
        List<Id> names = ids.asList();
        List<Block> bs = blocks.asList();
        List<DyeColor> colors = VALUES.asList();
        List<Item> out = new java.util.ArrayList<>();
        for (int i = 0; i < 16; i++) {
            out.add(factory.apply(names.get(i), bs.get(i), colors.get(i)));
        }
        return fromList(out);
    }

    /** An item for each colour. */
    public static <Id> ColorCollection<Item> registerItems(ColorCollection<Id> ids,
            BiFunction<Id, DyeColor, Item> factory) {
        List<Id> names = ids.asList();
        List<DyeColor> colors = VALUES.asList();
        List<Item> out = new java.util.ArrayList<>();
        for (int i = 0; i < 16; i++) {
            out.add(factory.apply(names.get(i), colors.get(i)));
        }
        return fromList(out);
    }

    private static <T> ColorCollection<T> fromList(List<T> l) {
        return new ColorCollection<>(l.get(0), l.get(1), l.get(2), l.get(3), l.get(4), l.get(5), l.get(6), l.get(7),
                l.get(8), l.get(9), l.get(10), l.get(11), l.get(12), l.get(13), l.get(14), l.get(15));
    }
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
}
