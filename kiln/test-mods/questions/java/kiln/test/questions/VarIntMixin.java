package kiln.test.questions;

import net.minecraft.network.VarInt;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;

/** As Krypton's: the VarInt's size counted another way (by its leading zeros), the same answer. */
@Mixin(VarInt.class)
public class VarIntMixin {
    /**
     * @author Kiln's tests
     * @reason Krypton's shape: an overwrite of the size
     */
    @Overwrite
    public static int getByteSize(int value) {
        int bits = 32 - Integer.numberOfLeadingZeros(value);
        return Math.max(1, (bits + 6) / 7);
    }
}
