package com.novarig.energy;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EnergyPriorityAllocatorTest {
    @Test
    void higherPriorityGetsPowerFirst() {
        Set<Long> powered = EnergyPriorityAllocator.allocate(
                5.0,
                List.of(
                        new EnergyPriorityAllocator.Demand(1, 4.0, 3),
                        new EnergyPriorityAllocator.Demand(2, 4.0, 9)
                )
        );
        assertTrue(powered.contains(2L));
        assertFalse(powered.contains(1L));
    }

    @Test
    void enoughSupplyPowersAll() {
        Set<Long> powered = EnergyPriorityAllocator.allocate(
                10.0,
                List.of(
                        new EnergyPriorityAllocator.Demand(1, 4.0, 3),
                        new EnergyPriorityAllocator.Demand(2, 4.0, 9)
                )
        );
        assertEquals(2, powered.size());
    }

    @Test
    void zeroRequiredAlwaysPowered() {
        Set<Long> powered = EnergyPriorityAllocator.allocate(
                0.0,
                List.of(new EnergyPriorityAllocator.Demand(7, 0.0, 1))
        );
        assertTrue(powered.contains(7L));
    }
}
