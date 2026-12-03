import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.registry.FabricRegistryBuilder;
import net.fabricmc.fabric.api.event.registry.RegistryEntryAddedCallback;
import net.fabricmc.fabric.api.gamerule.v1.GameRuleEvents;
import net.fabricmc.fabric.api.particle.v1.FabricParticleTypes;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.gamerules.GameRule;
import net.minecraft.world.level.gamerules.GameRules;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;

/**
 * The Fabric API stand-ins of D-263, a line each for kiln/tests/fabric_stand_ins.rs: a registry's entry-added event and a
 * game rule's change event are there (they were null: five mods threw as they started), a mod's own registry is made
 * and put into the registry of registries, a particle type is made (null: three mods registered a provider for null),
 * and a method Kiln adds to an interface for a mixin is public (protected: a ClassFormatError). It runs as a source
 * file with kiln-runtime.jar and the libraries on the class path.
 */
public class FabricStandIns {
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void main(String[] args) throws Exception {
        // RegistryEntryAddedCallback.event(registry): listeners hear of entries added after, in order, with their ids.
        Registry<String> things = new MappedRegistry<>(ResourceKey.createRegistryKey(Identifier.parse("test:things")));
        Event<RegistryEntryAddedCallback<String>> added = RegistryEntryAddedCallback.event(things);
        List<String> heard = new ArrayList<>();
        added.register((rawId, id, value) -> heard.add(rawId + " " + id + " " + value));
        Registry.register(things, Identifier.parse("test:a"), "x");
        Registry.register(things, Identifier.parse("test:b"), "y");
        System.out.println("added " + heard + " same " + (RegistryEntryAddedCallback.event(things) == added));

        // GameRuleEvents.changeCallback(rule): the same event each time, and it takes listeners.
        GameRule<?> rule = null;
        for (Field f : GameRules.class.getFields()) {
            if (Modifier.isStatic(f.getModifiers()) && GameRule.class.isAssignableFrom(f.getType()) && f.get(null) != null) {
                rule = (GameRule<?>) f.get(null);
                break;
            }
        }
        Event<GameRuleEvents.ValueUpdate> change = (Event) GameRuleEvents.changeCallback(rule);
        change.register((value, server) -> {});
        System.out.println("rule " + (change != null && (Object) change == GameRuleEvents.changeCallback(rule)));

        // FabricRegistryBuilder.create(key): a registry of that key, in the registry of registries.
        ResourceKey<Registry<String>> key = ResourceKey.createRegistryKey(Identifier.parse("test:made"));
        MappedRegistry<String> made = FabricRegistryBuilder.create(key).buildAndRegister();
        Registry.register(made, Identifier.parse("test:one"), "1");
        System.out.println("registry " + made.key().identifier() + " " + made.containsKey(Identifier.parse("test:one"))
                + " root " + (BuiltInRegistries.REGISTRY.getOptional(key.identifier()).orElse(null) == made));

        // FabricParticleTypes: made, not null, and one that can be registered and found by its id.
        var simple = FabricParticleTypes.simple(true);
        Registry.register(BuiltInRegistries.PARTICLE_TYPE, Identifier.parse("test:spark"), simple);
        System.out.println("particle " + (simple != null) + " " + simple.getOverrideLimiter() + " "
                + BuiltInRegistries.PARTICLE_TYPE.getKey(simple) + " " + (FabricParticleTypes.simple() != null));

        // A method or field Kiln adds to an interface for a mixin: public, so the class loads.
        ClassNode itf = new ClassNode();
        itf.version = Opcodes.V21;
        itf.access = Opcodes.ACC_PUBLIC | Opcodes.ACC_INTERFACE | Opcodes.ACC_ABSTRACT;
        itf.name = "test/Added";
        itf.superName = "java/lang/Object";
        Class<?> standIns = Class.forName("kiln.MixinStandIns");
        Method addMethod = standIns.getDeclaredMethod("addMethod", ClassNode.class, String.class, String.class, int.class,
                List.class, String.class);
        addMethod.setAccessible(true);
        addMethod.invoke(null, itf, "containsAnyLiquid", "()Z", 0, new ArrayList<String>(), "test");
        Method addField = standIns.getDeclaredMethod("addField", ClassNode.class, String.class, String.class,
                boolean.class, List.class, String.class);
        addField.setAccessible(true);
        addField.invoke(null, itf, "LOG", "Ljava/lang/Object;", true, new ArrayList<String>(), "test");
        ClassWriter w = new ClassWriter(0);
        itf.accept(w);
        class Loader extends ClassLoader {
            Class<?> define(byte[] b) {
                return defineClass("test.Added", b, 0, b.length);
            }
        }
        Class<?> loaded = new Loader().define(w.toByteArray());
        System.out.println("interface " + Modifier.toString(loaded.getDeclaredMethod("containsAnyLiquid").getModifiers())
                + " / " + Modifier.toString(loaded.getDeclaredField("LOG").getModifiers()));
    }
}
