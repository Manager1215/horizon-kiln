// Kiln's stand-in (D-282): the player's input as the game starts it, nothing pressed and no movement (Naturalist's
// LocalPlayer mixin reads keyPresses each tick). Horizon moves the player; Kiln doesn't fill it from the keys yet.

package net.minecraft.client.player;

public class ClientInput {
    public net.minecraft.world.entity.player.Input keyPresses = net.minecraft.world.entity.player.Input.EMPTY;
    public net.minecraft.world.phys.Vec2 moveVector = net.minecraft.world.phys.Vec2.ZERO;
    public ClientInput() {  }
    public void tick() { }
    public net.minecraft.world.phys.Vec2 getMoveVector() { return moveVector; }
    public boolean hasForwardImpulse() { return moveVector.y > 1.0E-5F; }
}
