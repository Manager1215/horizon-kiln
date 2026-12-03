package net.minecraft.client.gui;

import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry.Elements.Entry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.resources.Identifier;

/**
 * Kiln's stand-in for {@code Hud}: whether the game's HUD shows (F1 hides it), its chat, and the mods' HUD drawn in
 * {@link #extractRenderState} each frame, where the game draws its HUD (D-093).
 */
public class Hud {
    private final net.minecraft.client.Minecraft minecraft;
    /** The HUD's ticks, one a client tick in a world while the game isn't paused. */
    private int tickCount;

    /**
     * The players' list Tab shows: Horizon draws it, so Kiln's is never visible (Jade hides its panel while it is,
     * D-329).
     */
    private final net.minecraft.client.gui.components.PlayerTabOverlay tabList;

    /** The F3 screen, the game's own ({@code Hud.getDebugOverlay}: Noxesium's text overlay asks if it is shown, D-344). */
    public net.minecraft.client.gui.components.DebugScreenOverlay getDebugOverlay() {
        return minecraft.getDebugOverlay();
    }

    public Hud(net.minecraft.client.Minecraft minecraft) {
        this.minecraft = minecraft;
        this.chat = new net.minecraft.client.gui.components.ChatComponent(minecraft);
        this.tabList = new net.minecraft.client.gui.components.PlayerTabOverlay(minecraft, this);
        // A mod's replacement of a vanilla layer gets that layer as this HUD draws it.
        HudElementRegistry.Elements.kiln$layers(id -> (graphics, delta) -> vanilla(id, graphics, delta));
    }

    /**
     * Kiln's own: the HUD of {@link Gui#Gui(net.minecraft.client.Minecraft, boolean)} (D-361), made as the game's
     * constructor makes it (the same body, so the mods' mixins at its calls keep finding them there), by a
     * constructor the mods' mixins don't name.
     */
    public Hud(net.minecraft.client.Minecraft minecraft, boolean bare) {
        this.minecraft = minecraft;
        this.chat = new net.minecraft.client.gui.components.ChatComponent(minecraft);
        this.tabList = new net.minecraft.client.gui.components.PlayerTabOverlay(minecraft, this);
        // A mod's replacement of a vanilla layer gets that layer as this HUD draws it.
        HudElementRegistry.Elements.kiln$layers(id -> (graphics, delta) -> vanilla(id, graphics, delta));
    }

    /**
     * The HUD drawn for a frame, layer by layer in the game's order (D-100): vanilla's are this class's methods, which
     * Horizon draws (empty here: the mods' mixins in them run), and the mods' elements (Fabric's HudElementRegistry)
     * are drawn before or after the ones they were put next to, as the Fabric API draws them inside the game's. An
     * element that throws is said in Kiln's log and the others are drawn. The hotbar's group is drawn from here, as
     * the game calls {@code extractHotbarAndDecorations} in this method (InventoryHUD+'s mixin draws its panels at
     * that call, D-304).
     */
    public void extractRenderState(GuiGraphicsExtractor graphics, net.minecraft.client.DeltaTracker delta) {
        ran("hud");
        List<Entry> layers = HudElementRegistry.kiln$entries();
        int at = 0;
        while (at < layers.size()) {
            int group = draw(layers, at, layers.size(), -1, graphics, delta);
            if (group < 0) {
                break;
            }
            // The hotbar's group, which draw left for this method: its layers from range, as draw set it.
            int next = hotbarEnd;
            ran("called hotbar_and_decorations");
            extractHotbarAndDecorations(graphics, delta);
            at = next;
        }
    }

    /** The index after the hotbar's group, as {@link #draw} found it at the top level. */
    private int hotbarEnd;

    /**
     * The layers from {@code from} to {@code to}, vanilla's groups drawn through their methods; the group that starts at
     * {@code group} is the one being drawn (its first layer is drawn as a layer). At the top level ({@code group} -1)
     * the hotbar's group is left to {@link #extractRenderState}, which calls its method as the game's does: its index
     * is given back ({@link #hotbarEnd} the index after it), else -1 when all are drawn.
     */
    private int draw(List<Entry> layers, int from, int to, int group, GuiGraphicsExtractor graphics,
            net.minecraft.client.DeltaTracker delta) {
        for (int i = from; i < to; i++) {
            Entry e = layers.get(i);
            if (e.vanilla() && e.element() == null) {
                int end = i == group ? -1 : groupEnd(layers, i, to);
                if (end > i) {
                    // A group of vanilla's layers the game draws in one method of its own.
                    range = new int[] {i, end + 1};
                    current = layers;
                    if (e.id().equals(VanillaHudElements.SPECTATOR_MENU)) {
                        if (group < 0) {
                            hotbarEnd = end + 1;
                            return i;
                        }
                        ran("called hotbar_and_decorations");
                        extractHotbarAndDecorations(graphics, delta);
                    } else {
                        extractPlayerHealth(graphics);
                    }
                    i = end;
                    continue;
                }
                vanilla(e.id(), graphics, delta);
                continue;
            }
            if (kiln.SoftSwitch.offFor(e.element())) {
                // Its mod is turned off now (D-113): nothing of it is drawn, and a vanilla layer it replaced is the
                // game's again.
                if (e.vanilla()) {
                    vanilla(e.id(), graphics, delta);
                }
                continue;
            }
            int depth = kiln.Breadcrumb.enter(e.element(), "the HUD element " + e.id());
            try {
                e.element().extractRenderState(graphics, delta);
            } catch (RuntimeException | LinkageError t) {
                kiln.Native.log("a HUD element threw " + t);
                t.printStackTrace();
            } catch (OutOfMemoryError | StackOverflowError t) {
                kiln.SoftSwitch.trip(e.element(), t, "the HUD element " + e.id());
            } finally {
                kiln.Breadcrumb.leave(depth);
            }
        }
        return -1;
    }

