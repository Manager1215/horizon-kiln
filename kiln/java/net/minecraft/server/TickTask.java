package net.minecraft.server;

/** Kiln's stand-in for {@code TickTask}: a task handed to the server, with the tick it was handed over in. */
public class TickTask implements Runnable {
    private final int tick;
    private final Runnable runnable;

    public TickTask(int tick, Runnable runnable) {
        this.tick = tick;
        this.runnable = runnable;
    }

    public int getTick() {
        return tick;
    }

    @Override
    public void run() {
        runnable.run();
    }
}
