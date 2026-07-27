package com.novarig.economy;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public final class LedgerEntry {
    private final long id;
    private final UUID playerId;
    private final Currency currency;
    private final BigDecimal amount;
    private final BigDecimal balanceAfter;
    private final LedgerReason reason;
    private final String refType;
    private final String refId;
    private final Instant createdAt;

    public LedgerEntry(
            long id,
            UUID playerId,
            Currency currency,
            BigDecimal amount,
            BigDecimal balanceAfter,
            LedgerReason reason,
            String refType,
            String refId,
            Instant createdAt
    ) {
        this.id = id;
        this.playerId = Objects.requireNonNull(playerId, "playerId");
        this.currency = Objects.requireNonNull(currency, "currency");
        this.amount = Objects.requireNonNull(amount, "amount");
        this.balanceAfter = Objects.requireNonNull(balanceAfter, "balanceAfter");
        this.reason = Objects.requireNonNull(reason, "reason");
        this.refType = refType;
        this.refId = refId;
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt");
    }

    public long id() {
        return id;
    }

    public UUID playerId() {
        return playerId;
    }

    public Currency currency() {
        return currency;
    }

    public BigDecimal amount() {
        return amount;
    }

    public BigDecimal balanceAfter() {
        return balanceAfter;
    }

    public LedgerReason reason() {
        return reason;
    }

    public String refType() {
        return refType;
    }

    public String refId() {
        return refId;
    }

    public Instant createdAt() {
        return createdAt;
    }
}