    /** The group a vanilla layer starts (the hotbar and what is drawn with it, the player's bars): its last index. */
    private int groupEnd(List<Entry> layers, int at, int to) {
        Identifier id = layers.get(at).id();
        Identifier last = id.equals(VanillaHudElements.SPECTATOR_MENU) ? VanillaHudElements.SPECTATOR_TOOLTIP
                : id.equals(VanillaHudElements.ARMOR_BAR) && inHotbar ? VanillaHudElements.AIR_BAR : null;
        if (last == null) {
            return -1;
        }
        for (int j = at + 1; j < to; j++) {
            if (layers.get(j).id().equals(last)) {
                return j;
            }
        }
        return -1;
    }

    private List<Entry> current = List.of();
    private int[] range = {0, 0};
    private boolean inHotbar;

    /** The layers of the group being drawn, as {@link #draw} set them. */
    private void drawGroup(GuiGraphicsExtractor graphics, net.minecraft.client.DeltaTracker delta) {
        int[] r = range;
        draw(current, r[0], r[1], r[0], graphics, delta);
    }

    /** A vanilla layer: its method in the game's {@code Hud} (Horizon draws what it draws). */
    private void vanilla(Identifier id, GuiGraphicsExtractor graphics, net.minecraft.client.DeltaTracker delta) {
        net.minecraft.world.entity.player.Player player = minecraft == null ? null : minecraft.player;
        String path = id.getPath();
        // Where the game puts the player's bars (Gui's extractPlayerHealth in 26.3): a mod's mixin in them reads these
        // to draw beside them (AppleSkin's food and health previews).
        int center = graphics == null ? 0 : graphics.guiWidth() / 2;
        int left = center - 91;
        int right = center + 91;
        int top = graphics == null ? 0 : graphics.guiHeight() - 39;
        // What the method draws goes over Horizon's own layer for it where Horizon draws that after the mods' HUD.
        String layer = graphics == null ? null : after(path);
        String previous = layer == null ? null : graphics.kiln$layer(layer);
        try {
            vanilla(path, graphics, delta, player, left, right, top);
        } finally {
            if (layer != null) {
                graphics.kiln$layer(previous);
            }
        }
    }

    /**
     * Horizon's HUD layer that vanilla's layer {@code path} (by {@link #vanilla}'s names) draws as, where Horizon
     * draws it after the mods' HUD: a mod's draws in its method go after it, over it, as in the game (AppleSkin's
     * food preview over the food bar, D-267); null for the others.
     */
    private static String after(String path) {
        return switch (path) {
            case "armor_bar", "health_bar", "food_bar", "air_bar" -> "minecraft:player_health";
            // The slots' marks (Item Highlighter, Item Borders) over Horizon's hotbar and the effects' bars (Status
            // Effect Bars) over its effect icons, where the game draws them after the item or the icon (D-304).
            case "hotbar" -> "minecraft:hotbar";
            case "mob_effects" -> "minecraft:effects";
            case "held_item_tooltip" -> "minecraft:selected_item_name";
            case "overlay_message" -> "minecraft:overlay_message";
            case "title_and_subtitle" -> "minecraft:title";
            case "scoreboard" -> "minecraft:scoreboard_sidebar";
            case "subtitles" -> "minecraft:subtitle_overlay";
            default -> null;
        };
    }

