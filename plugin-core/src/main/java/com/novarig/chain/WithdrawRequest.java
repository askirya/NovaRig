package com.novarig.chain;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public final class WithdrawRequest {
    public enum Status {
        PENDING, APPROVED, REJECTED, CANCELLED
    }

    private final long id;
    private final UUID playerId;
    private final BigDecimal amountNova;
    private final BigDecimal feeNova;
    private final BigDecimal netNova;
    private final Status status;
    private final Instant createdAt;
    private final Instant resolvedAt;
    private final UUID resolvedBy;
    private final String note;

    public WithdrawRequest(
            long id,
            UUID playerId,
            BigDecimal amountNova,
            BigDecimal feeNova,
            BigDecimal netNova,
            Status status,
            Instant createdAt,
            Instant resolvedAt,
            UUID resolvedBy,
            String note
    ) {
        this.id = id;
        this.playerId = playerId;
        this.amountNova = amountNova;
        this.feeNova = feeNova;
        this.netNova = netNova;
        this.status = status;
        this.createdAt = createdAt;
        this.resolvedAt = resolvedAt;
        this.resolvedBy = resolvedBy;
        this.note = note;
    }

    public long id() {
        return id;
    }

    public UUID playerId() {
        return playerId;
    }

    public BigDecimal amountNova() {
        return amountNova;
    }

    public BigDecimal feeNova() {
        return feeNova;
    }

    public BigDecimal netNova() {
        return netNova;
    }

    public Status status() {
        return status;
    }

    public Instant createdAt() {
        return createdAt;
    }

    public Instant resolvedAt() {
        return resolvedAt;
    }

    public UUID resolvedBy() {
        return resolvedBy;
    }

    public String note() {
        return note;
    }
}
