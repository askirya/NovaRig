package com.novarig.world;

import com.novarig.notify.SystemNotify;
import com.novarig.persistence.PersistenceException;
import org.bukkit.Bukkit;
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
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

public final class ChunkLoaderService {
    public record Loader(long id, UUID ownerId, String world, int x, int y, int z) {
    }

    private final JavaPlugin plugin;
    private final SystemNotify notify;
    private final Repo repo;

    public ChunkLoaderService(JavaPlugin plugin, SystemNotify notify, DataSource dataSourceOrNull) {
        this.plugin = plugin;
        this.notify = notify;
        this.repo = dataSourceOrNull == null ? new MemoryRepo() : new PostgresRepo(dataSourceOrNull);
    }

    public void loadAllTickets() {
        for (Loader loader : repo.findAll()) {
            applyTicket(loader, true);
        }
    }

    public boolean place(Player player, Block block) {
        if (repo.findAt(block.getWorld().getName(), block.getX(), block.getY(), block.getZ()).isPresent()) {
            notify.warn(player, "Chunk loader slot occupied");
            return false;
        }
        block.setType(Material.LODESTONE, false);
        Loader loader = repo.insert(new Loader(
                0, player.getUniqueId(), block.getWorld().getName(),
                block.getX(), block.getY(), block.getZ()
        ));
        applyTicket(loader, true);
        notify.info(player, "Chunk Loader online — offline emit enabled in this chunk");
        return true;
    }

    public void breakAt(Player player, Block block) {
        repo.findAt(block.getWorld().getName(), block.getX(), block.getY(), block.getZ()).ifPresent(loader -> {
            if (!loader.ownerId().equals(player.getUniqueId()) && !player.hasPermission("novarig.admin")) {
                return;
            }
            applyTicket(loader, false);
            repo.delete(loader.id());
        });
    }

    public Optional<Loader> at(Block block) {
        return repo.findAt(block.getWorld().getName(), block.getX(), block.getY(), block.getZ());
    }

    private void applyTicket(Loader loader, boolean add) {
        World world = Bukkit.getWorld(loader.world());
        if (world == null) {
            return;
        }
        int chunkX = loader.x() >> 4;
        int chunkZ = loader.z() >> 4;
        if (add) {
            world.addPluginChunkTicket(chunkX, chunkZ, plugin);
        } else {
            world.removePluginChunkTicket(chunkX, chunkZ, plugin);
        }
    }

    private interface Repo {
        Loader insert(Loader draft);

        Optional<Loader> findAt(String world, int x, int y, int z);

        List<Loader> findAll();

        void delete(long id);
    }

    private static final class MemoryRepo implements Repo {
        private final Map<Long, Loader> byId = new ConcurrentHashMap<>();
        private final AtomicLong seq = new AtomicLong(1);

        @Override
        public Loader insert(Loader draft) {
            long id = seq.getAndIncrement();
            Loader saved = new Loader(id, draft.ownerId(), draft.world(), draft.x(), draft.y(), draft.z());
            byId.put(id, saved);
            return saved;
        }

        @Override
        public Optional<Loader> findAt(String world, int x, int y, int z) {
            return byId.values().stream()
                    .filter(l -> l.world().equals(world) && l.x() == x && l.y() == y && l.z() == z)
                    .findFirst();
        }

        @Override
        public List<Loader> findAll() {
            return new ArrayList<>(byId.values());
        }

        @Override
        public void delete(long id) {
            byId.remove(id);
        }
    }

    private static final class PostgresRepo implements Repo {
        private final DataSource dataSource;

        private PostgresRepo(DataSource dataSource) {
            this.dataSource = dataSource;
        }

        @Override
        public Loader insert(Loader draft) {
            String sql = """
                    INSERT INTO chunk_loaders (owner_id, world, x, y, z)
                    VALUES (?, ?, ?, ?, ?) RETURNING id
                    """;
            try (Connection c = dataSource.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
                ps.setObject(1, draft.ownerId());
                ps.setString(2, draft.world());
                ps.setInt(3, draft.x());
                ps.setInt(4, draft.y());
                ps.setInt(5, draft.z());
                try (ResultSet rs = ps.executeQuery()) {
                    rs.next();
                    return new Loader(rs.getLong(1), draft.ownerId(), draft.world(), draft.x(), draft.y(), draft.z());
                }
            } catch (SQLException e) {
                throw new PersistenceException("chunk loader insert", e);
            }
        }

        @Override
        public Optional<Loader> findAt(String world, int x, int y, int z) {
            String sql = "SELECT * FROM chunk_loaders WHERE world = ? AND x = ? AND y = ? AND z = ?";
            try (Connection c = dataSource.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
                ps.setString(1, world);
                ps.setInt(2, x);
                ps.setInt(3, y);
                ps.setInt(4, z);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        return Optional.empty();
                    }
                    return Optional.of(new Loader(
                            rs.getLong("id"),
                            (UUID) rs.getObject("owner_id"),
                            rs.getString("world"),
                            rs.getInt("x"),
                            rs.getInt("y"),
                            rs.getInt("z")
                    ));
                }
            } catch (SQLException e) {
                throw new PersistenceException("chunk loader find", e);
            }
        }

        @Override
        public List<Loader> findAll() {
            try (Connection c = dataSource.getConnection();
                 PreparedStatement ps = c.prepareStatement("SELECT * FROM chunk_loaders");
                 ResultSet rs = ps.executeQuery()) {
                List<Loader> list = new ArrayList<>();
                while (rs.next()) {
                    list.add(new Loader(
                            rs.getLong("id"),
                            (UUID) rs.getObject("owner_id"),
                            rs.getString("world"),
                            rs.getInt("x"),
                            rs.getInt("y"),
                            rs.getInt("z")
                    ));
                }
                return list;
            } catch (SQLException e) {
                throw new PersistenceException("chunk loader list", e);
            }
        }

        @Override
        public void delete(long id) {
            try (Connection c = dataSource.getConnection();
                 PreparedStatement ps = c.prepareStatement("DELETE FROM chunk_loaders WHERE id = ?")) {
                ps.setLong(1, id);
                ps.executeUpdate();
            } catch (SQLException e) {
                throw new PersistenceException("chunk loader delete", e);
            }
        }
    }
}
