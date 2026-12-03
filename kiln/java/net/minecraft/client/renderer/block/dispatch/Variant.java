package net.minecraft.client.renderer.block.dispatch;

/**
 * Kiln's stand-in for {@code Variant}: a block state's model and its rotation (Horizon bakes and draws the game's).
 * By hand for its model state's codec (D-281): Lootr's custom model reads it at start.
 */
public record Variant(net.minecraft.resources.Identifier modelLocation, net.minecraft.client.renderer.block.dispatch.Variant.SimpleModelState modelState) implements net.minecraft.client.renderer.block.dispatch.BlockStateModelPart.Unbaked {
    public static final com.mojang.serialization.MapCodec<net.minecraft.client.renderer.block.dispatch.Variant> MAP_CODEC = kiln.Constants.mapCodec("net.minecraft.client.renderer.block.dispatch.Variant.MAP_CODEC");
    public Variant(net.minecraft.resources.Identifier p0) { this(p0, (net.minecraft.client.renderer.block.dispatch.Variant.SimpleModelState) null); }
    public net.minecraft.client.renderer.block.dispatch.Variant withXRot(com.mojang.math.Quadrant p0) { kiln.Missing.called("net.minecraft.client.renderer.block.dispatch.Variant.withXRot"); return this; }
    public net.minecraft.client.renderer.block.dispatch.Variant withYRot(com.mojang.math.Quadrant p0) { kiln.Missing.called("net.minecraft.client.renderer.block.dispatch.Variant.withYRot"); return this; }
    public net.minecraft.client.renderer.block.dispatch.Variant withUvLock(boolean p0) { kiln.Missing.called("net.minecraft.client.renderer.block.dispatch.Variant.withUvLock"); return this; }
    public net.minecraft.client.renderer.block.dispatch.Variant with(net.minecraft.client.renderer.block.dispatch.VariantMutator p0) { kiln.Missing.called("net.minecraft.client.renderer.block.dispatch.Variant.with"); return this; }
    public net.minecraft.client.renderer.block.dispatch.BlockStateModelPart bake(net.minecraft.client.resources.model.ModelBaker p0) { kiln.Missing.called("net.minecraft.client.renderer.block.dispatch.Variant.bake"); return null; }
    public void resolveDependencies(net.minecraft.client.resources.model.ResolvableModel.Resolver p0) { kiln.Missing.called("net.minecraft.client.renderer.block.dispatch.Variant.resolveDependencies"); }
    public static record SimpleModelState(com.mojang.math.Quadrant x, com.mojang.math.Quadrant y, com.mojang.math.Quadrant z, boolean uvLock) {
        public static final com.mojang.serialization.MapCodec<SimpleModelState> MAP_CODEC =
                kiln.Constants.mapCodec("net.minecraft.client.renderer.block.dispatch.Variant.SimpleModelState.MAP_CODEC");
        public static final net.minecraft.client.renderer.block.dispatch.Variant.SimpleModelState DEFAULT = new net.minecraft.client.renderer.block.dispatch.Variant.SimpleModelState(com.mojang.math.Quadrant.R0, com.mojang.math.Quadrant.R0, com.mojang.math.Quadrant.R0, false);
        public net.minecraft.client.renderer.block.dispatch.ModelState asModelState() { kiln.Missing.called("net.minecraft.client.renderer.block.dispatch.Variant.SimpleModelState.asModelState"); return null; }
        public net.minecraft.client.renderer.block.dispatch.Variant.SimpleModelState withY(com.mojang.math.Quadrant p0) { kiln.Missing.called("net.minecraft.client.renderer.block.dispatch.Variant.SimpleModelState.withY"); return this; }
    }
}
