// Moved here from the generated stand-ins (D-324): resetData is called by the client's disconnect, where mods hook it.

package net.minecraft.client.renderer;

/**
 * Kiln's stand-in for {@code GameRenderer}: Horizon renders the game, so this draws nothing; it is here for the main
 * camera mods ask it for (D-321: TSLat's Entity Status picks from the camera's position), the frame's state and its
 * {@code extract} before the HUD (D-357), and {@code
 * Minecraft.gameRenderer} is one ({@link kiln.GameView}), as in the game.
 */
public class GameRenderer implements java.lang.AutoCloseable, net.minecraft.world.waypoints.TrackedWaypoint.Projector, net.minecraft.server.packs.resources.ResourceManagerReloadListener {
    /** The camera it holds: the player's eyes ({@link net.minecraft.client.Camera#position}). */
    private final net.minecraft.client.Camera mainCamera = new net.minecraft.client.Camera();

    public net.minecraft.client.Camera mainCamera() {
        return mainCamera;
    }

    private final com.mojang.blaze3d.platform.Lighting lighting = new com.mojang.blaze3d.platform.Lighting();

    /**
     * The frame's state, as the game's {@code extract} fills it (D-357): the camera's place, turn and matrices, the
     * options it draws with, whether there is a player. Horizon draws the frame; mods read these to place their own
     * drawings over it (Ping Wheel's pings, from the projection and the view's turn).
     */
    private final net.minecraft.client.renderer.state.GameRenderState gameRenderState = kiln$newState();

    private static net.minecraft.client.renderer.state.GameRenderState kiln$newState() {
        var state = new net.minecraft.client.renderer.state.GameRenderState();
        state.levelRenderState = new net.minecraft.client.renderer.state.level.LevelRenderState();
        state.levelRenderState.cameraRenderState = new net.minecraft.client.renderer.state.level.CameraRenderState();
        state.levelRenderState.playerRenderState = new net.minecraft.client.renderer.state.level.PlayerRenderState();
        state.optionsRenderState = new net.minecraft.client.renderer.state.OptionsRenderState();
        state.levelRenderState.cameraRenderState.projectionMatrix = new org.joml.Matrix4f();
        state.levelRenderState.cameraRenderState.viewRotationMatrix = new org.joml.Matrix4f();
        state.levelRenderState.cameraRenderState.orientation = new org.joml.Quaternionf();
        state.levelRenderState.cameraRenderState.pos = net.minecraft.world.phys.Vec3.ZERO;
        state.levelRenderState.cameraRenderState.blockPos = net.minecraft.core.BlockPos.ZERO;
        return state;
    }

    public net.minecraft.client.renderer.state.GameRenderState gameRenderState() {
        return gameRenderState;
    }

    /** The view's shake when hurt: Horizon shakes its own view, so this adds nothing to the pose. */
    private void bobHurt(net.minecraft.client.renderer.state.level.CameraRenderState camera,
            com.mojang.blaze3d.vertex.PoseStack pose) {}

    /** The view's bob as the player walks: Horizon bobs its own view, so this adds nothing to the pose. */
    private void bobView(net.minecraft.client.renderer.state.level.CameraRenderState camera,
            com.mojang.blaze3d.vertex.PoseStack pose) {}

