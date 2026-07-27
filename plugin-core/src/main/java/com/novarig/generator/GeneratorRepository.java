package com.novarig.generator;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface GeneratorRepository {
    GeneratorRecord insert(GeneratorRecord draftWithoutId);

    Optional<GeneratorRecord> findById(long id);

    Optional<GeneratorRecord> findByLocation(String world, int x, int y, int z);

    List<GeneratorRecord> findByOwner(UUID ownerId);

    List<GeneratorRecord> findAll();

    void updateTickState(
            long id,
            double wear,
            int fuelAmount,
            BigDecimal accumulatedNova,
            BigDecimal accumulatedBnova,
            Instant lastProcessedAt,
            boolean energyOk,
            GeneratorStatus status
    );

    void updateType(long id, String typeId);

    void updatePriority(long id, int priority);

    void clearAccumulated(long id);

    void setAccumulated(long id, BigDecimal nova, BigDecimal bnova);

    void delete(long id);

    int countSameTypeNear(String typeId, String world, int x, int y, int z, double radius, Long excludeId);
}
