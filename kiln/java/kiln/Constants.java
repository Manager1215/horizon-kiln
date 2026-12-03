package kiln;

import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.MapLike;
import com.mojang.serialization.RecordBuilder;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.List;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.event.Event;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.WeatheringCopperCollection;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;

/**
 * The game's registered constants a generated stand-in names (kiln/java-gen): each made by its id, as the game's
 * static initializer names it, and registered, so a mod that reads one gets a value of the right kind rather than
 * null. A component type made here has no codec yet: its values live on the stack only.
 */
public final class Constants {
    private Constants() {}

    @SuppressWarnings("unchecked")
    public static <T> DataComponentType<T> component(String id) {
        Identifier key = Identifier.withDefaultNamespace(id);
        DataComponentType<?> known = BuiltInRegistries.DATA_COMPONENT_TYPE.getValue(key);
        if (known != null) {
            return (DataComponentType<T>) known;
        }
        return Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, key, DataComponentType.<T>builder().build());
    }

    /**
     * A component type of the game's whose value class Kiln hasn't (typed {@code Object}): its value is what the stack
     * saved, as JSON, so that it is there and compares equal to the same value (D-172: a recipe viewer tells a goat
     * horn's instruments, a painting's variants, an ominous bottle's levels apart by these values).
     */
    @SuppressWarnings("unchecked")
    public static <T> DataComponentType<T> erased(String id) {
        Identifier key = Identifier.withDefaultNamespace(id);
        DataComponentType<?> known = BuiltInRegistries.DATA_COMPONENT_TYPE.getValue(key);
        if (known != null) {
            return (DataComponentType<T>) known;
        }
        Codec<T> saved = (Codec<T>) (Codec<?>) Codec.PASSTHROUGH.xmap(
                dynamic -> dynamic.convert(com.mojang.serialization.JsonOps.INSTANCE).getValue(),
                json -> new com.mojang.serialization.Dynamic<>(com.mojang.serialization.JsonOps.INSTANCE,
                        (com.google.gson.JsonElement) json));
        return Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, key,
                DataComponentType.<T>builder().persistent(saved).build());
    }

    public static SoundEvent sound(String id) {
        return SoundEvent.createVariableRangeEvent(Identifier.withDefaultNamespace(id));
    }

    public static Item item(String id) {
        return Item.kiln$byId("minecraft:" + id);
    }

    /** The game's copper blocks called {@code name} ({@code Blocks.CUT_COPPER}): each weather state, unwaxed, waxed. */
    public static WeatheringCopperCollection<Block> copperBlocks(String name) {
        return WeatheringCopperCollection.kiln$ids(name).map(Constants::block);
    }

    /** {@link #copperBlocks}'s items ({@code Items.CUT_COPPER}). */
    public static WeatheringCopperCollection<Item> copperItems(String name) {
        return WeatheringCopperCollection.kiln$ids(name).map(Constants::item);
    }

    public static Block block(String id) {
        return Block.kiln$byId("minecraft:" + id);
    }

    /**
     * A field of a codec built from an {@code Instance} (D-272): what a generated static method gives for each of the
     * fields the game's one returns ({@code TrunkPlacer.trunkPlacerParts}, {@code FoliagePlacer.foliagePlacerParts}), so a
     * mod's codec can be built on it in a static field. The codec fails when it reads or writes a value.
     */
    public static <P, A> com.mojang.serialization.codecs.RecordCodecBuilder<P, A> field() {
        return Constants.<A>mapCodec("a codec's field Kiln has only the name of").forGetter(p -> null);
    }

    /**
     * What {@code toString} says when a generated stand-in has no text of the game's (D-272): a record as Java writes one
     * ({@code Name[a=1, b=2]}), any other object as {@code Name@hash}.
     */
    public static String stringOf(Object object) {
        Class<?> type = object.getClass();
        if (type.isRecord()) {
            StringBuilder text = new StringBuilder(type.getSimpleName()).append('[');
            boolean first = true;
            for (java.lang.reflect.RecordComponent component : type.getRecordComponents()) {
                try {
                    java.lang.reflect.Method accessor = component.getAccessor();
                    accessor.setAccessible(true);
                    text.append(first ? "" : ", ").append(component.getName()).append('=').append(accessor.invoke(object));
                } catch (ReflectiveOperationException | RuntimeException e) {
                    text.append(first ? "" : ", ").append(component.getName()).append("=?");
                }
                first = false;
            }
            return text.append(']').toString();
        }
        return type.getName() + "@" + Integer.toHexString(System.identityHashCode(object));
    }

    /** Properties of an item with an id, for the constructor of a generated stand-in that has none to give (D-272). */
    public static Item.Properties itemProperties() {
        return new Item.Properties().setId(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.ITEM,
                Identifier.fromNamespaceAndPath("kiln", "stand_in")));
    }

    private static final java.util.Map<String, BlockEntityType<?>> BLOCK_ENTITY_TYPES = new java.util.concurrent.ConcurrentHashMap<>();

    /**
     * One of the game's block entity types ({@code BlockEntityTypes.SIGN}) by its id (D-272): a type mods add their blocks
     * to ({@code addValidBlock}) at start, and test blocks against. Kiln has no code for the game's own block entities,
     * so it makes none.
     */
    @SuppressWarnings("unchecked")
    public static <T extends BlockEntity> BlockEntityType<T> blockEntityType(String id) {
        return (BlockEntityType<T>) BLOCK_ENTITY_TYPES.computeIfAbsent(id, k -> new BlockEntityType<T>((pos, state) -> {
            throw new UnsupportedOperationException("Kiln has no code for the game's block entity minecraft:" + k);
        }, java.util.Set.of()));
    }

    /**
     * A Fabric event a generated stand-in names: its listeners are kept, and its invoker calls them in order as
     * Fabric's callbacks do (the first result that isn't PASS for those that answer with an {@code InteractionResult},
     * else the last result). Kiln fires only the events it knows; this one at least takes its listeners.
     */
    @SuppressWarnings("unchecked")
    public static <T> Event<T> event(Class<T> type) {
        return Event.kiln$of(listeners -> (T) Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[] {type},
                (proxy, method, args) -> {
                    if (method.getDeclaringClass() == Object.class) {
                        return method.invoke(listeners, args);
                    }
                    Object result = defaultOf(method);
                    for (T listener : List.copyOf(listeners)) {
                        Object r;
                        try {
                            r = method.invoke(listener, args);
                        } catch (java.lang.reflect.InvocationTargetException e) {
                            // The listener's own exception, as Fabric's invoker lets it through (not a proxy's
                            // UndeclaredThrowableException, which hides it).
                            throw e.getCause();
                        }
                        if (r instanceof InteractionResult ir) {
                            if (!(ir instanceof InteractionResult.Pass)) {
                                return ir;
                            }
                        } else if (r != null) {
                            // Fabric's allow* and before* events (ALLOW_DEATH, ALLOW_DAMAGE, BEFORE): one false is false.
                            if (Boolean.FALSE.equals(r) && (method.getName().startsWith("allow")
                                    || method.getName().startsWith("before"))) {
                                return r;
                            }
                            result = r;
                        }
                    }
                    return result;
                }));
    }

    private static Object defaultOf(Method method) {
        Class<?> r = method.getReturnType();
        if (r == InteractionResult.class) {
            return InteractionResult.PASS;
        }
        if (r == boolean.class) {
            return true;
        }
        // Each zero boxed as its own type: one conditional expression would promote them all to a double, and an int
        // method's proxy would then throw ClassCastException (Tech Reborn's VerticalAnchor.resolveY, D-231).
        if (r == float.class) {
            return 0.0F;
        }
        if (r == double.class) {
            return 0.0;
        }
        if (r == long.class) {
            return 0L;
        }
        if (r == int.class) {
            return 0;
        }
        if (r == short.class) {
            return (short) 0;
        }
        if (r == byte.class) {
            return (byte) 0;
        }
        if (r == char.class) {
            return (char) 0;
        }
        return null;
    }

    /**
     * An instance of {@code type}, an interface a generated stand-in hands out from a static factory
     * ({@code FlammableBlockRegistry.getDefaultInstance()}): each call does nothing, says so once in the log, and gives
     * back the instance itself where the type allows (a registry's chained calls), else a default.
     */
    @SuppressWarnings("unchecked")
    public static <T> T nothing(Class<T> type) {
        return (T) Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[] {type}, (proxy, method, args) -> {
            if (method.getDeclaringClass() == Object.class) {
                return switch (method.getName()) {
                    case "hashCode" -> System.identityHashCode(proxy);
                    case "equals" -> proxy == args[0];
                    default -> "Kiln's nothing " + type.getName();
                };
            }
            if (method.isDefault()) {
                return java.lang.reflect.InvocationHandler.invokeDefault(proxy, method, args);
            }
            Missing.called(type.getName() + "." + method.getName());
            Class<?> r = method.getReturnType();
            if (r.isAssignableFrom(type)) {
                return proxy;
            }
            Object value = defaultOf(method);
            return value instanceof InteractionResult ? null : r == boolean.class ? false : value;
        });
    }

    /**
     * A codec a generated stand-in names ({@code BlockStateProvider.CODEC}): a mod builds its own from it in a static
     * field, which works; reading or writing a value with it fails, and says so once in the log.
     */
    public static <A> Codec<A> codec(String name) {
        return new Codec<>() {
            @Override
            public <T> DataResult<Pair<A, T>> decode(DynamicOps<T> ops, T input) {
                return missing(name);
            }

            @Override
            public <T> DataResult<T> encode(A input, DynamicOps<T> ops, T prefix) {
                return missing(name);
            }

            @Override
            public String toString() {
                return name;
            }
        };
    }

    /** {@link #codec}'s kind for a map's fields. */
    public static <A> MapCodec<A> mapCodec(String name) {
        return new MapCodec<>() {
            @Override
            public <T> Stream<T> keys(DynamicOps<T> ops) {
                return Stream.empty();
            }

            @Override
            public <T> DataResult<A> decode(DynamicOps<T> ops, MapLike<T> input) {
                return missing(name);
            }

            @Override
            public <T> RecordBuilder<T> encode(A input, DynamicOps<T> ops, RecordBuilder<T> prefix) {
                return prefix.withErrorsFrom(missing(name));
            }

            @Override
            public String toString() {
                return name;
            }
        };
    }

    /** {@link #codec}'s kind for the network: made and combined, it fails only on a buffer. */
    public static <B, V> StreamCodec<B, V> streamCodec(String name) {
        return StreamCodec.of((buffer, value) -> {
            missing(name);
            throw new UnsupportedOperationException("Kiln has only the name of " + name + " so far");
        }, buffer -> {
            missing(name);
            throw new UnsupportedOperationException("Kiln has only the name of " + name + " so far");
        });
    }

    private static <R> DataResult<R> missing(String name) {
        Missing.called(name);
        return DataResult.error(() -> "Kiln has only the name of " + name + " so far");
    }
}
