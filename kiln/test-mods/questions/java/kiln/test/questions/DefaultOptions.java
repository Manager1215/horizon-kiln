package kiln.test.questions;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;

/** A language adapter that works in its constructor, as YOSBR's: config/defaults/options.txt to the game folder's. */
public class DefaultOptions {
    public DefaultOptions() throws IOException {
        Path defaults = FabricLoader.getInstance().getConfigDir().resolve("defaults/options.txt");
        Path options = FabricLoader.getInstance().getGameDir().resolve("options.txt");
        if (Files.isRegularFile(defaults) && !Files.exists(options)) {
            Files.copy(defaults, options);
        }
    }
}
