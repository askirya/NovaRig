package com.novarig.generator;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;

/**
 * Pure tick math for generator emission before ledger write.
 */
public final class GeneratorTickCalculator {
    private static final MathContext MC = new MathContext(16, RoundingMode.HALF_UP);

    private GeneratorTickCalculator() {
    }

    /**
     * @param basePerMinute configured base output (liquid-eq before split)
     * @param elapsedSeconds time since last process
     * @param interferenceFactor from {@link InterferenceCalculator}
     * @param energyFactor 0..1
     * @param wearFactor 0..1 (1 = pristine)
     * @param onlineFactor 1.0 online, offline_emit_factor when offline
     * @param seasonMultiplier season/halving multiplier
     */
    public static BigDecimal grossEmit(
            BigDecimal basePerMinute,
            double elapsedSeconds,
            double interferenceFactor,
            double energyFactor,
            double wearFactor,
            double onlineFactor,
            double seasonMultiplier
    ) {
        if (elapsedSeconds <= 0 || energyFactor <= 0 || wearFactor < 0) {
            return BigDecimal.ZERO.setScale(8, RoundingMode.HALF_UP);
        }
        double minutes = elapsedSeconds / 60.0;
        double modifier = interferenceFactor * energyFactor * wearFactor * onlineFactor * seasonMultiplier;
        if (modifier <= 0) {
            return BigDecimal.ZERO.setScale(8, RoundingMode.HALF_UP);
        }
        return basePerMinute
                .multiply(BigDecimal.valueOf(minutes), MC)
                .multiply(BigDecimal.valueOf(modifier), MC)
                .setScale(8, RoundingMode.HALF_UP);
    }

    public static BigDecimal boundShare(BigDecimal gross, double boundRatio) {
        return gross.multiply(BigDecimal.valueOf(boundRatio), MC).setScale(8, RoundingMode.HALF_UP);
    }

    public static BigDecimal liquidShare(BigDecimal gross, BigDecimal boundShare) {
        return gross.subtract(boundShare).max(BigDecimal.ZERO).setScale(8, RoundingMode.HALF_UP);
    }

    /**
     * Wear increases with runtime; returns new wear in [0, 1] where 1 = broken-ish.
     * Stored as wear fraction used: wearFactor = 1 - wear.
     */
    public static double applyWear(double currentWear, double wearPerMinute, double elapsedSeconds) {
        double next = currentWear + wearPerMinute * (elapsedSeconds / 60.0);
        return Math.min(1.0, Math.max(0.0, next));
    }

    public static double wearFactor(double wear, double minFactorWhenWorn) {
        double factor = 1.0 - wear;
        if (wear >= 1.0) {
            return 0.0;
        }
        return Math.max(minFactorWhenWorn, factor);
    }
}
