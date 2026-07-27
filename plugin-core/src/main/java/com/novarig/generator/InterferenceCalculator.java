package com.novarig.generator;

/**
 * Interference: each extra same-type generator in radius multiplies output by (1 - penalty).
 */
public final class InterferenceCalculator {
    private InterferenceCalculator() {
    }

    public static double factor(int sameTypeInRadius, double penaltyPerExtra) {
        if (sameTypeInRadius <= 1) {
            return 1.0;
        }
        int extras = sameTypeInRadius - 1;
        double factor = Math.pow(1.0 - penaltyPerExtra, extras);
        return Math.max(0.0, factor);
    }
}
