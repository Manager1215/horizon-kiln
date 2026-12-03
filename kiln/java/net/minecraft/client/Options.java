package net.minecraft.client;

import com.mojang.blaze3d.platform.InputConstants;

/**
 * Kiln's stand-in for {@code Options}: the game's options mods read, as the window's game said with the tick (field
 * of view, render distance, GUI scale, brightness), and vanilla's key mappings, on their default keys.
 */
public class Options {
    private final OptionInstance<Integer> fov = new OptionInstance<>("fov", 70, new OptionInstance.IntRange(30, 110));
    private final OptionInstance<Integer> renderDistance =
            new OptionInstance<>("render_distance", 12, new OptionInstance.IntRange(2, 32));
    /** The GUI scale (0 "auto") and the brightness: a mod's change goes back to Horizon (kiln.Back, D-192). */
    private final OptionInstance<Integer> guiScale =
            new OptionInstance<>("gui_scale", 0, v -> java.util.Optional.ofNullable(v).filter(s -> s >= 0));
    /** Public and writable, as the mods' access wideners make vanilla's (Collective's, #271). */
    public OptionInstance<Double> gamma =
            new OptionInstance<>("gamma", 0.5, OptionInstance.UnitDouble.INSTANCE);
    private final OptionInstance<Boolean> showSubtitles =
            new OptionInstance<>("show_subtitles", false, v -> java.util.Optional.ofNullable(v));
    /** The creative inventory's operator items tab: off, as the game's default (Horizon doesn't say). */
    private final OptionInstance<Boolean> operatorItemsTab = new OptionInstance<>(false);
    private final OptionInstance<Boolean> toggleSprint = new OptionInstance<>(false);
    /** The game's cinematic camera: off; Horizon's camera doesn't read it. */
    public boolean smoothCamera;
    /** Whether item tooltips show their ids and durability numbers (F3+H), as the game said with the tick. */
    public boolean advancedItemTooltips;
    public final KeyMapping keyJump = new KeyMapping("key.jump", InputConstants.Type.KEYBOARD, 44, KeyMapping.Category.MOVEMENT);
    public final KeyMapping keyShift = new KeyMapping("key.sneak", InputConstants.Type.KEYBOARD, 225, KeyMapping.Category.MOVEMENT);
    public final KeyMapping keySprint = new KeyMapping("key.sprint", InputConstants.Type.KEYBOARD, 224, KeyMapping.Category.MOVEMENT);
    public final KeyMapping keyUp = new KeyMapping("key.forward", InputConstants.Type.KEYBOARD, 26, KeyMapping.Category.MOVEMENT);
    public final KeyMapping keyLeft = new KeyMapping("key.left", InputConstants.Type.KEYBOARD, 4, KeyMapping.Category.MOVEMENT);
    public final KeyMapping keyDown = new KeyMapping("key.back", InputConstants.Type.KEYBOARD, 22, KeyMapping.Category.MOVEMENT);
    public final KeyMapping keyRight = new KeyMapping("key.right", InputConstants.Type.KEYBOARD, 7, KeyMapping.Category.MOVEMENT);
    public final KeyMapping keyAttack = new KeyMapping("key.attack", InputConstants.Type.MOUSE, InputConstants.MOUSE_BUTTON_LEFT, KeyMapping.Category.GAMEPLAY);
    public final KeyMapping keyUse = new KeyMapping("key.use", InputConstants.Type.MOUSE, InputConstants.MOUSE_BUTTON_RIGHT, KeyMapping.Category.GAMEPLAY);
    public final KeyMapping keyPickItem = new KeyMapping("key.pickItem", InputConstants.Type.MOUSE, InputConstants.MOUSE_BUTTON_MIDDLE, KeyMapping.Category.GAMEPLAY);
    public final KeyMapping keyInventory = new KeyMapping("key.inventory", InputConstants.Type.KEYBOARD, 8, KeyMapping.Category.INVENTORY);
    public final KeyMapping keySwapOffhand = new KeyMapping("key.swapOffhand", InputConstants.Type.KEYBOARD, 9, KeyMapping.Category.INVENTORY);
    public final KeyMapping keyDrop = new KeyMapping("key.drop", InputConstants.Type.KEYBOARD, 20, KeyMapping.Category.INVENTORY);
    public final KeyMapping keyChat = new KeyMapping("key.chat", InputConstants.Type.KEYBOARD, 23, KeyMapping.Category.MULTIPLAYER);
    public final KeyMapping keyPlayerList = new KeyMapping("key.playerlist", InputConstants.Type.KEYBOARD, 43, KeyMapping.Category.MULTIPLAYER);
    public final KeyMapping keyCommand = new KeyMapping("key.command", InputConstants.Type.KEYBOARD, 56, KeyMapping.Category.MULTIPLAYER);
    public final KeyMapping keySocialInteractions = new KeyMapping("key.socialInteractions", InputConstants.Type.KEYBOARD, 19, KeyMapping.Category.MULTIPLAYER);
    public final KeyMapping keyScreenshot = new KeyMapping("key.screenshot", InputConstants.Type.KEYBOARD, 59, KeyMapping.Category.MISC);
    public final KeyMapping keyTogglePerspective = new KeyMapping("key.togglePerspective", InputConstants.Type.KEYBOARD, 62, KeyMapping.Category.MISC);
    public final KeyMapping keyFullscreen = new KeyMapping("key.fullscreen", InputConstants.Type.KEYBOARD, 68, KeyMapping.Category.MISC);
    public final KeyMapping keyAdvancements = new KeyMapping("key.advancements", InputConstants.Type.KEYBOARD, 15, KeyMapping.Category.MISC);
    public final KeyMapping keySaveHotbarActivator = new KeyMapping("key.saveToolbarActivator", InputConstants.Type.KEYBOARD, 6, KeyMapping.Category.CREATIVE);
    public final KeyMapping keyLoadHotbarActivator = new KeyMapping("key.loadToolbarActivator", InputConstants.Type.KEYBOARD, 27, KeyMapping.Category.CREATIVE);
    /**
     * Vanilla's unbound keys, as its {@code Options} has them: not in {@link #keyMappings} (the game binds keys), but
     * never null: a mod keeps a map of vanilla's mappings (Kuma API's key contexts, Crafting Tweaks' and Balm's, D-306).
     */
    public final KeyMapping keySmoothCamera = new KeyMapping("key.smoothCamera", InputConstants.Type.KEYBOARD, -1, KeyMapping.Category.MISC);
    public final KeyMapping keyQuickActions = new KeyMapping("key.quickActions", InputConstants.Type.KEYBOARD, -1, KeyMapping.Category.MISC);
    public final KeyMapping keySpectatorOutlines = new KeyMapping("key.spectatorOutlines", InputConstants.Type.KEYBOARD, -1, KeyMapping.Category.SPECTATOR);
    /** The debug keys' modifier, F3 (USB usage 60) as in the game: Presence Footsteps reads it each tick. */
    public final KeyMapping keyDebugModifier = new KeyMapping("key.debug.modifier", InputConstants.Type.KEYBOARD, 60, KeyMapping.Category.DEBUG);
    /** The hotbar's keys, 1 to 9. */
    public final KeyMapping[] keyHotbarSlots = hotbar();
    /**
     * Every key mapping, vanilla's first, then the mods' as they register them (Fabric's KeyMappingHelper adds them,
     * as Kiln's does): mods' mixins and code read it.
     */
    public KeyMapping[] keyMappings = vanilla();

