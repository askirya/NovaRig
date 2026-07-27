package com.novarig.bootstrap;

import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.math.BigDecimal;
import java.util.Objects;

/**
 * Phase 3 season / pass / raid / corp settings from seasons.yml
 */
public final class SeasonConfigs {
    private final SeasonSettings season;
    private final PassSettings pass;
    private final RaidSettings raids;
    private final CorpSettings corporations;
    private final MeteorSettings meteor;

    public SeasonConfigs(
            SeasonSettings season,
            PassSettings pass,
            RaidSettings raids,
            CorpSettings corporations,
            MeteorSettings meteor
    ) {
        this.season = season;
        this.pass = pass;
        this.raids = raids;
        this.corporations = corporations;
        this.meteor = meteor;
    }

    public static SeasonConfigs load(JavaPlugin plugin) {
        File file = new File(plugin.getDataFolder(), "seasons.yml");
        if (!file.exists()) {
            plugin.saveResource("seasons.yml", false);
        }
        FileConfiguration yml = YamlConfiguration.loadConfiguration(file);

        SeasonSettings season = new SeasonSettings(
                yml.getString("season.id", "galactic-era-1"),
                yml.getString("season.name", "Galactic Era I"),
                yml.getDouble("season.emit-multiplier", 1.0),
                yml.getString("season.resource-id", "photon_shard"),
                yml.getString("season.resource-display", "Photon Shard")
        );
        PassSettings pass = new PassSettings(
                yml.getInt("pass.price-ac", 500),
                yml.getInt("pass.duration-days", 30),
                yml.getBoolean("pass.autoscollect", true),
                yml.getInt("pass.extra-auction-slots", 5),
                yml.getString("pass.hud-frame", "violet"),
                yml.getBoolean("pass.free-repair-daily", true)
        );
        RaidSettings raids = new RaidSettings(
                yml.getBoolean("raids.enabled", true),
                bd(yml, "raids.entry-fee-nova", "25"),
                yml.getDouble("raids.steal-ratio", 0.35),
                bd(yml, "raids.defender-bonus-nova", "40"),
                yml.getInt("raids.cooldown-hours", 6)
        );
        CorpSettings corps = new CorpSettings(
                bd(yml, "corporations.create-cost-bnova", "200"),
                yml.getInt("corporations.max-members", 12),
                yml.getInt("corporations.warehouse-slot-cap", 20)
        );
        MeteorSettings meteor = new MeteorSettings(
                yml.getBoolean("events.meteor.enabled", true),
                yml.getInt("events.meteor.interval-minutes", 45),
                yml.getInt("events.meteor.duration-seconds", 90),
                yml.getInt("events.meteor.blocks-per-island", 8)
        );
        return new SeasonConfigs(season, pass, raids, corps, meteor);
    }

    private static BigDecimal bd(FileConfiguration yml, String path, String def) {
        return new BigDecimal(Objects.requireNonNull(yml.getString(path, def)));
    }

    public SeasonSettings season() {
        return season;
    }

    public PassSettings pass() {
        return pass;
    }

    public RaidSettings raids() {
        return raids;
    }

    public CorpSettings corporations() {
        return corporations;
    }

    public MeteorSettings meteor() {
        return meteor;
    }

    public record SeasonSettings(
            String id, String name, double emitMultiplier, String resourceId, String resourceDisplay
    ) {
    }

    public record PassSettings(
            int priceAc, int durationDays, boolean autoscollect, int extraAuctionSlots,
            String hudFrame, boolean freeRepairDaily
    ) {
    }

    public record RaidSettings(
            boolean enabled, BigDecimal entryFeeNova, double stealRatio,
            BigDecimal defenderBonusNova, int cooldownHours
    ) {
    }

    public record CorpSettings(BigDecimal createCostBnova, int maxMembers, int warehouseSlotCap) {
    }

    public record MeteorSettings(boolean enabled, int intervalMinutes, int durationSeconds, int blocksPerIsland) {
    }
}