    /**
     * The game's frame, before it is drawn (D-357): the state the frame is drawn from ({@link #gameRenderState}), the
     * camera's as the window's game has it (the player's eyes, their look, the option's field of view, the
     * window's shape), then the HUD ({@code Gui.extractRenderState}), where the mods' mixins hook (Ping Wheel's world
     * projection, at that call). Kiln calls it each frame in a world with the HUD's canvas set.
     */
    public void extract(net.minecraft.client.DeltaTracker deltaTracker, boolean renderLevel) {
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
        net.minecraft.client.Camera camera = mainCamera();
        var level = gameRenderState.levelRenderState;
        var view = level.cameraRenderState;
        view.initialized = camera.isInitialized();
        view.pos = camera.position();
        view.blockPos = camera.blockPosition();
        view.xRot = camera.xRot();
        view.yRot = camera.yRot();
        view.orientation = camera.rotation();
        int distance = mc.options.renderDistance().get();
        view.depthFar = Math.max(distance * 16 * 4.0F, 32.0F);
        // The option's field of view (calculateFov runs once a tick for the zoom mods, D-105; Horizon's own effects,
        // sprinting or a fluid, are not known here).
        float fov = mc.options.fov().get();
        view.hudFov = 70.0F;
        com.mojang.blaze3d.platform.Window window = mc.getWindow();
        float aspect = window.getHeight() > 0 ? (float) window.getWidth() / window.getHeight() : 16.0F / 9.0F;
        view.projectionMatrix = new org.joml.Matrix4f().perspective(fov * ((float) Math.PI / 180.0F), aspect, 0.05F,
                view.depthFar);
        view.viewRotationMatrix = new org.joml.Matrix4f().rotation(new org.joml.Quaternionf(view.orientation).conjugate());
        level.playerRenderState.hasPlayer = mc.player != null;
        level.gameTime = mc.level != null ? mc.level.getGameTime() : 0L;
        level.worldPartialTicks = deltaTracker.getGameTimeDeltaPartialTick(false);
        var options = gameRenderState.optionsRenderState;
        options.bobView = mc.options.bobView().get();
        options.screenEffectScale = mc.options.screenEffectScale().get().floatValue();
        options.fov = mc.options.fov().get();
        options.renderDistance = distance;
        options.cameraType = mc.options.getCameraType();
        gameRenderState.shouldRenderLevel = renderLevel;
        mc.gui.extractRenderState(deltaTracker, renderLevel, true);
    }

