package com.novarig.island;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

public final class InMemoryIslandRepository implements IslandRepository {
    private final Map<UUID, IslandRecord> byPlayer = new ConcurrentHashMap<>();
    private final AtomicInteger plotSeq = new AtomicInteger(0);

    @Override
    public Optional<IslandRecord> findByPlayer(UUID playerId) {
        return Optional.ofNullable(byPlayer.get(playerId));
    }

    @Override
    public Optional<IslandRecord> findByLocation(String world, int x, int z) {
        return byPlayer.values().stream().filter(i -> i.contains(world, x, z)).findFirst();
    }

    @Override
    public int nextPlotIndex() {
        return plotSeq.getAndIncrement();
    }

    @Override
    public IslandRecord insert(IslandRecord island) {
        byPlayer.put(island.playerId(), island);
        return island;
    }

    @Override
    public void update(IslandRecord island) {
        byPlayer.put(island.playerId(), island);
    }

    @Override
    public List<IslandRecord> findAll() {
        return new ArrayList<>(byPlayer.values());
    }
}
