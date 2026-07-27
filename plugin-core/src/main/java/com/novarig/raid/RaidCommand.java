package com.novarig.raid;

import com.novarig.notify.SystemNotify;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Locale;

public final class RaidCommand implements CommandExecutor, TabCompleter {
    private final RaidService raids;
    private final SystemNotify notify;

    public RaidCommand(RaidService raids, SystemNotify notify) {
        this.raids = raids;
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
            var targets = raids.openTargets();
            notify.info(player, "Open shields (opt-in): " + (targets.isEmpty() ? "none" : String.join(", ", targets)));
            return true;
        }
        if (args[0].equalsIgnoreCase("start") && args.length >= 2) {
            raids.raid(player, args[1]);
            return true;
        }
        notify.info(player, "Usage: /raid list | /raid start <player>");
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
            return List.of("list", "start").stream()
                    .filter(s -> s.startsWith(args[0].toLowerCase(Locale.ROOT)))
                    .toList();
        }
        return List.of();
    }
}
