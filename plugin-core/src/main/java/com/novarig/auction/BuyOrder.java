package com.novarig.auction;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public final class BuyOrder {
    private final long id;
    private final UUID buyerId;
    private final String itemKey;
    private final int amount;
    private final BigDecimal pricePerUnit;
    private final BigDecimal escrowNova;
    private final int filled;
    private final boolean active;
    private final Instant createdAt;

    public BuyOrder(
            long id, UUID buyerId, String itemKey, int amount, BigDecimal pricePerUnit,
            BigDecimal escrowNova, int filled, boolean active, Instant createdAt
    ) {
        this.id = id;
        this.buyerId = buyerId;
        this.itemKey = itemKey;
        this.amount = amount;
        this.pricePerUnit = pricePerUnit;
        this.escrowNova = escrowNova;
        this.filled = filled;
        this.active = active;
        this.createdAt = createdAt;
    }

    public long id() {
        return id;
    }

    public UUID buyerId() {
        return buyerId;
    }

    public String itemKey() {
        return itemKey;
    }

    public int amount() {
        return amount;
    }

    public BigDecimal pricePerUnit() {
        return pricePerUnit;
    }

    public BigDecimal escrowNova() {
        return escrowNova;
    }

    public int filled() {
        return filled;
    }

    public int remaining() {
        return Math.max(0, amount - filled);
    }

    public boolean active() {
        return active;
    }

    public Instant createdAt() {
        return createdAt;
    }
}
