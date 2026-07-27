package com.novarig.corp;

import com.novarig.notify.SystemNotify;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;

public final class CorpCommand implements CommandExecutor, TabCompleter {
    private final CorpService corps;
    private final SystemNotify notify;

    public CorpCommand(CorpService corps, SystemNotify notify) {
        this.corps = corps;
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
            corps.info(player);
            return true;
        }
        String sub = args[0].toLowerCase(Locale.ROOT);
        return switch (sub) {
            case "create" -> {
                if (args.length < 3) {
                    notify.info(player, "Usage: /corp create <name> <tag>");
                    yield true;
                }
                corps.create(player, args[1], args[2]);
                yield true;
            }
            case "invite" -> {
                if (args.length < 2) {
                    notify.info(player, "Usage: /corp invite <player>");
                    yield true;
                }
                corps.invite(player, args[1]);
                yield true;
            }
            case "join" -> {
                corps.join(player);
                yield true;
            }
            case "leave" -> {
                corps.leave(player);
                yield true;
            }
            case "deposit" -> {
                if (args.length >= 2) {
                    try {
                        corps.depositBank(player, new BigDecimal(args[1]));
                    } catch (NumberFormatException e) {
                        notify.warn(player, "Invalid amount");
                    }
                } else {
                    corps.depositItem(player);
                }
                yield true;
            }
            case "withdraw" -> {
                if (args.length < 3) {
                    notify.info(player, "Usage: /corp withdraw <item> <amount>");
                    yield true;
                }
                try {
                    corps.withdrawItem(player, args[1], Integer.parseInt(args[2]));
                } catch (NumberFormatException e) {
                    notify.warn(player, "Invalid amount");
                }
                yield true;
            }
            case "hub" -> {
                corps.teleportHub(player);
                yield true;
            }
            case "dyson" -> {
                corps.contributeDyson(player);
                yield true;
            }
            default -> {
                notify.info(player, "Usage: /corp info|create|invite|join|leave|deposit|withdraw|hub|dyson");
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
            return List.of("info", "create", "invite", "join", "leave", "deposit", "withdraw", "hub", "dyson").stream()
                    .filter(s -> s.startsWith(args[0].toLowerCase(Locale.ROOT)))
                    .toList();
        }
        return List.of();
    }
}
