package net.minecraft.server.packs.repository;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Kiln's stand-in for {@code PackRepository}: the sources of packs and the packs they give, by id. Horizon loads the
 * game's packs itself; this keeps what the mods add (a source, which a mixin adds to {@code sources}) and what those
 * sources give when {@link #reload()} asks them, so a mod finds its own pack.
 */
public class PackRepository {
    private Set<RepositorySource> sources;
    private Map<String, Pack> available = new LinkedHashMap<>();
    private List<Pack> selected = new ArrayList<>();

    public PackRepository(RepositorySource... sources) {
        this.sources = java.util.Collections.unmodifiableSet(new LinkedHashSet<>(Arrays.asList(sources)));
    }

    public void reload() {
        Map<String, Pack> packs = discoverAvailable();
        available = packs;
        List<Pack> kept = new ArrayList<>();
        for (Pack pack : selected) {
            if (packs.containsValue(pack)) {
                kept.add(pack);
            }
        }
        selected = kept;
    }

    /**
     * The packs every source gives, by id, as the game asks them on a reload: a mod's mixin at its RETURN changes the
     * map (Global Packs adds its own sources' packs and makes the required ones required, D-305).
     */
    private Map<String, Pack> discoverAvailable() {
        Map<String, Pack> packs = new LinkedHashMap<>();
        for (RepositorySource source : sources) {
            source.loadPacks(pack -> {
                if (pack != null) {
                    packs.put(String.valueOf(pack.getId()), pack);
                }
            });
        }
        return packs;
    }

    public void setSelected(Collection<String> ids) {
        List<Pack> packs = new ArrayList<>();
        for (String id : ids) {
            Pack pack = available.get(id);
            if (pack != null) {
                packs.add(pack);
            }
        }
        selected = packs;
    }

    public boolean addPack(String id) {
        Pack pack = available.get(id);
        if (pack == null || selected.contains(pack)) {
            return false;
        }
        selected.add(pack);
        return true;
    }

    public boolean removePack(String id) {
        return selected.remove(available.get(id));
    }

    public Collection<String> getAvailableIds() {
        return new ArrayList<>(available.keySet());
    }

    public Collection<Pack> getAvailablePacks() {
        return new ArrayList<>(available.values());
    }

    public Collection<String> getSelectedIds() {
        List<String> ids = new ArrayList<>();
        for (Pack pack : selected) {
            ids.add(pack.getId());
        }
        return ids;
    }

    public Collection<Pack> getSelectedPacks() {
        return new ArrayList<>(selected);
    }

    public Pack getPack(String id) {
        return available.get(id);
    }

    public boolean isAvailable(String id) {
        return available.containsKey(id);
    }

    public boolean isSelected(String id) {
        return selected.contains(available.get(id));
    }

    public List<net.minecraft.server.packs.PackResources> openAllSelected() {
        List<net.minecraft.server.packs.PackResources> out = new ArrayList<>();
        for (Pack pack : selected) {
            java.util.stream.Stream<net.minecraft.server.packs.PackResources> resources = pack.open();
            if (resources != null) {
                resources.forEach(out::add);
            }
        }
        return out;
    }

    /** Kiln's own: the sources, for tests (the game's field is private). */
    public Set<RepositorySource> kiln$sources() {
        return sources;
    }
}
