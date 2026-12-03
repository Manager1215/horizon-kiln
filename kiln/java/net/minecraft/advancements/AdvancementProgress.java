package net.minecraft.advancements;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.network.chat.Component;

/**
 * Kiln's stand-in for {@code AdvancementProgress}: the player's criteria of one advancement, done or not, and its
 * requirements (D-333: the game's {@code advt} line). An advancement Kiln knows only as made (no tree from the game)
 * is done with no criteria.
 */
public class AdvancementProgress implements Comparable<AdvancementProgress> {
    private final boolean made;
    private AdvancementRequirements requirements = AdvancementRequirements.EMPTY;
    private final Map<String, CriterionProgress> criteria = new LinkedHashMap<>();

    public AdvancementProgress() {
        this(false);
    }

    /** Kiln's: one made ({@code done}), its criteria unknown. */
    public AdvancementProgress(boolean done) {
        this.made = done;
    }

    /** The advancement's requirements: its criteria, those not met kept, others dropped. */
    public void update(AdvancementRequirements requirements) {
        this.requirements = requirements;
        criteria.keySet().retainAll(requirements.names());
        for (String name : requirements.names()) {
            criteria.computeIfAbsent(name, n -> new CriterionProgress());
        }
    }

    /** Kiln's own: the criteria granted now are {@code granted}, as the game says. */
    public void kiln$granted(java.util.Collection<String> granted) {
        for (Map.Entry<String, CriterionProgress> e : criteria.entrySet()) {
            boolean now = granted.contains(e.getKey());
            if (now && !e.getValue().isDone()) {
                e.getValue().grant();
            } else if (!now && e.getValue().isDone()) {
                e.getValue().revoke();
            }
        }
    }

    private boolean done(String name) {
        CriterionProgress c = criteria.get(name);
        return c != null && c.isDone();
    }

    public boolean isDone() {
        return made || requirements.test(this::done);
    }

    public boolean hasProgress() {
        return made || criteria.values().stream().anyMatch(CriterionProgress::isDone);
    }

    public CriterionProgress getCriterion(String name) {
        return criteria.get(name);
    }

    /** The share of the requirement groups met, 0 to 1. */
    public float getPercent() {
        if (made) {
            return 1.0F;
        }
        int size = requirements.size();
        return size == 0 ? 0.0F : (float) requirements.count(this::done) / size;
    }

    /** {@code advancements.progress} with the groups met and their count; none for an advancement of one group. */
    public Component getProgressText() {
        int size = requirements.size();
        if (size <= 1) {
            return null;
        }
        return Component.translatable("advancements.progress", requirements.count(this::done), size);
    }

    public Iterable<String> getRemainingCriteria() {
        List<String> left = new ArrayList<>();
        criteria.forEach((name, c) -> {
            if (!c.isDone()) {
                left.add(name);
            }
        });
        return left;
    }

    public Iterable<String> getCompletedCriteria() {
        List<String> got = new ArrayList<>();
        criteria.forEach((name, c) -> {
            if (c.isDone()) {
                got.add(name);
            }
        });
        return got;
    }

    @Override
    public int compareTo(AdvancementProgress o) {
        return Boolean.compare(isDone(), o.isDone());
    }
}
