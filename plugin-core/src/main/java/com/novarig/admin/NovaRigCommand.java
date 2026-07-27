package com.novarig.admin;

import com.novarig.economy.Currency;
import com.novarig.economy.LedgerReason;
import com.novarig.economy.LedgerService;
import com.novarig.economy.Wallet;
import com.novarig.generator.GeneratorRecord;
import com.novarig.generator.GeneratorService;
import com.novarig.island.IslandService;
import com.novarig.notify.SystemNotify;
import com.novarig.resource.CustomItems;
import com.novarig.resource.ItemKeys;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

public final class NovaRigCommand implements CommandExecutor, TabCompleter {
    private static final TextColor ACCENT = TextColor.color(0x4FC3F7);
    private static final TextColor MUTED = TextColor.color(0x90A4AE);

    private final LedgerService ledgerService;
    private final GeneratorService generators;
    private final IslandService islands;
    private final CustomItems items;
    private final SystemNotify notify;

    public NovaRigCommand(
            LedgerService ledgerService,
            GeneratorService generators,
            IslandService islands,
            CustomItems items,
            SystemNotify notify
    ) {
        this.ledgerService = Objects.requireNonNull(ledgerService);
        this.generators = Objects.requireNonNull(generators);
        this.islands = Objects.requireNonNull(islands);
        this.items = Objects.requireNonNull(items);
        this.notify = Objects.requireNonNull(notify);
    }

    @Override
    public boolean onCommand(
            @NotNull CommandSender sender,
            @NotNull Command command,
            @NotNull String label,
            @NotNull String[] args
    ) {
        if (args.length == 0) {
            sendUsage(sender);
            return true;
        }
        String sub = args[0].toLowerCase(Locale.ROOT);
        return switch (sub) {
            case "ping" -> {
                sender.sendMessage(prefix().append(Component.text("PONG • systems online", ACCENT)));
                yield true;
            }
            case "bal", "balance", "wallet" -> handleBalance(sender);
            case "give" -> handleGive(sender, args);
            case "addbal" -> handleAddBal(sender, args);
            case "inspect" -> handleInspect(sender, args);
            case "help" -> {
                sendUsage(sender);
                yield true;
            }
            default -> {
                sender.sendMessage(prefix().append(Component.text("Unknown subcommand. Try /novarig help", NamedTextColor.RED)));
                yield true;
            }
        };
    }