    private void vanilla(String path, GuiGraphicsExtractor graphics, net.minecraft.client.DeltaTracker delta,
            net.minecraft.world.entity.player.Player player, int left, int right, int top) {
        switch (path) {
            case "misc_overlays" -> extractCameraOverlays(graphics, delta);
            case "crosshair" -> extractCrosshair(graphics, delta);
            case "hotbar" -> extractItemHotbar(graphics, delta);
            case "armor_bar" -> extractArmor(graphics, player, top, 1, 10, left);
            case "health_bar" -> {
                int health = player == null ? 0 : net.minecraft.util.Mth.ceil(player.getHealth());
                extractHearts(graphics, player, left, top, 10, -1, player == null ? 0.0F : player.getMaxHealth(),
                        health, health, 0, false);
            }
            case "food_bar" -> extractFood(graphics, player, top, right);
            case "air_bar" -> extractAirBubbles(graphics, player, 0, top, right);
            case "mount_health" -> extractVehicleHealth(graphics);
            case "held_item_tooltip" -> extractSelectedItemName(graphics);
            case "mob_effects" -> extractEffects(graphics, delta);
            case "boss_bar" -> extractBossOverlay(graphics, delta);
            case "sleep" -> extractSleepOverlay(graphics, delta);
            case "demo_timer" -> extractDemoOverlay(graphics, delta);
            case "scoreboard" -> extractScoreboardSidebar(graphics, delta);
            case "overlay_message" -> extractOverlayMessage(graphics, delta);
            case "title_and_subtitle" -> extractTitle(graphics, delta);
            case "chat" -> extractChat(graphics, delta);
            case "player_list" -> extractTabList(graphics, delta);
            case "subtitles" -> extractSubtitleOverlay(graphics, false);
            default -> { } // the spectator's menu and tooltip, the info bar: vanilla's, with no method of their own here
        }
    }

    // Vanilla's layers, the game's methods for them (names and signatures from Minecraft 26.3; Fabric's HudMixin
    // names the same as where its layers are): Horizon draws what they draw. The player's bars get the game's
    // positions for them ({@link #vanilla}), and the hotbar its slots ({@link #extractSlot}), for the mods' mixins.
    private void extractCameraOverlays(GuiGraphicsExtractor graphics, net.minecraft.client.DeltaTracker delta) {
        ran("misc_overlays");
    }

    /** The game's crosshair sprite (26.3), drawn 15 by 15 in the screen's middle. */
    private static final Identifier CROSSHAIR_SPRITE = Identifier.withDefaultNamespace("hud/crosshair");

    /**
     * The game's crosshair, as its method draws it (26.3): in first person only, a spectator's only over what it can
     * use, the plain sprite unless the F3 3D crosshair is on. Horizon draws the crosshair; this runs for the mods'
     * mixins in it (Dynamic Crosshair wraps the {@code blitSprite} call and draws its own shapes, changes the camera
     * check and the debug check, D-358). Drawn as the game's own alone (one op of the plain sprite), it is taken back
     * and Horizon's stays; drawn otherwise (other sprites, none), what Java drew shows and Horizon's crosshair is hidden
     * ({@link #kiln$hidden}: the method didn't "run" as vanilla's). Horizon's attack indicator, part of its crosshair
     * layer, is not drawn by Kiln: Kiln's player has no attack strength yet.
     */
    private void extractCrosshair(GuiGraphicsExtractor graphics, net.minecraft.client.DeltaTracker delta) {
        net.minecraft.client.Options options = minecraft == null ? null : minecraft.options;
        if (graphics == null || options == null || minecraft.player == null) {
            ran("crosshair");
            return;
        }
        int ops = graphics.kiln$opCount();
        int boxes = graphics.kiln$boxCount();
        boolean asked = false;
        if (options.getCameraType().isFirstPerson()) {
            boolean spectator = minecraft.gameMode != null
                    && minecraft.gameMode.getPlayerMode() == net.minecraft.world.level.GameType.SPECTATOR;
            if (spectator) {
                // Horizon's own rule for what a spectator may use.
                ran("crosshair");
                return;
            }
            asked = true;
            if (CROSSHAIR_TRACE && crosshairTraced.isEmpty()) {
                GuiGraphicsExtractor.kiln$traceNext = true;
                // The mods' handlers Mixin merged into this class (named with a '$'), for a crosshair mod's try.
                StringBuilder merged = new StringBuilder();
                for (java.lang.reflect.Method method : Hud.class.getDeclaredMethods()) {
                    if (method.getName().indexOf('$') > 0 && !method.getName().startsWith("lambda$")
                            && !method.getName().startsWith("kiln$")) {
                        merged.append(' ').append(method.getName());
                    }
                }
                kiln.Native.log("the HUD's class has the mods' handlers:" + merged + " (loader "
                        + Hud.class.getClassLoader() + ")");
            }
            if (!minecraft.debugEntries.isCurrentlyEnabled(
                    net.minecraft.client.gui.components.debug.DebugScreenEntries.THREE_DIMENSIONAL_CROSSHAIR)) {
                graphics.blitSprite(net.minecraft.client.renderer.RenderPipelines.CROSSHAIR, CROSSHAIR_SPRITE,
                        (graphics.guiWidth() - 15) / 2, (graphics.guiHeight() - 15) / 2, 15, 15);
            }
        }
        int drawn = graphics.kiln$opCount() - ops;
        boolean plain = drawn == 1 && graphics.kiln$op(ops).endsWith(" gui/sprites/hud/crosshair");
        if (CROSSHAIR_TRACE) {
            // KILN_HUD_TRACE=2: what the crosshair's method drew, each time it changes (a try of a crosshair mod).
            StringBuilder what = new StringBuilder(asked ? "asked" : "not asked");
            for (int i = ops; i < ops + drawn; i++) {
                what.append(" | ").append(graphics.kiln$op(i));
            }
            if (!what.toString().equals(crosshairTraced)) {
                crosshairTraced = what.toString();
                kiln.Native.log("the crosshair's method drew " + drawn + " ops: " + crosshairTraced);
            }
        }
        if (plain || (drawn == 0 && !asked)) {
            // The game's own crosshair, or none where the game draws none (third person): Horizon's.
            graphics.kiln$takeBack(ops, boxes);
            ran("crosshair");
            return;
        }
        if (!CROSSHAIR_SAID) {
            CROSSHAIR_SAID = true;
            kiln.Native.log("a mod's mixin drew the crosshair (" + drawn + " ops); Horizon's is hidden (D-358)");
        }
    }