    private static KeyMapping[] hotbar() {
        KeyMapping[] slots = new KeyMapping[9];
        for (int i = 0; i < 9; i++) {
            slots[i] = new KeyMapping("key.hotbar." + (i + 1), InputConstants.Type.KEYBOARD, InputConstants.KEY_1 + i,
                    KeyMapping.Category.INVENTORY);
        }
        return slots;
    }

    private KeyMapping[] vanilla() {
        java.util.List<KeyMapping> all = new java.util.ArrayList<>(java.util.List.of(keyAttack, keyUse, keyUp, keyLeft,
                keyDown, keyRight, keyJump, keyShift, keySprint, keyDrop, keyInventory, keyChat, keyPlayerList,
                keyPickItem, keyCommand, keySocialInteractions, keyScreenshot, keyTogglePerspective, keyFullscreen,
                keySwapOffhand, keySaveHotbarActivator, keyLoadHotbarActivator, keyAdvancements));
        all.addAll(java.util.List.of(keyHotbarSlots));
        return all.toArray(KeyMapping[]::new);
    }

    /** Kiln's own: a mod's mapping, registered (Fabric's KeyMappingHelper.registerKeyMapping): added to them all. */
    public void kiln$add(KeyMapping mapping) {
        KeyMapping[] more = java.util.Arrays.copyOf(keyMappings, keyMappings.length + 1);
        more[keyMappings.length] = mapping;
        keyMappings = more;
    }

    /** The game's options file, as the game's names it (Horizon reads and writes its own). */
    private final java.io.File optionsFile;

    /**
     * The options read, as the game reads them when it makes them: Horizon keeps the game's own (D-093). The game's
     * one constructor, so a mod's mixin into it finds the arguments it expects (Language Reload, D-319).
     */
    public Options(Minecraft minecraft, java.io.File workingDirectory) {
        this.optionsFile = new java.io.File(workingDirectory, "options.txt");
        // The game's default until the first tick says the player's (UniLib reads it from its own thread before).
        this.languageCode = "en_us";
        // The mods' keys their client entrypoints registered before the options were made, as Fabric's adds them as
        // the load starts (D-347): mods' mixins into load see them.
        for (KeyMapping key : net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper.kiln$registered()) {
            kiln$add(key);
        }
        load();
    }