    private boolean handleBalance(CommandSender sender) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(prefix().append(Component.text("Players only.", NamedTextColor.RED)));
            return true;
        }
        Wallet wallet = ledgerService.getWallet(player.getUniqueId());
        sender.sendMessage(prefix().append(Component.text("WALLET STATUS", ACCENT)));
        sender.sendMessage(balanceLine(Currency.NOVA, wallet.nova()));
        sender.sendMessage(balanceLine(Currency.BNOVA, wallet.bnova()));
        sender.sendMessage(balanceLine(Currency.AC, wallet.ac()));
        return true;
    }

    private boolean handleInspect(CommandSender sender, String[] args) {
        if (!sender.hasPermission("novarig.admin")) {
            sender.sendMessage(prefix().append(Component.text("No permission", NamedTextColor.RED)));
            return true;
        }
        if (args.length < 2) {
            sender.sendMessage(prefix().append(Component.text("Usage: /novarig inspect <player>", NamedTextColor.RED)));
            return true;
        }
        Player target = Bukkit.getPlayerExact(args[1]);
        UUID id;
        String name;
        if (target != null) {
            id = target.getUniqueId();
            name = target.getName();
        } else {
            sender.sendMessage(prefix().append(Component.text("Player must be online for inspect v1", NamedTextColor.RED)));
            return true;
        }
        Wallet wallet = ledgerService.getWallet(id);
        sender.sendMessage(prefix().append(Component.text("INSPECT " + name, ACCENT)));
        sender.sendMessage(Component.text("  NOVA=" + wallet.nova().toPlainString()
                + " bNOVA=" + wallet.bnova().toPlainString()
                + " AC=" + wallet.ac().toPlainString(), NamedTextColor.GRAY));
        islands.find(id).ifPresentOrElse(
                i -> sender.sendMessage(Component.text("  Island " + i.displayName()
                        + " plot#" + i.plotIndex()
                        + " size=" + i.sizeChunks()
                        + " shield=" + i.shieldOn(), NamedTextColor.GRAY)),
                () -> sender.sendMessage(Component.text("  No island", NamedTextColor.DARK_GRAY))
        );
        List<GeneratorRecord> gens = generators.ownedBy(id);
        sender.sendMessage(Component.text("  Generators: " + gens.size()
                + " hashrate=" + String.format(Locale.US, "%.4f/m", generators.hashratePerMinute(id)), NamedTextColor.AQUA));
        for (GeneratorRecord g : gens) {
            sender.sendMessage(Component.text(String.format(
                    "    #%d %s [%s] fuel=%d wear=%.2f buf=%s/%s",
                    g.id(), g.typeId(), g.status(), g.fuelAmount(), g.wear(),
                    g.accumulatedNova().toPlainString(), g.accumulatedBnova().toPlainString()
            ), NamedTextColor.DARK_GRAY));
        }
        return true;
    }

    private boolean handleGive(CommandSender sender, String[] args) {
        if (!sender.hasPermission("novarig.admin")) {
            sender.sendMessage(prefix().append(Component.text("No permission", NamedTextColor.RED)));
            return true;
        }
        if (!(sender instanceof Player player) || args.length < 2) {
            sender.sendMessage(prefix().append(Component.text("Usage: /novarig give <item> [amount]", NamedTextColor.RED)));
            return true;
        }
        int amount = args.length >= 3 ? parseInt(args[2], 1) : 1;
        ItemStack stack = switch (args[1].toLowerCase(Locale.ROOT)) {
            case "regolith", ItemKeys.LUNAR_REGOLITH -> items.lunarRegolith(amount);
            case "quartz", ItemKeys.STELLAR_QUARTZ -> items.stellarQuartz(amount);
            case "isotope", ItemKeys.ISOTOPE_DUST -> items.isotopeDust(amount);
            case "parts", ItemKeys.PARTS_BASIC -> items.partsBasic(amount);
            case "energy", ItemKeys.ENERGY_CORE -> items.energyCore(amount);
            case "solar", ItemKeys.SOLAR_MK1 -> items.solarMk1(amount);
            case "solarplus", ItemKeys.SOLAR_MK1_PLUS -> items.solarMk1Plus(amount);
            case "quantum", ItemKeys.QUANTUM_COLLECTOR -> items.quantumCollector(amount);
            case "fusion", ItemKeys.FUSION_REACTOR -> items.fusionReactor(amount);
            case "deut", "deuterium", ItemKeys.DEUTERIUM_CELL -> items.deuteriumCell(amount);
            case "dark", ItemKeys.DARK_MATTER -> items.darkMatter(amount);
            case "rtg" -> items.rtg(amount);
            case "loader", ItemKeys.CHUNK_LOADER -> items.chunkLoader(amount);
            default -> null;
        };
        if (stack == null) {
            notify.warn(player, "Unknown item");
            return true;
        }
        player.getInventory().addItem(stack);
        notify.info(player, "Granted " + amount + "× " + args[1]);
        return true;
    }

    private boolean handleAddBal(CommandSender sender, String[] args) {
        if (!sender.hasPermission("novarig.admin")) {
            sender.sendMessage(prefix().append(Component.text("No permission", NamedTextColor.RED)));
            return true;
        }
        if (!(sender instanceof Player player) || args.length < 3) {
            sender.sendMessage(prefix().append(Component.text("Usage: /novarig addbal <NOVA|bNOVA|AC> <amount>", NamedTextColor.RED)));
            return true;
        }
        Currency currency = switch (args[1].toUpperCase(Locale.ROOT)) {
            case "NOVA" -> Currency.NOVA;
            case "BNOVA" -> Currency.BNOVA;
            case "AC" -> Currency.AC;
            default -> null;
        };
        if (currency == null) {
            notify.warn(player, "Currency must be NOVA|bNOVA|AC");
            return true;
        }
        try {
            BigDecimal amount = new BigDecimal(args[2]);
            ledgerService.credit(player.getUniqueId(), currency, amount, LedgerReason.ADMIN_ADJUST, "admin", "addbal");
            notify.info(player, "Credited " + amount.toPlainString() + " " + currency.displayName());
        } catch (Exception e) {
            notify.warn(player, "Invalid amount");
        }
        return true;
    }

    private static int parseInt(String raw, int def) {
        try {
            return Integer.parseInt(raw);
        } catch (NumberFormatException e) {
            return def;
        }
    }

    private static Component balanceLine(Currency currency, BigDecimal amount) {
        return Component.text("  ⛁ ", MUTED)
                .append(Component.text(format(amount), NamedTextColor.WHITE))
                .append(Component.text(" " + currency.displayName(), ACCENT));
    }

    private static String format(BigDecimal amount) {
        return amount.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }

    private static Component prefix() {
        return Component.text("[NovaRig] ", ACCENT);
    }

    private static void sendUsage(CommandSender sender) {
        sender.sendMessage(prefix().append(Component.text("Usage:", MUTED)));
        sender.sendMessage(Component.text("  /novarig ping|bal|give|addbal|inspect|help", NamedTextColor.GRAY));
    }

    @Override
    public @Nullable List<String> onTabComplete(
            @NotNull CommandSender sender,
            @NotNull Command command,
            @NotNull String alias,
            @NotNull String[] args
    ) {
        if (args.length == 1) {
            String prefix = args[0].toLowerCase(Locale.ROOT);
            return List.of("ping", "bal", "give", "addbal", "inspect", "help").stream()
                    .filter(s -> s.startsWith(prefix))
                    .toList();
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("give")) {
            return List.of("regolith", "quartz", "isotope", "parts", "energy", "solar", "solarplus", "quantum", "fusion", "deut", "dark", "rtg", "loader").stream()
                    .filter(s -> s.startsWith(args[1].toLowerCase(Locale.ROOT)))
                    .toList();
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("addbal")) {
            return List.of("NOVA", "bNOVA", "AC").stream()
                    .filter(s -> s.toLowerCase(Locale.ROOT).startsWith(args[1].toLowerCase(Locale.ROOT)))
                    .toList();
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("inspect")) {
            return null;
        }
        return List.of();
    }
}
