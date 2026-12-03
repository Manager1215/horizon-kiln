package net.minecraft.client;

/**
 * Kiln's stand-in for {@code ScrollWheelHandler}: the wheel's notches as the hotbar's next slot. Horizon turns the
 * player's own wheel; a mod's key that moves the selection uses the same arithmetic.
 */
public class ScrollWheelHandler {
    public ScrollWheelHandler() {}

    private double accumulatedScrollX;
    private double accumulatedScrollY;

    /** The whole notches turned, the fractions kept for the next turn the same way (a touchpad's), as vanilla's. */
    public org.joml.Vector2i onMouseScroll(double x, double y) {
        if (accumulatedScrollX != 0.0 && Math.signum(x) != Math.signum(accumulatedScrollX)) {
            accumulatedScrollX = 0.0;
        }
        if (accumulatedScrollY != 0.0 && Math.signum(y) != Math.signum(accumulatedScrollY)) {
            accumulatedScrollY = 0.0;
        }
        accumulatedScrollX += x;
        accumulatedScrollY += y;
        int wheelX = (int) accumulatedScrollX;
        int wheelY = (int) accumulatedScrollY;
        if (wheelX == 0 && wheelY == 0) {
            return new org.joml.Vector2i(0, 0);
        }
        accumulatedScrollX -= wheelX;
        accumulatedScrollY -= wheelY;
        return new org.joml.Vector2i(wheelX, wheelY);
    }

    /** The slot {@code amount} notches from {@code selected} among {@code count}, round the ends, as vanilla's. */
    public static int getNextScrollWheelSelection(double amount, int selected, int count) {
        int step = (int) Math.signum(amount);
        return Math.floorMod(selected - step, count);
    }
}
