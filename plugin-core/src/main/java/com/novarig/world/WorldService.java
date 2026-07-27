package com.novarig.world;

import com.novarig.bootstrap.PluginConfigs;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.WorldCreator;
import org.bukkit.WorldType;
import org.bukkit.block.Block;
import org.bukkit.block.Sign;
import org.bukkit.block.sign.Side;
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
            plugin.getLogger().info("Creating procedural Nexus Hub world '" + settings.hubWorld() + "'");
            hubWorld = ensureVoidWorld(settings.hubWorld());
            buildHubStation(hubWorld);
        } else if (hubWorld.getBlockAt(0, 63, 0).getType().isAir()) {
            buildHubStation(hubWorld);
        }
        hubWorld.setSpawnLocation(0, 65, 0);
    }

    public World islandWorld() {
        return islandWorld;
    }

    public World hubWorld() {
        return hubWorld;
    }

    public Location hubSpawn() {
        return new Location(hubWorld, 0.5, 65, 0.5);
    }

    public World ensureNamedVoidWorld(String name) {
        return ensureVoidWorld(name);
    }

    private void buildHubStation(World world) {
        int y = 64;
        for (int x = -12; x <= 12; x++) {
            for (int z = -12; z <= 12; z++) {
                world.getBlockAt(x, y, z).setType(Material.CYAN_TERRACOTTA, false);
                if (Math.abs(x) == 12 || Math.abs(z) == 12) {
                    world.getBlockAt(x, y + 1, z).setType(Material.LIGHT_BLUE_STAINED_GLASS_PANE, false);
                }
            }
        }
        // Terminal pads
        placeTerminal(world, -6, y + 1, 0, "AUCTION", "/auction");
        placeTerminal(world, 6, y + 1, 0, "NPC EXCHANGE", "/npc");
        placeTerminal(world, 0, y + 1, -6, "BANK", "/nova wallet");
        placeTerminal(world, 0, y + 1, 6, "ASTEROID GATE", "/is home");
        placeTerminal(world, -6, y + 1, 6, "DEBRIS BELT", "/belt");

        world.getBlockAt(0, y + 1, 0).setType(Material.END_ROD, false);
        world.getBlockAt(0, y + 2, 0).setType(Material.SEA_LANTERN, false);
        plugin.getLogger().info("Nexus Hub platform generated at spawn");
    }

    private void placeTerminal(World world, int x, int y, int z, String title, String hint) {
        Block base = world.getBlockAt(x, y - 1, z);
        base.setType(Material.LODESTONE, false);
        Block signBlock = world.getBlockAt(x, y, z);
        signBlock.setType(Material.OAK_SIGN, false);
        if (signBlock.getState() instanceof Sign sign) {
            var side = sign.getSide(Side.FRONT);
            side.line(0, net.kyori.adventure.text.Component.text("[NovaRig]"));
            side.line(1, net.kyori.adventure.text.Component.text(title));
            side.line(2, net.kyori.adventure.text.Component.text(hint));
            sign.update(true, false);
        }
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
