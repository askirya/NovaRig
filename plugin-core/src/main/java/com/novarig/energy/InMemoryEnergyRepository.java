package com.novarig.energy;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

public final class InMemoryEnergyRepository implements EnergyRepository {
    private final Map<Long, EnergyNode> byId = new ConcurrentHashMap<>();
    private final AtomicLong seq = new AtomicLong(1);

    @Override
    public EnergyNode insert(EnergyNode draft) {
        long id = seq.getAndIncrement();
        EnergyNode saved = new EnergyNode(
                id, draft.ownerId(), draft.world(), draft.x(), draft.y(), draft.z(),
                draft.outputEu(), draft.radius()
        );
        byId.put(id, saved);
        return saved;
    }

    @Override
    public Optional<EnergyNode> findByLocation(String world, int x, int y, int z) {
        return byId.values().stream()
                .filter(n -> n.world().equals(world) && n.x() == x && n.y() == y && n.z() == z)
                .findFirst();
    }

    @Override
    public List<EnergyNode> findAll() {
        return new ArrayList<>(byId.values());
    }

    @Override
    public List<EnergyNode> findByOwner(UUID ownerId) {
        return byId.values().stream().filter(n -> n.ownerId().equals(ownerId)).toList();
    }

    @Override
    public void delete(long id) {
        byId.remove(id);
    }

    @Override
    public double availableEnergyAt(String world, int x, int y, int z) {
        double sum = 0;
        for (EnergyNode node : byId.values()) {
            if (node.covers(world, x, y, z)) {
                sum += node.outputEu();
            }
        }
        return sum;
    }
}
