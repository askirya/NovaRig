package com.novarig.resource;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.plugin.java.JavaPlugin;

public final class RecipeRegistrar {
    private final JavaPlugin plugin;
    private final CustomItems items;

    public RecipeRegistrar(JavaPlugin plugin, CustomItems items) {
        this.plugin = plugin;
        this.items = items;
    }

    public void register() {
        NamespacedKey energyKey = new NamespacedKey(plugin, "energy_core");
        Bukkit.removeRecipe(energyKey);
        ShapedRecipe energy = new ShapedRecipe(energyKey, items.energyCore(1));
        energy.shape(" R ", "RQR", " R ");
        energy.setIngredient('R', Material.COARSE_DIRT);
        energy.setIngredient('Q', Material.QUARTZ);
        Bukkit.addRecipe(energy);

        NamespacedKey solarKey = new NamespacedKey(plugin, "solar_mk1");
        Bukkit.removeRecipe(solarKey);
        ShapedRecipe solar = new ShapedRecipe(solarKey, items.solarMk1(1));
        solar.shape("QQQ", "QEQ", "RRR");
        solar.setIngredient('Q', Material.QUARTZ);
        solar.setIngredient('E', Material.SEA_LANTERN);
        solar.setIngredient('R', Material.COARSE_DIRT);
        Bukkit.addRecipe(solar);

        NamespacedKey partsKey = new NamespacedKey(plugin, "parts_basic");
        Bukkit.removeRecipe(partsKey);
        ShapedRecipe parts = new ShapedRecipe(partsKey, items.partsBasic(2));
        parts.shape(" R ", "RIR", " R ");
        parts.setIngredient('R', Material.COARSE_DIRT);
        parts.setIngredient('I', Material.IRON_INGOT);
        Bukkit.addRecipe(parts);

        NamespacedKey quantumKey = new NamespacedKey(plugin, "quantum_collector");
        Bukkit.removeRecipe(quantumKey);
        ShapedRecipe quantum = new ShapedRecipe(quantumKey, items.quantumCollector(1));
        quantum.shape("QQQ", "QDQ", "GGG");
        quantum.setIngredient('Q', Material.QUARTZ);
        quantum.setIngredient('D', Material.DIAMOND);
        quantum.setIngredient('G', Material.GOLD_INGOT);
        Bukkit.addRecipe(quantum);

        NamespacedKey loaderKey = new NamespacedKey(plugin, "chunk_loader");
        Bukkit.removeRecipe(loaderKey);
        ShapedRecipe loader = new ShapedRecipe(loaderKey, items.chunkLoader(1));
        loader.shape("IRI", "RER", "IRI");
        loader.setIngredient('I', Material.IRON_INGOT);
        loader.setIngredient('R', Material.REDSTONE);
        loader.setIngredient('E', Material.ENDER_PEARL);
        Bukkit.addRecipe(loader);
    }
}
