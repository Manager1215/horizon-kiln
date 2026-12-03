import java.io.FileDescriptor;
import java.io.FileOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.objects.PlayerSprite;
import net.minecraft.util.ArrayListDeque;
import net.minecraft.world.item.component.ResolvableProfile;

/**
 * Kiln's chat stand-ins as the mods' mixins find them (D-307), for kiln/tests/chat_look.rs: what kiln.ChatLook sees of
 * a chat no mod changed (the game's own: nothing to send), a received message that goes back to Horizon's chat only
 * when changed, a player's head as the game's JSON, the anonymous class Chat Heads targets, and the sent messages'
 * deque. It runs as a source file with kiln-runtime.jar on the class path; {@code Host.main} isn't running, so its
 * output is set here. Lines starting {@code kiln-test } are the checks; the others are replies to Kiln's Rust.
 */
public class ChatLookTest {
    public static void main(String[] args) throws Exception {
        var out = Class.forName("kiln.Host").getDeclaredField("out");
        out.setAccessible(true);
        out.set(null, new PrintStream(new FileOutputStream(FileDescriptor.out), true, StandardCharsets.UTF_8));
        var look = Class.forName("kiln.ChatLook").getDeclaredMethod("look", net.minecraft.client.Minecraft.class);
        look.setAccessible(true);
        @SuppressWarnings("unchecked")
        Map<String, String> seen = new TreeMap<>((Map<String, String>) look.invoke(null, (Object) null));
        seen.forEach((key, value) -> System.out.println("kiln-test look " + key + " [" + value + "]"));

        // A message from Horizon's chat, unchanged: nothing goes back (no reply); a mod's line goes as a chat reply.
        ChatComponent chat = new ChatComponent(null);
        chat.kiln$received(Component.literal("from the game"), 7);
        chat.addClientSystemMessage(Component.literal("a mod's line"));
        System.out.println("kiln-test lines " + chat.trimmedMessages.size() + " "
                + chat.trimmedMessages.get(0).parent().content().getString() + " / "
                + chat.trimmedMessages.get(1).parent().content().getString());
        for (int i = 0; i < 120; i++) {
            chat.addClientSystemMessage(Component.literal("line " + i));
        }
        System.out.println("kiln-test kept " + chat.trimmedMessages.size() + " " + chat.kiln$limits()[0]);

        // A player's head, as Chat Heads makes one: Horizon's text draws it.
        Component head = Component.object(new PlayerSprite(ResolvableProfile.createUnresolved("Steve"), true));
        System.out.println("kiln-test head " + head.kiln$json());

        // The anonymous class the game's ChatComponent has first is its line consumer (Chat Heads' target).
        Class<?> first = Class.forName("net.minecraft.client.gui.components.ChatComponent$1");
        System.out.println("kiln-test first " + ChatComponent.LineConsumer.class.isAssignableFrom(first));

        ArrayListDeque<String> sent = chat.getRecentChat();
        for (int i = 0; i < 250; i++) {
            chat.addRecentChat("sent " + i);
        }
        chat.addRecentChat("sent 249");
        System.out.println("kiln-test recent " + sent.size() + " " + sent.peekFirst() + " " + sent.peekLast());
    }
}
