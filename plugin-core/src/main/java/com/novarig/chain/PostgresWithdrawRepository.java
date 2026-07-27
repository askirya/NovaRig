package com.novarig.chain;

import com.novarig.persistence.PersistenceException;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public final class PostgresWithdrawRepository {
    private final DataSource dataSource;

    public PostgresWithdrawRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    public WithdrawRequest insert(UUID playerId, BigDecimal amount, BigDecimal fee, BigDecimal net) {
        String sql = """
                INSERT INTO withdraw_requests (player_id, amount_nova, fee_nova, net_nova, status)
                VALUES (?, ?, ?, ?, 'PENDING')
                RETURNING id, created_at
                """;
        try (Connection c = dataSource.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setObject(1, playerId);
            ps.setBigDecimal(2, amount);
            ps.setBigDecimal(3, fee);
            ps.setBigDecimal(4, net);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return new WithdrawRequest(
                        rs.getLong("id"), playerId, amount, fee, net,
                        WithdrawRequest.Status.PENDING,
                        rs.getTimestamp("created_at").toInstant(),
                        null, null, null
                );
            }
        } catch (SQLException e) {
            throw new PersistenceException("withdraw insert", e);
        }
    }

    public Optional<WithdrawRequest> find(long id) {
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT * FROM withdraw_requests WHERE id = ?")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                return Optional.of(map(rs));
            }
        } catch (SQLException e) {
            throw new PersistenceException("withdraw find", e);
        }
    }

    public List<WithdrawRequest> listByStatus(WithdrawRequest.Status status, int limit) {
        String sql = "SELECT * FROM withdraw_requests WHERE status = ? ORDER BY created_at ASC LIMIT ?";
        try (Connection c = dataSource.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, status.name());
            ps.setInt(2, limit);
            try (ResultSet rs = ps.executeQuery()) {
                List<WithdrawRequest> out = new ArrayList<>();
                while (rs.next()) {
                    out.add(map(rs));
                }
                return out;
            }
        } catch (SQLException e) {
            throw new PersistenceException("withdraw list", e);
        }
    }

    public List<WithdrawRequest> listByPlayer(UUID playerId, int limit) {
        String sql = "SELECT * FROM withdraw_requests WHERE player_id = ? ORDER BY created_at DESC LIMIT ?";
        try (Connection c = dataSource.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setObject(1, playerId);
            ps.setInt(2, limit);
            try (ResultSet rs = ps.executeQuery()) {
                List<WithdrawRequest> out = new ArrayList<>();
                while (rs.next()) {
                    out.add(map(rs));
                }
                return out;
            }
        } catch (SQLException e) {
            throw new PersistenceException("withdraw list player", e);
        }
    }

    public boolean updateStatus(long id, WithdrawRequest.Status status, UUID by, String note) {
        String sql = """
                UPDATE withdraw_requests
                SET status = ?, resolved_at = NOW(), resolved_by = ?, note = ?
                WHERE id = ? AND status = 'PENDING'
                """;
        try (Connection c = dataSource.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, status.name());
            if (by == null) {
                ps.setNull(2, Types.OTHER);
            } else {
                ps.setObject(2, by);
            }
            ps.setString(3, note);
            ps.setLong(4, id);
            return ps.executeUpdate() == 1;
        } catch (SQLException e) {
            throw new PersistenceException("withdraw update", e);
        }
    }

    public BigDecimal sumAmountSince(UUID playerIdOrNull, Instant since, WithdrawRequest.Status... statuses) {
        StringBuilder in = new StringBuilder();
        for (int i = 0; i < statuses.length; i++) {
            if (i > 0) {
                in.append(',');
            }
            in.append('\'').append(statuses[i].name()).append('\'');
        }
        String sql = playerIdOrNull == null
                ? "SELECT COALESCE(SUM(amount_nova),0) FROM withdraw_requests WHERE status IN (" + in + ") AND created_at >= ?"
                : "SELECT COALESCE(SUM(amount_nova),0) FROM withdraw_requests WHERE player_id = ? AND status IN (" + in + ") AND created_at >= ?";
        try (Connection c = dataSource.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            if (playerIdOrNull == null) {
                ps.setTimestamp(1, Timestamp.from(since));
            } else {
                ps.setObject(1, playerIdOrNull);
                ps.setTimestamp(2, Timestamp.from(since));
            }
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getBigDecimal(1).setScale(8, java.math.RoundingMode.HALF_UP);
            }
        } catch (SQLException e) {
            throw new PersistenceException("withdraw sum", e);
        }
    }

    public void addReserve(BigDecimal amount) {
        String sql = """
                UPDATE economy_reserve
                SET nova_balance = GREATEST(0, nova_balance + ?), updated_at = NOW()
                WHERE id = 1
                """;
        try (Connection c = dataSource.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setBigDecimal(1, amount);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new PersistenceException("reserve add", e);
        }
    }

    public BigDecimal reserveBalance() {
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT nova_balance FROM economy_reserve WHERE id = 1")) {
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return BigDecimal.ZERO.setScale(8);
                }
                return rs.getBigDecimal(1).setScale(8, java.math.RoundingMode.HALF_UP);
            }
        } catch (SQLException e) {
            throw new PersistenceException("reserve balance", e);
        }
    }

    private static WithdrawRequest map(ResultSet rs) throws SQLException {
        Timestamp resolved = rs.getTimestamp("resolved_at");
        Object by = rs.getObject("resolved_by");
        return new WithdrawRequest(
                rs.getLong("id"),
                (UUID) rs.getObject("player_id"),
                rs.getBigDecimal("amount_nova"),
                rs.getBigDecimal("fee_nova"),
                rs.getBigDecimal("net_nova"),
                WithdrawRequest.Status.valueOf(rs.getString("status")),
                rs.getTimestamp("created_at").toInstant(),
                resolved == null ? null : resolved.toInstant(),
                by == null ? null : (UUID) by,
                rs.getString("note")
        );
    }
}
