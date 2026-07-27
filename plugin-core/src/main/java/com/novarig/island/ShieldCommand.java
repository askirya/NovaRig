package com.novarig.island;

import com.novarig.notify.SystemNotify;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

public final class ShieldCommand implements CommandExecutor {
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
        notify.info(player, "Shield status: " + islands.shieldStatus(player)
                + " • opt-in /shield off arrives with raid contracts (Phase 3)");
        return true;
    }
}
