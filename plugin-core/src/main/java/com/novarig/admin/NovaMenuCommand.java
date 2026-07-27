package com.novarig.admin;

import com.novarig.notify.SystemNotify;
import com.novarig.ui.NovaHubGui;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Locale;

/** /nova — opens holographic hub (or chat subviews). */
public final class NovaMenuCommand implements CommandExecutor, TabCompleter {
    private final NovaHubGui hub;
    private final SystemNotify notify;

    public NovaMenuCommand(NovaHubGui hub, SystemNotify notify) {
        this.hub = hub;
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
        if (args.length == 0 || args[0].equalsIgnoreCase("hub") || args[0].equalsIgnoreCase("menu")) {
            hub.open(player);
            return true;
        }
        String tab = args[0].toLowerCase(Locale.ROOT);
        return switch (tab) {
            case "gens", "generators", "g" -> {
                hub.openGensChat(player);
                yield true;
            }
            case "wallet", "bal", "w" -> {
                hub.openWalletChat(player);
                yield true;
            }
            case "power", "energy", "p" -> {
                hub.openPowerChat(player);
                yield true;
            }
            case "help" -> {
                notify.info(player, "/nova hub | gens | wallet | power");
                yield true;
            }
            default -> {
                hub.open(player);
                yield true;
            }
        };
    }

    @Override
    public @Nullable List<String> onTabComplete(
            @NotNull CommandSender sender,
            @NotNull Command command,
            @NotNull String alias,
            @NotNull String[] args
    ) {
        if (args.length == 1) {
            return List.of("hub", "gens", "wallet", "power", "help").stream()
                    .filter(s -> s.startsWith(args[0].toLowerCase(Locale.ROOT)))
                    .toList();
        }
        return List.of();
    }
}
