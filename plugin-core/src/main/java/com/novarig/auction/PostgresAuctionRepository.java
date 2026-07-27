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

public final class PostgresAuctionRepository implements AuctionRepository {
    private final DataSource dataSource;

    public PostgresAuctionRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public AuctionListing insert(UUID sellerId, String itemKey, int amount, BigDecimal priceNova) {
        String sql = """
                INSERT INTO auction_listings (seller_id, item_key, amount, price_nova)
                VALUES (?, ?, ?, ?)
                RETURNING id, created_at, active
                """;
        try (Connection c = dataSource.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setObject(1, sellerId);
            ps.setString(2, itemKey);
            ps.setInt(3, amount);
            ps.setBigDecimal(4, priceNova);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return new AuctionListing(
                        rs.getLong("id"),
                        sellerId,
                        itemKey,
                        amount,
                        priceNova,
                        rs.getTimestamp("created_at").toInstant(),
                        rs.getBoolean("active")
                );
            }
        } catch (SQLException e) {
            throw new PersistenceException("auction insert", e);
        }
    }

    @Override
    public Optional<AuctionListing> findActive(long id) {
        String sql = "SELECT * FROM auction_listings WHERE id = ? AND active = TRUE";
        try (Connection c = dataSource.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                return Optional.of(map(rs));
            }
        } catch (SQLException e) {
            throw new PersistenceException("auction find", e);
        }
    }

    @Override
    public List<AuctionListing> listActive(int limit) {
        String sql = "SELECT * FROM auction_listings WHERE active = TRUE ORDER BY created_at DESC LIMIT ?";
        try (Connection c = dataSource.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                List<AuctionListing> list = new ArrayList<>();
                while (rs.next()) {
                    list.add(map(rs));
                }
                return list;
            }
        } catch (SQLException e) {
            throw new PersistenceException("auction list", e);
        }
    }

    @Override
    public int countActiveBySeller(UUID sellerId) {
        String sql = "SELECT COUNT(*) FROM auction_listings WHERE seller_id = ? AND active = TRUE";
        try (Connection c = dataSource.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setObject(1, sellerId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            throw new PersistenceException("auction count", e);
        }
    }

    @Override
    public void deactivate(long id) {
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement("UPDATE auction_listings SET active = FALSE WHERE id = ?")) {
            ps.setLong(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new PersistenceException("auction deactivate", e);
        }
    }

    private static AuctionListing map(ResultSet rs) throws SQLException {
        return new AuctionListing(
                rs.getLong("id"),
                (UUID) rs.getObject("seller_id"),
                rs.getString("item_key"),
                rs.getInt("amount"),
                rs.getBigDecimal("price_nova"),
                rs.getTimestamp("created_at").toInstant(),
                rs.getBoolean("active")
        );
    }
}
