package com.mojang.renderpearl.api.vertex;

import com.mojang.renderpearl.api.GpuFormat;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Kiln's stand-in for {@code VertexFormat}: a vertex's named attributes, each at its offset, as the game's builder
 * lays them out (every attribute right after the one before, the vertex rounded up to four bytes). Horizon draws the
 * game's own vertices; a mod reads a format's size and elements (Dynamic Surroundings' precipitation, D-317).
 */
public class VertexFormat {
    private static final int VERTEX_ALIGNMENT = 4;
    public static final int MAX_VERTEX_ELEMENTS = 16;

    private final Map<String, VertexFormatElement> elements = new LinkedHashMap<>();
    private final List<VertexFormatElement> elementValues;
    private final int vertexSize;
    private final int stepRate;

    protected VertexFormat(List<VertexFormatElement> elements, int vertexSize, int stepRate) {
        this.elementValues = List.copyOf(elements);
        for (VertexFormatElement element : elements) {
            this.elements.put(element.name(), element);
        }
        this.vertexSize = vertexSize;
        this.stepRate = stepRate;
    }

    protected VertexFormat() {
        this(List.of(), 0, 0);
    }

    public static Builder builder(int stepRate) {
        return new Builder(stepRate);
    }

    public int getVertexSize() {
        return vertexSize;
    }

    public int getStepRate() {
        return stepRate;
    }

    public List<VertexFormatElement> getElements() {
        return elementValues;
    }

    public VertexFormatElement getElement(String name) {
        return elements.get(name);
    }

    public boolean contains(String name) {
        return elements.containsKey(name);
    }

    @Override
    public String toString() {
        return "VertexFormat" + elements.keySet();
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof VertexFormat format && vertexSize == format.vertexSize && stepRate == format.stepRate
                && elementValues.equals(format.elementValues);
    }

    @Override
    public int hashCode() {
        return elementValues.hashCode() * 31 + stepRate;
    }

    /**
     * Kiln's own: a format's bytes, from its name as the game's formats are named (components R, G, B, A of the
     * digits' bits each; the packed and depth formats by their sum). {@code GpuFormat.blockSize} itself is the game's.
     */
    static int bytes(GpuFormat format) {
        String name = format.name();
        switch (name) {
            case "RGB10A2_UNORM", "RGB10A2_UINT", "RG11B10_FLOAT", "D32_FLOAT", "D24_UNORM_S8_UINT":
                return 4;
            case "D32_FLOAT_S8_UINT":
                return 8;
            case "D16_UNORM":
                return 2;
            case "S8_UINT":
                return 1;
            default:
                break;
        }
        int digits = 0;
        while (digits < name.length() && Character.isLetter(name.charAt(digits))) {
            digits++;
        }
        int end = digits;
        while (end < name.length() && Character.isDigit(name.charAt(end))) {
            end++;
        }
        return digits * Integer.parseInt(name.substring(digits, end)) / 8;
    }

    public static class Builder {
        private final List<VertexFormatElement> elements = new ArrayList<>();
        private int offset;
        private final int stepRate;

        protected Builder(int stepRate) {
            this.stepRate = stepRate;
        }

        protected Builder() {
            this(0);
        }

        private void createAttribute(String name, int offset, GpuFormat format) {
            if (elements.size() >= MAX_VERTEX_ELEMENTS) {
                throw new IllegalArgumentException("Having more than 16 attributes are not supported");
            }
            for (VertexFormatElement element : elements) {
                if (element.name().equals(name)) {
                    throw new IllegalArgumentException("Duplicate attribute name: " + name);
                }
            }
            elements.add(new VertexFormatElement(name, offset, format));
        }

        public Builder addAttribute(String name, GpuFormat format) {
            createAttribute(name, offset, format);
            offset += bytes(format);
            return this;
        }

        public Builder addAttribute(String name, int offset, GpuFormat format) {
            createAttribute(name, offset, format);
            this.offset = Math.max(this.offset, offset + bytes(format));
            return this;
        }

        public VertexFormat build() {
            int size = (offset + VERTEX_ALIGNMENT - 1) / VERTEX_ALIGNMENT * VERTEX_ALIGNMENT;
            return new VertexFormat(elements, size, stepRate);
        }
    }
}
