package com.novarig.event;

import com.novarig.bootstrap.SeasonConfigs;
import com.novarig.island.IslandRecord;
import com.novarig.island.IslandService;
import com.novarig.notify.SystemNotify;
import com.novarig.resource.CustomItems;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.concurrent.ThreadLocalRandom;

public final class MeteorShowerEvent {
    private final JavaPlugin plugin;
    private final IslandService islands;
    private final CustomItems items;
    private final SystemNotify notify;
    private final SeasonConfigs.MeteorSettings settings;
    private final SeasonConfigs.SeasonSettings season;
    private boolean active;

    public MeteorShowerEvent(
            JavaPlugin plugin,
            IslandService islands,
            CustomItems items,
            SystemNotify notify,
            SeasonConfigs.MeteorSettings settings,
            SeasonConfigs.SeasonSettings season
    ) {
        this.plugin = plugin;
        this.islands = islands;
        this.items = items;
        this.notify = notify;
        this.settings = settings;
        this.season = season;
    }

    public void schedule() {
        if (!settings.enabled()) {
            return;
        }
        long interval = Math.max(5, settings.intervalMinutes()) * 60L * 20L;
        plugin.getServer().getScheduler().runTaskTimer(plugin, this::trigger, interval, interval);
    }

    public void trigger() {
        if (active) {
            return;
        }
        active = true;
        Bukkit.getOnlinePlayers().forEach(p ->
                notify.warn(p, "METEOR SHOWER • " + season.name() + " — catch falling resources!"));
        var random = ThreadLocalRandom.current();
        for (IslandRecord island : islands.allIslands()) {
            Player owner = Bukkit.getPlayer(island.playerId());
            if (owner == null || !owner.isOnline()) {
                continue;
            }
            World world = Bukkit.getWorld(island.world());
            if (world == null) {
                continue;
            }
            for (int i = 0; i < settings.blocksPerIsland(); i++) {
                int half = Math.max(3, island.halfBlocks() - 2);
                int x = island.centerX() + random.nextInt(-half, half + 1);
                int z = island.centerZ() + random.nextInt(-half, half + 1);
                int y = world.getHighestBlockYAt(x, z) + 1;
                Block block = world.getBlockAt(x, y, z);
                if (block.getType().isAir()) {
                    block.setType(random.nextBoolean() ? Material.GLOWSTONE : Material.MAGMA_BLOCK, false);
                }
                owner.getWorld().dropItemNaturally(
                        block.getLocation().add(0.5, 1, 0.5),
                        random.nextDouble() < 0.35 ? items.photonShard(1) : items.stellarQuartz(1)
                );
            }
            notify.info(owner, "Meteors over your asteroid — loot dropped");
        }
        plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
            active = false;
            Bukkit.getOnlinePlayers().forEach(p -> notify.info(p, "Meteor shower ended"));
        }, Math.max(20, settings.durationSeconds()) * 20L);
    }
}
