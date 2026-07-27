package com.novarig.island;

import com.novarig.bootstrap.PluginConfigs;
import com.novarig.economy.Currency;
import com.novarig.economy.InsufficientFundsException;
import com.novarig.economy.LedgerReason;
import com.novarig.economy.LedgerService;
import com.novarig.notify.SystemNotify;
import com.novarig.resource.CustomItems;
import com.novarig.world.WorldService;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

public final class IslandService {
    private final JavaPlugin plugin;
    private final IslandRepository islands;
    private final PluginConfigs.IslandSettings settings;
    private final PluginConfigs.EconomySettings economy;
    private final LedgerService ledger;
    private final WorldService worlds;
    private final CustomItems items;
    private final SystemNotify notify;

    public IslandService(
            JavaPlugin plugin,
            IslandRepository islands,
            PluginConfigs configs,
            LedgerService ledger,
            WorldService worlds,
            CustomItems items,
            SystemNotify notify
    ) {
        this.plugin = plugin;
        this.islands = islands;
        this.settings = configs.islands();
        this.economy = configs.economy();
        this.ledger = ledger;
        this.worlds = worlds;
        this.items = items;
        this.notify = notify;
    }

    public IslandRecord ensureIsland(Player player) {
        return islands.findByPlayer(player.getUniqueId()).orElseGet(() -> createIsland(player));
    }

    public Optional<IslandRecord> find(UUID playerId) {
        return islands.findByPlayer(playerId);
    }

    public Optional<IslandRecord> findAt(Location location) {
        if (location.getWorld() == null) {
            return Optional.empty();
        }
        return islands.findByLocation(
                location.getWorld().getName(),
                location.getBlockX(),
                location.getBlockZ()
        );
    }

    public void teleportHome(Player player) {
        IslandRecord island = ensureIsland(player);
        World world = worlds.islandWorld();
        Location loc = new Location(world, island.centerX() + 0.5, island.centerY() + 2, island.centerZ() + 0.5);
        player.teleport(loc);
        String label = island.displayName() == null || island.displayName().isBlank()
                ? ("plot #" + island.plotIndex())
                : island.displayName();
        notify.info(player, "Asteroid lock acquired • " + label);
    }

    public void teleportHub(Player player) {
        player.teleport(worlds.hubSpawn());
        notify.info(player, "Nexus Station uplink established");
    }

    public boolean canBuild(Player player, Location location) {
        Optional<IslandRecord> at = findAt(location);
        if (at.isEmpty()) {
            // Outside plots: only hub build deny for non-ops later; islands world protected
            World world = location.getWorld();
            if (world != null && world.getName().equals(settings.islandWorld())) {
                return player.hasPermission("novarig.admin");
            }
            return true;
        }
        IslandRecord island = at.get();
        if (island.playerId().equals(player.getUniqueId())) {
            return true;
        }
        if (!island.shieldOn() && player.hasPermission("novarig.raid")) {
            return true;
        }
        return player.hasPermission("novarig.admin");
    }

    public String shieldStatus(Player player) {
        return find(player.getUniqueId())
                .map(i -> i.shieldOn() ? "ON (default)" : "OFF (raid opt-in)")
                .orElse("NO ISLAND");
    }

    public boolean setShield(Player player, boolean on) {
        IslandRecord island = ensureIsland(player);
        if (island.shieldOn() == on) {
            notify.info(player, "Shield already " + (on ? "ON" : "OFF"));
            return true;
        }
        islands.update(island.withShield(on));
        if (on) {
            notify.info(player, "Shield ONLINE — island protected");
        } else {
            notify.warn(player, "Shield OFFLINE — raids enabled. /raid list shows you as a target.");
        }
        return true;
    }

    public boolean expand(Player player) {
        IslandRecord island = ensureIsland(player);
        if (island.sizeChunks() >= settings.maxSizeChunks()) {
            notify.warn(player, "Asteroid already at max size " + settings.maxSizeChunks() + "×" + settings.maxSizeChunks());
            return false;
        }
        try {
            ledger.debit(
                    player.getUniqueId(),
                    Currency.BNOVA,
                    economy.islandExpandCostBnova(),
                    LedgerReason.ISLAND_EXPAND,
                    "island",
                    "expand-" + (island.sizeChunks() + 1)
            );
        } catch (InsufficientFundsException e) {
            notify.warn(player, "Need " + economy.islandExpandCostBnova().toPlainString() + " bNOVA to expand");
            return false;
        }
        IslandRecord updated = island.withSize(island.sizeChunks() + 1);
        islands.update(updated);
        notify.info(player, "Asteroid expanded to " + updated.sizeChunks() + "×" + updated.sizeChunks() + " chunks");
        return true;
    }

