package net.minecraft.client.renderer.item;

/**
 * Kiln's stand-in for {@code ItemStackRenderState}: what an item model resolved to, layer by layer. Horizon draws the
 * items and Kiln's {@code ItemModelResolver} resolves no model, so a state has the layers a mod adds itself and is empty
 * otherwise, as vanilla's is before it is updated: a mod that draws an item through it (Iceberg's offscreen item
 * renderer, D-337) sees an empty one and draws nothing, as vanilla does for an empty stack. The rest is names only.
 */
public class ItemStackRenderState {
    net.minecraft.world.item.ItemDisplayContext displayContext;
    /** The layers added since it was cleared. */
    private int kiln$layers;

    public ItemStackRenderState() {  }

    /** A new layer of it, as vanilla's: it is no longer empty. */
    public net.minecraft.client.renderer.item.ItemStackRenderState.LayerRenderState newLayer() {
        kiln$layers++;
        return new LayerRenderState();
    }

    /** Emptied, as vanilla's. */
    public void clear() {
        kiln$layers = 0;
    }

    /** Whether no layer was added since it was cleared, as vanilla's. */
    public boolean isEmpty() {
        return kiln$layers == 0;
    }
    public net.minecraft.world.phys.AABB getModelBoundingBox() { kiln.Missing.called("net.minecraft.client.renderer.item.ItemStackRenderState.getModelBoundingBox"); return null; }
    public void ensureCapacity(int p0) { kiln.Missing.called("net.minecraft.client.renderer.item.ItemStackRenderState.ensureCapacity"); }
    public void setAnimated() { kiln.Missing.called("net.minecraft.client.renderer.item.ItemStackRenderState.setAnimated"); }
    public boolean isAnimated() { kiln.Missing.called("net.minecraft.client.renderer.item.ItemStackRenderState.isAnimated"); return false; }
    public void appendModelIdentityElement(java.lang.Object p0) { kiln.Missing.called("net.minecraft.client.renderer.item.ItemStackRenderState.appendModelIdentityElement"); }
    public boolean usesBlockLight() { kiln.Missing.called("net.minecraft.client.renderer.item.ItemStackRenderState.usesBlockLight"); return false; }
    public net.minecraft.client.resources.model.sprite.Material.Baked pickParticleMaterial(net.minecraft.util.RandomSource p0) { kiln.Missing.called("net.minecraft.client.renderer.item.ItemStackRenderState.pickParticleMaterial"); return new net.minecraft.client.resources.model.sprite.Material.Baked((net.minecraft.client.renderer.texture.TextureAtlasSprite) null, (boolean) false); }
    public void submit(com.mojang.blaze3d.vertex.PoseStack p0, net.minecraft.client.renderer.SubmitNodeCollector p1, int p2, int p3, int p4) { kiln.Missing.called("net.minecraft.client.renderer.item.ItemStackRenderState.submit"); }
    /** A layer of it, with the interfaces the Fabric API injects into the game's (D-346). */
    public class LayerRenderState implements net.fabricmc.fabric.api.client.renderer.v1.render.FabricLayerRenderState,
            net.fabricmc.fabric.api.client.rendering.v1.FabricRenderState {
        public LayerRenderState() {  }
        public void setQuads(net.minecraft.client.resources.model.geometry.ItemQuads p0) { kiln.Missing.called("net.minecraft.client.renderer.item.ItemStackRenderState.LayerRenderState.setQuads"); }
        public void setUsesBlockLight(boolean p0) { kiln.Missing.called("net.minecraft.client.renderer.item.ItemStackRenderState.LayerRenderState.setUsesBlockLight"); }
        public void setExtents(java.util.function.Supplier<org.joml.Vector3fc[]> p0) { kiln.Missing.called("net.minecraft.client.renderer.item.ItemStackRenderState.LayerRenderState.setExtents"); }
        public void setParticleMaterial(net.minecraft.client.resources.model.sprite.Material.Baked p0) { kiln.Missing.called("net.minecraft.client.renderer.item.ItemStackRenderState.LayerRenderState.setParticleMaterial"); }
        public void setItemTransform(net.minecraft.client.resources.model.cuboid.ItemTransform p0) { kiln.Missing.called("net.minecraft.client.renderer.item.ItemStackRenderState.LayerRenderState.setItemTransform"); }
        public void setLocalTransform(org.joml.Matrix4fc p0) { kiln.Missing.called("net.minecraft.client.renderer.item.ItemStackRenderState.LayerRenderState.setLocalTransform"); }
        public <T> void setupSpecialModel(net.minecraft.client.renderer.special.SpecialModelRenderer<T> p0, T p1) { kiln.Missing.called("net.minecraft.client.renderer.item.ItemStackRenderState.LayerRenderState.setupSpecialModel"); }
        public void setFoilType(net.minecraft.client.renderer.item.ItemStackRenderState.FoilType p0) { kiln.Missing.called("net.minecraft.client.renderer.item.ItemStackRenderState.LayerRenderState.setFoilType"); }
        public it.unimi.dsi.fastutil.ints.IntList tintLayers() { kiln.Missing.called("net.minecraft.client.renderer.item.ItemStackRenderState.LayerRenderState.tintLayers"); return null; }
    }
    public static enum FoilType {
        NONE, STANDARD, SPECIAL;
    }
}
