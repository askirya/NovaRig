package com.novarig.corp;

import com.novarig.persistence.PersistenceException;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public final class PostgresCorpRepository implements CorpRepository {
    private final DataSource dataSource;

    public PostgresCorpRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public Corporation create(String name, String tag, UUID ownerId) {
        String sql = """
                INSERT INTO corporations (name, tag, owner_id)
                VALUES (?, ?, ?)
                RETURNING id, bank_bnova, level
                """;
        try (Connection c = dataSource.getConnection()) {
            c.setAutoCommit(false);
            try {
                long id;
                BigDecimal bank;
                int level;
                try (PreparedStatement ps = c.prepareStatement(sql)) {
                    ps.setString(1, name);
                    ps.setString(2, tag.toUpperCase());
                    ps.setObject(3, ownerId);
                    try (ResultSet rs = ps.executeQuery()) {
                        rs.next();
                        id = rs.getLong("id");
                        bank = rs.getBigDecimal("bank_bnova");
                        level = rs.getInt("level");
                    }
                }
                try (PreparedStatement ps = c.prepareStatement(
                        "INSERT INTO corporation_members (corp_id, player_id, role) VALUES (?, ?, 'OWNER')")) {
                    ps.setLong(1, id);
                    ps.setObject(2, ownerId);
                    ps.executeUpdate();
                }
                c.commit();
                return new Corporation(id, name, tag.toUpperCase(), ownerId, bank, level);
            } catch (SQLException e) {
                c.rollback();
                throw e;
            } finally {
                c.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new PersistenceException("corp create", e);
        }
    }

    @Override
    public Optional<Corporation> findById(long id) {
        return queryOne("SELECT * FROM corporations WHERE id = ?", ps -> ps.setLong(1, id));
    }

    @Override
    public Optional<Corporation> findByPlayer(UUID playerId) {
        String sql = """
                SELECT c.* FROM corporations c
                JOIN corporation_members m ON m.corp_id = c.id
                WHERE m.player_id = ?
                """;
        return queryOne(sql, ps -> ps.setObject(1, playerId));
    }

    @Override
    public Optional<Corporation> findByTag(String tag) {
        return queryOne("SELECT * FROM corporations WHERE tag = ?", ps -> ps.setString(1, tag.toUpperCase()));
    }

    @Override
    public void addMember(long corpId, UUID playerId, String role) {
        String sql = """
                INSERT INTO corporation_members (corp_id, player_id, role)
                VALUES (?, ?, ?)
                ON CONFLICT (player_id) DO UPDATE SET corp_id = EXCLUDED.corp_id, role = EXCLUDED.role
                """;
        try (Connection c = dataSource.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, corpId);
            ps.setObject(2, playerId);
            ps.setString(3, role);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new PersistenceException("corp addMember", e);
        }
    }

    @Override
    public void removeMember(UUID playerId) {
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement("DELETE FROM corporation_members WHERE player_id = ?")) {
            ps.setObject(1, playerId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new PersistenceException("corp removeMember", e);
        }
    }

    @Override
    public List<UUID> members(long corpId) {
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT player_id FROM corporation_members WHERE corp_id = ?")) {
            ps.setLong(1, corpId);
            try (ResultSet rs = ps.executeQuery()) {
                List<UUID> list = new ArrayList<>();
                while (rs.next()) {
                    list.add((UUID) rs.getObject("player_id"));
                }
                return list;
            }
        } catch (SQLException e) {
            throw new PersistenceException("corp members", e);
        }
    }

    @Override
    public int memberCount(long corpId) {
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT COUNT(*) FROM corporation_members WHERE corp_id = ?")) {
            ps.setLong(1, corpId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            throw new PersistenceException("corp memberCount", e);
        }
    }

    @Override
    public void setBank(long corpId, BigDecimal bnova) {
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement("UPDATE corporations SET bank_bnova = ? WHERE id = ?")) {
            ps.setBigDecimal(1, bnova);
            ps.setLong(2, corpId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new PersistenceException("corp setBank", e);
        }
    }

    @Override
    public Map<String, Integer> warehouse(long corpId) {
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "SELECT item_key, amount FROM corporation_warehouse WHERE corp_id = ? AND amount > 0")) {
            ps.setLong(1, corpId);
            try (ResultSet rs = ps.executeQuery()) {
                Map<String, Integer> map = new HashMap<>();
                while (rs.next()) {
                    map.put(rs.getString("item_key"), rs.getInt("amount"));
                }
                return map;
            }
        } catch (SQLException e) {
            throw new PersistenceException("corp warehouse", e);
        }
    }

    @Override
    public void setWarehouseAmount(long corpId, String itemKey, int amount) {
        if (amount <= 0) {
            try (Connection c = dataSource.getConnection();
                 PreparedStatement ps = c.prepareStatement(
                         "DELETE FROM corporation_warehouse WHERE corp_id = ? AND item_key = ?")) {
                ps.setLong(1, corpId);
                ps.setString(2, itemKey);
                ps.executeUpdate();
            } catch (SQLException e) {
                throw new PersistenceException("corp warehouse delete", e);
            }
            return;
        }
        String sql = """
                INSERT INTO corporation_warehouse (corp_id, item_key, amount)
                VALUES (?, ?, ?)
                ON CONFLICT (corp_id, item_key) DO UPDATE SET amount = EXCLUDED.amount
                """;
        try (Connection c = dataSource.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, corpId);
            ps.setString(2, itemKey);
            ps.setInt(3, amount);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new PersistenceException("corp warehouse set", e);
        }
    }

    private Optional<Corporation> queryOne(String sql, SqlConsumer binder) {
        try (Connection c = dataSource.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            binder.accept(ps);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                return Optional.of(map(rs));
            }
        } catch (SQLException e) {
            throw new PersistenceException("corp query", e);
        }
    }

    private static Corporation map(ResultSet rs) throws SQLException {
        return new Corporation(
                rs.getLong("id"),
                rs.getString("name"),
                rs.getString("tag"),
                (UUID) rs.getObject("owner_id"),
                rs.getBigDecimal("bank_bnova"),
                rs.getInt("level")
        );
    }

    @FunctionalInterface
    private interface SqlConsumer {
        void accept(PreparedStatement ps) throws SQLException;
    }
}
