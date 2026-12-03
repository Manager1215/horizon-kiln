package net.minecraft.client.renderer.rendertype;

/**
 * A render type, as the game's names one: its name and setup kept (D-367). Horizon draws with its own renderer, so
 * nothing is drawn with it; a mod that builds its own buffers by type asks what the game's would say. Xaero's World
 * Map's fixed buffer order (XaeroBufferProvider.addToFixedOrder) refuses a type that can't consolidate consecutive
 * geometry: the game's types can unless they sort on upload, and Kiln's sort none.
 */
public class RenderType {
    public net.minecraft.client.renderer.rendertype.RenderSetup state;
    public java.util.Optional<net.minecraft.client.renderer.rendertype.RenderType> outline;
    public java.lang.String name;
    public RenderType(java.lang.String name, net.minecraft.client.renderer.rendertype.RenderSetup state) {
        this.name = name;
        this.state = state;
        this.outline = java.util.Optional.empty();
    }
    public static net.minecraft.client.renderer.rendertype.RenderType create(java.lang.String name, net.minecraft.client.renderer.rendertype.RenderSetup state) {
        return new RenderType(name, state);
    }
    public java.lang.String toString() { return "RenderType[" + name + "]"; }
    public boolean hasBlending() { kiln.Missing.called("net.minecraft.client.renderer.rendertype.RenderType.hasBlending"); return false; }
    public net.minecraft.client.renderer.rendertype.PreparedRenderType prepare() { kiln.Missing.called("net.minecraft.client.renderer.rendertype.RenderType.prepare"); return new net.minecraft.client.renderer.rendertype.PreparedRenderType((java.lang.String) null, (com.mojang.renderpearl.api.pipeline.RenderPipeline) null, (net.minecraft.client.renderer.oit.OitPipelineSet) null, (com.mojang.renderpearl.api.buffers.GpuBufferSlice) null, (com.mojang.blaze3d.systems.ScissorState) null, (java.util.List) null); }
    public com.mojang.renderpearl.api.vertex.VertexFormat format() { kiln.Missing.called("net.minecraft.client.renderer.rendertype.RenderType.format"); return null; }
    public com.mojang.renderpearl.api.pipeline.PrimitiveTopology primitiveTopology() { kiln.Missing.called("net.minecraft.client.renderer.rendertype.RenderType.primitiveTopology"); return null; }
    public java.util.Optional<net.minecraft.client.renderer.rendertype.RenderType> outline() { return outline == null ? java.util.Optional.empty() : outline; }
    public boolean isOutline() { return false; }
    public com.mojang.renderpearl.api.pipeline.RenderPipeline pipeline() { kiln.Missing.called("net.minecraft.client.renderer.rendertype.RenderType.pipeline"); return null; }
    public boolean affectsCrumbling() { kiln.Missing.called("net.minecraft.client.renderer.rendertype.RenderType.affectsCrumbling"); return false; }
    public boolean canConsolidateConsecutiveGeometry() { return !sortOnUpload(); }
    public boolean sortOnUpload() { return false; }
    public boolean forceSolidModelPhase() { kiln.Missing.called("net.minecraft.client.renderer.rendertype.RenderType.forceSolidModelPhase"); return false; }
    protected RenderType() { this.name = "kiln"; this.outline = java.util.Optional.empty(); }
}
