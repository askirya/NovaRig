package com.novarig.belt;

import com.novarig.bootstrap.PluginConfigs;
import com.novarig.economy.Currency;
import com.novarig.economy.InsufficientFundsException;
import com.novarig.economy.LedgerReason;
import com.novarig.economy.LedgerService;
import com.novarig.notify.SystemNotify;
import com.novarig.resource.CustomItems;
import com.novarig.ui.CosmicTheme;
import com.novarig.world.WorldService;
import net.kyori.adventure.text.Component;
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
    private final PluginConfigs.StormBeltSettings storm;
    private final WorldService worlds;
    private final CustomItems items;
    private final SystemNotify notify;
    private final LedgerService ledger;
    private final Map<UUID, Location> returnPoints = new ConcurrentHashMap<>();
    private World beltWorld;
    private World stormWorld;
    private boolean generated;
    private boolean stormGenerated;

    public BeltService(
            JavaPlugin plugin,
            PluginConfigs configs,
            WorldService worlds,
            CustomItems items,
            SystemNotify notify,
            LedgerService ledger
    ) {
        this.plugin = plugin;
        this.settings = configs.islands().belt();
        this.storm = configs.islands().stormBelt();
        this.worlds = worlds;
        this.items = items;
        this.notify = notify;
        this.ledger = ledger;
    }

    public void bootstrap() {
        beltWorld = worlds.ensureNamedVoidWorld(settings.world());
        if (!generated && beltWorld.getBlockAt(0, 60, 0).getType().isAir()) {
            generateField(beltWorld, settings.asteroidCount(), settings.radius(), false);
            generated = true;
        }
        beltWorld.setPVP(true);
        beltWorld.setSpawnLocation(0, 70, 0);

        stormWorld = worlds.ensureNamedVoidWorld(storm.world());
        if (!stormGenerated && stormWorld.getBlockAt(0, 60, 0).getType().isAir()) {
            generateField(stormWorld, storm.asteroidCount(), storm.radius(), true);
            stormGenerated = true;
        }
        stormWorld.setPVP(true);
        stormWorld.setSpawnLocation(0, 70, 0);

        scheduleWipe(beltWorld, settings.wipeHours(), false);
        scheduleWipe(stormWorld, storm.wipeHours(), true);
    }

    private void scheduleWipe(World world, int hours, boolean stormMode) {
        long ticks = Math.max(1, hours) * 60L * 60L * 20L;
        plugin.getServer().getScheduler().runTaskTimer(plugin, () -> softWipe(world, stormMode), ticks, ticks);
    }

    public void softWipe(World world, boolean stormMode) {
        if (world == null) {
            return;
        }
        String name = stormMode ? storm.displayName() : settings.displayName();
        for (Player p : List.copyOf(world.getPlayers())) {
            leave(p);
            notify.warn(p, "Belt wipe — ejected from " + name);
        }
        world.getEntities().stream()
                .filter(e -> e instanceof org.bukkit.entity.Item)
                .forEach(org.bukkit.entity.Entity::remove);
        generateField(world, stormMode ? storm.asteroidCount() : settings.asteroidCount(),
                stormMode ? storm.radius() : settings.radius(), stormMode);
        plugin.getServer().broadcast(CosmicTheme.prefix().append(
                Component.text("◈ " + name + " reformed — new asteroids online", CosmicTheme.PLASMA)));
    }

    public World world() {
        return beltWorld;
    }

    public boolean isBelt(World world) {
        return world != null && (world.equals(beltWorld) || world.equals(stormWorld));
    }

    public boolean isStorm(World world) {
        return world != null && world.equals(stormWorld);
    }

    public void enter(Player player) {
        returnPoints.put(player.getUniqueId(), player.getLocation().clone());
        player.teleport(new Location(beltWorld, 0.5, 70, 0.5));
        CosmicTheme.flashTitle(player, "DEBRIS FIELD", "soft PvP · gear kept");
        notify.info(player, "Entered " + settings.displayName() + " — scavenger rules");
    }

    public void enterStorm(Player player) {
        try {
            ledger.debit(player.getUniqueId(), Currency.NOVA, storm.entryFeeNova(),
                    LedgerReason.OTHER, "belt", "storm-entry");
        } catch (InsufficientFundsException e) {
            notify.warn(player, "Storm Veil entry fee " + storm.entryFeeNova().toPlainString() + " NOVA");
            return;
        }
        returnPoints.put(player.getUniqueId(), player.getLocation().clone());
        player.teleport(new Location(stormWorld, 0.5, 70, 0.5));
        CosmicTheme.flashTitle(player, "STORM VEIL", "HARD PvP · richer loot");
        notify.warn(player, "Storm Veil — inventory at risk. Fee " + storm.entryFeeNova().toPlainString() + " NOVA paid.");
    }

    public void leave(Player player) {
        Location back = returnPoints.remove(player.getUniqueId());
        if (back == null) {
            player.teleport(worlds.hubSpawn());
        } else {
            player.teleport(back);
        }
        notify.info(player, "Left the belt — warp stable");
    }

    private void generateField(World world, int count, int radius, boolean stormMode) {
        var random = ThreadLocalRandom.current();
        for (int i = 0; i < count; i++) {
            int cx = random.nextInt(-radius, radius + 1);
            int cz = random.nextInt(-radius, radius + 1);
            int cy = 64 + random.nextInt(-8, 16);
            int size = 4 + random.nextInt(stormMode ? 8 : 6);
            pasteSmallAsteroid(world, cx, cy, cz, size, random, stormMode);
        }
        plugin.getLogger().info("Belt generated: " + count + " in " + world.getName());
    }

    private void pasteSmallAsteroid(
            World world, int cx, int cy, int cz, int radius, java.util.Random random, boolean stormMode
    ) {
        for (int x = -radius; x <= radius; x++) {
            for (int y = -radius; y <= radius; y++) {
                for (int z = -radius; z <= radius; z++) {
                    if (x * x + y * y + z * z > radius * radius) {
                        continue;
                    }
                    Material mat;
                    if (y > radius - 2) {
                        mat = stormMode ? Material.PURPLE_CONCRETE_POWDER : Material.COARSE_DIRT;
                    } else if (random.nextDouble() < (stormMode ? 0.12 : 0.08)) {
                        mat = Material.NETHER_QUARTZ_ORE;
                    } else if (random.nextDouble() < (stormMode ? 0.06 : 0.03)) {
                        mat = stormMode ? Material.AMETHYST_BLOCK : Material.GLOWSTONE;
                    } else if (stormMode && random.nextDouble() < 0.04) {
                        mat = Material.CRYING_OBSIDIAN;
                    } else {
                        mat = stormMode ? Material.END_STONE_BRICKS : Material.END_STONE;
                    }
                    world.getBlockAt(cx + x, cy + y, cz + z).setType(mat, false);
                }
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onDeath(PlayerDeathEvent event) {
        Player player = event.getEntity();
        if (!isBelt(player.getWorld())) {
            return;
        }
        if (isStorm(player.getWorld())) {
            // Hard PvP: vanilla drops + bonus storm loot
            event.getDrops().add(items.stellarQuartz(3 + ThreadLocalRandom.current().nextInt(5)));
            if (ThreadLocalRandom.current().nextDouble() < 0.25) {
                event.getDrops().add(items.darkMatter(1));
            }
            if (ThreadLocalRandom.current().nextDouble() < 0.35) {
                event.getDrops().add(items.photonShard(1 + ThreadLocalRandom.current().nextInt(2)));
            }
            notify.warn(player, "Storm Veil death — gear dropped · cosmic salvage scattered");
            return;
        }
        if (!settings.softPvp()) {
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
        Player player = event.getPlayer();
        if (!returnPoints.containsKey(player.getUniqueId())) {
            return;
        }
        if (isStorm(player.getWorld())) {
            event.setRespawnLocation(new Location(stormWorld, 0.5, 70, 0.5));
        } else if (isBelt(player.getWorld())) {
            event.setRespawnLocation(new Location(beltWorld, 0.5, 70, 0.5));
        }
    }
}
