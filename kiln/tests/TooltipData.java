import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraft.client.resources.language.LanguageManager;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.ItemStackWithSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.SuspiciousStewEffects;
import net.minecraft.world.level.storage.TagValueOutput;

/**
 * What the client tooltip and key mods read (D-251), through Kiln's stand-ins: a suspicious stew's effects (Stew
 * Detective), a stack's components written as NBT with Kiln's registries (Nbt Display), a stack's size in binary NBT
 * (Visual Data Size), the game's languages (Random Language). A line each, for kiln/tests/tooltip_data.rs:
 * {@code java -cp kiln-runtime.jar TooltipData.java}.
 */
public class TooltipData {
    static ItemStack stack(String json) {
        return ItemStack.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(json)).getOrThrow();
    }

    public static void main(String[] args) throws Exception {
        ItemStack stew = stack("{\"id\":\"minecraft:suspicious_stew\",\"count\":1,\"components\":"
                + "{\"minecraft:suspicious_stew_effects\":[{\"id\":\"minecraft:night_vision\",\"duration\":100},"
                + "{\"id\":\"minecraft:weakness\"}]}}");
        SuspiciousStewEffects effects = stew.get(DataComponents.SUSPICIOUS_STEW_EFFECTS);
        StringBuilder line = new StringBuilder("stew");
        for (SuspiciousStewEffects.Entry e : effects.effects()) {
            line.append(' ').append(BuiltInRegistries.MOB_EFFECT.getKey(e.effect().value())).append('/')
                    .append(e.duration()).append('/').append(e.effect().value().getDescriptionId());
        }
        System.out.println(line);

        ItemStack sword = stack("{\"id\":\"minecraft:diamond_sword\",\"count\":1,\"components\":"
                + "{\"minecraft:repair_cost\":7,\"minecraft:custom_name\":\"Kiln\"}}");
        DataComponentPatch patch = sword.getComponentsPatch();
        Tag nbt = DataComponentPatch.CODEC.encodeStart(RegistryAccess.KILN.createSerializationContext(NbtOps.INSTANCE),
                patch).result().orElseThrow();
        System.out.println("patch " + nbt);

        ProblemReporter.Collector problems = new ProblemReporter.Collector(() -> "item");
        TagValueOutput output = TagValueOutput.createWithContext(problems, RegistryAccess.KILN);
        output.store(ItemStack.MAP_CODEC, sword);
        CompoundTag whole = output.buildResult();
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        NbtIo.write(whole, new DataOutputStream(bytes));
        CompoundTag back = NbtIo.read(new DataInputStream(new ByteArrayInputStream(bytes.toByteArray())));
        TagValueOutput slotted = TagValueOutput.createWithContext(problems, RegistryAccess.KILN);
        slotted.store("slot", ItemStackWithSlot.CODEC, new ItemStackWithSlot(0, sword));
        ByteArrayOutputStream slot = new ByteArrayOutputStream();
        slotted.buildResult().get("slot").write(new DataOutputStream(slot));
        System.out.println("size " + bytes.size() + " " + back.equals(whole) + " " + whole.values().size() + " "
                + slot.size() + " " + problems.isEmpty() + " '" + problems.getReport() + "'");

        Path resources = Files.createTempDirectory("kiln-languages");
        Files.createDirectories(resources.resolve("assets"));
        Files.writeString(resources.resolve("assets/pack.mcmeta"), "{\"language\":{"
                + "\"en_us\":{\"name\":\"English\",\"region\":\"US\",\"bidirectional\":false},"
                + "\"fr_fr\":{\"name\":\"Français\",\"region\":\"France\",\"bidirectional\":false},"
                + "\"ar_sa\":{\"name\":\"العربية\",\"region\":\"x\","
                + "\"bidirectional\":true}}}");
        System.setProperty("kiln.resources", resources.toString());
        LanguageManager languages = new LanguageManager();
        System.out.println("languages " + languages.getLanguages().keySet() + " "
                + languages.getLanguage("fr_fr").toComponent().getString() + " "
                + languages.getLanguage("ar_sa").bidirectional() + " " + languages.getLanguage(null));
    }
}
