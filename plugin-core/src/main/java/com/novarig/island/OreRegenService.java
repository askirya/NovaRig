package com.novarig.island;

import com.novarig.bootstrap.PluginConfigs;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.concurrent.ThreadLocalRandom;

public final class OreRegenService {
    private final JavaPlugin plugin;
    private final IslandService islands;
    private final PluginConfigs.OreRegenSettings settings;
    private final String islandWorldName;

    public OreRegenService(JavaPlugin plugin, IslandService islands, PluginConfigs configs) {
        this.plugin = plugin;
        this.islands = islands;
        this.settings = configs.islands().oreRegen();
        this.islandWorldName = configs.islands().islandWorld();
    }

    public void tick() {
        if (!settings.enabled()) {
            return;
        }
        World world = plugin.getServer().getWorld(islandWorldName);
        if (world == null) {
            return;
        }
        var random = ThreadLocalRandom.current();
        for (IslandRecord island : islands.allIslands()) {
            for (int i = 0; i < settings.attemptsPerIsland(); i++) {
                int half = Math.max(4, island.halfBlocks() - 2);
                int x = island.centerX() + random.nextInt(-half, half + 1);
                int z = island.centerZ() + random.nextInt(-half, half + 1);
                int y = island.centerY() + random.nextInt(-3, 8);
                Block block = world.getBlockAt(x, y, z);
                if (!block.getType().isAir()) {
                    continue;
                }
                // only fill near solid asteroid mass
                if (world.getBlockAt(x, y - 1, z).getType().isAir()) {
                    continue;
                }
                double roll = random.nextDouble();
                if (roll < settings.quartzChance()) {
                    block.setType(Material.NETHER_QUARTZ_ORE, false);
                } else if (roll < settings.quartzChance() + settings.regolithChance()) {
                    block.setType(Material.COARSE_DIRT, false);
                }
            }
        }
    }
}
