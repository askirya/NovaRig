package com.novarig.island;

import java.util.UUID;

public final class IslandRecord {
    private final UUID playerId;
    private final int plotIndex;
    private final int sizeChunks;
    private final String biome;
    private final boolean shieldOn;
    private final String world;
    private final int centerX;
    private final int centerY;
    private final int centerZ;
    private final String displayName;

    public IslandRecord(
            UUID playerId,
            int plotIndex,
            int sizeChunks,
            String biome,
            boolean shieldOn,
            String world,
            int centerX,
            int centerY,
            int centerZ,
            String displayName
    ) {
        this.playerId = playerId;
        this.plotIndex = plotIndex;
        this.sizeChunks = sizeChunks;
        this.biome = biome;
        this.shieldOn = shieldOn;
        this.world = world;
        this.centerX = centerX;
        this.centerY = centerY;
        this.centerZ = centerZ;
        this.displayName = displayName;
    }

    public UUID playerId() {
        return playerId;
    }

    public int plotIndex() {
        return plotIndex;
    }

    public int sizeChunks() {
        return sizeChunks;
    }

    public String biome() {
        return biome;
    }

    public boolean shieldOn() {
        return shieldOn;
    }

    public String world() {
        return world;
    }

    public int centerX() {
        return centerX;
    }

    public int centerY() {
        return centerY;
    }

    public int centerZ() {
        return centerZ;
    }

    public String displayName() {
        return displayName;
    }

    public int halfBlocks() {
        return (sizeChunks * 16) / 2;
    }

    public boolean contains(String worldName, int x, int z) {
        if (!world.equals(worldName)) {
            return false;
        }
        int half = halfBlocks();
        return x >= centerX - half && x < centerX + half
                && z >= centerZ - half && z < centerZ + half;
    }

    public IslandRecord withSize(int sizeChunks) {
        return new IslandRecord(playerId, plotIndex, sizeChunks, biome, shieldOn, world, centerX, centerY, centerZ, displayName);
    }

    public IslandRecord withShield(boolean on) {
        return new IslandRecord(playerId, plotIndex, sizeChunks, biome, on, world, centerX, centerY, centerZ, displayName);
    }

    public IslandRecord withName(String name) {
        return new IslandRecord(playerId, plotIndex, sizeChunks, biome, shieldOn, world, centerX, centerY, centerZ, name);
    }

    public IslandRecord withBiome(String biome) {
        return new IslandRecord(playerId, plotIndex, sizeChunks, biome, shieldOn, world, centerX, centerY, centerZ, displayName);
    }
}
