package kiln;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.objectweb.asm.Handle;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

/**
 * An injector whose point Kiln's stand-in hasn't got is left out alone, not its whole mixin (D-331). A stand-in's
 * method holds Kiln's code, not the game's: a call, a field or a constant the game's method has may not be there, and
 * Mixin, finding fewer points than an injector requires (its {@code require}, or its config's
 * {@code injectors.defaultRequire}), stops the whole mixin. With it went what the rest of the mixin gives the class:
 * its interfaces (a mod's "duck" the mod's own code casts the class to: Smooth Scroll's {@code HudDuck}), its
 * {@code @Unique} fields and methods, its accessors and its other injectors. So every injector of a mixin class is read
 * as requiring no point ({@link #relax}, as Mixin reads the class), and once Mixin has applied a class, a handler that
 * went in nowhere is said in Kiln's log and taken out of the class ({@link #unused}). An injector that finds its point but doesn't fit it (a
 * wrong descriptor, a local it can't capture) still fails its mixin as before ({@link MixinErrors}).
 */
final class MixinPoints {
    private static final String MIXIN = "Lorg/spongepowered/asm/mixin/Mixin;";
    private static final String MERGED = "Lorg/spongepowered/asm/mixin/transformer/meta/MixinMerged;";
    private static final String SPONGE = "Lorg/spongepowered/asm/mixin/injection/";
    private static final String EXTRAS = "Lcom/llamalad7/mixinextras/injector/";
    /** The injectors' annotations: Mixin's and MixinExtras', each with a {@code require}. */
    private static final Set<String> INJECTORS = Set.of(SPONGE + "Inject;", SPONGE + "Redirect;",
            SPONGE + "ModifyArg;", SPONGE + "ModifyArgs;", SPONGE + "ModifyVariable;", SPONGE + "ModifyConstant;",
            EXTRAS + "ModifyExpressionValue;", EXTRAS + "ModifyReceiver;", EXTRAS + "ModifyReturnValue;",
            EXTRAS + "WrapWithCondition;", EXTRAS + "v2/WrapWithCondition;", EXTRAS + "wrapoperation/WrapOperation;",
            EXTRAS + "wrapmethod/WrapMethod;");

    private MixinPoints() {}

    /** A mixin class's injectors, made to require no point (each its own {@code require = 0}); other classes kept. */
    static void relax(ClassNode node) {
        if (annotation(node.invisibleAnnotations, MIXIN) == null && annotation(node.visibleAnnotations, MIXIN) == null) {
            return;
        }
        for (MethodNode m : node.methods) {
            for (List<AnnotationNode> list : List.of(nonNull(m.visibleAnnotations), nonNull(m.invisibleAnnotations))) {
                for (AnnotationNode a : list) {
                    if (INJECTORS.contains(a.desc)) {
                        require(a);
                    }
                }
            }
        }
    }

    private static void require(AnnotationNode a) {
        if (a.values == null) {
            a.values = new ArrayList<>();
        }
        for (int i = 0; i + 1 < a.values.size(); i += 2) {
            if ("require".equals(a.values.get(i))) {
                a.values.set(i + 1, 0);
                return;
            }
        }
        a.values.add("require");
        a.values.add(0);
    }

    /**
     * The handlers of {@code mixins} that went into nothing of {@code target} (as Mixin applied it), taken out of
     * {@code target}: per mixin, its name for Kiln's log and its handlers' own names. A handler goes in when the class's code calls it (Mixin merges
     * it under a name of its own, {@code handler$zcp000$mod$name}, and calls it at each point); one with no point is
     * never called.
     */
    static List<String[]> unused(ClassNode target, List<IMixinInfo> mixins) {
        Set<String> called = new java.util.HashSet<>();
        for (MethodNode m : target.methods) {
            if (m.instructions == null) {
                continue;
            }
            for (AbstractInsnNode insn : m.instructions) {
                if (insn instanceof MethodInsnNode call && call.owner.equals(target.name)) {
                    called.add(call.name);
                } else if (insn instanceof InvokeDynamicInsnNode indy) {
                    for (Object arg : indy.bsmArgs) {
                        if (arg instanceof Handle h && h.getOwner().equals(target.name)) {
                            called.add(h.getName());
                        }
                    }
                }
            }
        }
        List<String[]> unused = new ArrayList<>();
        for (IMixinInfo info : mixins) {
            ClassNode mixin;
            try {
                mixin = info.getClassNode(0);
            } catch (RuntimeException e) {
                continue;
            }
            if (mixin == null) {
                continue;
            }
            List<String> idle = new ArrayList<>();
            for (MethodNode handler : mixin.methods) {
                if (!injector(handler)) {
                    continue;
                }
                // Mixin's name keeps only the handler's last part ({@code kiln$touched}: {@code ...$touched}).
                String last = handler.name.substring(handler.name.lastIndexOf('$') + 1);
                boolean in = false;
                for (MethodNode m : target.methods) {
                    if ((m.name.equals(handler.name) || m.name.endsWith("$" + last))
                            && merged(m, info.getClassName()) && called.contains(m.name)) {
                        in = true;
                        break;
                    }
                }
                if (!in) {
                    idle.add(handler.name);
                    // Never called, it leaves the class too: its code may name a library class the game has and
                    // Kiln hasn't, which the class's verifier loads (an exception it catches: ModernFix's narrator
                    // handler catches text2speech's InitializeException, and Minecraft's GameNarrator failed to load).
                    target.methods.removeIf(m -> (m.name.equals(handler.name) || m.name.endsWith("$" + last))
                            && merged(m, info.getClassName()));
                }
            }
            if (!idle.isEmpty()) {
                unused.add(new String[] {MixinErrors.who(info), String.join(", ", idle)});
            }
        }
        return unused;
    }

    private static boolean injector(MethodNode m) {
        for (List<AnnotationNode> list : List.of(nonNull(m.visibleAnnotations), nonNull(m.invisibleAnnotations))) {
            for (AnnotationNode a : list) {
                if (INJECTORS.contains(a.desc)) {
                    return true;
                }
            }
        }
        return false;
    }

    /** Whether Mixin merged {@code m} from the mixin {@code mixinClass} (dotted). */
    private static boolean merged(MethodNode m, String mixinClass) {
        AnnotationNode a = annotation(m.visibleAnnotations, MERGED);
        if (a == null) {
            a = annotation(m.invisibleAnnotations, MERGED);
        }
        if (a == null || a.values == null) {
            return false;
        }
        for (int i = 0; i + 1 < a.values.size(); i += 2) {
            if ("mixin".equals(a.values.get(i))) {
                return mixinClass.equals(a.values.get(i + 1));
            }
        }
        return false;
    }

    private static AnnotationNode annotation(List<AnnotationNode> list, String desc) {
        if (list != null) {
            for (AnnotationNode a : list) {
                if (desc.equals(a.desc)) {
                    return a;
                }
            }
        }
        return null;
    }

    private static List<AnnotationNode> nonNull(List<AnnotationNode> list) {
        return list == null ? List.of() : list;
    }
}
