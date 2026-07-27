package com.novarig.generator;

/**
 * Pure fuel burn math for tests.
 */
public final class FuelCalculator {
    private FuelCalculator() {
    }

    /**
     * @return consumed units (integer floors), capped by available fuel
     */
    public static int consume(int fuelAmount, double fuelPerMinute, double elapsedSeconds) {
        if (fuelAmount <= 0 || fuelPerMinute <= 0 || elapsedSeconds <= 0) {
            return 0;
        }
        double needed = fuelPerMinute * (elapsedSeconds / 60.0);
        int units = (int) Math.ceil(needed - 1e-9);
        return Math.min(fuelAmount, Math.max(0, units));
    }

    public static boolean hasFuelForTick(int fuelAmount, boolean requiresFuel) {
        return !requiresFuel || fuelAmount > 0;
    }
}
