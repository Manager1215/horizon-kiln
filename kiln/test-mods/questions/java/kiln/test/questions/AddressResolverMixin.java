package kiln.test.questions;

import java.net.InetAddress;
import java.net.UnknownHostException;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.client.multiplayer.resolver.ServerAddressResolver;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** As Fast IP Ping's: a literal address keeps its text as its host name, so nothing looks it up backwards. */
@Mixin(ServerAddressResolver.class)
public interface AddressResolverMixin {
    @ModifyVariable(method = "lambda$static$0", at = @At(value = "INVOKE_ASSIGN",
            target = "Ljava/net/InetAddress;getByName(Ljava/lang/String;)Ljava/net/InetAddress;", shift = At.Shift.AFTER),
            remap = false)
    private static InetAddress kiln$literal(InetAddress resolved, ServerAddress address) {
        try {
            return InetAddress.getByAddress(address.getHost(), resolved.getAddress());
        } catch (UnknownHostException e) {
            return resolved;
        }
    }
}