    private static boolean CROSSHAIR_SAID;
    private static final boolean CROSSHAIR_TRACE = "2".equals(System.getenv("KILN_HUD_TRACE"));
    private static String crosshairTraced = "";

    /** The hotbar and what the game draws with it: the spectator's menu to its tooltip, the player's bars in it. */
    private void extractHotbarAndDecorations(GuiGraphicsExtractor graphics, net.minecraft.client.DeltaTracker delta) {
        ran("hotbar_and_decorations");
        // The game asks whether the player has experience here, for the level number over the bar: Horizon draws it,
        // and a mod's redirect of the call (Better Mount HUD's) needs the call to be there.
        if (minecraft != null && minecraft.gameMode != null) {
            minecraft.gameMode.hasExperience();
        }
        answer("bar", nextContextualInfoState().name().toLowerCase(java.util.Locale.ROOT));
        inHotbar = true;
        try {
            drawGroup(graphics, delta);
        } finally {
            inHotbar = false;
        }
    }

    private void extractItemHotbar(GuiGraphicsExtractor graphics, net.minecraft.client.DeltaTracker delta) {
        ran("hotbar");
        net.minecraft.world.entity.player.Player player = minecraft == null ? null : minecraft.player;
        if (graphics == null || player == null || player.getInventory() == null) {
            return;
        }
        // Each slot as the game's hotbar has it (26.3): nine, then the off hand's on the side away from the main hand.
        int center = graphics.guiWidth() / 2;
        int y = graphics.guiHeight() - 16 - 3;
        int seed = 1;
        // Horizon draws the hotbar's items: here they are drawn only for the mods' mixins in the slots.
        boolean quiet = graphics.kiln$quietItems;
        graphics.kiln$quietItems = true;
        try {
            for (int i = 0; i < 9; i++) {
                extractSlot(graphics, center - 90 + i * 20 + 2, y, delta, player, player.getInventory().getItem(i),
                        seed++);
            }
            net.minecraft.world.item.ItemStack offhand = player.getOffhandItem();
            if (offhand != null && !offhand.isEmpty()) {
                int x = player.getMainArm() == net.minecraft.world.entity.HumanoidArm.LEFT ? center + 91 + 10
                        : center - 91 - 26;
                extractSlot(graphics, x, y, delta, player, offhand, seed);
            }
        } finally {
            graphics.kiln$quietItems = quiet;
        }
    }

    /**
     * One hotbar slot (the game's method, 26.3): its item and what is drawn over it. In Kiln's own hotbar Horizon draws
     * both, so they run only for the mods' mixins (Item Highlighter's and Item Borders' marks go in at the
     * {@code itemDecorations} call) and {@link GuiGraphicsExtractor#kiln$quietItems} keeps them undrawn; a mod that
     * calls it itself (Uku's Armor HUD, through an invoker, for the armour beside the hotbar) gets them drawn. What the
     * mods draw here goes after Horizon's hotbar layer, over its items ({@link #after}, D-304).
     */
    private void extractSlot(GuiGraphicsExtractor graphics, int x, int y, net.minecraft.client.DeltaTracker delta,
            net.minecraft.world.entity.player.Player player, net.minecraft.world.item.ItemStack stack, int seed) {
        if (stack == null || stack.isEmpty()) {
            return;
        }
        graphics.item(stack, x, y, seed);
        graphics.itemDecorations(minecraft.font, stack, x, y);
    }

    /** The player's bars: armour, hearts, food, air. */
    private void extractPlayerHealth(GuiGraphicsExtractor graphics) {
        ran("player_health");
        // The mount's hearts the bars make room for (no food row while a mount's hearts show), and where the air row
        // goes, as the mods' mixins in these calls make them (Better Mount HUD): Horizon lays its rows out by them
        // (D-304). Only while riding a living mount.
        int vehicleHearts = getVehicleMaxHearts(getPlayerVehicleWithHealth());
        if (getPlayerVehicleWithHealth() != null) {
            answer("vehicle_food", Integer.toString(vehicleHearts));
            answer("air_shift", Integer.toString(getAirBubbleYLine(vehicleHearts, 0) - kiln$airLine(vehicleHearts, 0)));
        }
        // The mods' elements among the bars go over Horizon's bars too, as they are drawn after them in the game.
        String previous = graphics == null ? null : graphics.kiln$layer("minecraft:player_health");
        try {
            drawGroup(graphics, net.minecraft.client.DeltaTracker.KILN_FRAME);
        } finally {
            if (graphics != null) {
                graphics.kiln$layer(previous);
            }
        }
    }

