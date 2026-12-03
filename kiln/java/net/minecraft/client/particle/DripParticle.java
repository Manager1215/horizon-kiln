package net.minecraft.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

/**
 * Kiln's stand-in for {@code DripParticle}: a drip of water, lava, honey or a tear, hanging under a block, falling and
 * landing, with the game's stages ({@code preMoveUpdate}, {@code postMoveUpdate}). Horizon ticks and draws the game's
 * drips in Rust; Kiln makes a {@link FallAndLandParticle} only where one of Horizon's landed (horizon-gaps
 * {@code drips}, D-304), so that the mods' mixins in its {@code postMoveUpdate} run there (Drip Sounds).
 */
public class DripParticle extends SingleQuadParticle {
    private final Fluid type;
    protected boolean isGlowing;

    DripParticle(ClientLevel level, double x, double y, double z, Fluid type, TextureAtlasSprite sprite) {
        super(level, x, y, z, sprite);
        setSize(0.01F, 0.01F);
        this.gravity = 0.06F;
        this.type = type;
    }

    /** Kiln's own: a drip in no level (a generated subclass's). */
    protected DripParticle() {
        super();
        this.type = Fluids.EMPTY;
    }

    public Fluid getType() {
        return type;
    }

    @Override
    public SingleQuadParticle.Layer getLayer() {
        return SingleQuadParticle.Layer.OPAQUE;
    }

    /** Before it moves: at the end of its lifetime, gone. */
    protected void preMoveUpdate() {
        if (lifetime-- <= 0) {
            remove();
        }
    }

    /** After it moved: nothing for a plain drip. */
    protected void postMoveUpdate() {}

    /** Its tick: the particle's (Horizon ticks the game's drips); here so a mod's mixin finds it on the drip. */
    @Override
    public void tick() {
        super.tick();
    }

    /** Its light: full bright when it glows, as the game's, else the particle's. */
    @Override
    public int getLightCoords(float partialTick) {
        return isGlowing ? 240 : super.getLightCoords(partialTick);
    }

    /** A drip that landed: it lies a while. */
    public static class DripLandParticle extends DripParticle {
        public DripLandParticle(ClientLevel level, double x, double y, double z, Fluid type,
                TextureAtlasSprite sprite) {
            super(level, x, y, z, type, sprite);
            this.lifetime = (int) (16.0 / (Math.random() * 0.8 + 0.2));
        }

        protected DripLandParticle() {
            super();
        }
    }

    /** A falling drip: gone when it lands. */
    static class FallingParticle extends DripParticle {
        FallingParticle(ClientLevel level, double x, double y, double z, Fluid type, TextureAtlasSprite sprite) {
            this(level, x, y, z, type, (int) (64.0 / (Math.random() * 0.8 + 0.2)), sprite);
        }

        FallingParticle(ClientLevel level, double x, double y, double z, Fluid type, int lifetime,
                TextureAtlasSprite sprite) {
            super(level, x, y, z, type, sprite);
            this.lifetime = lifetime;
        }

        protected FallingParticle() {
            super();
        }

        @Override
        protected void postMoveUpdate() {
            if (onGround) {
                remove();
            }
        }
    }

    /** A falling drip that adds its landing particle where it lands (a splash, a lava or honey landing). */
    public static class FallAndLandParticle extends FallingParticle {
        protected final ParticleOptions landParticle;

        public FallAndLandParticle(ClientLevel level, double x, double y, double z, Fluid type,
                ParticleOptions landParticle, TextureAtlasSprite sprite) {
            super(level, x, y, z, type, sprite);
            this.landParticle = landParticle;
        }

        protected FallAndLandParticle() {
            super();
            this.landParticle = null;
        }

        @Override
        protected void postMoveUpdate() {
            if (onGround) {
                remove();
                // One Kiln makes where Horizon's drip landed has none: Horizon added the landing particle itself.
                if (landParticle != null) {
                    level.addParticle(landParticle, x, y, z, 0.0, 0.0, 0.0);
                }
            }
        }

        /**
         * Kiln's own (D-304): one of Horizon's falling drips of {@code type} landed at (x, y, z), so the game's
         * {@code postMoveUpdate} runs for it there, landed, with the mods' mixins in it.
         */
        public static void kiln$landed(ClientLevel level, double x, double y, double z, Fluid type) {
            FallAndLandParticle drip = new FallAndLandParticle(level, x, y, z, type, null, null);
            drip.onGround = true;
            drip.postMoveUpdate();
        }
    }

    /** A drip hanging under a block: after its lifetime, the falling one. */
    public static class DripHangParticle extends DripParticle {
        private final ParticleOptions fallingParticle;

        public DripHangParticle(ClientLevel level, double x, double y, double z, Fluid type,
                ParticleOptions fallingParticle, TextureAtlasSprite sprite) {
            super(level, x, y, z, type, sprite);
            this.fallingParticle = fallingParticle;
            this.gravity *= 0.02F;
            this.lifetime = 40;
        }

        protected DripHangParticle() {
            super();
            this.fallingParticle = null;
        }

        @Override
        protected void preMoveUpdate() {
            if (lifetime-- <= 0) {
                remove();
                level.addParticle(fallingParticle, x, y, z, xd, yd, zd);
            }
        }

        @Override
        protected void postMoveUpdate() {
            xd *= 0.02;
            yd *= 0.02;
            zd *= 0.02;
        }
    }

    /** A hanging drip of lava, cooling from white to its colour. */
    public static class CoolingDripHangParticle extends DripHangParticle {
        public CoolingDripHangParticle(ClientLevel level, double x, double y, double z, Fluid type,
                ParticleOptions fallingParticle, TextureAtlasSprite sprite) {
            super(level, x, y, z, type, fallingParticle, sprite);
        }

        protected CoolingDripHangParticle() {
            super();
        }

        @Override
        protected void preMoveUpdate() {
            rCol = 1.0F;
            gCol = 16.0F / (40 - lifetime + 16);
            bCol = 4.0F / (40 - lifetime + 8);
            super.preMoveUpdate();
        }
    }
}
