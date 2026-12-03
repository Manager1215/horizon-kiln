package com.mojang.blaze3d.systems;

/**
 * Kiln's stand-in for {@code RenderSystem}: Horizon draws the game, so nothing here draws; each call but the device's
 * logs its first call (kiln.Missing) and does nothing. The device ({@link #getDevice}) is one that draws nothing
 * either, but says what it is (D-320): Horizon's, neither OpenGL nor Vulkan, so a mod that picks its own drawing by the
 * game's backend (AsyncParticles) takes the path for a backend it doesn't know instead of failing on a null.
 */
public class RenderSystem {
    public static final int PROJECTION_MATRIX_UBO_SIZE = 0;
    private static final com.mojang.renderpearl.api.device.DeviceInfo DEVICE_INFO =
            new com.mojang.renderpearl.api.device.DeviceInfo("Horizon", "Horizon", "Horizon (Kiln)", true, "Horizon",
                    1.0f, new com.mojang.renderpearl.api.device.DeviceLimits(16, 256, 16384, 1L << 30, 0, 8, 0),
                    new com.mojang.renderpearl.api.device.DeviceFeatures(false, false, false, false, false, false,
                            false, false),
                    java.util.Set.of(),
                    new com.mojang.renderpearl.api.device.HintsAndWorkarounds(false, false, false, false),
                    com.mojang.renderpearl.api.device.DeviceType.OTHER);
    private static final com.mojang.renderpearl.api.commands.CommandEncoder ENCODER =
            kiln.Constants.nothing(com.mojang.renderpearl.api.commands.CommandEncoder.class);
    private static final com.mojang.renderpearl.api.device.GpuDevice DEVICE = device();

    /** The backend the game says it draws with, as it logs it at start (D-324: Puzzles Lib's load complete hooks after it). */
    public static String getBackendDescription() {
        return "Horizon (Kiln)";
    }

    /** A device whose info is {@link #DEVICE_INFO} and whose every other call does nothing, as Kiln's nothing does. */
    private static com.mojang.renderpearl.api.device.GpuDevice device() {
        com.mojang.renderpearl.api.device.GpuDevice nothing =
                kiln.Constants.nothing(com.mojang.renderpearl.api.device.GpuDevice.class);
        return (com.mojang.renderpearl.api.device.GpuDevice) java.lang.reflect.Proxy.newProxyInstance(
                com.mojang.renderpearl.api.device.GpuDevice.class.getClassLoader(),
                new Class<?>[] {com.mojang.renderpearl.api.device.GpuDevice.class}, (proxy, method, args) -> {
                    if (method.getName().equals("getDeviceInfo") && method.getParameterCount() == 0) {
                        return DEVICE_INFO;
                    }
                    if (method.getDeclaringClass() == Object.class) {
                        return switch (method.getName()) {
                            case "hashCode" -> System.identityHashCode(proxy);
                            case "equals" -> proxy == args[0];
                            default -> "Kiln's GpuDevice (Horizon)";
                        };
                    }
                    if (method.getReturnType() == com.mojang.renderpearl.api.commands.CommandEncoder.class) {
                        // An encoder whose commands do nothing (D-328: CreativeCore clears the depth texture before
                        // drawing its screens through the canvas, which Kiln draws).
                        return ENCODER;
                    }
                    Object value = method.invoke(nothing, args);
                    return value == nothing ? proxy : value;
                });
    }

