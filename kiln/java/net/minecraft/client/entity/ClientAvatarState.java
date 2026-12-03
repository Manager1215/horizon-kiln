package net.minecraft.client.entity;

/**
 * Kiln's stand-in for {@code ClientAvatarState}: a player's state as the client draws it. Horizon draws players and
 * bobs the view itself; this is here for the game's calls the mods' mixins look for (Zoomify's view bobbing in
 * {@code Camera.extractRenderState}, D-304).
 */
public class ClientAvatarState {
    public ClientAvatarState() {}

    public double getInterpolatedCloakX(float partialTicks) {
        return 0.0;
    }

    public double getInterpolatedCloakZ(float partialTicks) {
        return 0.0;
    }

    public float getBackwardsInterpolatedWalkDistance(float partialTicks) {
        return 0.0F;
    }

    public float getInterpolatedWalkDistance(float partialTicks) {
        return 0.0F;
    }

    /** How far the view bobs now, {@code partialTicks} past the last tick: none here (Horizon's own). */
    public float getInterpolatedBob(float partialTicks) {
        return 0.0F;
    }
}
