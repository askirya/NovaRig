package com.novarig.bootstrap;

import com.novarig.generator.GeneratorTypeConfig;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.math.BigDecimal;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public final class PluginConfigs {
    private final EconomySettings economy;
    private final IslandSettings islands;
    private final Map<String, GeneratorTypeConfig> generators;
    private final EnergySettings energy;
    private final AuctionSettings auction;
    private final NpcSettings npc;

    public PluginConfigs(
            EconomySettings economy,
            IslandSettings islands,
            Map<String, GeneratorTypeConfig> generators,
            EnergySettings energy,
            AuctionSettings auction,
            NpcSettings npc
    ) {
        this.economy = economy;
        this.islands = islands;
        this.generators = Map.copyOf(generators);
        this.energy = energy;
        this.auction = auction;
        this.npc = npc;
    }

    public static PluginConfigs load(JavaPlugin plugin) {
        FileConfiguration economyYaml = loadYaml(plugin, "economy.yml");
        FileConfiguration generatorsYaml = loadYaml(plugin, "generators.yml");
        FileConfiguration islandsYaml = loadYaml(plugin, "islands.yml");

        EconomySettings economy = new EconomySettings(
                economyYaml.getDouble("split.bound-ratio", 0.70),
                bd(economyYaml, "caps.player-emit-per-hour", "50"),
                bd(economyYaml, "caps.server-emit-per-hour", "5000"),
                economyYaml.getDouble("offline-emit-factor", 0.35),
                economyYaml.getDouble("season-emit-multiplier", 1.0),
                bd(economyYaml, "sinks.island-expand-bnova", "250"),
                bd(economyYaml, "sinks.island-rename-bnova", "50"),
                bd(economyYaml, "sinks.solar-upgrade-bnova", "100"),
                economyYaml.getInt("sinks.solar-upgrade-parts", 4),
                economyYaml.getDouble("auction.fee-rate", 0.03)
        );

        EnergySettings energy = new EnergySettings(
                generatorsYaml.getDouble("energy.core-output", 5.0),
                generatorsYaml.getDouble("energy.core-radius", 16.0),
                generatorsYaml.getString("energy.place-material", "SEA_LANTERN"),
                generatorsYaml.getBoolean("energy.priority-allocation", true),
                generatorsYaml.getDouble("energy.rtg-output", 12.0),
                generatorsYaml.getDouble("energy.rtg-radius", 10.0),
                generatorsYaml.getString("energy.rtg-place-material", "REDSTONE_LAMP")
        );

        Map<String, GeneratorTypeConfig> gens = new HashMap<>();
        ConfigurationSection types = generatorsYaml.getConfigurationSection("types");
        if (types != null) {
            for (String key : types.getKeys(false)) {
                ConfigurationSection s = types.getConfigurationSection(key);
                if (s == null) {
                    continue;
                }
                gens.put(key, new GeneratorTypeConfig(
                        key,
                        bd(s, "base-per-minute", "0.05"),
                        s.getDouble("energy-required", 1.0),
                        s.getBoolean("requires-sky", true),
                        s.getDouble("wear-per-minute", 0.001),
                        s.getString("display-name", key),
                        s.getString("place-material", "GOLD_BLOCK"),
                        s.getString("fuel-item", ""),
                        s.getDouble("fuel-per-minute", 0),
                        s.getInt("max-fuel", 64),
                        s.getInt("default-priority", 5)
                ));
            }
        }

        ConfigurationSection regen = islandsYaml.getConfigurationSection("ore-regen");
        OreRegenSettings oreRegen = new OreRegenSettings(
                regen == null || regen.getBoolean("enabled", true),
                regen == null ? 120 : regen.getInt("interval-seconds", 120),
                regen == null ? 6 : regen.getInt("attempts-per-island", 6),
                regen == null ? 0.70 : regen.getDouble("regolith-chance", 0.70),
                regen == null ? 0.25 : regen.getDouble("quartz-chance", 0.25)
        );

        ConfigurationSection beltSec = islandsYaml.getConfigurationSection("belt");
        BeltSettings belt = new BeltSettings(
                beltSec == null ? "novarig_belt_debris" : beltSec.getString("world", "novarig_belt_debris"),
                beltSec == null ? "Debris Field" : beltSec.getString("display-name", "Debris Field"),
                beltSec == null || beltSec.getBoolean("soft-pvp", true),
                beltSec == null ? 40 : beltSec.getInt("asteroid-count", 40),
                beltSec == null ? 180 : beltSec.getInt("radius", 180),
                beltSec == null ? 12 : beltSec.getInt("wipe-hours", 12)
        );

        ConfigurationSection stormSec = islandsYaml.getConfigurationSection("storm-belt");
        StormBeltSettings storm = new StormBeltSettings(
                stormSec == null ? "novarig_belt_storm" : stormSec.getString("world", "novarig_belt_storm"),
                stormSec == null ? "Storm Veil" : stormSec.getString("display-name", "Storm Veil"),
                stormSec == null ? 55 : stormSec.getInt("asteroid-count", 55),
                stormSec == null ? 220 : stormSec.getInt("radius", 220),
                stormSec == null ? 8 : stormSec.getInt("wipe-hours", 8),
                bd(islandsYaml, "storm-belt.entry-fee-nova", "15")
        );

        List<String> biomes = islandsYaml.getStringList("biomes");
        if (biomes.isEmpty()) {
            biomes = List.of("ICE", "VOLCANIC", "MAGMATIC", "SHADOW");
        }

        IslandSettings islands = new IslandSettings(
                islandsYaml.getString("world", "novarig_islands"),
                islandsYaml.getString("hub-world", "novarig_hub"),
                islandsYaml.getInt("plot-gap-chunks", 8),
                islandsYaml.getInt("size-chunks", 3),
                islandsYaml.getInt("max-size-chunks", 7),
                islandsYaml.getString("biome", "VOLCANIC"),
                biomes,
                bd(islandsYaml, "biome-change-bnova", "400"),
                islandsYaml.getDouble("interference-radius", 48.0),
                islandsYaml.getDouble("interference-penalty", 0.03),
                islandsYaml.getDouble("wear-min-factor", 0.25),
                islandsYaml.getInt("generator-tick-seconds", 5),
                islandsYaml.getBoolean("shield-default-on", true),
                oreRegen,
                belt,
                storm
        );

        AuctionSettings auction = new AuctionSettings(
                economy.auctionFeeRate(),
                economyYaml.getInt("auction.max-listings-per-player", 10)
        );

        NpcSettings npc = new NpcSettings(
                bd(economyYaml, "npc.regolith-price-nova", "0.05"),
                economyYaml.getInt("npc.daily-limit", 64)
        );

        return new PluginConfigs(economy, islands, gens, energy, auction, npc);
    }

    private static FileConfiguration loadYaml(JavaPlugin plugin, String name) {
        File file = new File(plugin.getDataFolder(), name);
        if (!file.exists()) {
            plugin.saveResource(name, false);
        }
        return YamlConfiguration.loadConfiguration(file);
    }

    private static BigDecimal bd(ConfigurationSection section, String path, String def) {
        String raw = section.getString(path, def);
        return new BigDecimal(Objects.requireNonNull(raw));
    }

    private static BigDecimal bd(FileConfiguration config, String path, String def) {
        String raw = config.getString(path, def);
        return new BigDecimal(Objects.requireNonNull(raw));
    }

    public EconomySettings economy() {
        return economy;
    }

    public IslandSettings islands() {
        return islands;
    }

    public Map<String, GeneratorTypeConfig> generators() {
        return Collections.unmodifiableMap(generators);
    }

    public EnergySettings energy() {
        return energy;
    }

    public AuctionSettings auction() {
        return auction;
    }

    public NpcSettings npc() {
        return npc;
    }

    public record EconomySettings(
            double boundRatio,
            BigDecimal playerEmitCapPerHour,
            BigDecimal serverEmitCapPerHour,
            double offlineEmitFactor,
            double seasonEmitMultiplier,
            BigDecimal islandExpandCostBnova,
            BigDecimal islandRenameCostBnova,
            BigDecimal solarUpgradeCostBnova,
            int solarUpgradeParts,
            double auctionFeeRate
    ) {
    }

    public record IslandSettings(
            String islandWorld,
            String hubWorld,
            int plotGapChunks,
            int sizeChunks,
            int maxSizeChunks,
            String biome,
            List<String> biomes,
            BigDecimal biomeChangeCostBnova,
            double interferenceRadius,
            double interferencePenalty,
            double wearMinFactor,
            int generatorTickSeconds,
            boolean shieldDefaultOn,
            OreRegenSettings oreRegen,
            BeltSettings belt,
            StormBeltSettings stormBelt
    ) {
    }

    public record OreRegenSettings(
            boolean enabled,
            int intervalSeconds,
            int attemptsPerIsland,
            double regolithChance,
            double quartzChance
    ) {
    }

    public record BeltSettings(
            String world,
            String displayName,
            boolean softPvp,
            int asteroidCount,
            int radius,
            int wipeHours
    ) {
    }

    public record StormBeltSettings(
            String world,
            String displayName,
            int asteroidCount,
            int radius,
            int wipeHours,
            BigDecimal entryFeeNova
    ) {
    }

    public record EnergySettings(
            double coreOutput,
            double coreRadius,
            String placeMaterial,
            boolean priorityAllocation,
            double rtgOutput,
            double rtgRadius,
            String rtgPlaceMaterial
    ) {
    }

    public record AuctionSettings(double feeRate, int maxListingsPerPlayer) {
    }

    public record NpcSettings(BigDecimal regolithPriceNova, int dailyLimit) {
    }
}
