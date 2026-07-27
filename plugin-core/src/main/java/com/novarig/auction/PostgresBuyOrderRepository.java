package com.novarig.auction;

import com.novarig.persistence.PersistenceException;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public final class PostgresBuyOrderRepository {
    private final DataSource dataSource;

    public PostgresBuyOrderRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    public BuyOrder insert(UUID buyerId, String itemKey, int amount, BigDecimal pricePerUnit, BigDecimal escrow) {
        String sql = """
                INSERT INTO auction_buy_orders (buyer_id, item_key, amount, price_per_unit, escrow_nova)
                VALUES (?, ?, ?, ?, ?)
                RETURNING id, filled, active, created_at
                """;
        try (Connection c = dataSource.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setObject(1, buyerId);
            ps.setString(2, itemKey);
            ps.setInt(3, amount);
            ps.setBigDecimal(4, pricePerUnit);
            ps.setBigDecimal(5, escrow);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return new BuyOrder(
                        rs.getLong("id"), buyerId, itemKey, amount, pricePerUnit, escrow,
                        rs.getInt("filled"), rs.getBoolean("active"),
                        rs.getTimestamp("created_at").toInstant()
                );
            }
        } catch (SQLException e) {
            throw new PersistenceException("buy order insert", e);
        }
    }

    public Optional<BuyOrder> findActive(long id) {
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT * FROM auction_buy_orders WHERE id = ? AND active = TRUE")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                return Optional.of(map(rs));
            }
        } catch (SQLException e) {
            throw new PersistenceException("buy order find", e);
        }
    }

    public List<BuyOrder> listActive(int limit) {
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "SELECT * FROM auction_buy_orders WHERE active = TRUE ORDER BY created_at DESC LIMIT ?")) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                List<BuyOrder> list = new ArrayList<>();
                while (rs.next()) {
                    list.add(map(rs));
                }
                return list;
            }
        } catch (SQLException e) {
            throw new PersistenceException("buy order list", e);
        }
    }

    public void updateFilled(long id, int filled, boolean active, BigDecimal escrowLeft) {
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "UPDATE auction_buy_orders SET filled = ?, active = ?, escrow_nova = ? WHERE id = ?")) {
            ps.setInt(1, filled);
            ps.setBoolean(2, active);
            ps.setBigDecimal(3, escrowLeft);
            ps.setLong(4, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new PersistenceException("buy order update", e);
        }
    }

    private static BuyOrder map(ResultSet rs) throws SQLException {
        return new BuyOrder(
                rs.getLong("id"),
                (UUID) rs.getObject("buyer_id"),
                rs.getString("item_key"),
                rs.getInt("amount"),
                rs.getBigDecimal("price_per_unit"),
                rs.getBigDecimal("escrow_nova"),
                rs.getInt("filled"),
                rs.getBoolean("active"),
                rs.getTimestamp("created_at").toInstant()
        );
    }
}