    /** The lighting a mod sets up before it draws a model on the HUD: one that sets nothing up (Horizon lights). */
    public com.mojang.blaze3d.platform.Lighting lighting() {
        return lighting;
    }

    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    public net.minecraft.client.renderer.RenderBuffers renderBuffers;
    public com.mojang.blaze3d.pipeline.RenderTarget mainRenderTarget;
    private float bossOverlayWorldDarkening;
    private boolean renderBlockOutline;
    private net.minecraft.client.renderer.Lightmap lightmap;
    private com.mojang.blaze3d.resource.CrossFrameResourcePool resourcePool;
    public net.minecraft.client.renderer.fog.FogRenderer fogRenderer;
    public net.minecraft.client.gui.render.GuiRenderer guiRenderer;
    private net.minecraft.client.renderer.GlobalSettingsUniform globalSettingsUniform;
    public GameRenderer(net.minecraft.client.Minecraft p0, net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer p1, net.minecraft.client.resources.model.ModelManager p2, net.minecraft.client.renderer.item.ItemModelResolver p3) {  }
    /** Called as the client leaves a world (a mod's mixin hooks the call); Horizon draws, so there is nothing to reset. */
    public void resetData() {}
    public void close() { kiln.Missing.called("net.minecraft.client.renderer.GameRenderer.close"); }
    public net.minecraft.client.renderer.feature.FeatureRenderDispatcher featureRenderDispatcher() { kiln.Missing.called("net.minecraft.client.renderer.GameRenderer.featureRenderDispatcher"); return null; }
    public void clearSpectatedEntityPostEffect() { kiln.Missing.called("net.minecraft.client.renderer.GameRenderer.clearSpectatedEntityPostEffect"); }
    public void checkEntityPostEffect(net.minecraft.world.entity.Entity p0) { kiln.Missing.called("net.minecraft.client.renderer.GameRenderer.checkEntityPostEffect"); }
    public void setSpectatedEntityPostEffect(net.minecraft.resources.Identifier p0) { kiln.Missing.called("net.minecraft.client.renderer.GameRenderer.setSpectatedEntityPostEffect"); }
    public void processBlurEffect() { kiln.Missing.called("net.minecraft.client.renderer.GameRenderer.processBlurEffect"); }
    public net.minecraft.resources.Identifier spectatedEntityPostEffect() { kiln.Missing.called("net.minecraft.client.renderer.GameRenderer.spectatedEntityPostEffect"); return null; }
    public void onResourceManagerReload(net.minecraft.server.packs.resources.ResourceManager p0) { kiln.Missing.called("net.minecraft.client.renderer.GameRenderer.onResourceManagerReload"); }
    public static float nightVisionScale(net.minecraft.world.entity.LivingEntity p0, float p1) { kiln.Missing.called("net.minecraft.client.renderer.GameRenderer.nightVisionScale"); return 0.0F; }
    public void update(net.minecraft.client.DeltaTracker p0) { kiln.Missing.called("net.minecraft.client.renderer.GameRenderer.update"); }
    private boolean shouldRenderBlockOutline() { kiln.Missing.called("net.minecraft.client.renderer.GameRenderer.shouldRenderBlockOutline"); return false; }
    public void renderLevel() { kiln.Missing.called("net.minecraft.client.renderer.GameRenderer.renderLevel"); }
    public com.mojang.renderpearl.api.textures.GpuTextureView lightmap() { kiln.Missing.called("net.minecraft.client.renderer.GameRenderer.lightmap"); return null; }
    public net.minecraft.client.renderer.texture.OverlayTexture overlayTexture() { kiln.Missing.called("net.minecraft.client.renderer.GameRenderer.overlayTexture"); return null; }
    /**
     * The game's main render target: Horizon draws the frame, so this one holds no picture, only the window's size in
     * pixels, as the game's has it (EnhancedVisuals sizes its overlay by it, D-325).
     */
    public com.mojang.blaze3d.pipeline.RenderTarget mainRenderTarget() {
        if (mainRenderTarget == null) {
            mainRenderTarget = new com.mojang.blaze3d.pipeline.TextureTarget("kiln main", 0, 0, null, null);
        }
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
        if (mc != null && mc.getWindow() != null) {
            mainRenderTarget.width = mc.getWindow().getWidth();
            mainRenderTarget.height = mc.getWindow().getHeight();
        }
        return mainRenderTarget;
    }
    public net.minecraft.world.phys.Vec3 projectPointToScreen(net.minecraft.world.phys.Vec3 p0) { kiln.Missing.called("net.minecraft.client.renderer.GameRenderer.projectPointToScreen"); return null; }
    public double projectHorizonToScreen() { kiln.Missing.called("net.minecraft.client.renderer.GameRenderer.projectHorizonToScreen"); return 0.0; }
    public boolean useImprovedTransparency() { kiln.Missing.called("net.minecraft.client.renderer.GameRenderer.useImprovedTransparency"); return false; }
    protected GameRenderer() {  }
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    public net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer firstPersonHandsAndItemsRenderer;
    public void tick() { kiln.Missing.called("net.minecraft.client.renderer.GameRenderer.tick"); }
    public java.util.List<net.minecraft.resources.Identifier> getAppliedPostEffects() { kiln.Missing.called("net.minecraft.client.renderer.GameRenderer.getAppliedPostEffects"); return new java.util.ArrayList<>(); }
    public void render() { kiln.Missing.called("net.minecraft.client.renderer.GameRenderer.render"); }
    public float bossOverlayWorldDarkening(float p0) { kiln.Missing.called("net.minecraft.client.renderer.GameRenderer.bossOverlayWorldDarkening"); return 0.0F; }
    public com.mojang.renderpearl.api.textures.GpuTextureView levelLightmap() { kiln.Missing.called("net.minecraft.client.renderer.GameRenderer.levelLightmap"); return null; }
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    public net.minecraft.client.renderer.RenderBuffers renderBuffers() { kiln.Missing.called("net.minecraft.client.renderer.GameRenderer.renderBuffers"); return null; }
    // End of what tools/kiln-stubs.py generated.
}
