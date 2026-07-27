package com.novarig.energy;

import java.util.UUID;

public final class EnergyNode {
    private final long id;
    private final UUID ownerId;
    private final String world;
    private final int x;
    private final int y;
    private final int z;
    private final double outputEu;
    private final double radius;

    public EnergyNode(long id, UUID ownerId, String world, int x, int y, int z, double outputEu, double radius) {
        this.id = id;
        this.ownerId = ownerId;
        this.world = world;
        this.x = x;
        this.y = y;
        this.z = z;
        this.outputEu = outputEu;
        this.radius = radius;
    }

    public long id() {
        return id;
    }

    public UUID ownerId() {
        return ownerId;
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

    public double outputEu() {
        return outputEu;
    }

    public double radius() {
        return radius;
    }

    public boolean covers(String worldName, int tx, int ty, int tz) {
        if (!world.equals(worldName)) {
            return false;
        }
        double dx = x - tx;
        double dy = y - ty;
        double dz = z - tz;
        return dx * dx + dy * dy + dz * dz <= radius * radius;
    }
}
