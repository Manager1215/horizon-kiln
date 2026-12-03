package kiln.proof.mixins;

/** What MissingCallMixin gives Slot besides its handler with no point: a mod's own interface, as a "duck" (D-331). */
public interface SlotDuck {
    int kiln$neverInjected();
}
