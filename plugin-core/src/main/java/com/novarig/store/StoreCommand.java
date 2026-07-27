package com.novarig.store;

import com.novarig.notify.SystemNotify;
import com.novarig.ui.CosmicTheme;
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
            notify.panel(player, "ASTRAL STORE");
            player.sendMessage(CosmicTheme.line("Rule", "convenience & style — never emit %"));
            pass.info(player);
            CosmicTheme.chime(player);
            return true;
        }
        if (args[0].equalsIgnoreCase("buy") || args[0].equalsIgnoreCase("pass")) {
            if (pass.purchase(player)) {
                CosmicTheme.flashTitle(player, "PASS ACTIVE", "QoL unlocked · no emit boost");
            }
            return true;
        }
        player.sendMessage(CosmicTheme.tip("/store info | /store buy"));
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
