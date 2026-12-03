package kiln;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.DripParticle;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

/**
 * Horizon's falling drips that landed, for the mods' mixins into the game's {@code
 * DripParticle.FallAndLandParticle.postMoveUpdate} (Drip Sounds: a sound where water and lava drips land), D-304.
 * Horizon ticks the game's drips in Rust; horizon-gaps {@code drips} notes where they land, and Kiln sends them
 * ({@code drip <fluid> <x y z>}, only those Horizon played no sound for) while a mod's mixin is in that method ({@link
 * #wanted}, which {@link Back} says as {@code drips}). Each runs, with the next tick, as a landed {@code
 * FallAndLandParticle}'s {@code postMoveUpdate} in the client's level.
 */
public final class Drips {
    private Drips() {}

    /** The landings that came since the last tick: fluid (0 none, 1 water, 2 lava) and "x y z". */
    private static final List<String[]> LANDED = new ArrayList<>();
    /** Whether a mod's mixin went into FallAndLandParticle; asked once. */
    private static Boolean wanted;
    /** Whether the first landing was said in Kiln's log. */
    private static boolean said;

    /**
     * Whether a mod's mixin is in {@code FallAndLandParticle}: Mixin merges its handlers into the class as methods of
     * their own, named with a {@code $} ({@code handler$...}), which neither the game's class nor Kiln's has.
     */
    static boolean wanted() {
        if (wanted == null) {
            boolean mixed = false;
            for (Method method : DripParticle.FallAndLandParticle.class.getDeclaredMethods()) {
                String name = method.getName();
                if (name.indexOf('$') >= 0 && !name.startsWith("kiln$") && !name.startsWith("lambda$")
                        && !name.startsWith("access$")) {
                    mixed = true;
                    break;
                }
            }
            wanted = mixed;
            if (mixed) {
                Mixins.say("Kiln: a mod's mixin is in the drips' landing; Horizon's drips are sent to it (D-304)");
            }
        }
        return wanted;
    }

    /** A drip that landed ({@code drip}, from {@link Host}), for the next tick. */
    static void landed(String fluid, String at) {
        LANDED.add(new String[] {fluid, at});
    }

    /** In the client's tick: each drip that landed, as the game's landed drip in {@code level}. */
    static void land(ClientLevel level) {
        if (LANDED.isEmpty()) {
            return;
        }
        if (level != null) {
            for (String[] drip : LANDED) {
                String[] at = drip[1].split(" ");
                if (at.length != 3) {
                    continue;
                }
                Fluid fluid = switch (drip[0]) {
                    case "1" -> Fluids.WATER;
                    case "2" -> Fluids.LAVA;
                    default -> Fluids.EMPTY;
                };
                if (!said) {
                    said = true;
                    Mixins.say("Kiln: one of Horizon's drips landed at " + drip[1] + " (fluid " + drip[0]
                            + "), for the mods' mixins in its landing (D-304, said once)");
                }
                try {
                    DripParticle.FallAndLandParticle.kiln$landed(level, Double.parseDouble(at[0]),
                            Double.parseDouble(at[1]), Double.parseDouble(at[2]), fluid);
                } catch (RuntimeException | LinkageError thrown) {
                    Mixins.threw(thrown, "a drip's landing (FallAndLandParticle.postMoveUpdate)");
                }
            }
        }
        LANDED.clear();
    }
}
