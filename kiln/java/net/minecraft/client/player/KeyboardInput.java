// Kiln's stand-in (D-351): the player's input from the game's movement keys, as vanilla's KeyboardInput.

package net.minecraft.client.player;

import net.minecraft.client.Options;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.phys.Vec2;

public class KeyboardInput extends ClientInput {
    private final Options options;

    public KeyboardInput(Options options) {
        this.options = options;
    }

    protected KeyboardInput() {
        this(null);
    }

    private static float calculateImpulse(boolean positive, boolean negative) {
        return positive == negative ? 0.0F : positive ? 1.0F : -1.0F;
    }

    /**
     * As vanilla's: the keys held by the movement mappings, and the walk they make. Horizon moves the player by its
     * own keys; Kiln sends this one only while a screen is open, where a mod pressed the mappings (D-351).
     */
    @Override
    public void tick() {
        Options o = options != null ? options : net.minecraft.client.Minecraft.getInstance().options;
        if (o == null) {
            return;
        }
        keyPresses = new Input(o.keyUp.isDown(), o.keyDown.isDown(), o.keyLeft.isDown(), o.keyRight.isDown(),
                o.keyJump.isDown(), o.keyShift.isDown(), o.keySprint.isDown());
        float forward = calculateImpulse(keyPresses.forward(), keyPresses.backward());
        float left = calculateImpulse(keyPresses.left(), keyPresses.right());
        moveVector = new Vec2(left, forward).normalized();
    }
}
