package com.novarig.admin;

import com.novarig.economy.Currency;
import com.novarig.economy.LedgerService;
import com.novarig.economy.Wallet;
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

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

public final class NovaRigCommand implements CommandExecutor, TabCompleter {
    private static final TextColor ACCENT = TextColor.color(0x4FC3F7);
    private static final TextColor MUTED = TextColor.color(0x90A4AE);

    private final LedgerService ledgerService;

    public NovaRigCommand(LedgerService ledgerService) {
        this.ledgerService = Objects.requireNonNull(ledgerService, "ledgerService");
    }

    @Override
    public boolean onCommand(
            @NotNull CommandSender sender,
            @NotNull Command command,
            @NotNull String label,
            @NotNull String[] args
    ) {
        if (args.length == 0) {
            sendUsage(sender);
            return true;
        }

        String sub = args[0].toLowerCase(Locale.ROOT);
        return switch (sub) {
            case "ping" -> {
                sender.sendMessage(prefix().append(Component.text("PONG • systems online", ACCENT)));
                yield true;
            }
            case "bal", "balance", "wallet" -> {
                yield handleBalance(sender);
            }
            case "help" -> {
                sendUsage(sender);
                yield true;
            }
            default -> {
                sender.sendMessage(prefix().append(Component.text("Unknown subcommand. Try /novarig help", NamedTextColor.RED)));
                yield true;
            }
        };
    }

    private boolean handleBalance(CommandSender sender) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(prefix().append(Component.text("Players only.", NamedTextColor.RED)));
            return true;
        }
        Wallet wallet = ledgerService.getWallet(player.getUniqueId());
        sender.sendMessage(prefix().append(Component.text("WALLET STATUS", ACCENT)));
        sender.sendMessage(balanceLine(Currency.NOVA, wallet.nova()));
        sender.sendMessage(balanceLine(Currency.BNOVA, wallet.bnova()));
        sender.sendMessage(balanceLine(Currency.AC, wallet.ac()));
        return true;
    }

    private static Component balanceLine(Currency currency, BigDecimal amount) {
        return Component.text("  ⛁ ", MUTED)
                .append(Component.text(format(amount), NamedTextColor.WHITE))
                .append(Component.text(" " + currency.displayName(), ACCENT));
    }

    private static String format(BigDecimal amount) {
        return amount.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }

    private static Component prefix() {
        return Component.text("[NovaRig] ", ACCENT);
    }

    private static void sendUsage(CommandSender sender) {
        sender.sendMessage(prefix().append(Component.text("Usage:", MUTED)));
        sender.sendMessage(Component.text("  /novarig ping", NamedTextColor.GRAY)
                .append(Component.text(" — heartbeat", MUTED)));
        sender.sendMessage(Component.text("  /novarig bal", NamedTextColor.GRAY)
                .append(Component.text(" — wallet balances", MUTED)));
    }

    @Override
    public @Nullable List<String> onTabComplete(
            @NotNull CommandSender sender,
            @NotNull Command command,
            @NotNull String alias,
            @NotNull String[] args
    ) {
        if (args.length == 1) {
            String prefix = args[0].toLowerCase(Locale.ROOT);
            return List.of("ping", "bal", "balance", "wallet", "help").stream()
                    .filter(s -> s.startsWith(prefix))
                    .toList();
        }
        return List.of();
    }
}
