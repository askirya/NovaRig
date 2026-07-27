package com.novarig.ui;

import com.novarig.economy.LedgerEntry;
import com.novarig.economy.LedgerService;
import com.novarig.economy.Wallet;
import com.novarig.generator.GeneratorRecord;
import com.novarig.generator.GeneratorService;
import com.novarig.island.IslandService;
import com.novarig.notify.SystemNotify;
import net.kyori.adventure.text.Component;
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
import java.util.Locale;

/** Holographic /nova hub — replaces plain chat menus. */
public final class NovaHubGui implements Listener {
    private final LedgerService ledger;
    private final GeneratorService generators;
    private final IslandService islands;
    private final SystemNotify notify;

    public NovaHubGui(
            LedgerService ledger,
            GeneratorService generators,
            IslandService islands,
            SystemNotify notify
    ) {
        this.ledger = ledger;
        this.generators = generators;
        this.islands = islands;
        this.notify = notify;
    }

    public void open(Player player) {
        Holder holder = new Holder();
        Inventory inv = Bukkit.createInventory(holder, 45, CosmicTheme.guiTitle("NOVA HUB"));
        holder.inventory = inv;
        GuiChrome.fillBorder(inv);

        inv.setItem(4, GuiChrome.buttonNamed(
                Material.END_CRYSTAL,
                Component.text("NOVARIG LINK", CosmicTheme.NEBULA).decorate(TextDecoration.BOLD),
                Component.text("Orbital control surface", CosmicTheme.MUTED),
                Component.text("Select a hologram below", CosmicTheme.AURORA)
        ));
        inv.setItem(20, gensIcon(player));
        inv.setItem(22, walletIcon(player));
        inv.setItem(24, powerIcon(player));
        inv.setItem(30, GuiChrome.button(Material.SHIELD, "◈ SHIELD", "/shield on|off", "Opt-in raids when OFF"));
        inv.setItem(32, GuiChrome.button(Material.ENDER_PEARL, "◈ WARP", "/spawn hub · /belt", "Debris & Storm belts"));
        inv.setItem(40, GuiChrome.button(Material.AMETHYST_CLUSTER, "◈ CLOSE", "Dismiss terminal"));

        CosmicTheme.pulse(player);
        player.openInventory(inv);
    }

    private ItemStack gensIcon(Player player) {
        List<GeneratorRecord> list = generators.ownedBy(player.getUniqueId());
        ItemStack stack = GuiChrome.button(Material.PURPLE_CONCRETE, "◈ GENERATORS",
                list.isEmpty() ? "None online — craft Solar + Core" : list.size() + " units linked",
                String.format(Locale.US, "Hashrate %.4f /min", generators.hashratePerMinute(player.getUniqueId())),
                "Click → chat readout");
        ItemMeta meta = stack.getItemMeta();
        List<Component> lore = new ArrayList<>(meta.lore() == null ? List.of() : meta.lore());
        int shown = 0;
        for (GeneratorRecord g : list) {
            if (shown++ >= 4) {
                lore.add(Component.text("  …", CosmicTheme.MUTED).decoration(TextDecoration.ITALIC, false));
                break;
            }
            lore.add(Component.text("  #" + g.id() + " " + g.typeId() + " [" + g.status() + "]", CosmicTheme.STAR)
                    .decoration(TextDecoration.ITALIC, false));
        }
        meta.lore(lore);
        stack.setItemMeta(meta);
        return stack;
    }

    private ItemStack walletIcon(Player player) {
        Wallet w = ledger.getWallet(player.getUniqueId());
        return GuiChrome.button(Material.GOLD_NUGGET, "◈ WALLET",
                "NOVA  " + w.nova().toPlainString(),
                "bNOVA " + w.bnova().toPlainString(),
                "AC    " + w.ac().toPlainString(),
                "Click → ledger strip");
    }

