package com.novarig.island;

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

public final class ShieldCommand implements CommandExecutor, TabCompleter {
    private final IslandService islands;
    private final SystemNotify notify;

    public ShieldCommand(IslandService islands, SystemNotify notify) {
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
        if (args.length == 0 || args[0].equalsIgnoreCase("status")) {
            notify.info(player, "Shield status: " + islands.shieldStatus(player));
            return true;
        }
        String sub = args[0].toLowerCase(Locale.ROOT);
        if (sub.equals("off") || sub.equals("on")) {
            islands.setShield(player, sub.equals("on"));
            return true;
        }
        notify.info(player, "Usage: /shield [status|on|off]");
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
            return List.of("status", "on", "off").stream()
                    .filter(s -> s.startsWith(args[0].toLowerCase(Locale.ROOT)))
                    .toList();
        }
        return List.of();
    }
}
