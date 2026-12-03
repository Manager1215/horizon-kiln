package kiln;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

/**
 * Kiln's sound registry (D-343): what the mods register, as any registry, and the game's own sounds by their ids
 * ({@code minecraft:entity.villager.work_cartographer}), which Horizon plays and Kiln's {@link SoundEvents} names.
 * Those are found but not listed: walking the registry gives the mods' sounds only, as before. WorldWeaver checks
 * a villager profession's work sound so.
 */
public final class GameSoundRegistry extends MappedRegistry<SoundEvent> {
    private static Map<Identifier, Holder.Reference<SoundEvent>> game;

    public GameSoundRegistry() {
        super(Registries.SOUND_EVENT);
    }

    /** The game's sound of {@code id}, if {@link SoundEvents} names it. */
    private static synchronized Holder.Reference<SoundEvent> game(Identifier id) {
        if (game == null) {
            game = new HashMap<>();
            for (Field field : SoundEvents.class.getFields()) {
                if (!Modifier.isStatic(field.getModifiers())) {
                    continue;
                }
                try {
                    Object value = field.get(null);
                    SoundEvent sound = value instanceof SoundEvent s ? s
                            : value instanceof Holder<?> h && h.value() instanceof SoundEvent s ? s : null;
                    if (sound != null && sound.location() != null) {
                        game.putIfAbsent(sound.location(), Holder.Reference.kiln$of(
                                ResourceKey.create(Registries.SOUND_EVENT, sound.location()), sound));
                    }
                } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
                    // A constant Kiln can't read is no sound of the game here.
                }
            }
        }
        return id == null ? null : game.get(id);
    }

    @Override
    public SoundEvent getValue(Identifier id) {
        SoundEvent value = super.getValue(id);
        if (value != null) {
            return value;
        }
        Holder.Reference<SoundEvent> holder = game(id);
        return holder == null ? null : holder.value();
    }

    @Override
    public Optional<Holder.Reference<SoundEvent>> get(Identifier id) {
        Optional<Holder.Reference<SoundEvent>> holder = super.get(id);
        return holder.isPresent() ? holder : Optional.ofNullable(game(id));
    }

    @Override
    public boolean containsKey(Identifier id) {
        return super.containsKey(id) || game(id) != null;
    }

    @Override
    public boolean containsKey(ResourceKey<SoundEvent> key) {
        return key != null && containsKey(key.identifier());
    }
}
