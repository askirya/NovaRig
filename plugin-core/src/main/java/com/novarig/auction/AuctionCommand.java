package com.novarig.auction;

import com.novarig.notify.SystemNotify;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;

public final class AuctionCommand implements CommandExecutor, TabCompleter {
    private final AuctionService auction;
    private final SystemNotify notify;

    public AuctionCommand(AuctionService auction, SystemNotify notify) {
        this.auction = auction;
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
        if (args.length == 0 || args[0].equalsIgnoreCase("list")) {
            var listings = auction.list(15);
            notify.info(player, "AUCTION TERMINAL");
            if (listings.isEmpty()) {
                player.sendMessage("  (no listings)");
                return true;
            }
            for (AuctionListing l : listings) {
                player.sendMessage(String.format(
                        "  #%d %dx %s @ %s NOVA",
                        l.id(), l.amount(), l.itemKey(), l.priceNova().toPlainString()
                ));
            }
            player.sendMessage("  /auction sell <price>  |  /auction buy <id>");
            return true;
        }
        String sub = args[0].toLowerCase(Locale.ROOT);
        if (sub.equals("sell") && args.length >= 2) {
            try {
                auction.sellHeld(player, new BigDecimal(args[1]));
            } catch (NumberFormatException e) {
                notify.warn(player, "Invalid price");
            }
            return true;
        }
        if (sub.equals("buy") && args.length >= 2) {
            try {
                auction.buy(player, Long.parseLong(args[1]));
            } catch (NumberFormatException e) {
                notify.warn(player, "Invalid id");
            }
            return true;
        }
        notify.info(player, "Usage: /auction list|sell <price>|buy <id>");
        return true;
    }

    @Override
    public @Nullable List<String> onTabComplete(
            @NotNull CommandSender sender,
            @NotNull Command command,
            @NotNull String alias,
            @NotNull String[] args
    ) {
        if (args.length == 1) {
            return List.of("list", "sell", "buy").stream()
                    .filter(s -> s.startsWith(args[0].toLowerCase(Locale.ROOT)))
                    .toList();
        }
        return List.of();
    }
}
