package com.novarig.island;

/**
 * Starting asteroid biomes and their mechanical bonuses.
 */
public enum AsteroidBiome {
    ICE("Ледяной", "Lower wear on reactors"),
    VOLCANIC("Вулканический", "Passive isotope drip"),
    MAGMATIC("Магматический", "+5% manual ore yield"),
    SHADOW("Теневой", "Weaker solar, rare dark matter");

    private final String displayRu;
    private final String bonus;

    AsteroidBiome(String displayRu, String bonus) {
        this.displayRu = displayRu;
        this.bonus = bonus;
    }

    public String displayRu() {
        return displayRu;
    }

    public String bonus() {
        return bonus;
    }

    public double wearMultiplier() {
        return this == ICE ? 0.90 : 1.0;
    }

    public double solarMultiplier() {
        return this == SHADOW ? 0.70 : 1.0;
    }

    public double oreYieldMultiplier() {
        return this == MAGMATIC ? 1.05 : 1.0;
    }

    public boolean volcanicDrip() {
        return this == VOLCANIC;
    }

    public static AsteroidBiome parse(String raw) {
        if (raw == null || raw.isBlank()) {
            return VOLCANIC;
        }
        try {
            return AsteroidBiome.valueOf(raw.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            return VOLCANIC;
        }
    }
}
