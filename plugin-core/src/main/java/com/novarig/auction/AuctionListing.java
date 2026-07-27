package com.novarig.auction;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public final class AuctionListing {
    private final long id;
    private final UUID sellerId;
    private final String itemKey;
    private final int amount;
    private final BigDecimal priceNova;
    private final Instant createdAt;
    private final boolean active;

    public AuctionListing(
            long id,
            UUID sellerId,
            String itemKey,
            int amount,
            BigDecimal priceNova,
            Instant createdAt,
            boolean active
    ) {
        this.id = id;
        this.sellerId = sellerId;
        this.itemKey = itemKey;
        this.amount = amount;
        this.priceNova = priceNova;
        this.createdAt = createdAt;
        this.active = active;
    }

    public long id() {
        return id;
    }

    public UUID sellerId() {
        return sellerId;
    }

    public String itemKey() {
        return itemKey;
    }

    public int amount() {
        return amount;
    }

    public BigDecimal priceNova() {
        return priceNova;
    }

    public Instant createdAt() {
        return createdAt;
    }

    public boolean active() {
        return active;
    }
}
