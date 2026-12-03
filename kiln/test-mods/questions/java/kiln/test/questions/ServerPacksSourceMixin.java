package kiln.test.questions;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Optional;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackSelectionConfig;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.PathPackResources;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.RepositorySource;
import net.minecraft.server.packs.repository.ServerPacksSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * As Global Packs': a world's repository gets a source of the mod's own, which gives every folder pack under
 * {@code global_packs/required_data} (in the game folder) as a required pack.
 */
@Mixin(ServerPacksSource.class)
public class ServerPacksSourceMixin {
    @ModifyArg(method = "createPackRepository", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/packs/repository/PackRepository;<init>([Lnet/minecraft/server/packs/repository/RepositorySource;)V"))
    private static RepositorySource[] kiln$global(RepositorySource[] sources) {
        RepositorySource[] more = Arrays.copyOf(sources, sources.length + 1);
        more[sources.length] = packs -> {
            Path folder = Path.of("global_packs/required_data");
            try (var listed = Files.list(folder)) {
                listed.filter(Files::isDirectory).sorted().forEach(path -> {
                    String name = path.getFileName().toString();
                    Pack pack = Pack.readMetaAndCreate(
                            new PackLocationInfo("global/" + name, Component.literal(name), null, Optional.empty()),
                            new PathPackResources.PathResourcesSupplier(path), PackType.SERVER_DATA,
                            new PackSelectionConfig(true, Pack.Position.TOP, false));
                    if (pack != null) {
                        packs.accept(pack);
                    }
                });
            } catch (java.io.IOException e) {
                // No folder: no packs.
            }
        };
        return more;
    }
}