    /** The options' data brought up to the game's version: Kiln's are as they are (Language Reload injects at its end). */
    private net.minecraft.nbt.CompoundTag dataFix(net.minecraft.nbt.CompoundTag tag) {
        return tag;
    }

    /** The game's options read from its file. Horizon reads its own; the mods' mixins in this run as Kiln starts. */
    public void load() {}

    /** The game's options written to its file. Horizon writes its own; Kiln has nothing to write. */
    public void save() {}

    public OptionInstance<Integer> fov() {
        return fov;
    }

    /** The view distance the server said (vanilla's login and its chunk radius packet). */
    public void setServerRenderDistance(int distance) {
        serverRenderDistance = distance;
    }

    public OptionInstance<Integer> renderDistance() {
        return renderDistance;
    }

    public OptionInstance<Integer> guiScale() {
        return guiScale;
    }

    public OptionInstance<Double> gamma() {
        return gamma;
    }

    public OptionInstance<Boolean> showSubtitles() {
        return showSubtitles;
    }

    /** Whether sprint is a toggle: Kiln's own, off at the start; Horizon's keys don't read it. */
    public OptionInstance<Boolean> toggleSprint() {
        return toggleSprint;
    }

    public OptionInstance<Boolean> operatorItemsTab() {
        return operatorItemsTab;
    }

    /**
     * Kiln's own: the options the game said. A mod's change of the field of view, the render distance or the
     * subtitles goes back to Horizon (kiln.Back, D-105), and of the GUI scale or the brightness (D-192).
     */
    public void kiln$set(int fov, int renderDistance, int guiScale) {
        this.fov.kiln$value(fov);
        this.renderDistance.kiln$value(renderDistance);
        this.guiScale.kiln$value(guiScale);
    }

    /**
     * The volume sliders, by {@code SoundSource}'s order, as the game said with the tick (D-232): a mod's {@code set}
     * goes back to Horizon (kiln.Back's {@code volume_<source>}), as its sound options set them.
     */
    private final OptionInstance<Double>[] volumes = volumes();

    @SuppressWarnings("unchecked")
    private static OptionInstance<Double>[] volumes() {
        net.minecraft.sounds.SoundSource[] sources = net.minecraft.sounds.SoundSource.values();
        OptionInstance<Double>[] all = new OptionInstance[sources.length];
        for (net.minecraft.sounds.SoundSource source : sources) {
            all[source.ordinal()] = new OptionInstance<>("volume_" + source.getName(), 1.0,
                    OptionInstance.UnitDouble.INSTANCE);
        }
        return all;
    }

    /** The slider of {@code source}. */
    public OptionInstance<Double> getSoundSourceOptionInstance(net.minecraft.sounds.SoundSource source) {
        return volumes[source.ordinal()];
    }

    /** The slider of {@code source}, 0 to 1. */
    public float getSoundSourceVolume(net.minecraft.sounds.SoundSource source) {
        return getSoundSourceOptionInstance(source).get().floatValue();
    }

    /** What a sound of {@code source} plays at: its slider times the master's, as the game's (the master's alone). */
    public float getFinalSoundSourceVolume(net.minecraft.sounds.SoundSource source) {
        float master = getSoundSourceVolume(net.minecraft.sounds.SoundSource.MASTER);
        return source == net.minecraft.sounds.SoundSource.MASTER ? master : master * getSoundSourceVolume(source);
    }

    /** Kiln's own: the sliders as kiln.Back sends a mod's changes. */
    public java.util.List<kiln.Back.Value<?>> kiln$volumesBack() {
        java.util.List<kiln.Back.Value<?>> all = new java.util.ArrayList<>();
        for (OptionInstance<Double> volume : volumes) {
            all.add(volume.kiln$back());
        }
        return all;
    }

    /** Kiln's own: the sliders the game said, by {@code SoundSource}'s order, joined by spaces; a missing one keeps its own. */
    public void kiln$volumes(String said) {
        String[] values = said.isEmpty() ? new String[0] : said.split(" ");
        for (int i = 0; i < values.length && i < volumes.length; i++) {
            try {
                // Rounded to a float, as Horizon keeps it (as the brightness).
                volumes[i].kiln$value((double) Float.parseFloat(values[i]));
            } catch (NumberFormatException e) {
                // Not a number: the slider keeps its value.
            }
        }
    }

    /** Kiln's own: the brightness the game said. */
    public void kiln$gamma(double gamma) {
        this.gamma.kiln$value(gamma);
    }

    /** The camera, as the game said with the tick; a mod's change goes back to Horizon (kiln.Back, D-105). */
    private final kiln.Back.Value<Integer> camera = new kiln.Back.Value<>("camera", 0);

    public CameraType getCameraType() {
        Integer at = camera.get();
        return CameraType.values()[at == null || at < 0 || at > 2 ? 0 : at];
    }

