package org.lwjgl.system;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.DoubleBuffer;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.nio.LongBuffer;
import java.nio.ShortBuffer;

/**
 * Kiln's stand-in for LWJGL's {@code MemoryStack}: short-lived native buffers in a try-with-resources frame. The game
 * runs without LWJGL (Horizon's window and renderer are Rust); the mods that fill a buffer this way before handing it
 * to the renderer (Litematica's uniform blocks, D-350) get a direct buffer in the native byte order, freed by the
 * garbage collector rather than by the frame's close.
 */
public class MemoryStack implements AutoCloseable {
    private static final ThreadLocal<MemoryStack> STACK = ThreadLocal.withInitial(MemoryStack::new);

    private int depth;

    protected MemoryStack() {}

    /** This thread's stack. */
    public static MemoryStack stackGet() {
        return STACK.get();
    }

    /** A frame on this thread's stack. */
    public static MemoryStack stackPush() {
        return stackGet().push();
    }

    public static MemoryStack create() {
        return new MemoryStack();
    }

    public static MemoryStack create(int capacity) {
        return new MemoryStack();
    }

    public MemoryStack push() {
        depth++;
        return this;
    }

    public MemoryStack pop() {
        if (depth > 0) {
            depth--;
        }
        return this;
    }

    @Override
    public void close() {
        pop();
    }

    public int getFrameIndex() {
        return depth;
    }

    public ByteBuffer malloc(int size) {
        return ByteBuffer.allocateDirect(Math.max(0, size)).order(ByteOrder.nativeOrder());
    }

    public ByteBuffer malloc(int alignment, int size) {
        return malloc(size);
    }

    public ByteBuffer calloc(int size) {
        return malloc(size);
    }

    public ByteBuffer calloc(int alignment, int size) {
        return malloc(size);
    }

    public ShortBuffer mallocShort(int size) {
        return malloc(size * 2).asShortBuffer();
    }

    public ShortBuffer callocShort(int size) {
        return mallocShort(size);
    }

    public IntBuffer mallocInt(int size) {
        return malloc(size * 4).asIntBuffer();
    }

    public IntBuffer callocInt(int size) {
        return mallocInt(size);
    }

    public LongBuffer mallocLong(int size) {
        return malloc(size * 8).asLongBuffer();
    }

    public LongBuffer callocLong(int size) {
        return mallocLong(size);
    }

    public FloatBuffer mallocFloat(int size) {
        return malloc(size * 4).asFloatBuffer();
    }

    public FloatBuffer callocFloat(int size) {
        return mallocFloat(size);
    }

    public DoubleBuffer mallocDouble(int size) {
        return malloc(size * 8).asDoubleBuffer();
    }

    public DoubleBuffer callocDouble(int size) {
        return mallocDouble(size);
    }

    public IntBuffer ints(int... values) {
        IntBuffer buffer = mallocInt(values.length);
        buffer.put(values).flip();
        return buffer;
    }

    public FloatBuffer floats(float... values) {
        FloatBuffer buffer = mallocFloat(values.length);
        buffer.put(values).flip();
        return buffer;
    }
}
