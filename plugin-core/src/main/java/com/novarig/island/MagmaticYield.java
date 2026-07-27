package com.novarig.island;

final class MagmaticYield {
    private MagmaticYield() {
    }

    static int roll(double multiplier) {
        if (multiplier <= 1.0) {
            return 1;
        }
        // 5% chance of +1 when MAGMATIC (1.05)
        return java.util.concurrent.ThreadLocalRandom.current().nextDouble() < (multiplier - 1.0) ? 2 : 1;
    }
}
