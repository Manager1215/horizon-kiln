// Kiln's stand-in (moved out of kiln/java-gen, D-314): the generated members, and the rule's default value, which
// KilnGameRules sets for Fabric's GameRuleBuilder (D-272) and a mod reads back; generating the class again lost the field.

package net.minecraft.world.level.gamerules;

public class GameRule<T> implements net.minecraft.world.flag.FeatureElement {
    public T defaultValue;
    /** The game's name of one of its own rules ({@code minecraft:keep_inventory}); null for a mod's. */
    public String kiln$id;
    public GameRule(net.minecraft.world.level.gamerules.GameRuleCategory p0, net.minecraft.world.level.gamerules.GameRuleType p1, com.mojang.brigadier.arguments.ArgumentType<T> p2, net.minecraft.world.level.gamerules.GameRules.VisitorCaller<T> p3, com.mojang.serialization.Codec<T> p4, java.util.function.ToIntFunction<T> p5, T p6, net.minecraft.world.flag.FeatureFlagSet p7) { this.defaultValue = p6; }
    public java.lang.String id() { kiln.Missing.called("net.minecraft.world.level.gamerules.GameRule.id"); return null; }
    public net.minecraft.resources.Identifier getIdentifier() { kiln.Missing.called("net.minecraft.world.level.gamerules.GameRule.getIdentifier"); return null; }
    public net.minecraft.resources.Identifier getIdentifierWithFallback() { kiln.Missing.called("net.minecraft.world.level.gamerules.GameRule.getIdentifierWithFallback"); return null; }
    public java.lang.String getDescriptionId() { kiln.Missing.called("net.minecraft.world.level.gamerules.GameRule.getDescriptionId"); return null; }
    public java.lang.String serialize(T p0) { kiln.Missing.called("net.minecraft.world.level.gamerules.GameRule.serialize"); return null; }
    public java.lang.Class<T> valueClass() { kiln.Missing.called("net.minecraft.world.level.gamerules.GameRule.valueClass"); return null; }
    public net.minecraft.world.level.gamerules.GameRuleType gameRuleType() { kiln.Missing.called("net.minecraft.world.level.gamerules.GameRule.gameRuleType"); return null; }
    public T defaultValue() { return defaultValue; }
    public net.minecraft.world.flag.FeatureFlagSet requiredFeatures() { kiln.Missing.called("net.minecraft.world.level.gamerules.GameRule.requiredFeatures"); return null; }
    protected GameRule() {  }
}
