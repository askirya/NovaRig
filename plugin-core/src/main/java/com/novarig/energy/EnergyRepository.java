package com.novarig.energy;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface EnergyRepository {
    EnergyNode insert(EnergyNode draftWithoutId);

    Optional<EnergyNode> findByLocation(String world, int x, int y, int z);

    List<EnergyNode> findAll();

    List<EnergyNode> findByOwner(UUID ownerId);

    void delete(long id);

    double availableEnergyAt(String world, int x, int y, int z);
}
