package kiln;

/**
 * A renderer for any entity that draws nothing (D-321; Horizon draws the mobs): its render state is filled as the
 * game's renderer fills its first fields, where the entity is, its box, its age and its turn, so a mod that reads a
 * state or draws one as a HUD icon (TSLat's Entity Status) goes on.
 */
public final class NoEntityRenderer extends net.minecraft.client.renderer.entity.EntityRenderer<net.minecraft.world.entity.Entity,
        net.minecraft.client.renderer.entity.state.EntityRenderState> {
    /** The state's kind: a living one for a living entity, set by {@link #createRenderState(net.minecraft.world.entity.Entity, float)}. */
    private boolean living;

    NoEntityRenderer() {
    }

    @Override
    public net.minecraft.client.renderer.entity.state.EntityRenderState createRenderState() {
        net.minecraft.client.renderer.entity.state.EntityRenderState state = living
                ? new net.minecraft.client.renderer.entity.state.LivingEntityRenderState()
                : new net.minecraft.client.renderer.entity.state.EntityRenderState();
        state.leashStates = new java.util.ArrayList<>();
        state.shadowPieces = new java.util.ArrayList<>();
        return state;
    }

    @Override
    public net.minecraft.client.renderer.entity.state.EntityRenderState createRenderState(net.minecraft.world.entity.Entity entity,
            float partialTick) {
        living = entity instanceof net.minecraft.world.entity.LivingEntity;
        net.minecraft.client.renderer.entity.state.EntityRenderState state = createRenderState();
        extractRenderState(entity, state, partialTick);
        return state;
    }

    @Override
    public void extractRenderState(net.minecraft.world.entity.Entity entity,
            net.minecraft.client.renderer.entity.state.EntityRenderState state, float partialTick) {
        state.entityType = entity.getType();
        state.x = entity.getX();
        state.y = entity.getY();
        state.z = entity.getZ();
        state.ageInTicks = entity.tickCount + partialTick;
        state.boundingBoxWidth = entity.getBbWidth();
        state.boundingBoxHeight = entity.getBbHeight();
        state.eyeHeight = entity.getEyeHeight();
        if (entity instanceof net.minecraft.world.entity.LivingEntity mob
                && state instanceof net.minecraft.client.renderer.entity.state.LivingEntityRenderState s) {
            s.bodyRot = mob.yBodyRot;
            s.yRot = mob.getYHeadRot() - mob.yBodyRot;
            s.xRot = mob.getXRot();
            s.scale = mob.getScale();
            s.ageScale = 1.0F;
            s.pose = net.minecraft.world.entity.Pose.STANDING;
        }
    }
}