    public static com.mojang.renderpearl.api.device.GpuBackend BACKEND = null;
    private static com.mojang.blaze3d.pipeline.PipelineCache currentPipelineCache = null;
    public RenderSystem() {  }
    public static com.mojang.blaze3d.systems.SamplerCache getSamplerCache() { kiln.Missing.called("com.mojang.blaze3d.systems.RenderSystem.getSamplerCache"); return new com.mojang.blaze3d.systems.SamplerCache(); }
    public static com.mojang.renderpearl.api.pipeline.CompiledRenderPipeline getCompiledPipelineNullable(com.mojang.renderpearl.api.pipeline.RenderPipeline p0) { kiln.Missing.called("com.mojang.blaze3d.systems.RenderSystem.getCompiledPipelineNullable"); return kiln.Constants.nothing(com.mojang.renderpearl.api.pipeline.CompiledRenderPipeline.class); }
    public static com.mojang.renderpearl.api.pipeline.CompiledRenderPipeline getCompiledPipeline(com.mojang.renderpearl.api.pipeline.RenderPipeline p0) { kiln.Missing.called("com.mojang.blaze3d.systems.RenderSystem.getCompiledPipeline"); return kiln.Constants.nothing(com.mojang.renderpearl.api.pipeline.CompiledRenderPipeline.class); }
    public static void initRenderThread() { kiln.Missing.called("com.mojang.blaze3d.systems.RenderSystem.initRenderThread"); }
    public static boolean isOnRenderThread() { kiln.Missing.called("com.mojang.blaze3d.systems.RenderSystem.isOnRenderThread"); return false; }
    public static void assertOnRenderThread() { kiln.Missing.called("com.mojang.blaze3d.systems.RenderSystem.assertOnRenderThread"); }
    public static void setShaderFog(com.mojang.renderpearl.api.buffers.GpuBufferSlice p0) { kiln.Missing.called("com.mojang.blaze3d.systems.RenderSystem.setShaderFog"); }
    public static com.mojang.renderpearl.api.buffers.GpuBufferSlice getShaderFog() { kiln.Missing.called("com.mojang.blaze3d.systems.RenderSystem.getShaderFog"); return new com.mojang.renderpearl.api.buffers.GpuBufferSlice((com.mojang.renderpearl.api.buffers.GpuBuffer) null, (long) 0L, (long) 0L); }
    public static void setShaderLights(com.mojang.renderpearl.api.buffers.GpuBufferSlice p0) { kiln.Missing.called("com.mojang.blaze3d.systems.RenderSystem.setShaderLights"); }
    public static com.mojang.renderpearl.api.buffers.GpuBufferSlice getShaderLights() { kiln.Missing.called("com.mojang.blaze3d.systems.RenderSystem.getShaderLights"); return new com.mojang.renderpearl.api.buffers.GpuBufferSlice((com.mojang.renderpearl.api.buffers.GpuBuffer) null, (long) 0L, (long) 0L); }
    public static void enableScissorForRenderTypeDraws(int p0, int p1, int p2, int p3) { kiln.Missing.called("com.mojang.blaze3d.systems.RenderSystem.enableScissorForRenderTypeDraws"); }
    public static void disableScissorForRenderTypeDraws() { kiln.Missing.called("com.mojang.blaze3d.systems.RenderSystem.disableScissorForRenderTypeDraws"); }
    public static com.mojang.blaze3d.systems.ScissorState getScissorStateForRenderTypeDraws() { kiln.Missing.called("com.mojang.blaze3d.systems.RenderSystem.getScissorStateForRenderTypeDraws"); return new com.mojang.blaze3d.systems.ScissorState(); }
    public static void setProjectionMatrix(com.mojang.renderpearl.api.buffers.GpuBufferSlice p0, com.mojang.blaze3d.ProjectionType p1) { kiln.Missing.called("com.mojang.blaze3d.systems.RenderSystem.setProjectionMatrix"); }
    public static void backupProjectionMatrix() { kiln.Missing.called("com.mojang.blaze3d.systems.RenderSystem.backupProjectionMatrix"); }
    public static void restoreProjectionMatrix() { kiln.Missing.called("com.mojang.blaze3d.systems.RenderSystem.restoreProjectionMatrix"); }
    public static com.mojang.renderpearl.api.buffers.GpuBufferSlice getProjectionMatrixBuffer() { kiln.Missing.called("com.mojang.blaze3d.systems.RenderSystem.getProjectionMatrixBuffer"); return new com.mojang.renderpearl.api.buffers.GpuBufferSlice((com.mojang.renderpearl.api.buffers.GpuBuffer) null, (long) 0L, (long) 0L); }
    public static com.mojang.blaze3d.systems.RenderSystem.AutoStorageIndexBuffer getSequentialBuffer(com.mojang.renderpearl.api.pipeline.PrimitiveTopology p0) { kiln.Missing.called("com.mojang.blaze3d.systems.RenderSystem.getSequentialBuffer"); return new com.mojang.blaze3d.systems.RenderSystem.AutoStorageIndexBuffer(); }
    public static com.mojang.renderpearl.api.buffers.GpuBuffer getGlobalSettingsUniform() { kiln.Missing.called("com.mojang.blaze3d.systems.RenderSystem.getGlobalSettingsUniform"); return kiln.Constants.nothing(com.mojang.renderpearl.api.buffers.GpuBuffer.class); }
    public static com.mojang.blaze3d.ProjectionType getProjectionType() { kiln.Missing.called("com.mojang.blaze3d.systems.RenderSystem.getProjectionType"); return null; }
    /**
     * Kiln's own: the model-view stack a mod's drawing moves (MaLiLib's widgets push, translate and pop it). Horizon
     * draws the game; nothing reads it but the mods (D-327).
     */
    private static final org.joml.Matrix4fStack MODEL_VIEW = new org.joml.Matrix4fStack(16);

    public static org.joml.Matrix4fStack getModelViewStack() {
        return MODEL_VIEW;
    }

    public static org.joml.Matrix4f getModelViewMatrixCopy() {
        return new org.joml.Matrix4f(MODEL_VIEW);
    }

    public static com.mojang.renderpearl.api.device.GpuDevice getDevice() { return DEVICE; }
    public static com.mojang.renderpearl.api.device.GpuDevice tryGetDevice() { return DEVICE; }
    public static net.minecraft.client.renderer.DynamicGpuData getDynamicUniforms() { kiln.Missing.called("com.mojang.blaze3d.systems.RenderSystem.getDynamicUniforms"); return new net.minecraft.client.renderer.DynamicGpuData(); }
    public static void bindDefaultUniforms(com.mojang.renderpearl.api.commands.RenderPass p0) { kiln.Missing.called("com.mojang.blaze3d.systems.RenderSystem.bindDefaultUniforms"); }
    public static class AutoStorageIndexBuffer implements java.lang.AutoCloseable {
        public void close() { kiln.Missing.called("com.mojang.blaze3d.systems.RenderSystem.AutoStorageIndexBuffer.close"); }
        public com.mojang.renderpearl.api.buffers.GpuBuffer getBuffer(int p0) { kiln.Missing.called("com.mojang.blaze3d.systems.RenderSystem.AutoStorageIndexBuffer.getBuffer"); return null; }
        public com.mojang.renderpearl.api.pipeline.IndexType type() { kiln.Missing.called("com.mojang.blaze3d.systems.RenderSystem.AutoStorageIndexBuffer.type"); return null; }
        protected AutoStorageIndexBuffer() {  }
    }
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    public static void pollEvents(com.mojang.blaze3d.platform.SDLEventHandler p0) { kiln.Missing.called("com.mojang.blaze3d.systems.RenderSystem.pollEvents"); }
    public static void setGlobalSettingsUniform(com.mojang.renderpearl.api.buffers.GpuBuffer p0) { kiln.Missing.called("com.mojang.blaze3d.systems.RenderSystem.setGlobalSettingsUniform"); }
    public static void executePendingTasks() { kiln.Missing.called("com.mojang.blaze3d.systems.RenderSystem.executePendingTasks"); }
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
}
