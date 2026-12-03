package net.minecraft.client.particle;

/**
 * Kiln's stand-in for {@code DustColorTransitionParticle}, by name, for a mod that lists it (AsyncParticles, D-320).
 * Its parent in the game is {@code DustParticleBase}, which Kiln hasn't: here it is the one-quad particle that is
 * under it. Kiln makes none: Horizon draws the game's particles.
 */
public class DustColorTransitionParticle extends SingleQuadParticle {
    protected DustColorTransitionParticle() {
        super();
    }

    @Override
    public SingleQuadParticle.Layer getLayer() {
        return SingleQuadParticle.Layer.OPAQUE;
    }
}
