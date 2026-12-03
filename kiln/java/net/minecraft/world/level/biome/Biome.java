package net.minecraft.world.level.biome;

/**
 * Kiln's stand-in for {@code Biome}: the generated stub's members, with the colours a biome tints by. Horizon keeps
 * the biomes in Rust; Kiln makes a biome of a block's colours ({@link #kiln$colored}) to ask a mod's {@code
 * BiomeColors} resolvers what they make of them (kiln.Tints, D-304). Another biome's colours are none.
 */
public class Biome {
    public static final com.mojang.serialization.Codec<net.minecraft.core.Holder<net.minecraft.world.level.biome.Biome>> CODEC = kiln.Constants.codec("net.minecraft.world.level.biome.Biome.CODEC");
    public static final com.mojang.serialization.Codec<net.minecraft.core.HolderSet<net.minecraft.world.level.biome.Biome>> LIST_CODEC = kiln.Constants.codec("net.minecraft.world.level.biome.Biome.LIST_CODEC");
    public static final net.minecraft.world.level.levelgen.synth.Noise BIOME_INFO_NOISE = null;
    public net.minecraft.world.level.biome.Biome.ClimateSettings climateSettings;
    public net.minecraft.world.level.biome.BiomeGenerationSettings generationSettings;
    public net.minecraft.world.attribute.EnvironmentAttributeMap attributes;
    public net.minecraft.world.level.biome.BiomeSpecialEffects specialEffects;
    public boolean hasPrecipitation() { kiln.Missing.called("net.minecraft.world.level.biome.Biome.hasPrecipitation"); return false; }
    public net.minecraft.world.level.biome.Biome.Precipitation getPrecipitationAt(net.minecraft.core.BlockPos p0, int p1) { kiln.Missing.called("net.minecraft.world.level.biome.Biome.getPrecipitationAt"); return null; }
    public float getHeightAdjustedTemperature(net.minecraft.core.BlockPos p0, int p1) { kiln.Missing.called("net.minecraft.world.level.biome.Biome.getHeightAdjustedTemperature"); return 0.0F; }
    public float getTemperature(net.minecraft.core.BlockPos p0, int p1) { kiln.Missing.called("net.minecraft.world.level.biome.Biome.getTemperature"); return 0.0F; }
    public boolean shouldFreeze(net.minecraft.world.level.LevelReader p0, net.minecraft.core.BlockPos p1, boolean p2) { kiln.Missing.called("net.minecraft.world.level.biome.Biome.shouldFreeze"); return false; }
    public boolean coldEnoughToSnow(net.minecraft.core.BlockPos p0, int p1) { kiln.Missing.called("net.minecraft.world.level.biome.Biome.coldEnoughToSnow"); return false; }
    public boolean warmEnoughToRain(net.minecraft.core.BlockPos p0, int p1) { kiln.Missing.called("net.minecraft.world.level.biome.Biome.warmEnoughToRain"); return false; }
    public boolean shouldSnow(net.minecraft.world.level.LevelReader p0, net.minecraft.core.BlockPos p1) { kiln.Missing.called("net.minecraft.world.level.biome.Biome.shouldSnow"); return false; }
    public net.minecraft.world.level.biome.BiomeGenerationSettings getGenerationSettings() { kiln.Missing.called("net.minecraft.world.level.biome.Biome.getGenerationSettings"); return null; }
    private int getGrassColorFromTexture() { kiln.Missing.called("net.minecraft.world.level.biome.Biome.getGrassColorFromTexture"); return 0; }
    public int getGrassColor(double x, double z) {
        return kiln$color(0, "getGrassColor");
    }
    public int getFoliageColor() {
        return kiln$color(1, "getFoliageColor");
    }
    public int getDryFoliageColor() {
        return kiln$color(2, "getDryFoliageColor");
    }
    public float getBaseTemperature() { kiln.Missing.called("net.minecraft.world.level.biome.Biome.getBaseTemperature"); return 0.0F; }
    public net.minecraft.world.attribute.EnvironmentAttributeMap getAttributes() { kiln.Missing.called("net.minecraft.world.level.biome.Biome.getAttributes"); return null; }
    public net.minecraft.world.level.biome.BiomeSpecialEffects getSpecialEffects() { kiln.Missing.called("net.minecraft.world.level.biome.Biome.getSpecialEffects"); return new net.minecraft.world.level.biome.BiomeSpecialEffects((int) 0, (java.util.Optional) null, (java.util.Optional) null, (java.util.Optional) null, (net.minecraft.world.level.biome.BiomeSpecialEffects.GrassColorModifier) null); }
    public int getWaterColor() {
        return kiln$color(3, "getWaterColor");
    }
    /** Kiln's own: grass, foliage, dry foliage and water, 0xRRGGBB; null for a biome Kiln didn't colour. */
    private int[] kiln$colors;
    /** Kiln's own: a biome tinting by these colours, for a mod's resolvers (kiln.Tints). */
    public static Biome kiln$colored(int grass, int foliage, int dryFoliage, int water) {
        Biome biome = new Biome();
        biome.kiln$colors = new int[] {grass, foliage, dryFoliage, water};
        return biome;
    }
    private int kiln$color(int kind, String method) {
        if (kiln$colors == null) {
            kiln.Missing.called("net.minecraft.world.level.biome.Biome." + method);
            return 0;
        }
        return kiln$colors[kind];
    }
    protected Biome() {  }
    public static record ClimateSettings(boolean hasPrecipitation, float temperature, net.minecraft.world.level.biome.Biome.TemperatureModifier temperatureModifier, float downfall) {
    }
    public static enum Precipitation implements net.minecraft.util.StringRepresentable {
        NONE, RAIN, SNOW;
        public static final com.mojang.serialization.Codec<net.minecraft.world.level.biome.Biome.Precipitation> CODEC = kiln.Constants.codec("net.minecraft.world.level.biome.Biome.Precipitation.CODEC");
        public java.lang.String getSerializedName() { kiln.Missing.called("net.minecraft.world.level.biome.Biome.Precipitation.getSerializedName"); return null; }
    }
    public static enum TemperatureModifier implements net.minecraft.util.StringRepresentable {
        NONE, FROZEN;
        public static final com.mojang.serialization.Codec<net.minecraft.world.level.biome.Biome.TemperatureModifier> CODEC = kiln.Constants.codec("net.minecraft.world.level.biome.Biome.TemperatureModifier.CODEC");
        public java.lang.String getSerializedName() { kiln.Missing.called("net.minecraft.world.level.biome.Biome.TemperatureModifier.getSerializedName"); return null; }
    }
    public static class BiomeBuilder {
        public BiomeBuilder() {  }
        public net.minecraft.world.level.biome.Biome.BiomeBuilder hasPrecipitation(boolean p0) { kiln.Missing.called("net.minecraft.world.level.biome.Biome.BiomeBuilder.hasPrecipitation"); return this; }
        public net.minecraft.world.level.biome.Biome.BiomeBuilder temperature(float p0) { kiln.Missing.called("net.minecraft.world.level.biome.Biome.BiomeBuilder.temperature"); return this; }
        public net.minecraft.world.level.biome.Biome.BiomeBuilder downfall(float p0) { kiln.Missing.called("net.minecraft.world.level.biome.Biome.BiomeBuilder.downfall"); return this; }
        public net.minecraft.world.level.biome.Biome.BiomeBuilder putAttributes(net.minecraft.world.attribute.EnvironmentAttributeMap p0) { kiln.Missing.called("net.minecraft.world.level.biome.Biome.BiomeBuilder.putAttributes"); return this; }
        public net.minecraft.world.level.biome.Biome.BiomeBuilder putAttributes(net.minecraft.world.attribute.EnvironmentAttributeMap.Builder p0) { kiln.Missing.called("net.minecraft.world.level.biome.Biome.BiomeBuilder.putAttributes"); return this; }
        public <Value> net.minecraft.world.level.biome.Biome.BiomeBuilder setAttribute(net.minecraft.world.attribute.EnvironmentAttribute<Value> p0, Value p1) { kiln.Missing.called("net.minecraft.world.level.biome.Biome.BiomeBuilder.setAttribute"); return this; }
        public <Value, Parameter> net.minecraft.world.level.biome.Biome.BiomeBuilder modifyAttribute(net.minecraft.world.attribute.EnvironmentAttribute<Value> p0, net.minecraft.world.attribute.modifier.AttributeModifier<Value, Parameter> p1, Parameter p2) { kiln.Missing.called("net.minecraft.world.level.biome.Biome.BiomeBuilder.modifyAttribute"); return this; }
        public net.minecraft.world.level.biome.Biome.BiomeBuilder specialEffects(net.minecraft.world.level.biome.BiomeSpecialEffects p0) { kiln.Missing.called("net.minecraft.world.level.biome.Biome.BiomeBuilder.specialEffects"); return this; }
        public net.minecraft.world.level.biome.Biome.BiomeBuilder mobSpawnSettings(net.minecraft.world.level.biome.MobSpawnSettings p0) { kiln.Missing.called("net.minecraft.world.level.biome.Biome.BiomeBuilder.mobSpawnSettings"); return this; }
        public net.minecraft.world.level.biome.Biome.BiomeBuilder generationSettings(net.minecraft.world.level.biome.BiomeGenerationSettings p0) { kiln.Missing.called("net.minecraft.world.level.biome.Biome.BiomeBuilder.generationSettings"); return this; }
        public net.minecraft.world.level.biome.Biome.BiomeBuilder temperatureAdjustment(net.minecraft.world.level.biome.Biome.TemperatureModifier p0) { kiln.Missing.called("net.minecraft.world.level.biome.Biome.BiomeBuilder.temperatureAdjustment"); return this; }
        public net.minecraft.world.level.biome.Biome build() { kiln.Missing.called("net.minecraft.world.level.biome.Biome.BiomeBuilder.build"); return new net.minecraft.world.level.biome.Biome(); }
    }
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
}
