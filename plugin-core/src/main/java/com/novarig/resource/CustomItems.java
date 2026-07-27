package com.novarig.resource;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.List;
import java.util.Optional;

public final class CustomItems {
    private static final TextColor ACCENT = TextColor.color(0x4FC3F7);
    private static final String PACK_NAMESPACE = "novarig";

    private final ItemKeys keys;

    public CustomItems(ItemKeys keys) {
        this.keys = keys;
    }

    public ItemStack lunarRegolith(int amount) {
        return tagged(Material.COARSE_DIRT, amount, ItemKeys.LUNAR_REGOLITH, "Lunar Regolith", "Asteroid surface dust");
    }

    public ItemStack stellarQuartz(int amount) {
        return tagged(Material.QUARTZ, amount, ItemKeys.STELLAR_QUARTZ, "Stellar Quartz", "Refracts starlight");
    }

    public ItemStack isotopeDust(int amount) {
        return tagged(Material.GLOWSTONE_DUST, amount, ItemKeys.ISOTOPE_DUST, "Isotope Dust", "Unstable particulate");
    }

    public ItemStack partsBasic(int amount) {
        return tagged(Material.IRON_NUGGET, amount, ItemKeys.PARTS_BASIC, "Basic Parts", "Repair Solar Mk.I");
    }

    public ItemStack energyCore(int amount) {
        return tagged(Material.SEA_LANTERN, amount, ItemKeys.ENERGY_CORE, "Energy Core", "Provides EU in a radius");
    }

    public ItemStack solarMk1(int amount) {
        return tagged(Material.GOLD_BLOCK, amount, ItemKeys.SOLAR_MK1, "Solar Panel Mk.I", "Passive $NOVA emitter");
    }

    public ItemStack solarMk1Plus(int amount) {
        return tagged(Material.GOLD_BLOCK, amount, ItemKeys.SOLAR_MK1_PLUS, "Solar Panel Mk.I+", "Upgraded solar emitter");
    }

    public ItemStack quantumCollector(int amount) {
        return tagged(Material.DIAMOND_BLOCK, amount, ItemKeys.QUANTUM_COLLECTOR, "Quantum Collector", "Burns Stellar Quartz");
    }

    public ItemStack fusionReactor(int amount) {
        return tagged(Material.EMERALD_BLOCK, amount, ItemKeys.FUSION_REACTOR, "Fusion Reactor", "Burns Deuterium Cells");
    }

    public ItemStack deuteriumCell(int amount) {
        return tagged(Material.LIGHT_BLUE_DYE, amount, ItemKeys.DEUTERIUM_CELL, "Deuterium Cell", "Fusion fuel");
    }

    public ItemStack darkMatter(int amount) {
        return tagged(Material.BLACK_DYE, amount, ItemKeys.DARK_MATTER, "Dark Matter", "Rare shadowed residue");
    }

    public ItemStack photonShard(int amount) {
        return tagged(Material.PRISMARINE_SHARD, amount, ItemKeys.PHOTON_SHARD, "Photon Shard", "Seasonal Galactic Era resource");
    }

    public ItemStack coolantCell(int amount) {
        return tagged(Material.BLUE_ICE, amount, ItemKeys.COOLANT_CELL, "Coolant Cell", "Gravity Well fuel");
    }

    public ItemStack gravityWell(int amount) {
        return tagged(Material.OBSIDIAN, amount, ItemKeys.GRAVITY_WELL, "Gravity Well", "Endgame $NOVA emitter");
    }

    public ItemStack autoDrill(int amount) {
        return tagged(Material.DISPENSER, amount, ItemKeys.AUTO_DRILL, "Auto-Drill", "Slowly mines Lunar Regolith on your island");
    }

    public ItemStack rtg(int amount) {
        return tagged(Material.REDSTONE_LAMP, amount, ItemKeys.RTG, "RTG Reactor", "Dense offline power");
    }

    public ItemStack chunkLoader(int amount) {
        return tagged(Material.LODESTONE, amount, ItemKeys.CHUNK_LOADER, "Chunk Loader", "Keeps chunk loaded for offline emit");
    }

    public Optional<String> idOf(ItemStack stack) {
        if (stack == null || !stack.hasItemMeta()) {
            return Optional.empty();
        }
        String id = stack.getItemMeta().getPersistentDataContainer().get(keys.itemId(), PersistentDataType.STRING);
        return Optional.ofNullable(id);
    }

    public boolean is(ItemStack stack, String itemId) {
        return idOf(stack).filter(itemId::equals).isPresent();
    }

    private ItemStack tagged(Material material, int amount, String id, String name, String lore) {
        ItemStack stack = new ItemStack(material, Math.max(1, amount));
        ItemMeta meta = stack.getItemMeta();
        meta.displayName(Component.text(name, ACCENT).decoration(TextDecoration.ITALIC, false));
        meta.lore(List.of(
                Component.text(lore, NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false),
                Component.text("ID: " + id, NamedTextColor.DARK_GRAY).decoration(TextDecoration.ITALIC, false)
        ));
        meta.getPersistentDataContainer().set(keys.itemId(), PersistentDataType.STRING, id);
        // 1.21.4+: inventory/hand use NovaRig pack models (placed world blocks stay vanilla materials)
        meta.setItemModel(new NamespacedKey(PACK_NAMESPACE, id));
        stack.setItemMeta(meta);
        return stack;
    }
}
