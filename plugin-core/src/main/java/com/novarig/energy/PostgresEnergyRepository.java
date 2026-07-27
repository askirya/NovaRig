package com.novarig.energy;

import com.novarig.persistence.PersistenceException;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public final class PostgresEnergyRepository implements EnergyRepository {
    private final DataSource dataSource;

    public PostgresEnergyRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public EnergyNode insert(EnergyNode draft) {
        String sql = """
                INSERT INTO energy_nodes (owner_id, world, x, y, z, output_eu, radius)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                RETURNING id
                """;
        try (Connection c = dataSource.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setObject(1, draft.ownerId());
            ps.setString(2, draft.world());
            ps.setInt(3, draft.x());
            ps.setInt(4, draft.y());
            ps.setInt(5, draft.z());
            ps.setDouble(6, draft.outputEu());
            ps.setDouble(7, draft.radius());
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return new EnergyNode(
                        rs.getLong(1), draft.ownerId(), draft.world(), draft.x(), draft.y(), draft.z(),
                        draft.outputEu(), draft.radius()
                );
            }
        } catch (SQLException e) {
            throw new PersistenceException("insert energy node", e);
        }
    }

    @Override
    public Optional<EnergyNode> findByLocation(String world, int x, int y, int z) {
        String sql = "SELECT * FROM energy_nodes WHERE world = ? AND x = ? AND y = ? AND z = ?";
        try (Connection c = dataSource.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, world);
            ps.setInt(2, x);
            ps.setInt(3, y);
            ps.setInt(4, z);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                return Optional.of(map(rs));
            }
        } catch (SQLException e) {
            throw new PersistenceException("find energy node", e);
        }
    }

    @Override
    public List<EnergyNode> findAll() {
        return list("SELECT * FROM energy_nodes", ps -> {
        });
    }

    @Override
    public List<EnergyNode> findByOwner(UUID ownerId) {
        return list("SELECT * FROM energy_nodes WHERE owner_id = ?", ps -> ps.setObject(1, ownerId));
    }

    @Override
    public void delete(long id) {
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement("DELETE FROM energy_nodes WHERE id = ?")) {
            ps.setLong(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new PersistenceException("delete energy node", e);
        }
    }

    @Override
    public double availableEnergyAt(String world, int x, int y, int z) {
        double sum = 0;
        for (EnergyNode node : findAll()) {
            if (node.covers(world, x, y, z)) {
                sum += node.outputEu();
            }
        }
        return sum;
    }

    private List<EnergyNode> list(String sql, SqlConsumer binder) {
        try (Connection c = dataSource.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            binder.accept(ps);
            try (ResultSet rs = ps.executeQuery()) {
                List<EnergyNode> list = new ArrayList<>();
                while (rs.next()) {
                    list.add(map(rs));
                }
                return list;
            }
        } catch (SQLException e) {
            throw new PersistenceException("list energy", e);
        }
    }

    private static EnergyNode map(ResultSet rs) throws SQLException {
        return new EnergyNode(
                rs.getLong("id"),
                (UUID) rs.getObject("owner_id"),
                rs.getString("world"),
                rs.getInt("x"),
                rs.getInt("y"),
                rs.getInt("z"),
                rs.getDouble("output_eu"),
                rs.getDouble("radius")
        );
    }

    @FunctionalInterface
    private interface SqlConsumer {
        void accept(PreparedStatement ps) throws SQLException;
    }
}
