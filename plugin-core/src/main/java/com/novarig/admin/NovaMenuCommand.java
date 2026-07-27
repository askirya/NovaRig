package com.novarig.admin;

import com.novarig.economy.LedgerEntry;
import com.novarig.economy.LedgerService;
import com.novarig.economy.Wallet;
import com.novarig.generator.GeneratorRecord;
import com.novarig.generator.GeneratorService;
import com.novarig.island.IslandService;
import com.novarig.notify.SystemNotify;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Locale;

/**
 * /nova — Generators + Wallet tabs (chat-based MVP; chest GUI later).
 */
public final class NovaMenuCommand implements CommandExecutor, TabCompleter {
    private static final TextColor ACCENT = TextColor.color(0x4FC3F7);

    private final LedgerService ledger;
    private final GeneratorService generators;
    private final IslandService islands;
    private final SystemNotify notify;

    public NovaMenuCommand(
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

    @Override
    public boolean onCommand(
            @NotNull CommandSender sender,
            @NotNull Command command,
            @NotNull String label,
            @NotNull String[] args
    ) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Players only");
            return true;
        }
        String tab = args.length == 0 ? "gens" : args[0].toLowerCase(Locale.ROOT);
        return switch (tab) {
            case "wallet", "bal", "w" -> {
                showWallet(player);
                yield true;
            }
            case "gens", "generators", "g" -> {
                showGens(player);
                yield true;
            }
            case "power", "energy", "p" -> {
                showPower(player);
                yield true;
            }
            case "help" -> {
                notify.info(player, "/nova gens | wallet | power");
                yield true;
            }
            default -> {
                showGens(player);
                yield true;
            }
        };
    }

    private void showPower(Player player) {
        var snap = generators.powerSnapshot(player.getUniqueId());
        player.sendMessage(Component.text("══ POWER GRID ══", ACCENT));
        player.sendMessage(Component.text(String.format("  Supply: %.1f EU", snap.supply()), NamedTextColor.GREEN));
        player.sendMessage(Component.text(String.format("  Demand: %.1f EU", snap.demand()), NamedTextColor.GOLD));
        player.sendMessage(Component.text(
                "  Powered: " + snap.poweredGens() + "/" + snap.totalGens(), NamedTextColor.AQUA));
        player.sendMessage(Component.text("  Tip: raise priority on Fusion/Quantum in GUI", NamedTextColor.DARK_GRAY));
    }

    private void showWallet(Player player) {
        Wallet wallet = ledger.getWallet(player.getUniqueId());
        player.sendMessage(Component.text("══ WALLET ══", ACCENT));
        player.sendMessage(Component.text("  NOVA  " + wallet.nova().toPlainString(), NamedTextColor.WHITE));
        player.sendMessage(Component.text("  bNOVA " + wallet.bnova().toPlainString(), NamedTextColor.WHITE));
        player.sendMessage(Component.text("  AC    " + wallet.ac().toPlainString(), NamedTextColor.DARK_GRAY));
        player.sendMessage(Component.text("── recent ledger ──", NamedTextColor.DARK_GRAY));
        List<LedgerEntry> recent = ledger.recent(player.getUniqueId(), 5);
        if (recent.isEmpty()) {
            player.sendMessage(Component.text("  (empty)", NamedTextColor.DARK_GRAY));
        } else {
            for (LedgerEntry e : recent) {
                player.sendMessage(Component.text(
                        "  " + e.reason() + " " + e.amount().toPlainString() + " " + e.currency().displayName(),
                        NamedTextColor.GRAY
                ));
            }
        }
        islands.find(player.getUniqueId()).ifPresent(i ->
                player.sendMessage(Component.text(
                        "  Island shield: " + (i.shieldOn() ? "ON" : "OFF"), NamedTextColor.AQUA)));
    }

    private void showGens(Player player) {
        List<GeneratorRecord> list = generators.ownedBy(player.getUniqueId());
        player.sendMessage(Component.text("══ GENERATORS ══", ACCENT));
        if (list.isEmpty()) {
            player.sendMessage(Component.text("  None — craft Solar Mk.I + Energy Core", NamedTextColor.GRAY));
            return;
        }
        for (GeneratorRecord g : list) {
            double eff = generators.interferenceFactor(g) * 100.0;
            player.sendMessage(Component.text(String.format(
                    "  #%d %s [%s] eff=%.0f%% buf=%s/%s",
                    g.id(),
                    g.typeId(),
                    g.status(),
                    eff,
                    g.accumulatedNova().toPlainString(),
                    g.accumulatedBnova().toPlainString()
            ), NamedTextColor.GRAY));
        }
        player.sendMessage(Component.text(
                String.format("  Total hashrate: %.4f /min", generators.hashratePerMinute(player.getUniqueId())),
                ACCENT
        ));
    }

    @Override
    public @Nullable List<String> onTabComplete(
            @NotNull CommandSender sender,
            @NotNull Command command,
            @NotNull String alias,
            @NotNull String[] args
    ) {
        if (args.length == 1) {
            return List.of("gens", "wallet", "power", "help").stream()
                    .filter(s -> s.startsWith(args[0].toLowerCase(Locale.ROOT)))
                    .toList();
        }
        return List.of();
    }
}
