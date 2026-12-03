package kiln.proof.mixins;

/** What MissingShadowMixin would add to every slot, if Kiln applied it. */
public interface SlotTag {
    int kiln$tag();

    /** Whether the static logger the mixin shadows (and Kiln adds) has a logger. */
    boolean kiln$logs();
}
