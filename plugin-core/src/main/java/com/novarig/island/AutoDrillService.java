package com.novarig.island;

import com.novarig.notify.SystemNotify;
import com.novarig.persistence.PersistenceException;
import com.novarig.resource.CustomItems;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Island auto-drill: slow regolith drip for online owners (no emit).
 */
public final class AutoDrillService {
    public record Drill(long id, UUID ownerId, String world, int x, int y, int z, Instant lastTickAt) {
    }

    private final JavaPlugin plugin;
    private final CustomItems items;
    private final SystemNotify notify;
    private final DataSource dataSource;
    private final Map<String, Drill> byLoc = new ConcurrentHashMap<>();
    private final AtomicLong memSeq = new AtomicLong(1);

    public AutoDrillService(JavaPlugin plugin, CustomItems items, SystemNotify notify, DataSource dataSourceOrNull) {
        this.plugin = plugin;
        this.items = items;
        this.notify = notify;
        this.dataSource = dataSourceOrNull;
        loadAll();
    }

    public boolean place(Player player, Block block) {
        String key = key(block);
        if (byLoc.containsKey(key)) {
            notify.warn(player, "Drill slot occupied");
            return false;
        }
        block.setType(Material.DISPENSER, false);
        Drill drill = insert(player.getUniqueId(), block.getWorld().getName(), block.getX(), block.getY(), block.getZ());
        byLoc.put(key, drill);
        notify.info(player, "Auto-Drill online — mines when you are online");
        return true;
    }

    public Optional<Drill> at(Block block) {
        return Optional.ofNullable(byLoc.get(key(block)));
    }

    public void breakAt(Player player, Block block) {
        Drill drill = byLoc.remove(key(block));
        if (drill == null) {
            return;
        }
        delete(drill.id());
        block.setType(Material.AIR, false);
        if (player.getGameMode() != GameMode.CREATIVE) {
            block.getWorld().dropItemNaturally(block.getLocation(), items.autoDrill(1));
        }
    }

    public void tick() {
        Instant now = Instant.now();
        for (Drill drill : List.copyOf(byLoc.values())) {
            if (drill.lastTickAt().plusSeconds(60).isAfter(now)) {
                continue;
            }
            Player owner = Bukkit.getPlayer(drill.ownerId());
            if (owner == null || !owner.isOnline()) {
                continue;
            }
            int amount = ThreadLocalRandom.current().nextInt(1, 3);
            owner.getInventory().addItem(items.lunarRegolith(amount)).forEach((i, left) ->
                    owner.getWorld().dropItemNaturally(owner.getLocation(), left));
            Drill updated = new Drill(drill.id(), drill.ownerId(), drill.world(), drill.x(), drill.y(), drill.z(), now);
            byLoc.put(key(drill.world(), drill.x(), drill.y(), drill.z()), updated);
            touch(drill.id(), now);
        }
    }

    private void loadAll() {
        if (dataSource == null) {
            return;
        }
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT * FROM auto_drills");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Drill d = new Drill(
                        rs.getLong("id"),
                        (UUID) rs.getObject("owner_id"),
                        rs.getString("world"),
                        rs.getInt("x"),
                        rs.getInt("y"),
                        rs.getInt("z"),
                        rs.getTimestamp("last_tick_at").toInstant()
                );
                byLoc.put(key(d.world(), d.x(), d.y(), d.z()), d);
            }
        } catch (SQLException e) {
            plugin.getLogger().warning("auto_drills load: " + e.getMessage());
        }
    }

    private Drill insert(UUID ownerId, String world, int x, int y, int z) {
        if (dataSource == null) {
            return new Drill(memSeq.getAndIncrement(), ownerId, world, x, y, z, Instant.now());
        }
        String sql = """
                INSERT INTO auto_drills (owner_id, world, x, y, z)
                VALUES (?, ?, ?, ?, ?)
                RETURNING id, last_tick_at
                """;
        try (Connection c = dataSource.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setObject(1, ownerId);
            ps.setString(2, world);
            ps.setInt(3, x);
            ps.setInt(4, y);
            ps.setInt(5, z);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return new Drill(rs.getLong("id"), ownerId, world, x, y, z, rs.getTimestamp("last_tick_at").toInstant());
            }
        } catch (SQLException e) {
            throw new PersistenceException("auto_drill insert", e);
        }
    }

    private void touch(long id, Instant at) {
        if (dataSource == null) {
            return;
        }
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement("UPDATE auto_drills SET last_tick_at = ? WHERE id = ?")) {
            ps.setTimestamp(1, java.sql.Timestamp.from(at));
            ps.setLong(2, id);
            ps.executeUpdate();
        } catch (SQLException ignored) {
        }
    }

    private void delete(long id) {
        if (dataSource == null) {
            return;
        }
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement("DELETE FROM auto_drills WHERE id = ?")) {
            ps.setLong(1, id);
            ps.executeUpdate();
        } catch (SQLException ignored) {
        }
    }

    private static String key(Block block) {
        return key(block.getWorld().getName(), block.getX(), block.getY(), block.getZ());
    }

    private static String key(String world, int x, int y, int z) {
        return world + ":" + x + ":" + y + ":" + z;
    }
}
