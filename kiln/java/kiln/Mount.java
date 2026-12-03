package kiln;

/**
 * The window's player's mount as the game said with the tick (D-304): a living vehicle's health and maximum, whether
 * it jumps (a saddled horse, a camel), and how far its jump is charged. Horizon rides it; this is what the mods' HUD
 * code reads of it ({@code Hud.getPlayerVehicleWithHealth}, {@code LocalPlayer.jumpableVehicle}).
 */
public final class Mount extends net.minecraft.world.entity.LivingEntity
        implements net.minecraft.world.entity.PlayerRideableJumping {
    private final boolean jumps;
    private final float jumpScale;

    private Mount(float maxHealth, float health, boolean jumps, float jumpScale) {
        getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(maxHealth);
        this.health = Math.max(0.0F, Math.min(health, maxHealth));
        this.jumps = jumps;
        this.jumpScale = jumpScale;
    }

    /** The {@code mount} field of the tick: {@code <max health> <health> <jumps 0|1> <jump scale>}; null for none. */
    public static Mount of(String field) {
        if (field == null || field.isBlank()) {
            return null;
        }
        String[] w = field.trim().split(" ");
        if (w.length < 4) {
            return null;
        }
        try {
            return new Mount(Float.parseFloat(w[0]), Float.parseFloat(w[1]), w[2].equals("1"),
                    Float.parseFloat(w[3]));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** Whether it jumps when the player holds the jump key (the game's {@code PlayerRideableJumping} vehicles). */
    public boolean jumps() {
        return jumps;
    }

    /** How far the jump is charged, 0 to 1 ({@code LocalPlayer.getJumpRidingScale}). */
    public float jumpScale() {
        return jumpScale;
    }

    @Override
    public void onPlayerJump(int power) {}

    @Override
    public boolean canJump() {
        return jumps;
    }

    @Override
    public void handleStartJump(int power) {}

    @Override
    public void handleStopJump() {}
}
