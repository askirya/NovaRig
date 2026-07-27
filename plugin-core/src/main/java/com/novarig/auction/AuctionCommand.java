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
    private final EscrowService escrow;
    private final SystemNotify notify;

    public AuctionCommand(AuctionService auction, EscrowService escrow, SystemNotify notify) {
        this.auction = auction;
        this.escrow = escrow;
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
            notify.info(player, "AUCTION TERMINAL");
            var listings = auction.list(12);
            if (listings.isEmpty()) {
                player.sendMessage("  (no sell listings)");
            } else {
                for (AuctionListing l : listings) {
                    player.sendMessage(String.format(
                            "  SELL #%d %dx %s @ %s NOVA",
                            l.id(), l.amount(), l.itemKey(), l.priceNova().toPlainString()
                    ));
                }
            }
            var orders = escrow.list(12);
            if (orders.isEmpty()) {
                player.sendMessage("  (no buy orders)");
            } else {
                for (BuyOrder o : orders) {
                    player.sendMessage(String.format(
                            "  BUY #%d want %dx %s @ %s NOVA (escrow %s, left %d)",
                            o.id(), o.amount(), o.itemKey(), o.pricePerUnit().toPlainString(),
                            o.escrowNova().toPlainString(), o.remaining()
                    ));
                }
            }
            player.sendMessage("  /auction sell <price> | buy <id> | buyorder <item> <amount> <ppu> | fulfill <id>");
            return true;
        }
        String sub = args[0].toLowerCase(Locale.ROOT);
        try {
            return switch (sub) {
                case "sell" -> {
                    if (args.length < 2) {
                        notify.info(player, "Usage: /auction sell <priceNova>");
                        yield true;
                    }
                    auction.sellHeld(player, new BigDecimal(args[1]));
                    yield true;
                }
                case "buy" -> {
                    if (args.length < 2) {
                        notify.info(player, "Usage: /auction buy <listingId>");
                        yield true;
                    }
                    auction.buy(player, Long.parseLong(args[1]));
                    yield true;
                }
                case "buyorder" -> {
                    if (args.length < 4) {
                        notify.info(player, "Usage: /auction buyorder <itemKey> <amount> <pricePerUnit>");
                        yield true;
                    }
                    escrow.createBuyOrder(player, args[1], Integer.parseInt(args[2]), new BigDecimal(args[3]));
                    yield true;
                }
                case "fulfill" -> {
                    if (args.length < 2) {
                        notify.info(player, "Usage: /auction fulfill <buyOrderId> (hold the item)");
                        yield true;
                    }
                    escrow.fulfill(player, Long.parseLong(args[1]));
                    yield true;
                }
                default -> {
                    notify.info(player, "Usage: /auction list|sell|buy|buyorder|fulfill");
                    yield true;
                }
            };
        } catch (NumberFormatException e) {
            notify.warn(player, "Invalid number");
            return true;
        }
    }

    @Override
    public @Nullable List<String> onTabComplete(
            @NotNull CommandSender sender,
            @NotNull Command command,
            @NotNull String alias,
            @NotNull String[] args
    ) {
        if (args.length == 1) {
            return List.of("list", "sell", "buy", "buyorder", "fulfill").stream()
                    .filter(s -> s.startsWith(args[0].toLowerCase(Locale.ROOT)))
                    .toList();
        }
        return List.of();
    }
}
