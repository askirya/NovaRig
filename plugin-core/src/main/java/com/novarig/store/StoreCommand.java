package com.novarig.store;

import com.novarig.notify.SystemNotify;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Locale;

public final class StoreCommand implements CommandExecutor, TabCompleter {
    private final PassService pass;
    private final SystemNotify notify;

    public StoreCommand(PassService pass, SystemNotify notify) {
        this.pass = pass;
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
        if (args.length == 0 || args[0].equalsIgnoreCase("info")) {
            notify.info(player, "ASTRAL STORE — pay for convenience & style, never emit power");
            pass.info(player);
            return true;
        }
        if (args[0].equalsIgnoreCase("buy") || args[0].equalsIgnoreCase("pass")) {
            pass.purchase(player);
            return true;
        }
        player.sendMessage(Component.text("  /store info | /store buy", NamedTextColor.GRAY));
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
            return List.of("info", "buy", "pass").stream()
                    .filter(s -> s.startsWith(args[0].toLowerCase(Locale.ROOT)))
                    .toList();
        }
        return List.of();
    }
}
