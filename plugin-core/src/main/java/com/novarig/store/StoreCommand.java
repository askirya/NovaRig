package com.novarig.store;

import com.novarig.notify.SystemNotify;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

public final class StoreCommand implements CommandExecutor {
    private final SystemNotify notify;

    public StoreCommand(SystemNotify notify) {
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
        notify.info(player, "ASTRAL STORE — cosmetics & QoL coming soon");
        player.sendMessage(Component.text("  No emit boosts. Ever.", NamedTextColor.DARK_GRAY));
        player.sendMessage(Component.text("  Planned: skins, autoscollect, auction slots.", NamedTextColor.GRAY));
        return true;
    }
}
