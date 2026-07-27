package com.novarig.island;

import com.novarig.generator.GeneratorRecord;
import com.novarig.generator.GeneratorService;
import com.novarig.generator.GeneratorTypeConfig;
import com.novarig.notify.SystemNotify;
import com.novarig.resource.ItemKeys;
import com.novarig.store.PassService;
import com.novarig.ui.CosmicTheme;
import com.novarig.ui.GuiChrome;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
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

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class GeneratorGui implements Listener {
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
        Inventory inv = Bukkit.createInventory(holder, 45, CosmicTheme.guiTitle("GEN #" + generatorId));
        holder.inventory = inv;
        GuiChrome.fillBorder(inv);

        inv.setItem(13, statusItem(g));
        inv.setItem(20, GuiChrome.button(Material.HOPPER, "◈ COLLECT", "Pull buffered NOVA / bNOVA", "into your nebula wallet"));
        inv.setItem(22, GuiChrome.button(Material.ANVIL, "◈ REPAIR", "Restore wear with Basic Parts",
                pass.hasPass(player.getUniqueId()) ? "Pass: 1 free repair / day" : "Needs Basic Parts"));
        inv.setItem(24, GuiChrome.button(Material.AMETHYST_SHARD, "◈ REFUEL +8", "Deposit fuel from inventory"));
        inv.setItem(30, GuiChrome.button(Material.REDSTONE_TORCH, "◇ PRIORITY −", "Lower power priority"));
        inv.setItem(32, GuiChrome.button(Material.GLOWSTONE_DUST, "◇ PRIORITY +", "Raise power priority"));
        if (ItemKeys.SOLAR_MK1.equals(g.typeId())) {
            inv.setItem(40, GuiChrome.button(Material.NETHER_STAR, "★ UPGRADE Mk.I+", "bNOVA + parts sink"));
        }
        inv.setItem(4, GuiChrome.buttonNamed(
                Material.END_CRYSTAL,
                Component.text("HOLO TERMINAL", CosmicTheme.CYBER).decorate(TextDecoration.BOLD),
                Component.text("Touch a glyph to operate", CosmicTheme.MUTED)
        ));
        CosmicTheme.pulse(player);
        player.openInventory(inv);
    }

    private ItemStack statusItem(GeneratorRecord g) {
        ItemStack stack = new ItemStack(Material.PURPLE_DYE);
        ItemMeta meta = stack.getItemMeta();
        GeneratorTypeConfig type = generators.type(g.typeId()).orElse(null);
        String typeName = type == null ? g.typeId() : type.displayName();
        NamedTextColor color = CosmicTheme.statusColor(g.status().name());
        double eff = generators.interferenceFactor(g) * 100.0;
        meta.displayName(Component.text("◈ " + g.status().name(), color)
                .decorate(TextDecoration.BOLD)
                .decoration(TextDecoration.ITALIC, false));
        List<Component> lore = new ArrayList<>(List.of(
                Component.text(typeName, CosmicTheme.PLASMA).decoration(TextDecoration.ITALIC, false),
                Component.text(String.format("Efficiency  %.1f%%", eff), CosmicTheme.AURORA).decoration(TextDecoration.ITALIC, false),
                Component.text(String.format("Wear  %.1f%%", g.wear() * 100.0), CosmicTheme.MUTED).decoration(TextDecoration.ITALIC, false),
                Component.text("Energy  " + (g.energyOk() ? "STABLE" : "CRITICAL"), CosmicTheme.STAR).decoration(TextDecoration.ITALIC, false),
                Component.text("Priority  " + g.energyPriority() + " / 10", CosmicTheme.GOLD).decoration(TextDecoration.ITALIC, false),
                Component.text("Buffer NOVA  " + g.accumulatedNova().toPlainString(), CosmicTheme.OK).decoration(TextDecoration.ITALIC, false),
                Component.text("Buffer bNOVA  " + g.accumulatedBnova().toPlainString(), CosmicTheme.NEBULA).decoration(TextDecoration.ITALIC, false)
        ));
        if (type != null && type.requiresFuel()) {
            lore.add(Component.text("Fuel  " + g.fuelAmount() + "/" + type.maxFuel() + " · " + type.fuelItemId(),
                    CosmicTheme.CYBER).decoration(TextDecoration.ITALIC, false));
        }
        meta.lore(lore);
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
        if (event.getRawSlot() >= event.getInventory().getSize()) {
            return;
        }
        int slot = event.getRawSlot();
        switch (slot) {
            case 20 -> {
                var result = generators.collect(player, holder.generatorId);
                if (!result.success()) {
                    notify.warn(player, result.message());
                }
                player.closeInventory();
            }
            case 22 -> {
                boolean free = pass.tryFreeRepair(player);
                generators.repair(player, holder.generatorId, free);
                open(player, holder.generatorId);
            }
            case 24 -> {
                generators.refuel(player, holder.generatorId, 8);
                open(player, holder.generatorId);
            }
            case 30 -> {
                generators.find(holder.generatorId).ifPresent(g ->
                        generators.setPriority(player, holder.generatorId, g.energyPriority() - 1));
                open(player, holder.generatorId);
            }
            case 32 -> {
                generators.find(holder.generatorId).ifPresent(g ->
                        generators.setPriority(player, holder.generatorId, g.energyPriority() + 1));
                open(player, holder.generatorId);
            }
            case 40 -> {
                generators.upgradeSolar(player, holder.generatorId);
                open(player, holder.generatorId);
            }
            default -> {
            }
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
