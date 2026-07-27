package com.novarig.island;

import com.novarig.generator.GeneratorRecord;
import com.novarig.generator.GeneratorService;
import com.novarig.generator.GeneratorTypeConfig;
import com.novarig.notify.SystemNotify;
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
    private final SystemNotify notify;

    public GeneratorGui(GeneratorService generators, SystemNotify notify) {
        this.generators = generators;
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
        inv.setItem(11, statusItem(g));
        inv.setItem(13, button(Material.HOPPER, "Collect", "Move buffered tokens to wallet", NamedTextColor.AQUA));
        inv.setItem(15, button(Material.ANVIL, "Repair", "Consumes Basic Parts", NamedTextColor.GOLD));
        player.openInventory(inv);
    }

    private ItemStack statusItem(GeneratorRecord g) {
        ItemStack stack = new ItemStack(Material.PAPER);
        ItemMeta meta = stack.getItemMeta();
        String typeName = generators.type(g.typeId()).map(GeneratorTypeConfig::displayName).orElse(g.typeId());
        NamedTextColor color = switch (g.status()) {
            case ACTIVE -> NamedTextColor.GREEN;
            case DEGRADED -> NamedTextColor.YELLOW;
            case STOPPED -> NamedTextColor.RED;
        };
        double eff = generators.interferenceFactor(g) * 100.0;
        meta.displayName(Component.text("Status: " + g.status().name(), color));
        meta.lore(List.of(
                Component.text(typeName, ACCENT),
                Component.text(String.format("Efficiency (interference): %.1f%%", eff), NamedTextColor.GRAY),
                Component.text(String.format("Wear: %.1f%%", g.wear() * 100.0), NamedTextColor.GRAY),
                Component.text("Energy: " + (g.energyOk() ? "OK" : "NONE"), NamedTextColor.GRAY),
                Component.text("Buffered NOVA: " + g.accumulatedNova().toPlainString(), NamedTextColor.WHITE),
                Component.text("Buffered bNOVA: " + g.accumulatedBnova().toPlainString(), NamedTextColor.WHITE)
        ));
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
        if (slot == 13) {
            var result = generators.collect(player, holder.generatorId);
            if (!result.success()) {
                notify.warn(player, result.message());
            }
            player.closeInventory();
        } else if (slot == 15) {
            generators.repair(player, holder.generatorId);
            player.closeInventory();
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
