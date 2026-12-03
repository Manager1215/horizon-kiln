package net.minecraft.world.level.levelgen.synth;

/**
 * Kiln's stand-in for {@code NoiseStack}: noises added up, each at its frequency and times its amplitude, as the
 * game's {@code get} sums its layers. Ambient Environment builds its colour noise of it (D-304); its range and the
 * density volume (world generation's) are not Kiln's.
 */
public class NoiseStack implements Noise {
    protected Layer[] layers;

    public NoiseStack(Layer[] layers) {
        this.layers = layers;
    }

    protected NoiseStack() {
        this(new Layer[0]);
    }

    public static Builder builder() {
        return new Builder();
    }

    public net.minecraft.util.Interval range() { kiln.Missing.called("net.minecraft.world.level.levelgen.synth.NoiseStack.range"); return null; }

    public float get(double x, double y, double z) {
        float sum = 0.0F;
        for (Layer layer : layers) {
            double f = layer.frequency();
            sum += layer.amplitude() * layer.noise().get(x * f, y * f, z * f);
        }
        return sum;
    }

    public float get(double x, double z) {
        float sum = 0.0F;
        for (Layer layer : layers) {
            double f = layer.frequency();
            sum += layer.amplitude() * layer.noise().get(x * f, z * f);
        }
        return sum;
    }

    public Noise getLayer(int index) {
        return layers[index].noise();
    }

    public static record Layer(Noise noise, double frequency, float amplitude) {
    }

    public static class Builder {
        private final java.util.List<Layer> layers = new java.util.ArrayList<>();

        protected Builder() {}

        public Builder add(Noise noise, double frequency, float amplitude) {
            layers.add(new Layer(noise, frequency, amplitude));
            return this;
        }

        public Builder addStack(NoiseStack stack, double frequency, float amplitude) {
            for (Layer layer : stack.layers) {
                layers.add(new Layer(layer.noise(), layer.frequency() * frequency, layer.amplitude() * amplitude));
            }
            return this;
        }

        public NoiseStack build() {
            return new NoiseStack(layers.toArray(Layer[]::new));
        }
    }

    static class SmearedPerlin extends NoiseStack {
        public SmearedPerlin(Layer[] p0) { super(p0); }
        protected SmearedPerlin() { super(); }
    }

    public static class Perlin extends NoiseStack {
        public Perlin(Layer[] p0) { super(p0); }
        protected Perlin() { super(); }
    }
}
