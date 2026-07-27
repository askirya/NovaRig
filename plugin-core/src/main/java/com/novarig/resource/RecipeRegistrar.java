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

        NamespacedKey deutKey = new NamespacedKey(plugin, "deuterium_cell");
        Bukkit.removeRecipe(deutKey);
        ShapedRecipe deut = new ShapedRecipe(deutKey, items.deuteriumCell(1));
        deut.shape(" I ", "IGI", " I ");
        deut.setIngredient('I', Material.GLOWSTONE_DUST);
        deut.setIngredient('G', Material.GLASS_BOTTLE);
        Bukkit.addRecipe(deut);

        NamespacedKey fusionKey = new NamespacedKey(plugin, "fusion_reactor");
        Bukkit.removeRecipe(fusionKey);
        ShapedRecipe fusion = new ShapedRecipe(fusionKey, items.fusionReactor(1));
        fusion.shape("DED", "EIE", "GGG");
        fusion.setIngredient('D', Material.DIAMOND);
        fusion.setIngredient('E', Material.EMERALD);
        fusion.setIngredient('I', Material.IRON_BLOCK);
        fusion.setIngredient('G', Material.GOLD_INGOT);
        Bukkit.addRecipe(fusion);

        NamespacedKey rtgKey = new NamespacedKey(plugin, "rtg");
        Bukkit.removeRecipe(rtgKey);
        ShapedRecipe rtg = new ShapedRecipe(rtgKey, items.rtg(1));
        rtg.shape("IRI", "RQR", "IRI");
        rtg.setIngredient('I', Material.IRON_INGOT);
        rtg.setIngredient('R', Material.REDSTONE);
        rtg.setIngredient('Q', Material.QUARTZ);
        Bukkit.addRecipe(rtg);

        // Seasonal: Photon Shard (Galactic Era) — craft sink, not emit boost
        NamespacedKey photonKey = new NamespacedKey(plugin, "photon_shard");
        Bukkit.removeRecipe(photonKey);
        ShapedRecipe photon = new ShapedRecipe(photonKey, items.photonShard(1));
        photon.shape(" G ", "GQG", " G ");
        photon.setIngredient('G', Material.GLOWSTONE_DUST);
        photon.setIngredient('Q', Material.QUARTZ);
        Bukkit.addRecipe(photon);

        NamespacedKey coolantKey = new NamespacedKey(plugin, "coolant_cell");
        Bukkit.removeRecipe(coolantKey);
        ShapedRecipe coolant = new ShapedRecipe(coolantKey, items.coolantCell(1));
        coolant.shape(" I ", "IDI", " I ");
        coolant.setIngredient('I', Material.ICE);
        coolant.setIngredient('D', Material.DIAMOND);
        Bukkit.addRecipe(coolant);

        NamespacedKey gravityKey = new NamespacedKey(plugin, "gravity_well");
        Bukkit.removeRecipe(gravityKey);
        ShapedRecipe gravity = new ShapedRecipe(gravityKey, items.gravityWell(1));
        gravity.shape("DOD", "OEO", "DOD");
        gravity.setIngredient('D', Material.DIAMOND);
        gravity.setIngredient('O', Material.OBSIDIAN);
        gravity.setIngredient('E', Material.ENDER_EYE);
        Bukkit.addRecipe(gravity);

        NamespacedKey drillKey = new NamespacedKey(plugin, "auto_drill");
        Bukkit.removeRecipe(drillKey);
        ShapedRecipe drill = new ShapedRecipe(drillKey, items.autoDrill(1));
        drill.shape("IRI", "RPR", "III");
        drill.setIngredient('I', Material.IRON_INGOT);
        drill.setIngredient('R', Material.REDSTONE);
        drill.setIngredient('P', Material.IRON_PICKAXE);
        Bukkit.addRecipe(drill);
    }
}
