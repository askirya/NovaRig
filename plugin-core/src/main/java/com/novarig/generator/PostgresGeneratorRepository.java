package com.novarig.generator;

import com.novarig.persistence.PersistenceException;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public final class PostgresGeneratorRepository implements GeneratorRepository {
    private final DataSource dataSource;

    public PostgresGeneratorRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public GeneratorRecord insert(GeneratorRecord draft) {
        String sql = """
                INSERT INTO generators
                (owner_id, type_id, world, x, y, z, wear, fuel_amount, energy_priority,
                 accumulated_nova, accumulated_bnova, last_processed_at, energy_ok, status)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                RETURNING id
                """;
        try (Connection c = dataSource.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setObject(1, draft.ownerId());
            ps.setString(2, draft.typeId());
            ps.setString(3, draft.world());
            ps.setInt(4, draft.x());
            ps.setInt(5, draft.y());
            ps.setInt(6, draft.z());
            ps.setDouble(7, draft.wear());
            ps.setInt(8, draft.fuelAmount());
            ps.setInt(9, draft.energyPriority());
            ps.setBigDecimal(10, draft.accumulatedNova());
            ps.setBigDecimal(11, draft.accumulatedBnova());
            ps.setTimestamp(12, Timestamp.from(draft.lastProcessedAt()));
            ps.setBoolean(13, draft.energyOk());
            ps.setString(14, draft.status().name());
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return withId(rs.getLong(1), draft);
            }
        } catch (SQLException e) {
            throw new PersistenceException("insert generator", e);
        }
    }

    @Override
    public Optional<GeneratorRecord> findById(long id) {
        return queryOne("SELECT * FROM generators WHERE id = ?", ps -> ps.setLong(1, id));
    }

    @Override
    public Optional<GeneratorRecord> findByLocation(String world, int x, int y, int z) {
        return queryOne(
                "SELECT * FROM generators WHERE world = ? AND x = ? AND y = ? AND z = ?",
                ps -> {
                    ps.setString(1, world);
                    ps.setInt(2, x);
                    ps.setInt(3, y);
                    ps.setInt(4, z);
                }
        );
    }

    @Override
    public List<GeneratorRecord> findByOwner(UUID ownerId) {
        return queryMany("SELECT * FROM generators WHERE owner_id = ?", ps -> ps.setObject(1, ownerId));
    }

    @Override
    public List<GeneratorRecord> findAll() {
        return queryMany("SELECT * FROM generators", ps -> {
        });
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
        String sql = """
                UPDATE generators SET wear = ?, fuel_amount = ?, accumulated_nova = ?, accumulated_bnova = ?,
                last_processed_at = ?, energy_ok = ?, status = ?
                WHERE id = ?
                """;
        try (Connection c = dataSource.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setDouble(1, wear);
            ps.setInt(2, fuelAmount);
            ps.setBigDecimal(3, accumulatedNova);
            ps.setBigDecimal(4, accumulatedBnova);
            ps.setTimestamp(5, Timestamp.from(lastProcessedAt));
            ps.setBoolean(6, energyOk);
            ps.setString(7, status.name());
            ps.setLong(8, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new PersistenceException("updateTickState", e);
        }
    }

    @Override
    public void updateType(long id, String typeId) {
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement("UPDATE generators SET type_id = ? WHERE id = ?")) {
            ps.setString(1, typeId);
            ps.setLong(2, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new PersistenceException("updateType", e);
        }
    }

    @Override
    public void updatePriority(long id, int priority) {
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement("UPDATE generators SET energy_priority = ? WHERE id = ?")) {
            ps.setInt(1, Math.max(1, Math.min(10, priority)));
            ps.setLong(2, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new PersistenceException("updatePriority", e);
        }
    }

    @Override
    public void clearAccumulated(long id) {
        setAccumulated(id, BigDecimal.ZERO, BigDecimal.ZERO);
    }

    @Override
    public void setAccumulated(long id, BigDecimal nova, BigDecimal bnova) {
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "UPDATE generators SET accumulated_nova = ?, accumulated_bnova = ? WHERE id = ?")) {
            ps.setBigDecimal(1, nova);
            ps.setBigDecimal(2, bnova);
            ps.setLong(3, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new PersistenceException("setAccumulated", e);
        }
    }

    @Override
    public void delete(long id) {
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement("DELETE FROM generators WHERE id = ?")) {
            ps.setLong(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new PersistenceException("delete generator", e);
        }
    }

    @Override
    public int countSameTypeNear(String typeId, String world, int x, int y, int z, double radius, Long excludeId) {
        String sql = """
                SELECT COUNT(*) FROM generators
                WHERE type_id = ? AND world = ?
                  AND (? IS NULL OR id <> ?)
                  AND (POWER(x - ?, 2) + POWER(y - ?, 2) + POWER(z - ?, 2)) <= POWER(?, 2)
                """;
        try (Connection c = dataSource.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, typeId);
            ps.setString(2, world);
            if (excludeId == null) {
                ps.setObject(3, null);
                ps.setObject(4, null);
            } else {
                ps.setLong(3, excludeId);
                ps.setLong(4, excludeId);
            }
            ps.setInt(5, x);
            ps.setInt(6, y);
            ps.setInt(7, z);
            ps.setDouble(8, radius);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1) + 1;
            }
        } catch (SQLException e) {
            throw new PersistenceException("countSameTypeNear", e);
        }
    }

    private Optional<GeneratorRecord> queryOne(String sql, SqlConsumer binder) {
        try (Connection c = dataSource.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            binder.accept(ps);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                return Optional.of(map(rs));
            }
        } catch (SQLException e) {
            throw new PersistenceException("queryOne generator", e);
        }
    }

    private List<GeneratorRecord> queryMany(String sql, SqlConsumer binder) {
        try (Connection c = dataSource.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            binder.accept(ps);
            try (ResultSet rs = ps.executeQuery()) {
                List<GeneratorRecord> list = new ArrayList<>();
                while (rs.next()) {
                    list.add(map(rs));
                }
                return list;
            }
        } catch (SQLException e) {
            throw new PersistenceException("queryMany generator", e);
        }
    }

    private static GeneratorRecord withId(long id, GeneratorRecord draft) {
        return new GeneratorRecord(
                id, draft.ownerId(), draft.typeId(), draft.world(), draft.x(), draft.y(), draft.z(),
                draft.wear(), draft.fuelAmount(), draft.energyPriority(),
                draft.accumulatedNova(), draft.accumulatedBnova(),
                draft.lastProcessedAt(), draft.energyOk(), draft.status()
        );
    }

    private static GeneratorRecord map(ResultSet rs) throws SQLException {
        int fuel = columnInt(rs, "fuel_amount", 0);
        int priority = columnInt(rs, "energy_priority", 5);
        return new GeneratorRecord(
                rs.getLong("id"),
                (UUID) rs.getObject("owner_id"),
                rs.getString("type_id"),
                rs.getString("world"),
                rs.getInt("x"),
                rs.getInt("y"),
                rs.getInt("z"),
                rs.getDouble("wear"),
                fuel,
                priority,
                rs.getBigDecimal("accumulated_nova"),
                rs.getBigDecimal("accumulated_bnova"),
                rs.getTimestamp("last_processed_at").toInstant(),
                rs.getBoolean("energy_ok"),
                GeneratorStatus.valueOf(rs.getString("status"))
        );
    }

    private static int columnInt(ResultSet rs, String col, int def) {
        try {
            return rs.getInt(col);
        } catch (SQLException e) {
            return def;
        }
    }

    @FunctionalInterface
    private interface SqlConsumer {
        void accept(PreparedStatement ps) throws SQLException;
    }
}
