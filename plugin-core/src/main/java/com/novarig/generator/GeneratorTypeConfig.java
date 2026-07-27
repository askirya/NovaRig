package com.novarig.generator;

import java.math.BigDecimal;

public final class GeneratorTypeConfig {
    private final String id;
    private final BigDecimal basePerMinute;
    private final double energyRequired;
    private final boolean requiresSky;
    private final double wearPerMinute;
    private final String displayName;
    private final String placeMaterial;

    public GeneratorTypeConfig(
            String id,
            BigDecimal basePerMinute,
            double energyRequired,
            boolean requiresSky,
            double wearPerMinute,
            String displayName,
            String placeMaterial
    ) {
        this.id = id;
        this.basePerMinute = basePerMinute;
        this.energyRequired = energyRequired;
        this.requiresSky = requiresSky;
        this.wearPerMinute = wearPerMinute;
        this.displayName = displayName;
        this.placeMaterial = placeMaterial;
    }

    public String id() {
        return id;
    }

    public BigDecimal basePerMinute() {
        return basePerMinute;
    }

    public double energyRequired() {
        return energyRequired;
    }

    public boolean requiresSky() {
        return requiresSky;
    }

    public double wearPerMinute() {
        return wearPerMinute;
    }

    public String displayName() {
        return displayName;
    }

    public String placeMaterial() {
        return placeMaterial;
    }
}