    private ItemStack powerIcon(Player player) {
        var snap = generators.powerSnapshot(player.getUniqueId());
        return GuiChrome.button(Material.BEACON, "◈ POWER GRID",
                String.format(Locale.US, "Supply  %.1f EU", snap.supply()),
                String.format(Locale.US, "Demand  %.1f EU", snap.demand()),
                "Powered " + snap.poweredGens() + "/" + snap.totalGens(),
                "Tune priority in gen GUI");
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getInventory().getHolder() instanceof Holder)) {
            return;
        }
        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        if (event.getRawSlot() >= event.getInventory().getSize()) {
            return;
        }
        switch (event.getRawSlot()) {
            case 20 -> {
                player.closeInventory();
                openGensChat(player);
            }
            case 22 -> {
                player.closeInventory();
                openWalletChat(player);
            }
            case 24 -> {
                player.closeInventory();
                openPowerChat(player);
            }
            case 30 -> {
                player.closeInventory();
                notify.info(player, "Shield: " + islands.shieldStatus(player) + "  ·  /shield on|off");
            }
            case 32 -> {
                player.closeInventory();
                notify.info(player, "Warps: /spawn · /belt enter · /belt storm");
            }
            case 40 -> player.closeInventory();
            default -> {
            }
        }
    }

    public void openPowerChat(Player player) {
        showPower(player);
    }

    public void openWalletChat(Player player) {
        showWallet(player);
    }

    public void openGensChat(Player player) {
        showGens(player);
    }

    private void showPower(Player player) {
        var snap = generators.powerSnapshot(player.getUniqueId());
        notify.panel(player, "POWER GRID");
        player.sendMessage(CosmicTheme.line("Supply", String.format(Locale.US, "%.1f EU", snap.supply())));
        player.sendMessage(CosmicTheme.line("Demand", String.format(Locale.US, "%.1f EU", snap.demand())));
        player.sendMessage(CosmicTheme.line("Online", snap.poweredGens() + "/" + snap.totalGens()));
        player.sendMessage(CosmicTheme.tip("Raise priority on Fusion / Gravity in the gen terminal"));
    }

    private void showWallet(Player player) {
        Wallet wallet = ledger.getWallet(player.getUniqueId());
        notify.panel(player, "NEBULA WALLET");
        player.sendMessage(CosmicTheme.line("NOVA", wallet.nova().toPlainString()));
        player.sendMessage(CosmicTheme.line("bNOVA", wallet.bnova().toPlainString()));
        player.sendMessage(CosmicTheme.line("AC", wallet.ac().toPlainString()));
        player.sendMessage(CosmicTheme.divider());
        for (LedgerEntry e : ledger.recent(player.getUniqueId(), 5)) {
            player.sendMessage(Component.text("  · " + e.reason() + " " + e.amount().toPlainString()
                    + " " + e.currency().displayName(), CosmicTheme.MUTED));
        }
        islands.find(player.getUniqueId()).ifPresent(i ->
                player.sendMessage(CosmicTheme.line("Shield", i.shieldOn() ? "ONLINE" : "OFF · raidable")));
    }

    private void showGens(Player player) {
        List<GeneratorRecord> list = generators.ownedBy(player.getUniqueId());
        notify.panel(player, "GENERATORS");
        if (list.isEmpty()) {
            player.sendMessage(CosmicTheme.tip("Craft Solar Mk.I + Energy Core to begin emit"));
            return;
        }
        for (GeneratorRecord g : list) {
            double eff = generators.interferenceFactor(g) * 100.0;
            player.sendMessage(Component.text(String.format(
                    "  ◇ #%d %s [%s]  eff=%.0f%%  buf %s/%s",
                    g.id(), g.typeId(), g.status(), eff,
                    g.accumulatedNova().toPlainString(), g.accumulatedBnova().toPlainString()
            ), CosmicTheme.STAR));
        }
        player.sendMessage(CosmicTheme.line("Hashrate",
                String.format(Locale.US, "%.4f /min", generators.hashratePerMinute(player.getUniqueId()))));
    }

    private static final class Holder implements InventoryHolder {
        private Inventory inventory;

        @Override
        public Inventory getInventory() {
            return inventory;
        }
    }
}
