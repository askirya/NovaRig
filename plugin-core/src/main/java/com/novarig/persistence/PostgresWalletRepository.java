package com.novarig.persistence;

import com.novarig.economy.Currency;
import com.novarig.economy.LedgerEntry;
import com.novarig.economy.LedgerReason;
import com.novarig.economy.Wallet;
import com.novarig.economy.WalletRepository;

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

public final class PostgresWalletRepository implements WalletRepository {
    private final DataSource dataSource;

    public PostgresWalletRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public void ensurePlayer(UUID playerId, String name) {
        try (Connection connection = dataSource.getConnection()) {
            connection.setAutoCommit(false);
            try {
                upsertPlayer(connection, playerId, name);
                ensureWalletRow(connection, playerId);
                connection.commit();
            } catch (SQLException e) {
                connection.rollback();
                throw e;
            } finally {
                connection.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new PersistenceException("ensurePlayer failed for " + playerId, e);
        }
    }

    @Override
    public Wallet getOrCreateWallet(UUID playerId) {
        try (Connection connection = dataSource.getConnection()) {
            connection.setAutoCommit(false);
            try {
                ensurePlayerRowExists(connection, playerId);
                ensureWalletRow(connection, playerId);
                Wallet wallet = loadWallet(connection, playerId)
                        .orElseThrow(() -> new PersistenceException("wallet missing after create: " + playerId));
                connection.commit();
                return wallet;
            } catch (SQLException e) {
                connection.rollback();
                throw e;
            } finally {
                connection.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new PersistenceException("getOrCreateWallet failed for " + playerId, e);
        }
    }

    @Override
    public Optional<Wallet> findWallet(UUID playerId) {
        try (Connection connection = dataSource.getConnection()) {
            return loadWallet(connection, playerId);
        } catch (SQLException e) {
            throw new PersistenceException("findWallet failed for " + playerId, e);
        }
    }

    @Override
    public LedgerEntry applyBalanceChange(
            UUID playerId,
            Currency currency,
            BigDecimal delta,
            BigDecimal balanceAfter,
            LedgerReason reason,
            String refType,
            String refId
    ) {
        String column = columnFor(currency);
        String sqlUpdate = "UPDATE wallets SET " + column + " = ?, updated_at = NOW() WHERE player_id = ?";
        String sqlInsert = """
                INSERT INTO ledger_entries
                    (player_id, currency, amount, balance_after, reason, ref_type, ref_id)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                RETURNING id, created_at
                """;

        try (Connection connection = dataSource.getConnection()) {
            connection.setAutoCommit(false);
            try {
                ensurePlayerRowExists(connection, playerId);
                ensureWalletRow(connection, playerId);

                try (PreparedStatement update = connection.prepareStatement(sqlUpdate)) {
                    update.setBigDecimal(1, balanceAfter);
                    update.setObject(2, playerId);
                    int updated = update.executeUpdate();
                    if (updated != 1) {
                        throw new PersistenceException("wallet update affected " + updated + " rows");
                    }
                }

                try (PreparedStatement insert = connection.prepareStatement(sqlInsert)) {
                    insert.setObject(1, playerId);
                    insert.setString(2, currency.name());
                    insert.setBigDecimal(3, delta);
                    insert.setBigDecimal(4, balanceAfter);
                    insert.setString(5, reason.name());
                    insert.setString(6, refType);
                    insert.setString(7, refId);
                    try (ResultSet rs = insert.executeQuery()) {
                        if (!rs.next()) {
                            throw new PersistenceException("ledger insert returned no row");
                        }
                        long id = rs.getLong("id");
                        Instant createdAt = rs.getTimestamp("created_at").toInstant();
                        connection.commit();
                        return new LedgerEntry(
                                id, playerId, currency, delta, balanceAfter, reason, refType, refId, createdAt
                        );
                    }
                }
            } catch (SQLException e) {
                connection.rollback();
                throw e;
            } finally {
                connection.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new PersistenceException("applyBalanceChange failed for " + playerId, e);
        }
    }

    @Override
    public List<LedgerEntry> recentEntries(UUID playerId, int limit) {
        String sql = """
                SELECT id, player_id, currency, amount, balance_after, reason, ref_type, ref_id, created_at
                FROM ledger_entries
                WHERE player_id = ?
                ORDER BY id DESC
                LIMIT ?
                """;
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setObject(1, playerId);
            statement.setInt(2, Math.max(0, limit));
            try (ResultSet rs = statement.executeQuery()) {
                List<LedgerEntry> result = new ArrayList<>();
                while (rs.next()) {
                    result.add(mapEntry(rs));
                }
                return result;
            }
        } catch (SQLException e) {
            throw new PersistenceException("recentEntries failed for " + playerId, e);
        }
    }

    private void upsertPlayer(Connection connection, UUID playerId, String name) throws SQLException {
        String sql = """
                INSERT INTO players (uuid, name)
                VALUES (?, ?)
                ON CONFLICT (uuid) DO UPDATE
                SET name = EXCLUDED.name, updated_at = NOW()
                """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setObject(1, playerId);
            statement.setString(2, truncateName(name));
            statement.executeUpdate();
        }
    }

    private void ensurePlayerRowExists(Connection connection, UUID playerId) throws SQLException {
        String sql = """
                INSERT INTO players (uuid, name)
                VALUES (?, ?)
                ON CONFLICT (uuid) DO NOTHING
                """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setObject(1, playerId);
            statement.setString(2, "unknown");
            statement.executeUpdate();
        }
    }

    private void ensureWalletRow(Connection connection, UUID playerId) throws SQLException {
        String sql = """
                INSERT INTO wallets (player_id)
                VALUES (?)
                ON CONFLICT (player_id) DO NOTHING
                """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setObject(1, playerId);
            statement.executeUpdate();
        }
    }

    private Optional<Wallet> loadWallet(Connection connection, UUID playerId) throws SQLException {
        String sql = "SELECT player_id, nova, bnova, ac FROM wallets WHERE player_id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setObject(1, playerId);
            try (ResultSet rs = statement.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                return Optional.of(new Wallet(
                        (UUID) rs.getObject("player_id"),
                        rs.getBigDecimal("nova"),
                        rs.getBigDecimal("bnova"),
                        rs.getBigDecimal("ac")
                ));
            }
        }
    }

    private static LedgerEntry mapEntry(ResultSet rs) throws SQLException {
        Timestamp created = rs.getTimestamp("created_at");
        return new LedgerEntry(
                rs.getLong("id"),
                (UUID) rs.getObject("player_id"),
                Currency.valueOf(rs.getString("currency")),
                rs.getBigDecimal("amount"),
                rs.getBigDecimal("balance_after"),
                LedgerReason.valueOf(rs.getString("reason")),
                rs.getString("ref_type"),
                rs.getString("ref_id"),
                created.toInstant()
        );
    }

    private static String columnFor(Currency currency) {
        return switch (currency) {
            case NOVA -> "nova";
            case BNOVA -> "bnova";
            case AC -> "ac";
        };
    }

    private static String truncateName(String name) {
        if (name == null || name.isBlank()) {
            return "unknown";
        }
        return name.length() <= 16 ? name : name.substring(0, 16);
    }
}
