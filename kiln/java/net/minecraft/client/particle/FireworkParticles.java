package net.minecraft.client.particle;

/**
 * Kiln's stand-in for {@code FireworkParticles}: the firework's particle classes by name, for a mod that lists them
 * (AsyncParticles' particles it may draw itself, D-320). Kiln makes none of them: Horizon draws the game's particles.
 */
public class FireworkParticles {
    public FireworkParticles() {}

    /** The firework's starter, which the game ticks to set off the explosions: a name here, Kiln ticks none (D-318). */
    public static class Starter extends NoRenderParticle {
        public Starter(net.minecraft.client.multiplayer.ClientLevel p0, double p1, double p2, double p3, double p4,
                double p5, double p6, ParticleEngine p7,
                java.util.List<net.minecraft.world.item.component.FireworkExplosion> p8, boolean p9) {
            super(p0, p1, p2, p3, p4, p5, p6);
        }

        @Override
        public void tick() {
            kiln.Missing.called("net.minecraft.client.particle.FireworkParticles.Starter.tick");
        }
    }

    public static class SparkParticle extends SimpleAnimatedParticle {
        protected SparkParticle() {
            super();
        }
    }

    public static class OverlayParticle extends SingleQuadParticle {
        protected OverlayParticle() {
            super();
        }

        @Override
        public SingleQuadParticle.Layer getLayer() {
            return SingleQuadParticle.Layer.TRANSLUCENT;
        }
    }
}
