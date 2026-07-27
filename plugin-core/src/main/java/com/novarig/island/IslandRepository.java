package com.novarig.island;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface IslandRepository {
    Optional<IslandRecord> findByPlayer(UUID playerId);

    Optional<IslandRecord> findByLocation(String world, int x, int z);

    int nextPlotIndex();

    IslandRecord insert(IslandRecord island);

    void update(IslandRecord island);

    List<IslandRecord> findAll();
}
