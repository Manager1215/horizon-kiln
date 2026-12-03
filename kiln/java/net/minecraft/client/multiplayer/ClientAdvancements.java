package net.minecraft.client.multiplayer;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementNode;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.advancements.AdvancementRequirements;
import net.minecraft.advancements.AdvancementRewards;
import net.minecraft.advancements.AdvancementTree;
import net.minecraft.advancements.AdvancementType;
import net.minecraft.advancements.DisplayInfo;
import net.minecraft.client.gui.components.toasts.AdvancementToast;
import net.minecraft.core.ClientAsset;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStackTemplate;

/**
 * Kiln's stand-in for {@code ClientAdvancements}: the player's advancements in this world. The game sends the tree,
 * each advancement's display, requirements and the criteria granted (an {@code advt} line, D-333),
 * again whenever they may have changed, and each one made ({@code adv}); the screen listening (a mod's advancements
 * screen) hears each change. Recipe advancements are left out. An advancement made since the last rows, with a toast
 * in its display, is given to the client's toasts as an {@link AdvancementToast}, as vanilla's update does (the game
 * shows its own; a mod that takes the toasts over gets it, D-337); the first rows of a world give none, as vanilla's
 * first update.
 */
public class ClientAdvancements {
    private static final AdvancementProgress DONE = new AdvancementProgress(true);
    private final AdvancementTree tree = new AdvancementTree();
    private final Map<AdvancementHolder, AdvancementProgress> progress = new LinkedHashMap<>();
    /** The advancements' ids the tree was made of, in order. */
    private List<String> treeIds = List.of();
    private Listener listener;
    private AdvancementHolder selectedTab;
    /** The advancements made as the last rows said; null before the first rows. */
    private Set<Identifier> made;

    public Map<AdvancementHolder, AdvancementProgress> progress() {
        return Collections.unmodifiableMap(progress);
    }

    public AdvancementTree tree() {
        return tree;
    }

    public AdvancementHolder get(Identifier id) {
        AdvancementNode node = tree.get(id);
        if (node != null) {
            return node.holder();
        }
        AdvancementHolder holder = new AdvancementHolder(id);
        return progress.containsKey(holder) ? holder : null;
    }

    /** The tab shown; {@code tellServer} would tell the server it was seen (Kiln's game has no such message). */
    public void setSelectedTab(AdvancementHolder tab, boolean tellServer) {
        if (tab != selectedTab) {
            selectedTab = tab;
            if (listener != null) {
                listener.onSelectedTabChanged(tab);
            }
        }
    }

    /** The screen that hears the changes, told at once of what there is. */
    public void setListener(Listener listener) {
        this.listener = listener;
        if (listener != null) {
            listener.onAdvancementsUpdated();
            listener.onSelectedTabChanged(selectedTab);
        }
    }

    /** Kiln's own: the player made the advancement {@code id} (its progress the tree's when the game sent it). */
    public void kiln$done(String id) {
        Identifier name = Identifier.parse(id);
        AdvancementNode node = tree.get(name);
        if (node == null) {
            progress.putIfAbsent(new AdvancementHolder(name), DONE);
        }
    }

    /**
     * Kiln's own: an {@code advt} line's fields (the command first), each advancement of the tree its field count and
     * then its fields: the tree made again if its advancements changed, progress set.
     */
    public void kiln$tree(String[] line) {
        List<String[]> came = new ArrayList<>();
        for (int at = 1; at < line.length; ) {
            int count = Integer.parseInt(line[at]);
            came.add(java.util.Arrays.copyOfRange(line, at + 1, at + 1 + count));
            at += 1 + count;
        }
        List<String> ids = new ArrayList<>();
        for (String[] f : came) {
            ids.add(f[0]);
        }
        if (!ids.equals(treeIds)) {
            List<AdvancementHolder> holders = new ArrayList<>();
            for (String[] f : came) {
                try {
                    holders.add(holder(f));
                } catch (RuntimeException e) {
                    kiln.Native.log("Kiln: the game's advancement " + f[0] + " can't be read: " + e);
                }
            }
            if (listener != null && !treeIds.isEmpty()) {
                listener.onAdvancementsCleared();
            }
            tree.clear();
            progress.clear();
            tree.addAll(holders);
            treeIds = ids;
            int roots = 0;
            for (AdvancementNode root : tree.roots()) {
                roots++;
            }
            kiln.Native.log("Kiln: the game's advancement tree: " + tree.nodes().size() + " advancements, " + roots
                    + " roots (D-333)");
            if (selectedTab != null && tree.get(selectedTab) == null) {
                selectedTab = null;
            }
        }
        for (String[] f : came) {
            AdvancementNode node = tree.get(Identifier.parse(f[0]));
            if (node == null) {
                continue;
            }
            AdvancementProgress p = progress.computeIfAbsent(node.holder(), h -> new AdvancementProgress());
            p.update(node.advancement().requirements());
            p.kiln$granted(strings(f[3]));
        }
        toastNewlyMade();
        if (listener != null) {
            listener.onAdvancementsUpdated();
        }
    }

