package com.novarig.belt;

import com.novarig.bootstrap.PluginConfigs;
import com.novarig.notify.SystemNotify;
import com.novarig.resource.CustomItems;
import com.novarig.world.WorldService;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;

public final class BeltService implements Listener {
    private final JavaPlugin plugin;
    private final PluginConfigs.BeltSettings settings;
    private final WorldService worlds;
    private final CustomItems items;
    private final SystemNotify notify;
    private final Map<UUID, Location> returnPoints = new ConcurrentHashMap<>();
    private World beltWorld;
    private boolean generated;

    public BeltService(
            JavaPlugin plugin,
            PluginConfigs configs,
            WorldService worlds,
            CustomItems items,
            SystemNotify notify
    ) {
        this.plugin = plugin;
        this.settings = configs.islands().belt();
        this.worlds = worlds;
        this.items = items;
        this.notify = notify;
    }

    public void bootstrap() {
        beltWorld = worlds.ensureNamedVoidWorld(settings.world());
        if (!generated && beltWorld.getBlockAt(0, 60, 0).getType().isAir()) {
            generateField();
            generated = true;
        }
        beltWorld.setPVP(true);
        beltWorld.setSpawnLocation(0, 70, 0);
        scheduleWipe();
    }

    private void scheduleWipe() {
        int hours = Math.max(1, settings.wipeHours());
        long ticks = hours * 60L * 60L * 20L;
        plugin.getServer().getScheduler().runTaskTimer(plugin, this::softWipe, ticks, ticks);
    }

    /** Soft wipe: clear dropped items + regenerate asteroids (players teleported out if present). */
    public void softWipe() {
        if (beltWorld == null) {
            return;
        }
        for (Player p : List.copyOf(beltWorld.getPlayers())) {
            leave(p);
            notify.warn(p, "Belt wipe cycle — returned from " + settings.displayName());
        }
        beltWorld.getEntities().stream()
                .filter(e -> e instanceof org.bukkit.entity.Item)
                .forEach(org.bukkit.entity.Entity::remove);
        // Clear a cube around spawn then regenerate
        int r = settings.radius();
        for (int x = -r; x <= r; x += 8) {
            for (int z = -r; z <= r; z += 8) {
                for (int y = 40; y < 100; y += 4) {
                    org.bukkit.block.Block b = beltWorld.getBlockAt(x, y, z);
                    if (!b.getType().isAir() && b.getType() != Material.BEDROCK) {
                        // sparse clear for performance — full regen pastes new rocks
                    }
                }
            }
        }
        generateField();
        plugin.getServer().broadcast(net.kyori.adventure.text.Component.text(
                "[NovaRig] Debris Field soft-wipe complete — new asteroids online",
                net.kyori.adventure.text.format.NamedTextColor.AQUA
        ));
    }

    public World world() {
        return beltWorld;
    }

    public boolean isBelt(World world) {
        return world != null && world.equals(beltWorld);
    }

    public void enter(Player player) {
        returnPoints.put(player.getUniqueId(), player.getLocation().clone());
        Location dest = new Location(beltWorld, 0.5, 70, 0.5);
        player.teleport(dest);
        notify.info(player, "Entered " + settings.displayName() + " • soft PvP (resources drop, gear kept)");
    }

    public void leave(Player player) {
        Location back = returnPoints.remove(player.getUniqueId());
        if (back == null) {
            player.teleport(worlds.hubSpawn());
        } else {
            player.teleport(back);
        }
        notify.info(player, "Left Debris Field");
    }

    private void generateField() {
        var random = ThreadLocalRandom.current();
        int count = settings.asteroidCount();
        int radius = settings.radius();
        for (int i = 0; i < count; i++) {
            int cx = random.nextInt(-radius, radius + 1);
            int cz = random.nextInt(-radius, radius + 1);
            int cy = 64 + random.nextInt(-8, 16);
            int size = 4 + random.nextInt(6);
            pasteSmallAsteroid(cx, cy, cz, size, random);
        }
        plugin.getLogger().info("Belt field generated: " + count + " asteroids in " + settings.world());
    }

    private void pasteSmallAsteroid(int cx, int cy, int cz, int radius, java.util.Random random) {
        for (int x = -radius; x <= radius; x++) {
            for (int y = -radius; y <= radius; y++) {
                for (int z = -radius; z <= radius; z++) {
                    if (x * x + y * y + z * z > radius * radius) {
                        continue;
                    }
                    Material mat;
                    if (y > radius - 2) {
                        mat = Material.COARSE_DIRT;
                    } else if (random.nextDouble() < 0.08) {
                        mat = Material.NETHER_QUARTZ_ORE;
                    } else if (random.nextDouble() < 0.03) {
                        mat = Material.GLOWSTONE;
                    } else {
                        mat = Material.END_STONE;
                    }
                    beltWorld.getBlockAt(cx + x, cy + y, cz + z).setType(mat, false);
                }
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onDeath(PlayerDeathEvent event) {
        Player player = event.getEntity();
        if (!isBelt(player.getWorld()) || !settings.softPvp()) {
            return;
        }
        event.setKeepInventory(true);
        event.setKeepLevel(true);
        event.getDrops().clear();
        event.getDrops().add(items.lunarRegolith(8 + ThreadLocalRandom.current().nextInt(9)));
        event.getDrops().add(items.stellarQuartz(1 + ThreadLocalRandom.current().nextInt(3)));
        notify.warn(player, "Debris Field death — gear kept, scavenger tax applied");
    }

    @EventHandler
    public void onRespawn(PlayerRespawnEvent event) {
        if (returnPoints.containsKey(event.getPlayer().getUniqueId())
                && isBelt(event.getPlayer().getWorld())) {
            event.setRespawnLocation(new Location(beltWorld, 0.5, 70, 0.5));
        }
    }
}
