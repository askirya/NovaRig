package com.novarig.generator;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GeneratorMathTest {
    @Test
    void singleGeneratorNoPenalty() {
        assertEquals(1.0, InterferenceCalculator.factor(1, 0.03), 1e-9);
        assertEquals(1.0, InterferenceCalculator.factor(0, 0.03), 1e-9);
    }

    @Test
    void twoGeneratorsApplyOnePenalty() {
        assertEquals(0.97, InterferenceCalculator.factor(2, 0.03), 1e-9);
    }

    @Test
    void threeGeneratorsCompound() {
        assertEquals(0.97 * 0.97, InterferenceCalculator.factor(3, 0.03), 1e-9);
    }
}

class FuelCalculatorTest {
    @Test
    void consumesCeilUnits() {
        assertEquals(1, FuelCalculator.consume(10, 0.2, 60));
        assertEquals(0, FuelCalculator.consume(0, 0.2, 60));
        assertEquals(2, FuelCalculator.consume(2, 1.0, 90));
    }

    @Test
    void fuelGate() {
        assertTrue(FuelCalculator.hasFuelForTick(0, false));
        assertTrue(!FuelCalculator.hasFuelForTick(0, true));
        assertTrue(FuelCalculator.hasFuelForTick(1, true));
    }
}

class GeneratorTickCalculatorTest {
    @Test
    void oneMinuteAtFullModifiersEqualsBase() {
        BigDecimal gross = GeneratorTickCalculator.grossEmit(
                new BigDecimal("0.05"), 60, 1.0, 1.0, 1.0, 1.0, 1.0
        );
        assertEquals(0, new BigDecimal("0.05000000").compareTo(gross));
    }

    @Test
    void noEnergyMeansZero() {
        BigDecimal gross = GeneratorTickCalculator.grossEmit(
                new BigDecimal("0.05"), 60, 1.0, 0.0, 1.0, 1.0, 1.0
        );
        assertEquals(0, BigDecimal.ZERO.setScale(8).compareTo(gross));
    }

    @Test
    void splitSeventyThirty() {
        BigDecimal gross = new BigDecimal("1.00000000");
        BigDecimal bound = GeneratorTickCalculator.boundShare(gross, 0.70);
        BigDecimal liquid = GeneratorTickCalculator.liquidShare(gross, bound);
        assertEquals(0, new BigDecimal("0.70000000").compareTo(bound));
        assertEquals(0, new BigDecimal("0.30000000").compareTo(liquid));
    }

    @Test
    void wearFactorDropsWithWear() {
        assertTrue(GeneratorTickCalculator.wearFactor(0.5, 0.25) < 1.0);
        assertEquals(0.0, GeneratorTickCalculator.wearFactor(1.0, 0.25), 1e-9);
    }
}