    /** The advancements made since the last rows, each with a toast in its display, to the client's toasts. */
    private void toastNewlyMade() {
        Set<Identifier> now = new LinkedHashSet<>();
        for (Map.Entry<AdvancementHolder, AdvancementProgress> e : progress.entrySet()) {
            if (e.getValue().isDone()) {
                now.add(e.getKey().id());
            }
        }
        Set<Identifier> before = made;
        made = now;
        if (before == null) {
            return;
        }
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
        for (Identifier id : now) {
            AdvancementNode node = before.contains(id) ? null : tree.get(id);
            if (node == null || node.advancement().display().map(d -> !d.showToast()).orElse(true)) {
                continue;
            }
            try {
                mc.gui.toastManager.addToast(new AdvancementToast(node.holder()));
            } catch (RuntimeException | LinkageError e) {
                kiln.Native.log("Kiln: the toast of the advancement " + id + " failed: " + e);
            }
        }
    }

    /** One row's advancement (horizon.rs {@code advancement_row} says the fields). */
    private static AdvancementHolder holder(String[] f) {
        Identifier id = Identifier.parse(f[0]);
        Optional<Identifier> parent = f[1].isEmpty() ? Optional.empty() : Optional.of(Identifier.parse(f[1]));
        List<List<String>> groups = new ArrayList<>();
        for (JsonElement g : JsonParser.parseString(f[2]).getAsJsonArray()) {
            List<String> group = new ArrayList<>();
            g.getAsJsonArray().forEach(c -> group.add(c.getAsString()));
            groups.add(List.copyOf(group));
        }
        Optional<DisplayInfo> display = Optional.empty();
        if (f.length >= 12) {
            Optional<ClientAsset.ResourceTexture> background = Optional.empty();
            if (!f[10].isEmpty()) {
                Identifier asset = Identifier.parse(f[10]);
                background = Optional.of(new ClientAsset.ResourceTexture(asset,
                        asset.withPath(p -> "textures/" + p + ".png")));
            }
            String flags = f[11];
            display = Optional.of(new DisplayInfo(new ItemStackTemplate(Item.kiln$byId(f[4])),
                    kiln.ChatJson.component(f[5], f[6]), kiln.ChatJson.component(f[7], f[8]), background,
                    AdvancementType.kiln$named(f[9]), flag(flags, 0), flag(flags, 1), flag(flags, 2)));
        }
        Advancement advancement = new Advancement(parent, display, AdvancementRewards.EMPTY, Map.of(),
                new AdvancementRequirements(List.copyOf(groups)), false, Optional.empty());
        return new AdvancementHolder(id, advancement);
    }

    private static boolean flag(String flags, int i) {
        return flags.length() > i && flags.charAt(i) == '1';
    }

    private static Set<String> strings(String json) {
        Set<String> out = new LinkedHashSet<>();
        try {
            JsonParser.parseString(json).getAsJsonArray().forEach(e -> out.add(e.getAsString()));
        } catch (RuntimeException e) {
            // None granted, as the game said nothing readable.
        }
        return out;
    }

    public static interface Listener {
        void onAdvancementsUpdated();

        void onAdvancementsCleared();

        void onSelectedTabChanged(AdvancementHolder tab);
    }
}
