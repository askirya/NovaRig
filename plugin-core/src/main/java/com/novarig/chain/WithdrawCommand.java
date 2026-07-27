package com.novarig.chain;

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

public final class WithdrawCommand implements CommandExecutor, TabCompleter {
    private final WithdrawService withdraw;
    private final SystemNotify notify;

    public WithdrawCommand(WithdrawService withdraw, SystemNotify notify) {
        this.withdraw = withdraw;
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
        if (args.length == 0 || args[0].equalsIgnoreCase("help")) {
            notify.info(player, "Usage: /withdraw <amount> | status | cancel <id> | deposit");
            player.sendMessage("  Manual mode: staff pays crypto off-server after approve");
            return true;
        }
        String sub = args[0].toLowerCase(Locale.ROOT);
        if (sub.equals("status") || sub.equals("list")) {
            var list = withdraw.listPlayer(player.getUniqueId(), 10);
            notify.info(player, "Your withdraw requests");
            if (list.isEmpty()) {
                player.sendMessage("  (none)");
            } else {
                for (WithdrawRequest r : list) {
                    player.sendMessage(String.format(
                            "  #%d %s gross=%s fee=%s net=%s",
                            r.id(), r.status(), r.amountNova().toPlainString(),
                            r.feeNova().toPlainString(), r.netNova().toPlainString()
                    ));
                }
            }
            return true;
        }
        if (sub.equals("deposit")) {
            withdraw.showDepositHelp(player);
            return true;
        }
        if (sub.equals("cancel") && args.length >= 2) {
            try {
                withdraw.cancel(player, Long.parseLong(args[1]));
            } catch (NumberFormatException e) {
                notify.warn(player, "Invalid id");
            }
            return true;
        }
        try {
            BigDecimal amount = new BigDecimal(args[0]);
            withdraw.request(player, amount);
        } catch (NumberFormatException e) {
            notify.warn(player, "Usage: /withdraw <amount>");
        }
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
            return List.of("status", "cancel", "deposit", "10", "50", "100").stream()
                    .filter(s -> s.startsWith(args[0].toLowerCase(Locale.ROOT)))
                    .toList();
        }
        return List.of();
    }
}
