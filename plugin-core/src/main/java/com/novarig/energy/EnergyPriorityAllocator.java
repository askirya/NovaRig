package com.novarig.energy;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Allocates limited energy supply to generators by priority (higher first).
 */
public final class EnergyPriorityAllocator {
    public record Demand(long generatorId, double required, int priority) {
    }

    private EnergyPriorityAllocator() {
    }

    /**
     * @return generator ids that receive full power
     */
    public static Set<Long> allocate(double supply, List<Demand> demands) {
        List<Demand> sorted = new ArrayList<>(demands);
        sorted.sort(Comparator
                .comparingInt(Demand::priority).reversed()
                .thenComparingLong(Demand::generatorId));
        Set<Long> powered = new HashSet<>();
        double remaining = Math.max(0, supply);
        for (Demand d : sorted) {
            if (d.required() <= 0) {
                powered.add(d.generatorId());
                continue;
            }
            if (remaining + 1e-9 >= d.required()) {
                remaining -= d.required();
                powered.add(d.generatorId());
            }
        }
        return powered;
    }
}
