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
}
