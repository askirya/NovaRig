package com.novarig.world;

import com.novarig.bootstrap.PluginConfigs;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.WorldCreator;
import org.bukkit.WorldType;
import org.bukkit.plugin.java.JavaPlugin;

public final class WorldService {
    private final JavaPlugin plugin;
    private final PluginConfigs.IslandSettings settings;
    private World islandWorld;
    private World hubWorld;

    public WorldService(JavaPlugin plugin, PluginConfigs.IslandSettings settings) {
        this.plugin = plugin;
        this.settings = settings;
    }

    public void bootstrap() {
        islandWorld = ensureVoidWorld(settings.islandWorld());
        hubWorld = Bukkit.getWorld(settings.hubWorld());
        if (hubWorld == null) {
            plugin.getLogger().warning("Hub world '" + settings.hubWorld()
                    + "' missing — using island world spawn as temporary Nexus");
            hubWorld = islandWorld;
        }
    }

    public World islandWorld() {
        return islandWorld;
    }

    public World hubWorld() {
        return hubWorld;
    }

    public Location hubSpawn() {
        return hubWorld.getSpawnLocation().add(0.5, 0, 0.5);
    }

    private World ensureVoidWorld(String name) {
        World existing = Bukkit.getWorld(name);
        if (existing != null) {
            return existing;
        }
        WorldCreator creator = new WorldCreator(name);
        creator.type(WorldType.FLAT);
        creator.generatorSettings("{\"layers\":[],\"biome\":\"the_void\"}");
        creator.generateStructures(false);
        World world = creator.createWorld();
        if (world == null) {
            throw new IllegalStateException("Failed to create world " + name);
        }
        world.setSpawnLocation(0, 64, 0);
        return world;
    }
}
