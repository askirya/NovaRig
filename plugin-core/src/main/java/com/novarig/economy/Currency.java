package com.novarig.economy;

/**
 * In-game currencies. AC is donate-only and never converts to NOVA.
 */
public enum Currency {
    NOVA,
    BNOVA,
    AC;

    public String displayName() {
        return switch (this) {
            case NOVA -> "NOVA";
            case BNOVA -> "bNOVA";
            case AC -> "AC";
        };
    }
}
