package net.minecraft.client.multiplayer;

import java.nio.file.Path;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import net.minecraft.world.entity.player.ProfileKeyPair;

/** Kiln's stand-in: the game's manager of a chat key pair, which Kiln has none of (no account): the empty one (D-359). */
public interface ProfileKeyPairManager {
    ProfileKeyPairManager EMPTY_KEY_MANAGER = new ProfileKeyPairManager() {
        @Override
        public CompletableFuture<Optional<ProfileKeyPair>> prepareKeyPair() {
            return CompletableFuture.completedFuture(Optional.empty());
        }

        @Override
        public boolean shouldRefreshKeyPair() {
            return false;
        }
    };

    static ProfileKeyPairManager create(com.mojang.authlib.minecraft.UserApiService service, net.minecraft.client.User user,
            Path folder) {
        return EMPTY_KEY_MANAGER;
    }

    CompletableFuture<Optional<ProfileKeyPair>> prepareKeyPair();

    boolean shouldRefreshKeyPair();
}