    private static void extractArmor(GuiGraphicsExtractor graphics, net.minecraft.world.entity.player.Player player,
            int a, int b, int c, int d) {
        ran("armor_bar");
    }

    private void extractHearts(GuiGraphicsExtractor graphics, net.minecraft.world.entity.player.Player player, int a,
            int b, int c, int d, float e, int f, int g, int h, boolean blinking) {
        ran("health_bar");
    }

    private void extractFood(GuiGraphicsExtractor graphics, net.minecraft.world.entity.player.Player player, int a,
            int b) {
        ran("food_bar");
    }

    private void extractAirBubbles(GuiGraphicsExtractor graphics, net.minecraft.world.entity.player.Player player,
            int a, int b, int c) {
        ran("air_bar");
    }

    /**
     * The mount's hearts above the food row (the game's method, 26.3): Horizon draws them, so this only finds their
     * line as the game does, {@code yLine1} (Better Mount HUD's mixin moves it), and tells Horizon how far it moved
     * from the game's own (D-304).
     */
    private void extractVehicleHealth(GuiGraphicsExtractor graphics) {
        ran("mount_health");
        net.minecraft.world.entity.LivingEntity entity = getPlayerVehicleWithHealth();
        if (graphics == null || entity == null) {
            return;
        }
        int hearts = getVehicleMaxHearts(entity);
        if (hearts == 0) {
            return;
        }
        int current = (int) Math.ceil(entity.getHealth());
        int yLine1 = graphics.guiHeight() - 39;
        int xRight = graphics.guiWidth() / 2 + 91;
        answer("mount_shift", Integer.toString(yLine1 - (graphics.guiHeight() - 39)));
    }

    /** The living vehicle the player rides, whose hearts the HUD shows (the game's). */
    public net.minecraft.world.entity.LivingEntity getPlayerVehicleWithHealth() {
        net.minecraft.world.entity.player.Player player = minecraft == null ? null : minecraft.player;
        return player != null && player.getVehicle() instanceof net.minecraft.world.entity.LivingEntity living
                ? living : null;
    }

    /** A vehicle's hearts: half its maximum health, at most 30; none for no vehicle (the game's). */
    public int getVehicleMaxHearts(net.minecraft.world.entity.LivingEntity vehicle) {
        if (vehicle == null) {
            return 0;
        }
        int hearts = (int) (vehicle.getMaxHealth() + 0.5F) / 2;
        return Math.min(hearts, 30);
    }

    /** The rows those hearts take, ten a row (the game's). */
    public int getVisibleVehicleHeartRows(int hearts) {
        return (int) Math.ceil(hearts / 10.0);
    }

    /** The air row's line above the mount's rows of hearts (the game's). */
    private int getAirBubbleYLine(int vehicleHearts, int yLineAir) {
        int rowShift = getVisibleVehicleHeartRows(vehicleHearts) - 1;
        return yLineAir - rowShift * 10;
    }

    /** The same as the game reckons it, with no mod's mixin in it: what Horizon draws by. */
    private static int kiln$airLine(int vehicleHearts, int yLineAir) {
        return yLineAir - ((int) Math.ceil(vehicleHearts / 10.0) - 1) * 10;
    }

    /**
     * The one bar above the hotbar (the game's choice, 26.3, without the locator bar, which is Horizon's): the mount's
     * jump bar while riding one that jumps, else the experience bar. A mod's mixin in it (Better Mount HUD keeps the
     * experience bar until the jump key is held) changes Horizon's choice (D-304).
     */
    private ContextualInfo nextContextualInfoState() {
        net.minecraft.client.player.LocalPlayer player = minecraft == null ? null : minecraft.player;
        if (player == null) {
            return ContextualInfo.EMPTY;
        }
        boolean jumpable = player.jumpableVehicle() != null;
        boolean experience = minecraft.gameMode != null && minecraft.gameMode.hasExperience();
        if (jumpable) {
            return ContextualInfo.JUMPABLE_VEHICLE;
        }
        return experience ? ContextualInfo.EXPERIENCE : ContextualInfo.EMPTY;
    }

    /** What the mods' mixins in the HUD's methods made of the game's choices this tick, for Horizon (D-304). */
    private static final java.util.Map<String, String> ANSWERS = new java.util.concurrent.ConcurrentHashMap<>();

    private static void answer(String key, String value) {
        ANSWERS.put(key, value);
    }

    /**
     * Kiln's own: this tick's answers ({@code key=value} joined by {@code ,}: {@code vehicle_food}, {@code
     * air_shift}, {@code mount_shift}, {@code bar}), {@code -} for none; read once, after the HUD.
     */
    public static String kiln$answers() {
        if (ANSWERS.isEmpty()) {
            return "-";
        }
        java.util.List<String> all = new java.util.ArrayList<>();
        new java.util.TreeMap<>(ANSWERS).forEach((k, v) -> all.add(k + "=" + v));
        return String.join(",", all);
    }

