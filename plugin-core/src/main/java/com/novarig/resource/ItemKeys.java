package com.novarig.resource;

import org.bukkit.NamespacedKey;
import org.bukkit.plugin.java.JavaPlugin;

public final class ItemKeys {
    private final NamespacedKey itemId;
    private final NamespacedKey machineType;

    public ItemKeys(JavaPlugin plugin) {
        this.itemId = new NamespacedKey(plugin, "item_id");
        this.machineType = new NamespacedKey(plugin, "machine_type");
    }

    public NamespacedKey itemId() {
        return itemId;
    }

    public NamespacedKey machineType() {
        return machineType;
    }

    public static final String LUNAR_REGOLITH = "lunar_regolith";
    public static final String STELLAR_QUARTZ = "stellar_quartz";
    public static final String ISOTOPE_DUST = "isotope_dust";
    public static final String PARTS_BASIC = "parts_basic";
    public static final String ENERGY_CORE = "energy_core";
    public static final String SOLAR_MK1 = "solar_mk1";
    public static final String SOLAR_MK1_PLUS = "solar_mk1_plus";
    public static final String QUANTUM_COLLECTOR = "quantum_collector";
    public static final String FUSION_REACTOR = "fusion_reactor";
    public static final String DEUTERIUM_CELL = "deuterium_cell";
    public static final String DARK_MATTER = "dark_matter";
    public static final String PHOTON_SHARD = "photon_shard";
    public static final String COOLANT_CELL = "coolant_cell";
    public static final String GRAVITY_WELL = "gravity_well";
    public static final String AUTO_DRILL = "auto_drill";
    public static final String RTG = "rtg";
    public static final String CHUNK_LOADER = "chunk_loader";
}
