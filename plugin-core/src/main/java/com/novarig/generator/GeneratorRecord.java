package com.novarig.generator;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public final class GeneratorRecord {
    private final long id;
    private final UUID ownerId;
    private final String typeId;
    private final String world;
    private final int x;
    private final int y;
    private final int z;
    private final double wear;
    private final int fuelAmount;
    private final int energyPriority;
    private final BigDecimal accumulatedNova;
    private final BigDecimal accumulatedBnova;
    private final Instant lastProcessedAt;
    private final boolean energyOk;
    private final GeneratorStatus status;

    public GeneratorRecord(
            long id,
            UUID ownerId,
            String typeId,
            String world,
            int x,
            int y,
            int z,
            double wear,
            int fuelAmount,
            int energyPriority,
            BigDecimal accumulatedNova,
            BigDecimal accumulatedBnova,
            Instant lastProcessedAt,
            boolean energyOk,
            GeneratorStatus status
    ) {
        this.id = id;
        this.ownerId = ownerId;
        this.typeId = typeId;
        this.world = world;
        this.x = x;
        this.y = y;
        this.z = z;
        this.wear = wear;
        this.fuelAmount = fuelAmount;
        this.energyPriority = energyPriority;
        this.accumulatedNova = accumulatedNova;
        this.accumulatedBnova = accumulatedBnova;
        this.lastProcessedAt = lastProcessedAt;
        this.energyOk = energyOk;
        this.status = status;
    }

    public long id() {
        return id;
    }

    public UUID ownerId() {
        return ownerId;
    }

    public String typeId() {
        return typeId;
    }

    public String world() {
        return world;
    }

    public int x() {
        return x;
    }

    public int y() {
        return y;
    }

    public int z() {
        return z;
    }

    public double wear() {
        return wear;
    }

    public int fuelAmount() {
        return fuelAmount;
    }

    public int energyPriority() {
        return energyPriority;
    }

    public BigDecimal accumulatedNova() {
        return accumulatedNova;
    }

    public BigDecimal accumulatedBnova() {
        return accumulatedBnova;
    }

    public Instant lastProcessedAt() {
        return lastProcessedAt;
    }

    public boolean energyOk() {
        return energyOk;
    }

    public GeneratorStatus status() {
        return status;
    }
}