    private void extractSelectedItemName(GuiGraphicsExtractor graphics) {
        ran("held_item_tooltip");
    }

    /**
     * The effects' icons in the top right corner (the game's method, 26.3): Horizon draws the icons at the same places
     * ({@code Hud.extractEffects}'s), so this only walks them as the game does, for the mods' mixins (Status Effect
     * Bars goes in at the {@code getMobEffectSprite} call with {@code @Local}s named {@code instance}, {@code x} and
     * {@code y}: the names and their order are the game's), and draws no icon itself (D-304).
     */
    private void extractEffects(GuiGraphicsExtractor graphics, net.minecraft.client.DeltaTracker delta) {
        ran("mob_effects");
        net.minecraft.world.entity.player.Player player = minecraft == null ? null : minecraft.player;
        if (graphics == null || player == null) {
            return;
        }
        java.util.Collection<net.minecraft.world.effect.MobEffectInstance> activeEffects = player.getActiveEffects();
        if (activeEffects == null || activeEffects.isEmpty()) {
            return;
        }
        int beneficialCount = 0;
        int harmfulCount = 0;
        List<net.minecraft.world.effect.MobEffectInstance> sorted = new java.util.ArrayList<>(activeEffects);
        sorted.sort(java.util.Comparator.reverseOrder());
        for (net.minecraft.world.effect.MobEffectInstance instance : sorted) {
            net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect> effect = instance.getEffect();
            if (!instance.showIcon()) {
                continue;
            }
            int x = graphics.guiWidth();
            int y = 1;
            if (effect.value().isBeneficial()) {
                beneficialCount++;
                x -= 25 * beneficialCount;
            } else {
                harmfulCount++;
                x -= 25 * harmfulCount;
                y += 26;
            }
            Identifier sprite = getMobEffectSprite(effect);
            kiln$effectIcon(sprite, x, y);
        }
    }

    /** Kiln's own: where the game draws an effect's icon; Horizon draws it, so nothing is drawn here. */
    private static void kiln$effectIcon(Identifier sprite, int x, int y) {}

    private void extractBossOverlay(GuiGraphicsExtractor graphics, net.minecraft.client.DeltaTracker delta) {
        ran("boss_bar");
    }

    private void extractSleepOverlay(GuiGraphicsExtractor graphics, net.minecraft.client.DeltaTracker delta) {
        ran("sleep");
    }

    private void extractDemoOverlay(GuiGraphicsExtractor graphics, net.minecraft.client.DeltaTracker delta) {
        ran("demo_timer");
    }

    private void extractScoreboardSidebar(GuiGraphicsExtractor graphics, net.minecraft.client.DeltaTracker delta) {
        ran("scoreboard");
    }

    private void extractOverlayMessage(GuiGraphicsExtractor graphics, net.minecraft.client.DeltaTracker delta) {
        ran("overlay_message");
    }

    private void extractTitle(GuiGraphicsExtractor graphics, net.minecraft.client.DeltaTracker delta) {
        ran("title_and_subtitle");
    }

    private void extractChat(GuiGraphicsExtractor graphics, net.minecraft.client.DeltaTracker delta) {
        ran("chat");
    }

    private void extractTabList(GuiGraphicsExtractor graphics, net.minecraft.client.DeltaTracker delta) {
        ran("player_list");
    }

    private void extractSubtitleOverlay(GuiGraphicsExtractor graphics, boolean deferred) {
        ran("subtitles");
    }

    // Which of vanilla's layers Horizon is to hide (Kiln's Mixin bridge, D-145): a layer whose method's own code didn't
    // run in this tick's HUD, because a mod's mixin cancelled it at its head, overwrote it, or cancelled the HUD's own
    // method, or because a mod's element replaced or removed the layer without drawing it (Fabric's
    // HudElementRegistry). Horizon draws vanilla's layers: its gui_layer_pre hook hides the ones named here, a tick
    // late at most.

    /** The layers whose method's own code ran since {@link #kiln$begin}, by the names in {@link #vanilla}. */
    private static final java.util.Set<String> RAN = java.util.concurrent.ConcurrentHashMap.newKeySet();
    /** Whether this tick's HUD was drawn ({@link #kiln$begin}). */
    private static boolean begun;

    /** Horizon's layers (native_gui_layer_pre's ids) a layer method of this class stands for, the method's name first. */
    private static final String[][] LAYERS = {
        {"crosshair", "crosshair"}, {"hotbar", "hotbar"}, {"mob_effects", "effects"}, {"boss_bar", "boss_overlay"},
        {"mount_health", "vehicle_health"}, {"held_item_tooltip", "selected_item_name"}, {"sleep", "sleep_overlay"},
        {"overlay_message", "overlay_message"}, {"title_and_subtitle", "title"}, {"scoreboard", "scoreboard_sidebar"},
        {"chat", "chat"}, {"player_list", "tab_list"}, {"subtitles", "subtitle_overlay"},
    };
    /** Horizon's layers the hotbar's method draws with it (vanilla's extractHotbarAndDecorations). */
    private static final String[] WITH_HOTBAR = {"hotbar", "contextual_info_bar", "player_health", "vehicle_health",
        "selected_item_name"};
    /** Horizon draws the player's four rows as one layer: hidden only when none of their methods ran. */
    private static final String[] BARS = {"armor_bar", "health_bar", "food_bar", "air_bar"};