    public boolean rename(Player player, String rawName) {
        IslandRecord island = ensureIsland(player);
        String name = rawName == null ? "" : rawName.trim().replaceAll("\\s+", " ");
        if (name.length() < 3 || name.length() > 24) {
            notify.warn(player, "Name must be 3–24 characters");
            return false;
        }
        try {
            ledger.debit(
                    player.getUniqueId(),
                    Currency.BNOVA,
                    economy.islandRenameCostBnova(),
                    LedgerReason.OTHER,
                    "island",
                    "rename"
            );
        } catch (InsufficientFundsException e) {
            notify.warn(player, "Need " + economy.islandRenameCostBnova().toPlainString() + " bNOVA to rename");
            return false;
        }
        islands.update(island.withName(name));
        notify.info(player, "Asteroid redesignated • " + name);
        return true;
    }

    public boolean changeBiome(Player player, String rawBiome) {
        IslandRecord island = ensureIsland(player);
        AsteroidBiome biome;
        try {
            biome = AsteroidBiome.valueOf(rawBiome.trim().toUpperCase());
        } catch (Exception e) {
            notify.warn(player, "Biomes: " + String.join(", ", settings.biomes()));
            return false;
        }
        if (!settings.biomes().contains(biome.name())) {
            notify.warn(player, "Biome not enabled");
            return false;
        }
        if (biome.name().equalsIgnoreCase(island.biome())) {
            notify.warn(player, "Already " + biome.displayRu());
            return false;
        }
        try {
            ledger.debit(
                    player.getUniqueId(),
                    Currency.BNOVA,
                    settings.biomeChangeCostBnova(),
                    LedgerReason.OTHER,
                    "island",
                    "biome"
            );
        } catch (InsufficientFundsException e) {
            notify.warn(player, "Need " + settings.biomeChangeCostBnova().toPlainString() + " bNOVA to terraform");
            return false;
        }
        islands.update(island.withBiome(biome.name()));
        notify.info(player, "Terraform complete • " + biome.displayRu() + " (" + biome.bonus() + ")");
        return true;
    }

    public AsteroidBiome biomeOf(UUID playerId) {
        return islands.findByPlayer(playerId)
                .map(IslandRecord::biome)
                .map(AsteroidBiome::parse)
                .orElse(AsteroidBiome.VOLCANIC);
    }

    public double oreYieldMultiplier(UUID playerId) {
        return biomeOf(playerId).oreYieldMultiplier();
    }

    public List<IslandRecord> allIslands() {
        return islands.findAll();
    }

    /** Volcanic biome passive: 1 isotope dust / 10 min while owner online. */
    public void tickVolcanicDrip() {
        for (IslandRecord island : islands.findAll()) {
            if (!AsteroidBiome.parse(island.biome()).volcanicDrip()) {
                continue;
            }
            Player player = plugin.getServer().getPlayer(island.playerId());
            if (player == null || !player.isOnline()) {
                continue;
            }
            player.getInventory().addItem(items.isotopeDust(1));
            notify.quiet(player, "Volcanic seep • +1 Isotope Dust");
        }
    }

    private IslandRecord createIsland(Player player) {
        World world = worlds.islandWorld();
        int plot = islands.nextPlotIndex();
        int gap = settings.plotGapChunks() * 16;
        int col = plot % 64;
        int row = plot / 64;
        int cx = col * gap;
        int cz = row * gap;
        int cy = 64;

        pasteAsteroid(world, cx, cy, cz);

        String biome = pickBiome();
        IslandRecord record = new IslandRecord(
                player.getUniqueId(),
                plot,
                settings.sizeChunks(),
                biome,
                settings.shieldDefaultOn(),
                world.getName(),
                cx,
                cy,
                cz,
                player.getName() + "-Rig"
        );
        islands.insert(record);

        player.getInventory().addItem(items.lunarRegolith(32), items.stellarQuartz(8), items.partsBasic(4));
        AsteroidBiome b = AsteroidBiome.parse(biome);
        notify.info(player, "Personal asteroid deployed • " + b.displayRu() + " — " + b.bonus());
        return record;
    }

    private String pickBiome() {
        List<String> biomes = settings.biomes();
        if (biomes.isEmpty()) {
            return settings.biome();
        }
        return biomes.get(ThreadLocalRandom.current().nextInt(biomes.size()));
    }

    private void pasteAsteroid(World world, int cx, int cy, int cz) {
        Random random = ThreadLocalRandom.current();
        int radius = 10;
        for (int x = -radius; x <= radius; x++) {
            for (int y = -radius; y <= radius; y++) {
                for (int z = -radius; z <= radius; z++) {
                    double dist = Math.sqrt(x * x + y * y + z * z);
                    if (dist > radius) {
                        continue;
                    }
                    Block block = world.getBlockAt(cx + x, cy + y, cz + z);
                    if (dist > radius - 1.2 && y > 0) {
                        block.setType(Material.COARSE_DIRT, false);
                    } else if (random.nextDouble() < 0.04) {
                        block.setType(Material.NETHER_QUARTZ_ORE, false);
                    } else {
                        block.setType(Material.END_STONE, false);
                    }
                }
            }
        }
        world.getBlockAt(cx, cy + radius, cz).setType(Material.COARSE_DIRT, false);
        world.getBlockAt(cx, cy + radius + 1, cz).setType(Material.AIR, false);
    }
}
