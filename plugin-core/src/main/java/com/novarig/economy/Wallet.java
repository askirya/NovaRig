package com.novarig.economy;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.UUID;

public final class Wallet {
    private final UUID playerId;
    private final BigDecimal nova;
    private final BigDecimal bnova;
    private final BigDecimal ac;

    public Wallet(UUID playerId, BigDecimal nova, BigDecimal bnova, BigDecimal ac) {
        this.playerId = Objects.requireNonNull(playerId, "playerId");
        this.nova = scale(nova);
        this.bnova = scale(bnova);
        this.ac = scale(ac);
    }

    public static Wallet zero(UUID playerId) {
        return new Wallet(playerId, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO);
    }

    public UUID playerId() {
        return playerId;
    }

    public BigDecimal nova() {
        return nova;
    }

    public BigDecimal bnova() {
        return bnova;
    }

    public BigDecimal ac() {
        return ac;
    }

    public BigDecimal balance(Currency currency) {
        return switch (currency) {
            case NOVA -> nova;
            case BNOVA -> bnova;
            case AC -> ac;
        };
    }

    public Wallet withBalance(Currency currency, BigDecimal amount) {
        BigDecimal scaled = scale(amount);
        return switch (currency) {
            case NOVA -> new Wallet(playerId, scaled, bnova, ac);
            case BNOVA -> new Wallet(playerId, nova, scaled, ac);
            case AC -> new Wallet(playerId, nova, bnova, scaled);
        };
    }

    private static BigDecimal scale(BigDecimal value) {
        return Objects.requireNonNull(value, "amount").setScale(8, java.math.RoundingMode.HALF_UP);
    }
}