    private static void ran(String layer) {
        RAN.add(layer);
    }

    public net.minecraft.client.gui.components.PlayerTabOverlay getTabList() {
        return tabList;
    }

    /** Kiln's own: the layer methods that ran in this tick's HUD so far (KILN_HUD_TRACE). */
    public static String kiln$ran() {
        return new java.util.TreeSet<>(RAN).toString();
    }

    /** Kiln's own: before this tick's HUD is drawn. */
    public static void kiln$begin() {
        RAN.clear();
        ANSWERS.clear();
        begun = true;
    }

    /**
     * Kiln's own: Horizon's layers to hide after this tick's HUD, comma-separated ({@code minecraft:crosshair,...}),
     * {@code -} for none; null when no HUD was drawn since the last call.
     */
    public static String kiln$hidden() {
        if (!begun) {
            return null;
        }
        begun = false;
        java.util.Set<String> hidden = new java.util.LinkedHashSet<>();
        if (!RAN.contains("hud")) {
            // The whole HUD's method cancelled: none of vanilla's layers.
            for (String[] l : LAYERS) {
                hidden.add(l[1]);
            }
            java.util.Collections.addAll(hidden, WITH_HOTBAR);
        } else {
            for (String[] l : LAYERS) {
                if (!RAN.contains(l[0])) {
                    hidden.add(l[1]);
                }
            }
            if (RAN.contains("called hotbar_and_decorations") && !RAN.contains("hotbar_and_decorations")) {
                java.util.Collections.addAll(hidden, WITH_HOTBAR);
            }
            boolean bars = false;
            for (String b : BARS) {
                bars |= RAN.contains(b);
            }
            if (!bars) {
                hidden.add("player_health");
            }
        }
        if (hidden.isEmpty()) {
            return "-";
        }
        List<String> names = new java.util.ArrayList<>();
        for (String h : hidden) {
            names.add("minecraft:" + h);
        }
        return String.join(",", names);
    }

    /** The HUD's tick. */
    private void tick() {
        tickCount++;
    }

    /** Kiln's own: {@link #tick}, from the client's tick. */
    public void kiln$tick() {
        tick();
    }
    private final net.minecraft.client.gui.components.ChatComponent chat;

    /** Kiln's own: the HUD's ticks so far (a chat line's time). */
    public int kiln$ticks() {
        return tickCount;
    }

    /** The HUD's ticks so far. */
    public int getGuiTicks() {
        return tickCount;
    }

    /** The player the camera follows: the window's. */
    public net.minecraft.world.entity.player.Player getCameraPlayer() {
        return minecraft.getCameraEntity() instanceof net.minecraft.world.entity.player.Player p ? p : null;
    }
    private boolean hidden;

    public net.minecraft.client.gui.components.ChatComponent getChat() {
        return chat;
    }

    /** A line over the hotbar; Kiln shows it in chat, as a player's overlay message. */
    public void setOverlayMessage(net.minecraft.network.chat.Component message, boolean animate) {
        kiln.Native.chat(message.getString());
    }

    /** The big title in the middle of the screen: Horizon shows it, as the {@code title} command does. */
    public void setTitle(net.minecraft.network.chat.Component title) {
        kiln.Back.act("title", title.kiln$json().toString());
    }

    public void setSubtitle(net.minecraft.network.chat.Component subtitle) {
        kiln.Back.act("subtitle", subtitle.kiln$json().toString());
    }

    /** How long the title fades in, stays and fades out, in ticks; a negative one keeps the game's. */
    public void setTimes(int fadeIn, int stay, int fadeOut) {
        kiln.Back.act("title_times", fadeIn + " " + stay + " " + fadeOut);
    }

    public void clearTitles() {
        kiln.Back.act("clear_titles", "");
    }

    public void resetTitleTimes() {
        kiln.Back.act("reset_title_times", "");
    }

    /** The HUD's sprite of an effect: {@code mob_effect/<its path>}, as vanilla's. */
    public static Identifier getMobEffectSprite(net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect> effect) {
        return effect.unwrapKey().map(k -> Identifier.fromNamespaceAndPath(k.identifier().getNamespace(),
                "mob_effect/" + k.identifier().getPath()))
                .orElse(Identifier.withDefaultNamespace("mob_effect/missing"));
    }

    public boolean isHidden() {
        return hidden;
    }

    /** Kiln's own: F1, as the game said. */
    public void kiln$hidden(boolean hidden) {
        this.hidden = hidden;
    }
    /** The kinds of heart the health bar draws, each by its sprites (the game's names, {@code hud/heart/...}). */
    public enum HeartType {
        CONTAINER("container"),
        NORMAL(""),
        POISIONED("poisoned_"),
        WITHERED("withered_"),
        ABSORBING("absorbing_"),
        FROZEN("frozen_");