    /** The camera set, as F5 or a mod sets it: Horizon's camera follows with the next tick. */
    public void setCameraType(CameraType type) {
        camera.set((type == null ? CameraType.FIRST_PERSON : type).ordinal());
    }

    /** Kiln's own: the camera as the game said it (0 first person, 1 behind, 2 in front). */
    public void kiln$camera(int type) {
        camera.game(type);
    }

    /** Kiln's own: the camera as a value Horizon owns, for kiln.Back. */
    public kiln.Back.Value<Integer> kiln$camera() {
        return camera;
    }

    /** Kiln's own: whether the game shows subtitles, as it said. */
    public void kiln$subtitles(boolean shown) {
        this.showSubtitles.kiln$value(shown);
    }

    /** Kiln's own: whether the game's tooltips are advanced (F3+H), as it said with the tick. */
    public void kiln$advancedTooltips(boolean advanced) {
        this.advancedItemTooltips = advanced;
    }
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    public int serverRenderDistance;
    public java.util.List<java.lang.String> resourcePacks = new java.util.ArrayList<>();
    public java.util.List<java.lang.String> incompatibleResourcePacks = new java.util.ArrayList<>();
    public boolean pauseOnLostFocus;
    private java.util.Set<net.minecraft.world.entity.player.PlayerModelPart> modelParts;
    public net.minecraft.client.tutorial.TutorialSteps tutorialStep;
    public boolean joinedFirstServer;
    public int glDebugVerbosity;
    public static final net.minecraft.network.chat.Component KEY_TOGGLE = null;
    public static final net.minecraft.network.chat.Component KEY_HOLD = null;
    public boolean skipMultiplayerWarning;
    public java.lang.String lastMpIp;
    public java.lang.String languageCode;
    public boolean onboardAccessibility;
    private final net.minecraft.client.OptionInstance<java.lang.Boolean> kiln$hideLightningFlash = new net.minecraft.client.OptionInstance<>(false);
    public net.minecraft.client.OptionInstance<java.lang.Boolean> hideLightningFlash() { return kiln$hideLightningFlash; }
    private final net.minecraft.client.OptionInstance<java.lang.Double> kiln$sensitivity = new net.minecraft.client.OptionInstance<>(0.5);
    public net.minecraft.client.OptionInstance<java.lang.Double> sensitivity() { return kiln$sensitivity; }
    private final net.minecraft.client.OptionInstance<java.lang.Integer> kiln$simulationDistance = new net.minecraft.client.OptionInstance<>(12);
    public net.minecraft.client.OptionInstance<java.lang.Integer> simulationDistance() { return kiln$simulationDistance; }
    private final net.minecraft.client.OptionInstance<java.lang.Double> kiln$entityDistanceScaling = new net.minecraft.client.OptionInstance<>(1.0);
    public net.minecraft.client.OptionInstance<java.lang.Double> entityDistanceScaling() { return kiln$entityDistanceScaling; }
    private final net.minecraft.client.OptionInstance<java.lang.Integer> kiln$framerateLimit = new net.minecraft.client.OptionInstance<>(120);
    public net.minecraft.client.OptionInstance<java.lang.Integer> framerateLimit() { return kiln$framerateLimit; }
    private final net.minecraft.client.OptionInstance<net.minecraft.client.PreferredGraphicsApi> kiln$preferredGraphicsBackend = new net.minecraft.client.OptionInstance<>(net.minecraft.client.PreferredGraphicsApi.DEFAULT);
    public net.minecraft.client.OptionInstance<net.minecraft.client.PreferredGraphicsApi> preferredGraphicsBackend() { return kiln$preferredGraphicsBackend; }
    private final net.minecraft.client.OptionInstance<net.minecraft.client.GraphicsPreset> kiln$graphicsPreset = new net.minecraft.client.OptionInstance<>(net.minecraft.client.GraphicsPreset.FANCY);
    public net.minecraft.client.OptionInstance<net.minecraft.client.GraphicsPreset> graphicsPreset() { return kiln$graphicsPreset; }
    private final net.minecraft.client.OptionInstance<net.minecraft.client.InactivityFpsLimit> kiln$inactivityFpsLimit = new net.minecraft.client.OptionInstance<>(net.minecraft.client.InactivityFpsLimit.AFK);
    public net.minecraft.client.OptionInstance<net.minecraft.client.InactivityFpsLimit> inactivityFpsLimit() { return kiln$inactivityFpsLimit; }
    private final net.minecraft.client.OptionInstance<net.minecraft.client.CloudStatus> kiln$cloudStatus = new net.minecraft.client.OptionInstance<>(net.minecraft.client.CloudStatus.FANCY);
    public net.minecraft.client.OptionInstance<net.minecraft.client.CloudStatus> cloudStatus() { return kiln$cloudStatus; }
    private final net.minecraft.client.OptionInstance<java.lang.Integer> kiln$cloudRange = new net.minecraft.client.OptionInstance<>(128);
    public net.minecraft.client.OptionInstance<java.lang.Integer> cloudRange() { return kiln$cloudRange; }
    private final net.minecraft.client.OptionInstance<java.lang.Integer> kiln$weatherRadius = new net.minecraft.client.OptionInstance<>(10);
    public net.minecraft.client.OptionInstance<java.lang.Integer> weatherRadius() { return kiln$weatherRadius; }
    private final net.minecraft.client.OptionInstance<java.lang.Boolean> kiln$cutoutLeaves = new net.minecraft.client.OptionInstance<>(true);
    public net.minecraft.client.OptionInstance<java.lang.Boolean> cutoutLeaves() { return kiln$cutoutLeaves; }
    private final net.minecraft.client.OptionInstance<java.lang.Boolean> kiln$vignette = new net.minecraft.client.OptionInstance<>(true);
    public net.minecraft.client.OptionInstance<java.lang.Boolean> vignette() { return kiln$vignette; }
    private final net.minecraft.client.OptionInstance<java.lang.Boolean> kiln$improvedTransparency = new net.minecraft.client.OptionInstance<>(false);
    public net.minecraft.client.OptionInstance<java.lang.Boolean> improvedTransparency() { return kiln$improvedTransparency; }
    private final net.minecraft.client.OptionInstance<java.lang.Boolean> kiln$ambientOcclusion = new net.minecraft.client.OptionInstance<>(true);
    public net.minecraft.client.OptionInstance<java.lang.Boolean> ambientOcclusion() { return kiln$ambientOcclusion; }
    private final net.minecraft.client.OptionInstance<java.lang.Double> kiln$chunkSectionFadeInTime = new net.minecraft.client.OptionInstance<>(0.75);
    public net.minecraft.client.OptionInstance<java.lang.Double> chunkSectionFadeInTime() { return kiln$chunkSectionFadeInTime; }
    private final net.minecraft.client.OptionInstance<net.minecraft.client.PrioritizeChunkUpdates> kiln$prioritizeChunkUpdates = new net.minecraft.client.OptionInstance<>(net.minecraft.client.PrioritizeChunkUpdates.NONE);
    public net.minecraft.client.OptionInstance<net.minecraft.client.PrioritizeChunkUpdates> prioritizeChunkUpdates() { return kiln$prioritizeChunkUpdates; }
    public void updateResourcePacks(net.minecraft.server.packs.repository.PackRepository p0) { kiln.Missing.called("net.minecraft.client.Options.updateResourcePacks"); }
    private final net.minecraft.client.OptionInstance<net.minecraft.world.entity.player.ChatVisiblity> kiln$chatVisibility = new net.minecraft.client.OptionInstance<>(net.minecraft.world.entity.player.ChatVisiblity.FULL);
    public net.minecraft.client.OptionInstance<net.minecraft.world.entity.player.ChatVisiblity> chatVisibility() { return kiln$chatVisibility; }
    private final net.minecraft.client.OptionInstance<java.lang.Integer> kiln$menuBackgroundBlurriness = new net.minecraft.client.OptionInstance<>(5);
    public net.minecraft.client.OptionInstance<java.lang.Integer> menuBackgroundBlurriness() { return kiln$menuBackgroundBlurriness; }
    public int getMenuBackgroundBlurriness() { kiln.Missing.called("net.minecraft.client.Options.getMenuBackgroundBlurriness"); return 0; }
    private final net.minecraft.client.OptionInstance<java.lang.Double> kiln$textBackgroundOpacity = new net.minecraft.client.OptionInstance<>(0.5);
    public net.minecraft.client.OptionInstance<java.lang.Double> textBackgroundOpacity() { return kiln$textBackgroundOpacity; }
    private final net.minecraft.client.OptionInstance<java.lang.Boolean> kiln$highContrast = new net.minecraft.client.OptionInstance<>(false);
    public net.minecraft.client.OptionInstance<java.lang.Boolean> highContrast() { return kiln$highContrast; }
    private final net.minecraft.client.OptionInstance<java.lang.Boolean> kiln$highContrastBlockOutline = new net.minecraft.client.OptionInstance<>(false);
    public net.minecraft.client.OptionInstance<java.lang.Boolean> highContrastBlockOutline() { return kiln$highContrastBlockOutline; }
    private final net.minecraft.client.OptionInstance<java.lang.Boolean> kiln$narratorHotkey = new net.minecraft.client.OptionInstance<>(true);
    public net.minecraft.client.OptionInstance<java.lang.Boolean> narratorHotkey() { return kiln$narratorHotkey; }
    private final net.minecraft.client.OptionInstance<net.minecraft.world.entity.HumanoidArm> kiln$mainHand = new net.minecraft.client.OptionInstance<>(net.minecraft.world.entity.HumanoidArm.RIGHT);
    public net.minecraft.client.OptionInstance<net.minecraft.world.entity.HumanoidArm> mainHand() { return kiln$mainHand; }
    private final net.minecraft.client.OptionInstance<java.lang.Double> kiln$chatWidth = new net.minecraft.client.OptionInstance<>(1.0);
    public net.minecraft.client.OptionInstance<java.lang.Double> chatWidth() { return kiln$chatWidth; }
    private final net.minecraft.client.OptionInstance<java.lang.Double> kiln$chatHeightUnfocused = new net.minecraft.client.OptionInstance<>(0.4375);
    public net.minecraft.client.OptionInstance<java.lang.Double> chatHeightUnfocused() { return kiln$chatHeightUnfocused; }
    private final net.minecraft.client.OptionInstance<java.lang.Double> kiln$notificationDisplayTime = new net.minecraft.client.OptionInstance<>(1.0);
    public net.minecraft.client.OptionInstance<java.lang.Double> notificationDisplayTime() { return kiln$notificationDisplayTime; }
    private final net.minecraft.client.OptionInstance<java.lang.Integer> kiln$mipmapLevels = new net.minecraft.client.OptionInstance<>(4);
    public net.minecraft.client.OptionInstance<java.lang.Integer> mipmapLevels() { return kiln$mipmapLevels; }
    private final net.minecraft.client.OptionInstance<java.lang.Integer> kiln$maxAnisotropyBit = new net.minecraft.client.OptionInstance<>(1);
    public net.minecraft.client.OptionInstance<java.lang.Integer> maxAnisotropyBit() { return kiln$maxAnisotropyBit; }
    public int maxAnisotropyValue() { kiln.Missing.called("net.minecraft.client.Options.maxAnisotropyValue"); return 0; }
    private final net.minecraft.client.OptionInstance<net.minecraft.client.TextureFilteringMethod> kiln$textureFiltering = new net.minecraft.client.OptionInstance<>(net.minecraft.client.TextureFilteringMethod.NONE);
    public net.minecraft.client.OptionInstance<net.minecraft.client.TextureFilteringMethod> textureFiltering() { return kiln$textureFiltering; }
    private final net.minecraft.client.OptionInstance<net.minecraft.client.AttackIndicatorStatus> kiln$attackIndicator = new net.minecraft.client.OptionInstance<>(net.minecraft.client.AttackIndicatorStatus.CROSSHAIR);
    public net.minecraft.client.OptionInstance<net.minecraft.client.AttackIndicatorStatus> attackIndicator() { return kiln$attackIndicator; }
    private final net.minecraft.client.OptionInstance<java.lang.Integer> kiln$biomeBlendRadius = new net.minecraft.client.OptionInstance<>(2);
    public net.minecraft.client.OptionInstance<java.lang.Integer> biomeBlendRadius() { return kiln$biomeBlendRadius; }
    private final net.minecraft.client.OptionInstance<java.lang.Double> kiln$mouseWheelSensitivity = new net.minecraft.client.OptionInstance<>(1.0);
    public net.minecraft.client.OptionInstance<java.lang.Double> mouseWheelSensitivity() { return kiln$mouseWheelSensitivity; }
    private final net.minecraft.client.OptionInstance<java.lang.Boolean> kiln$autoSuggestions = new net.minecraft.client.OptionInstance<>(true);
    public net.minecraft.client.OptionInstance<java.lang.Boolean> autoSuggestions() { return kiln$autoSuggestions; }
    private final net.minecraft.client.OptionInstance<java.lang.Boolean> kiln$chatLinks = new net.minecraft.client.OptionInstance<>(true);
    public net.minecraft.client.OptionInstance<java.lang.Boolean> chatLinks() { return kiln$chatLinks; }
    private final net.minecraft.client.OptionInstance<java.lang.Boolean> kiln$chatLinksPrompt = new net.minecraft.client.OptionInstance<>(true);
    public net.minecraft.client.OptionInstance<java.lang.Boolean> chatLinksPrompt() { return kiln$chatLinksPrompt; }
    private final net.minecraft.client.OptionInstance<java.lang.Boolean> kiln$enableVsync = new net.minecraft.client.OptionInstance<>(true);
    public net.minecraft.client.OptionInstance<java.lang.Boolean> enableVsync() { return kiln$enableVsync; }
    private final net.minecraft.client.OptionInstance<java.lang.Boolean> kiln$entityShadows = new net.minecraft.client.OptionInstance<>(true);
    public net.minecraft.client.OptionInstance<java.lang.Boolean> entityShadows() { return kiln$entityShadows; }
    private final net.minecraft.client.OptionInstance<java.lang.Boolean> kiln$forceUnicodeFont = new net.minecraft.client.OptionInstance<>(false);
    public net.minecraft.client.OptionInstance<java.lang.Boolean> forceUnicodeFont() { return kiln$forceUnicodeFont; }
    private final net.minecraft.client.OptionInstance<java.lang.Boolean> kiln$invertMouseY = new net.minecraft.client.OptionInstance<>(false);
    public net.minecraft.client.OptionInstance<java.lang.Boolean> invertMouseY() { return kiln$invertMouseY; }
    private final net.minecraft.client.OptionInstance<java.lang.Boolean> kiln$discreteMouseScroll = new net.minecraft.client.OptionInstance<>(false);
    public net.minecraft.client.OptionInstance<java.lang.Boolean> discreteMouseScroll() { return kiln$discreteMouseScroll; }
    private final net.minecraft.client.OptionInstance<java.lang.Boolean> kiln$realmsNotifications = new net.minecraft.client.OptionInstance<>(true);
    public net.minecraft.client.OptionInstance<java.lang.Boolean> realmsNotifications() { return kiln$realmsNotifications; }
    private final net.minecraft.client.OptionInstance<java.lang.Boolean> kiln$fullscreen = new net.minecraft.client.OptionInstance<>(false);
    public net.minecraft.client.OptionInstance<java.lang.Boolean> fullscreen() { return kiln$fullscreen; }
    private final net.minecraft.client.OptionInstance<java.lang.Boolean> kiln$exclusiveFullscreen = new net.minecraft.client.OptionInstance<>(false);
    public net.minecraft.client.OptionInstance<java.lang.Boolean> exclusiveFullscreen() { return kiln$exclusiveFullscreen; }
    private final net.minecraft.client.OptionInstance<java.lang.Boolean> kiln$macFullscreenMenuVisibility = new net.minecraft.client.OptionInstance<>(false);
    public net.minecraft.client.OptionInstance<java.lang.Boolean> macFullscreenMenuVisibility() { return kiln$macFullscreenMenuVisibility; }
    private final net.minecraft.client.OptionInstance<java.lang.Boolean> kiln$bobView = new net.minecraft.client.OptionInstance<>(true);
    public net.minecraft.client.OptionInstance<java.lang.Boolean> bobView() { return kiln$bobView; }
    private final net.minecraft.client.OptionInstance<java.lang.Boolean> kiln$toggleCrouch = new net.minecraft.client.OptionInstance<>(false);
    public net.minecraft.client.OptionInstance<java.lang.Boolean> toggleCrouch() { return kiln$toggleCrouch; }
    private final net.minecraft.client.OptionInstance<java.lang.Integer> kiln$sprintWindow = new net.minecraft.client.OptionInstance<>(7);
    public net.minecraft.client.OptionInstance<java.lang.Integer> sprintWindow() { return kiln$sprintWindow; }
    private final net.minecraft.client.OptionInstance<java.lang.Boolean> kiln$hideMatchedNames = new net.minecraft.client.OptionInstance<>(true);
    public net.minecraft.client.OptionInstance<java.lang.Boolean> hideMatchedNames() { return kiln$hideMatchedNames; }
    private final net.minecraft.client.OptionInstance<java.lang.Boolean> kiln$showAutosaveIndicator = new net.minecraft.client.OptionInstance<>(true);
    public net.minecraft.client.OptionInstance<java.lang.Boolean> showAutosaveIndicator() { return kiln$showAutosaveIndicator; }
    private final net.minecraft.client.OptionInstance<java.lang.Boolean> kiln$onlyShowSecureChat = new net.minecraft.client.OptionInstance<>(false);
    public net.minecraft.client.OptionInstance<java.lang.Boolean> onlyShowSecureChat() { return kiln$onlyShowSecureChat; }
    private final net.minecraft.client.OptionInstance<java.lang.Boolean> kiln$saveChatDrafts = new net.minecraft.client.OptionInstance<>(false);
    public net.minecraft.client.OptionInstance<java.lang.Boolean> saveChatDrafts() { return kiln$saveChatDrafts; }
    private final net.minecraft.client.OptionInstance<java.lang.Double> kiln$screenEffectScale = new net.minecraft.client.OptionInstance<>(1.0);
    public net.minecraft.client.OptionInstance<java.lang.Double> screenEffectScale() { return kiln$screenEffectScale; }
    private final net.minecraft.client.OptionInstance<java.lang.Double> kiln$fovEffectScale = new net.minecraft.client.OptionInstance<>(1.0);
    public net.minecraft.client.OptionInstance<java.lang.Double> fovEffectScale() { return kiln$fovEffectScale; }
    private final net.minecraft.client.OptionInstance<java.lang.Double> kiln$darknessEffectScale = new net.minecraft.client.OptionInstance<>(1.0);
    public net.minecraft.client.OptionInstance<java.lang.Double> darknessEffectScale() { return kiln$darknessEffectScale; }
    private final net.minecraft.client.OptionInstance<java.lang.Double> kiln$glintStrength = new net.minecraft.client.OptionInstance<>(0.75);
    public net.minecraft.client.OptionInstance<java.lang.Double> glintStrength() { return kiln$glintStrength; }
    private final net.minecraft.client.OptionInstance<java.lang.Double> kiln$damageTiltStrength = new net.minecraft.client.OptionInstance<>(1.0);
    public net.minecraft.client.OptionInstance<java.lang.Double> damageTiltStrength() { return kiln$damageTiltStrength; }
    private final net.minecraft.client.OptionInstance<net.minecraft.server.level.ParticleStatus> kiln$particles = new net.minecraft.client.OptionInstance<>(net.minecraft.server.level.ParticleStatus.ALL);
    public net.minecraft.client.OptionInstance<net.minecraft.server.level.ParticleStatus> particles() { return kiln$particles; }
    private final net.minecraft.client.OptionInstance<net.minecraft.client.NarratorStatus> kiln$narrator = new net.minecraft.client.OptionInstance<>(net.minecraft.client.NarratorStatus.OFF);
    public net.minecraft.client.OptionInstance<net.minecraft.client.NarratorStatus> narrator() { return kiln$narrator; }
    private final net.minecraft.client.OptionInstance<net.minecraft.client.MusicToastDisplayState> kiln$musicToast = new net.minecraft.client.OptionInstance<>(net.minecraft.client.MusicToastDisplayState.NEVER);
    public net.minecraft.client.OptionInstance<net.minecraft.client.MusicToastDisplayState> musicToast() { return kiln$musicToast; }
    public int getBackgroundColor(float p0) { kiln.Missing.called("net.minecraft.client.Options.getBackgroundColor"); return 0; }
    public int getBackgroundColor(int p0) { kiln.Missing.called("net.minecraft.client.Options.getBackgroundColor"); return 0; }
    private void processOptions(net.minecraft.client.Options.FieldAccess p0) { kiln.Missing.called("net.minecraft.client.Options.processOptions"); }
    public void broadcastOptions() { kiln.Missing.called("net.minecraft.client.Options.broadcastOptions"); }
    public boolean isModelPartEnabled(net.minecraft.world.entity.player.PlayerModelPart p0) { kiln.Missing.called("net.minecraft.client.Options.isModelPartEnabled"); return false; }
    public boolean useNativeTransport() { kiln.Missing.called("net.minecraft.client.Options.useNativeTransport"); return false; }
    public void loadSelectedResourcePacks(net.minecraft.server.packs.repository.PackRepository p0) { kiln.Missing.called("net.minecraft.client.Options.loadSelectedResourcePacks"); }
    public java.io.File getFile() {
        return optionsFile;
    }
    public int getEffectiveRenderDistance() { kiln.Missing.called("net.minecraft.client.Options.getEffectiveRenderDistance"); return 0; }
    public static net.minecraft.network.chat.Component genericValueLabel(net.minecraft.network.chat.Component p0, net.minecraft.network.chat.Component p1) { kiln.Missing.called("net.minecraft.client.Options.genericValueLabel"); return kiln.Constants.nothing(net.minecraft.network.chat.Component.class); }
    public static net.minecraft.network.chat.Component genericValueLabel(net.minecraft.network.chat.Component p0, int p1) { kiln.Missing.called("net.minecraft.client.Options.genericValueLabel"); return kiln.Constants.nothing(net.minecraft.network.chat.Component.class); }
    public static interface OptionAccess {
        <T> void process(java.lang.String p0, net.minecraft.client.OptionInstance<T> p1);
    }
    public static interface FieldAccess extends net.minecraft.client.Options.OptionAccess {
        int process(java.lang.String p0, int p1);
        boolean process(java.lang.String p0, boolean p1);
        java.lang.String process(java.lang.String p0, java.lang.String p1);
        float process(java.lang.String p0, float p1);
        <T> T process(java.lang.String p0, T p1, java.util.function.Function<java.lang.String, T> p2, java.util.function.Function<T, java.lang.String> p3);
    }
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    public net.minecraft.client.OptionInstance<java.lang.Double> glintSpeed() { kiln.Missing.called("net.minecraft.client.Options.glintSpeed"); return null; }
    public float getBackgroundOpacity(float p0) { kiln.Missing.called("net.minecraft.client.Options.getBackgroundOpacity"); return 0.0F; }
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    public net.minecraft.client.OptionInstance<java.lang.Double> chatScale() { kiln.Missing.called("net.minecraft.client.Options.chatScale"); return null; }
    public net.minecraft.client.OptionInstance<java.lang.Boolean> reducedDebugInfo() { kiln.Missing.called("net.minecraft.client.Options.reducedDebugInfo"); return null; }
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    public net.minecraft.client.OptionInstance<java.lang.Double> chatHeightFocused() { kiln.Missing.called("net.minecraft.client.Options.chatHeightFocused"); return null; }
    // End of what tools/kiln-stubs.py generated.
}
