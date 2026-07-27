package com.novarig.island;

import com.novarig.generator.GeneratorRecord;
import com.novarig.generator.GeneratorService;
import com.novarig.generator.GeneratorTypeConfig;
import com.novarig.notify.SystemNotify;
import com.novarig.resource.ItemKeys;
import com.novarig.store.PassService;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.List;
import java.util.Optional;

public final class GeneratorGui implements Listener {
    private static final TextColor ACCENT = TextColor.color(0x4FC3F7);

    private final GeneratorService generators;
    private final PassService pass;
    private final SystemNotify notify;

    public GeneratorGui(GeneratorService generators, PassService pass, SystemNotify notify) {
        this.generators = generators;
        this.pass = pass;
        this.notify = notify;
    }

    public void open(Player player, long generatorId) {
        Optional<GeneratorRecord> opt = generators.find(generatorId);
        if (opt.isEmpty()) {
            notify.warn(player, "Generator unavailable");
            return;
        }
        GeneratorRecord g = opt.get();
        if (!g.ownerId().equals(player.getUniqueId()) && !player.hasPermission("novarig.admin")) {
            notify.warn(player, "Access denied");
            return;
        }
        Holder holder = new Holder(generatorId);
        Inventory inv = Bukkit.createInventory(holder, 27, Component.text("NovaRig Gen #" + generatorId, ACCENT));
        holder.inventory = inv;
        inv.setItem(10, statusItem(g));
        inv.setItem(12, button(Material.HOPPER, "Collect", "Move buffered tokens to wallet", NamedTextColor.AQUA));
        inv.setItem(14, button(Material.ANVIL, "Repair", "Consumes Basic Parts", NamedTextColor.GOLD));
        inv.setItem(16, button(Material.QUARTZ, "Refuel +8", "Deposit fuel from inventory", NamedTextColor.LIGHT_PURPLE));
        inv.setItem(20, button(Material.REDSTONE_TORCH, "Priority -", "Lower power priority", NamedTextColor.RED));
        inv.setItem(24, button(Material.GLOWSTONE_DUST, "Priority +", "Higher power priority", NamedTextColor.GREEN));
        if (ItemKeys.SOLAR_MK1.equals(g.typeId())) {
            inv.setItem(22, button(Material.NETHER_STAR, "Upgrade Mk.I+", "bNOVA + parts sink", NamedTextColor.YELLOW));
        }
        player.openInventory(inv);
    }

    private ItemStack statusItem(GeneratorRecord g) {
        ItemStack stack = new ItemStack(Material.PAPER);
        ItemMeta meta = stack.getItemMeta();
        GeneratorTypeConfig type = generators.type(g.typeId()).orElse(null);
        String typeName = type == null ? g.typeId() : type.displayName();
        NamedTextColor color = switch (g.status()) {
            case ACTIVE -> NamedTextColor.GREEN;
            case DEGRADED -> NamedTextColor.YELLOW;
            case STOPPED -> NamedTextColor.RED;
        };
        double eff = generators.interferenceFactor(g) * 100.0;
        meta.displayName(Component.text("Status: " + g.status().name(), color));
        List<Component> lore = new java.util.ArrayList<>(List.of(
                Component.text(typeName, ACCENT),
                Component.text(String.format("Efficiency (interference): %.1f%%", eff), NamedTextColor.GRAY),
                Component.text(String.format("Wear: %.1f%%", g.wear() * 100.0), NamedTextColor.GRAY),
                Component.text("Energy/Fuel OK: " + (g.energyOk() ? "YES" : "NO"), NamedTextColor.GRAY),
                Component.text("Priority: " + g.energyPriority() + "/10", NamedTextColor.YELLOW),
                Component.text("Buffered NOVA: " + g.accumulatedNova().toPlainString(), NamedTextColor.WHITE),
                Component.text("Buffered bNOVA: " + g.accumulatedBnova().toPlainString(), NamedTextColor.WHITE)
        ));
        if (type != null && type.requiresFuel()) {
            lore.add(Component.text("Fuel: " + g.fuelAmount() + "/" + type.maxFuel() + " (" + type.fuelItemId() + ")", NamedTextColor.LIGHT_PURPLE));
        }
        meta.lore(lore);
        stack.setItemMeta(meta);
        return stack;
    }

    private static ItemStack button(Material material, String name, String lore, NamedTextColor color) {
        ItemStack stack = new ItemStack(material);
        ItemMeta meta = stack.getItemMeta();
        meta.displayName(Component.text(name, color));
        meta.lore(List.of(Component.text(lore, NamedTextColor.GRAY)));
        stack.setItemMeta(meta);
        return stack;
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getInventory().getHolder() instanceof Holder holder)) {
            return;
        }
        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        int slot = event.getRawSlot();
        if (slot == 12) {
            var result = generators.collect(player, holder.generatorId);
            if (!result.success()) {
                notify.warn(player, result.message());
            }
            player.closeInventory();
        } else if (slot == 14) {
            boolean free = pass.tryFreeRepair(player);
            generators.repair(player, holder.generatorId, free);
            open(player, holder.generatorId);
        } else if (slot == 16) {
            generators.refuel(player, holder.generatorId, 8);
            open(player, holder.generatorId);
        } else if (slot == 20) {
            generators.find(holder.generatorId).ifPresent(g ->
                    generators.setPriority(player, holder.generatorId, g.energyPriority() - 1));
            open(player, holder.generatorId);
        } else if (slot == 24) {
            generators.find(holder.generatorId).ifPresent(g ->
                    generators.setPriority(player, holder.generatorId, g.energyPriority() + 1));
            open(player, holder.generatorId);
        } else if (slot == 22) {
            generators.upgradeSolar(player, holder.generatorId);
            open(player, holder.generatorId);
        }
    }

    private static final class Holder implements InventoryHolder {
        private final long generatorId;
        private Inventory inventory;

        private Holder(long generatorId) {
            this.generatorId = generatorId;
        }

        @Override
        public Inventory getInventory() {
            return inventory;
        }
    }
}
