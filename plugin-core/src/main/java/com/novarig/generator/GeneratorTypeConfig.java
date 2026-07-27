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
    private final String fuelItemId;
    private final double fuelPerMinute;
    private final int maxFuel;
    private final int defaultPriority;

    public GeneratorTypeConfig(
            String id,
            BigDecimal basePerMinute,
            double energyRequired,
            boolean requiresSky,
            double wearPerMinute,
            String displayName,
            String placeMaterial,
            String fuelItemId,
            double fuelPerMinute,
            int maxFuel,
            int defaultPriority
    ) {
        this.id = id;
        this.basePerMinute = basePerMinute;
        this.energyRequired = energyRequired;
        this.requiresSky = requiresSky;
        this.wearPerMinute = wearPerMinute;
        this.displayName = displayName;
        this.placeMaterial = placeMaterial;
        this.fuelItemId = fuelItemId == null ? "" : fuelItemId;
        this.fuelPerMinute = fuelPerMinute;
        this.maxFuel = maxFuel;
        this.defaultPriority = defaultPriority;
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

    public String fuelItemId() {
        return fuelItemId;
    }

    public boolean requiresFuel() {
        return !fuelItemId.isBlank() && fuelPerMinute > 0;
    }

    public double fuelPerMinute() {
        return fuelPerMinute;
    }

    public int maxFuel() {
        return maxFuel;
    }

    public int defaultPriority() {
        return defaultPriority;
    }
}
