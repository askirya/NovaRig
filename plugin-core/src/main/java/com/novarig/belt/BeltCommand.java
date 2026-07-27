package com.novarig.belt;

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

public final class BeltCommand implements CommandExecutor, TabCompleter {
    private final BeltService belt;
    private final SystemNotify notify;

    public BeltCommand(BeltService belt, SystemNotify notify) {
        this.belt = belt;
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
        if (args.length == 0 || args[0].equalsIgnoreCase("enter") || args[0].equalsIgnoreCase("join")) {
            belt.enter(player);
            return true;
        }
        if (args[0].equalsIgnoreCase("storm") || args[0].equalsIgnoreCase("risk") || args[0].equalsIgnoreCase("veil")) {
            belt.enterStorm(player);
            return true;
        }
        if (args[0].equalsIgnoreCase("leave") || args[0].equalsIgnoreCase("exit")) {
            belt.leave(player);
            return true;
        }
        notify.info(player, "Usage: /belt enter | storm | leave");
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
            return List.of("enter", "storm", "leave").stream()
                    .filter(s -> s.startsWith(args[0].toLowerCase(Locale.ROOT)))
                    .toList();
        }
        return List.of();
    }
}
