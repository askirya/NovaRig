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

public final class IslandCommand implements CommandExecutor, TabCompleter {
    private final IslandService islands;
    private final SystemNotify notify;

    public IslandCommand(IslandService islands, SystemNotify notify) {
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
        if (args.length == 0 || args[0].equalsIgnoreCase("home")) {
            islands.teleportHome(player);
            return true;
        }
        String sub = args[0].toLowerCase(Locale.ROOT);
        return switch (sub) {
            case "expand" -> {
                islands.expand(player);
                yield true;
            }
            case "rename" -> {
                if (args.length < 2) {
                    notify.info(player, "Usage: /is rename <name>");
                    yield true;
                }
                String name = String.join(" ", java.util.Arrays.copyOfRange(args, 1, args.length));
                islands.rename(player, name);
                yield true;
            }
            case "biome" -> {
                if (args.length < 2) {
                    notify.info(player, "Usage: /is biome <ICE|VOLCANIC|MAGMATIC|SHADOW>");
                    yield true;
                }
                islands.changeBiome(player, args[1]);
                yield true;
            }
            case "info" -> {
                islands.find(player.getUniqueId()).ifPresentOrElse(
                        i -> {
                            AsteroidBiome b = AsteroidBiome.parse(i.biome());
                            notify.info(player, (i.displayName() == null ? "Unnamed" : i.displayName())
                                    + " • Plot #" + i.plotIndex()
                                    + " • " + i.sizeChunks() + "×" + i.sizeChunks()
                                    + " • " + b.displayRu()
                                    + " • shield " + (i.shieldOn() ? "ON" : "OFF"));
                            player.sendMessage("  Bonus: " + b.bonus());
                        },
                        () -> notify.warn(player, "No asteroid yet — /is home")
                );
                yield true;
            }
            default -> {
                notify.info(player, "Usage: /is home|info|expand|rename|biome");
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
            return List.of("home", "info", "expand", "rename", "biome").stream()
                    .filter(s -> s.startsWith(args[0].toLowerCase(Locale.ROOT)))
                    .toList();
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("biome")) {
            return List.of("ICE", "VOLCANIC", "MAGMATIC", "SHADOW").stream()
                    .filter(s -> s.toLowerCase(Locale.ROOT).startsWith(args[1].toLowerCase(Locale.ROOT)))
                    .toList();
        }
        return List.of();
    }
}
