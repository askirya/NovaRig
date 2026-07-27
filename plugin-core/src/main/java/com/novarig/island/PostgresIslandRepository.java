package com.novarig.island;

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

public final class PostgresIslandRepository implements IslandRepository {
    private final DataSource dataSource;

    public PostgresIslandRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public Optional<IslandRecord> findByPlayer(UUID playerId) {
        String sql = """
                SELECT player_id, plot_index, size_chunks, biome, shield_on, world, center_x, center_y, center_z, display_name
                FROM islands WHERE player_id = ?
                """;
        try (Connection c = dataSource.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setObject(1, playerId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                return Optional.of(map(rs));
            }
        } catch (SQLException e) {
            throw new PersistenceException("findByPlayer island", e);
        }
    }

    @Override
    public Optional<IslandRecord> findByLocation(String world, int x, int z) {
        String sql = """
                SELECT player_id, plot_index, size_chunks, biome, shield_on, world, center_x, center_y, center_z, display_name
                FROM islands WHERE world = ?
                """;
        try (Connection c = dataSource.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, world);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    IslandRecord island = map(rs);
                    if (island.contains(world, x, z)) {
                        return Optional.of(island);
                    }
                }
                return Optional.empty();
            }
        } catch (SQLException e) {
            throw new PersistenceException("findByLocation island", e);
        }
    }

    @Override
    public int nextPlotIndex() {
        String sql = "SELECT COALESCE(MAX(plot_index) + 1, 0) AS next FROM islands";
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getInt("next");
        } catch (SQLException e) {
            throw new PersistenceException("nextPlotIndex", e);
        }
    }

    @Override
    public IslandRecord insert(IslandRecord island) {
        String sql = """
                INSERT INTO islands
                (player_id, plot_index, size_chunks, biome, shield_on, world, center_x, center_y, center_z, display_name)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;
        try (Connection c = dataSource.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            bind(ps, island);
            ps.executeUpdate();
            return island;
        } catch (SQLException e) {
            throw new PersistenceException("insert island", e);
        }
    }

    @Override
    public void update(IslandRecord island) {
        String sql = """
                UPDATE islands SET size_chunks = ?, biome = ?, shield_on = ?,
                world = ?, center_x = ?, center_y = ?, center_z = ?, display_name = ?
                WHERE player_id = ?
                """;
        try (Connection c = dataSource.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, island.sizeChunks());
            ps.setString(2, island.biome());
            ps.setBoolean(3, island.shieldOn());
            ps.setString(4, island.world());
            ps.setInt(5, island.centerX());
            ps.setInt(6, island.centerY());
            ps.setInt(7, island.centerZ());
            ps.setString(8, island.displayName());
            ps.setObject(9, island.playerId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new PersistenceException("update island", e);
        }
    }

    @Override
    public List<IslandRecord> findAll() {
        String sql = """
                SELECT player_id, plot_index, size_chunks, biome, shield_on, world, center_x, center_y, center_z, display_name
                FROM islands
                """;
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            List<IslandRecord> list = new ArrayList<>();
            while (rs.next()) {
                list.add(map(rs));
            }
            return list;
        } catch (SQLException e) {
            throw new PersistenceException("findAll islands", e);
        }
    }

    private static void bind(PreparedStatement ps, IslandRecord island) throws SQLException {
        ps.setObject(1, island.playerId());
        ps.setInt(2, island.plotIndex());
        ps.setInt(3, island.sizeChunks());
        ps.setString(4, island.biome());
        ps.setBoolean(5, island.shieldOn());
        ps.setString(6, island.world());
        ps.setInt(7, island.centerX());
        ps.setInt(8, island.centerY());
        ps.setInt(9, island.centerZ());
        ps.setString(10, island.displayName());
    }

    private static IslandRecord map(ResultSet rs) throws SQLException {
        String name = null;
        try {
            name = rs.getString("display_name");
        } catch (SQLException ignored) {
        }
        return new IslandRecord(
                (UUID) rs.getObject("player_id"),
                rs.getInt("plot_index"),
                rs.getInt("size_chunks"),
                rs.getString("biome"),
                rs.getBoolean("shield_on"),
                rs.getString("world"),
                rs.getInt("center_x"),
                rs.getInt("center_y"),
                rs.getInt("center_z"),
                name
        );
    }
}
