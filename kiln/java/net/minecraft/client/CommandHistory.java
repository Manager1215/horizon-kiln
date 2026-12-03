package net.minecraft.client;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collection;
import net.minecraft.util.ArrayListDeque;

/**
 * Kiln's stand-in for {@code CommandHistory}: the commands the player sent, the last 50, read from the game folder's
 * {@code command_history.txt} when it is there (the check mods' mixins hook: Chat Patches', D-354). Horizon keeps
 * and saves its own history; Kiln's is kept in memory and never written.
 */
public class CommandHistory {
    private static final int MAX_PERSISTED_COMMAND_HISTORY = 50;
    private final Path commandsPath;
    private final ArrayListDeque<String> lastCommands = new ArrayListDeque<>(MAX_PERSISTED_COMMAND_HISTORY);

    public CommandHistory(Path gameFolder) {
        this.commandsPath = gameFolder.resolve("command_history.txt");
        if (Files.exists(this.commandsPath)) {
            try {
                for (String line : Files.readAllLines(this.commandsPath, StandardCharsets.UTF_8)) {
                    addCommand(line);
                }
            } catch (IOException e) {
                kiln.Native.log("Kiln can't read the command history: " + e);
            }
        }
    }

    public void addCommand(String command) {
        if (!command.equals(lastCommands.peekLast())) {
            if (lastCommands.size() >= MAX_PERSISTED_COMMAND_HISTORY) {
                lastCommands.removeFirst();
            }
            lastCommands.addLast(command);
        }
    }

    public Collection<String> history() {
        return lastCommands;
    }
}
