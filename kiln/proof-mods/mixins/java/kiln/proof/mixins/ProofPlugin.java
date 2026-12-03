package kiln.proof.mixins;

import java.util.List;
import java.util.Set;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

/**
 * A mixin config's plugin: it says it was loaded, and refuses one of its config's two mixins. As it loads, it loads a
 * game class, as Sodium's, LibJF's and Kiwi's plugins do while Mixin prepares their configs (D-264).
 */
public final class ProofPlugin implements IMixinConfigPlugin {
    /** The package Mixin gave the plugin as it loaded it. */
    public static String loaded;
    /** The game class the plugin loaded as Mixin prepared its config, or why it couldn't. */
    public static String gameClass;

    /** The game class a thread the plugin started loaded while Mixin prepared, or why it couldn't. */
    public static volatile String threadClass;

    @Override
    public void onLoad(String mixinPackage) {
        loaded = mixinPackage;
        // A thread of the plugin's own loads a class as Mixin prepares, as C2ME's workers do (D-264): it must wait
        // for Mixin, not hold the class loads Mixin's preparing needs.
        Thread worker = new Thread(() -> {
            try {
                threadClass = Class.forName("net.minecraft.core.Direction", false,
                        ProofPlugin.class.getClassLoader()).getName();
            } catch (Throwable t) {
                threadClass = t.toString();
            }
        }, "kiln-proof-plugin-worker");
        worker.setDaemon(true);
        worker.start();
        try {
            Thread.sleep(300);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        try {
            gameClass = Class.forName("net.minecraft.network.chat.Component").getName();
        } catch (Throwable t) {
            gameClass = t.toString();
        }
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        return !mixinClassName.endsWith(".RefusedMixin");
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {}

    @Override
    public List<String> getMixins() {
        return null;
    }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {}

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {}
}
