package net.minecraft.advancements;

import java.time.Instant;

/** Kiln's stand-in for {@code CriterionProgress}: whether a criterion is done, and since when (D-333). */
public class CriterionProgress {
    private Instant obtained;

    public CriterionProgress() {}

    public CriterionProgress(Instant obtained) {
        this.obtained = obtained;
    }

    public boolean isDone() {
        return obtained != null;
    }

    public void grant() {
        obtained = Instant.now();
    }

    public void revoke() {
        obtained = null;
    }

    public Instant getObtained() {
        return obtained;
    }
}