        public final net.minecraft.resources.Identifier full;
        public final net.minecraft.resources.Identifier fullBlinking;
        public final net.minecraft.resources.Identifier half;
        public final net.minecraft.resources.Identifier halfBlinking;
        public final net.minecraft.resources.Identifier hardcoreFull;
        public final net.minecraft.resources.Identifier hardcoreFullBlinking;
        public final net.minecraft.resources.Identifier hardcoreHalf;
        public final net.minecraft.resources.Identifier hardcoreHalfBlinking;

        HeartType(String prefix) {
            this(heart(prefix, "full", "container"), heart(prefix, "full_blinking", "container_blinking"),
                    heart(prefix, "half", "container"), heart(prefix, "half_blinking", "container_blinking"),
                    heart(prefix, "hardcore_full", "container_hardcore"),
                    heart(prefix, "hardcore_full_blinking", "container_hardcore_blinking"),
                    heart(prefix, "hardcore_half", "container_hardcore"),
                    heart(prefix, "hardcore_half_blinking", "container_hardcore_blinking"));
        }

        /**
         * The game's own constructor, its eight sprites: a mod's enum mixin adds a constant through it (Overflowing
         * Bars' layer heart, D-314).
         */
        HeartType(net.minecraft.resources.Identifier full, net.minecraft.resources.Identifier fullBlinking,
                  net.minecraft.resources.Identifier half, net.minecraft.resources.Identifier halfBlinking,
                  net.minecraft.resources.Identifier hardcoreFull, net.minecraft.resources.Identifier hardcoreFullBlinking,
                  net.minecraft.resources.Identifier hardcoreHalf, net.minecraft.resources.Identifier hardcoreHalfBlinking) {
            this.full = full;
            this.fullBlinking = fullBlinking;
            this.half = half;
            this.halfBlinking = halfBlinking;
            this.hardcoreFull = hardcoreFull;
            this.hardcoreFullBlinking = hardcoreFullBlinking;
            this.hardcoreHalf = hardcoreHalf;
            this.hardcoreHalfBlinking = hardcoreHalfBlinking;
        }

        private static net.minecraft.resources.Identifier heart(String prefix, String name, String container) {
            return heart(prefix.equals("container") ? container : prefix + name);
        }

        private static net.minecraft.resources.Identifier heart(String name) {
            return net.minecraft.resources.Identifier.withDefaultNamespace("hud/heart/" + name);
        }

        /** The sprite for a heart: hardcore or not, half or whole, blinking or not. */
        public net.minecraft.resources.Identifier getSprite(boolean hardcore, boolean half, boolean blinking) {
            if (hardcore) {
                return half ? (blinking ? hardcoreHalfBlinking : hardcoreHalf)
                        : (blinking ? hardcoreFullBlinking : hardcoreFull);
            }
            return half ? (blinking ? halfBlinking : this.half) : (blinking ? fullBlinking : full);
        }

        /** The player's hearts: Kiln reads no effect here, so the normal ones. */
        public static HeartType forPlayer(net.minecraft.world.entity.player.Player player) {
            return NORMAL;
        }
    }

    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    private static final net.minecraft.resources.Identifier HOTBAR_SPRITE = net.minecraft.resources.Identifier.withDefaultNamespace("hud/hotbar");
    private static final net.minecraft.resources.Identifier HOTBAR_OFFHAND_LEFT_SPRITE = net.minecraft.resources.Identifier.withDefaultNamespace("hud/hotbar_offhand_left");
    private net.minecraft.util.RandomSource random;
    private net.minecraft.network.chat.Component overlayMessageString;
    private int overlayMessageTime;
    private int toolHighlightTimer;
    private net.minecraft.network.chat.Component title;
    private net.minecraft.network.chat.Component subtitle;
    public int displayHealth;
    private boolean canRenderCrosshairForSpectator(net.minecraft.world.phys.HitResult p0) { kiln.Missing.called("net.minecraft.client.gui.Hud.canRenderCrosshairForSpectator"); return false; }
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    public static enum ContextualInfo {
        EMPTY, EXPERIENCE, LOCATOR, JUMPABLE_VEHICLE;
    }
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    public void toggle() { kiln.Missing.called("net.minecraft.client.gui.Hud.toggle"); }
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    public static final int NUM_AIR_BUBBLES = 10;
    public static final int AIR_BUBBLE_POPPING_DURATION = 2;
    public void setNowPlaying(net.minecraft.network.chat.Component p0) { kiln.Missing.called("net.minecraft.client.gui.Hud.setNowPlaying"); }
    public net.minecraft.client.gui.components.BossHealthOverlay getBossOverlay() { kiln.Missing.called("net.minecraft.client.gui.Hud.getBossOverlay"); return null; }
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    public void extractDeferredSubtitles() { kiln.Missing.called("net.minecraft.client.gui.Hud.extractDeferredSubtitles"); }
    public net.minecraft.client.gui.components.spectator.SpectatorGui getSpectatorGui() { kiln.Missing.called("net.minecraft.client.gui.Hud.getSpectatorGui"); return null; }
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
}
