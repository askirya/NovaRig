package com.novarig.generator;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

public final class InMemoryGeneratorRepository implements GeneratorRepository {
    private final Map<Long, GeneratorRecord> byId = new ConcurrentHashMap<>();
    private final AtomicLong seq = new AtomicLong(1);

    @Override
    public GeneratorRecord insert(GeneratorRecord draft) {
        long id = seq.getAndIncrement();
        GeneratorRecord saved = copy(id, draft);
        byId.put(id, saved);
        return saved;
    }

    @Override
    public Optional<GeneratorRecord> findById(long id) {
        return Optional.ofNullable(byId.get(id));
    }

    @Override
    public Optional<GeneratorRecord> findByLocation(String world, int x, int y, int z) {
        return byId.values().stream()
                .filter(g -> g.world().equals(world) && g.x() == x && g.y() == y && g.z() == z)
                .findFirst();
    }

    @Override
    public List<GeneratorRecord> findByOwner(UUID ownerId) {
        return byId.values().stream().filter(g -> g.ownerId().equals(ownerId)).toList();
    }

    @Override
    public List<GeneratorRecord> findAll() {
        return new ArrayList<>(byId.values());
    }

    @Override
    public void updateTickState(
            long id,
            double wear,
            int fuelAmount,
            BigDecimal accumulatedNova,
            BigDecimal accumulatedBnova,
            Instant lastProcessedAt,
            boolean energyOk,
            GeneratorStatus status
    ) {
        GeneratorRecord g = byId.get(id);
        if (g == null) {
            return;
        }
        byId.put(id, new GeneratorRecord(
                g.id(), g.ownerId(), g.typeId(), g.world(), g.x(), g.y(), g.z(),
                wear, fuelAmount, g.energyPriority(), accumulatedNova, accumulatedBnova,
                lastProcessedAt, energyOk, status
        ));
    }

    @Override
    public void updateType(long id, String typeId) {
        GeneratorRecord g = byId.get(id);
        if (g == null) {
            return;
        }
        byId.put(id, new GeneratorRecord(
                g.id(), g.ownerId(), typeId, g.world(), g.x(), g.y(), g.z(),
                g.wear(), g.fuelAmount(), g.energyPriority(), g.accumulatedNova(), g.accumulatedBnova(),
                g.lastProcessedAt(), g.energyOk(), g.status()
        ));
    }

    @Override
    public void updatePriority(long id, int priority) {
        GeneratorRecord g = byId.get(id);
        if (g == null) {
            return;
        }
        int p = Math.max(1, Math.min(10, priority));
        byId.put(id, new GeneratorRecord(
                g.id(), g.ownerId(), g.typeId(), g.world(), g.x(), g.y(), g.z(),
                g.wear(), g.fuelAmount(), p, g.accumulatedNova(), g.accumulatedBnova(),
                g.lastProcessedAt(), g.energyOk(), g.status()
        ));
    }

    @Override
    public void clearAccumulated(long id) {
        setAccumulated(id, BigDecimal.ZERO.setScale(8), BigDecimal.ZERO.setScale(8));
    }

    @Override
    public void setAccumulated(long id, BigDecimal nova, BigDecimal bnova) {
        GeneratorRecord g = byId.get(id);
        if (g == null) {
            return;
        }
        byId.put(id, new GeneratorRecord(
                g.id(), g.ownerId(), g.typeId(), g.world(), g.x(), g.y(), g.z(),
                g.wear(), g.fuelAmount(), g.energyPriority(),
                nova, bnova,
                g.lastProcessedAt(), g.energyOk(), g.status()
        ));
    }

    @Override
    public void delete(long id) {
        byId.remove(id);
    }

    @Override
    public int countSameTypeNear(String typeId, String world, int x, int y, int z, double radius, Long excludeId) {
        double r2 = radius * radius;
        int others = 0;
        for (GeneratorRecord g : byId.values()) {
            if (excludeId != null && g.id() == excludeId) {
                continue;
            }
            if (!g.typeId().equals(typeId) || !g.world().equals(world)) {
                continue;
            }
            double dx = g.x() - x;
            double dy = g.y() - y;
            double dz = g.z() - z;
            if (dx * dx + dy * dy + dz * dz <= r2) {
                others++;
            }
        }
        return others + 1;
    }

    private static GeneratorRecord copy(long id, GeneratorRecord draft) {
        return new GeneratorRecord(
                id, draft.ownerId(), draft.typeId(), draft.world(), draft.x(), draft.y(), draft.z(),
                draft.wear(), draft.fuelAmount(), draft.energyPriority(),
                draft.accumulatedNova(), draft.accumulatedBnova(),
                draft.lastProcessedAt(), draft.energyOk(), draft.status()
        );
    }
}
