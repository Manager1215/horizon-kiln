package net.minecraft.util;

/** Kiln's stand-in for {@code SmoothDouble}: the smooth camera's easing of a value, as vanilla's. */
public class SmoothDouble {
    private double targetValue;
    private double remainingValue;
    private double lastAmount;

    public double getNewDeltaValue(double accumulatedValue, double timeScale) {
        targetValue += accumulatedValue;
        double delta = targetValue - remainingValue;
        double amount = lastAmount + (delta - lastAmount) * Math.min(Math.max(0.5 * timeScale, 0.0), 1.0);
        double sign = Math.signum(delta);
        if (sign * delta > sign * lastAmount) {
            delta = amount;
        }
        lastAmount = amount;
        remainingValue += delta;
        return delta;
    }

    public void reset() {
        targetValue = 0.0;
        remainingValue = 0.0;
        lastAmount = 0.0;
    }
}
