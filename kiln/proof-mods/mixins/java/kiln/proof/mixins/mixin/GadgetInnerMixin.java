package kiln.proof.mixins.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import java.util.function.UnaryOperator;
import kiln.proof.mixins.Gadget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * An anonymous class in a mixin's handler: Mixin copies it next to the target as {@code Gadget$Anonymous$...}, a class
 * with no file that it makes when the class loader asks (C2ME's mixins into Block and Minecraft have such classes).
 */
@Mixin(Gadget.class)
public abstract class GadgetInnerMixin {
    @ModifyReturnValue(method = "named", at = @At("RETURN"))
    private String kiln$bracketed(String original) {
        UnaryOperator<String> bracket = new UnaryOperator<>() {
            @Override
            public String apply(String s) {
                return "<" + s + ">";
            }
        };
        return bracket.apply(original);
    }
}
