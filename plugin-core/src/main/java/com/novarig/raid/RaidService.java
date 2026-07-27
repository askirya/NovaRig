package com.novarig.raid;

import com.novarig.bootstrap.SeasonConfigs;
import com.novarig.economy.Currency;
import com.novarig.economy.InsufficientFundsException;
import com.novarig.economy.LedgerReason;
import com.novarig.economy.LedgerService;
import com.novarig.generator.GeneratorService;
import com.novarig.island.IslandRecord;
import com.novarig.island.IslandService;
import com.novarig.notify.SystemNotify;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Opt-in raids only: defender must /shield off.
 */
public final class RaidService {
    private final JavaPlugin plugin;
    private final IslandService islands;
    private final GeneratorService generators;
    private final LedgerService ledger;
    private final SeasonConfigs.RaidSettings settings;
    private final SystemNotify notify;
    private final Map<String, Instant> cooldowns = new ConcurrentHashMap<>();

    public RaidService(
            JavaPlugin plugin,
            IslandService islands,
            GeneratorService generators,
            LedgerService ledger,
            SeasonConfigs.RaidSettings settings,
            SystemNotify notify
    ) {
        this.plugin = plugin;
        this.islands = islands;
        this.generators = generators;
        this.ledger = ledger;
        this.settings = settings;
        this.notify = notify;
    }

    public boolean raid(Player attacker, String defenderName) {
        if (!settings.enabled()) {
            notify.warn(attacker, "Raids disabled");
            return false;
        }
        Player defender = Bukkit.getPlayerExact(defenderName);
        if (defender == null) {
            notify.warn(attacker, "Defender must be online");
            return false;
        }
        if (defender.getUniqueId().equals(attacker.getUniqueId())) {
            notify.warn(attacker, "Cannot raid yourself");
            return false;
        }
        Optional<IslandRecord> island = islands.find(defender.getUniqueId());
        if (island.isEmpty()) {
            notify.warn(attacker, "No island");
            return false;
        }
        if (island.get().shieldOn()) {
            notify.warn(attacker, "Shield ON — raids are opt-in only (/shield off)");
            return false;
        }
        String key = attacker.getUniqueId() + "|" + defender.getUniqueId();
        Instant last = cooldowns.get(key);
        if (last != null && Instant.now().isBefore(last.plusSeconds(settings.cooldownHours() * 3600L))) {
            notify.warn(attacker, "Raid cooldown active");
            return false;
        }
        try {
            ledger.debit(attacker.getUniqueId(), Currency.NOVA, settings.entryFeeNova(),
                    LedgerReason.OTHER, "raid", "entry");
        } catch (InsufficientFundsException e) {
            notify.warn(attacker, "Need " + settings.entryFeeNova().toPlainString() + " NOVA entry fee");
            return false;
        }

        Location dest = new Location(
                plugin.getServer().getWorld(island.get().world()),
                island.get().centerX() + 0.5,
                island.get().centerY() + 3,
                island.get().centerZ() + 0.5
        );
        attacker.teleport(dest);
        notify.warn(defender, "RAID INCOMING from " + attacker.getName());
        notify.info(attacker, "Raid started — RMB generators to steal buffered tokens");
        cooldowns.put(key, Instant.now());

        UUID defenderId = defender.getUniqueId();
        plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
            Optional<IslandRecord> still = islands.find(defenderId);
            Player def = Bukkit.getPlayer(defenderId);
            if (still.isPresent() && !still.get().shieldOn() && def != null && def.isOnline()) {
                ledger.credit(defenderId, Currency.NOVA, settings.defenderBonusNova(),
                        LedgerReason.OTHER, "raid", "defender-bonus");
                notify.info(def, "Raid window survived • +" + settings.defenderBonusNova().toPlainString()
                        + " NOVA (Invader Debris)");
            }
        }, 20L * 60 * 3);
        return true;
    }

    public boolean trySteal(Player attacker, long generatorId) {
        Optional<IslandRecord> island = generators.find(generatorId)
                .flatMap(g -> islands.find(g.ownerId()));
        if (island.isEmpty() || island.get().shieldOn()) {
            notify.warn(attacker, "Shield protects this generator");
            return false;
        }
        return generators.raidSteal(attacker, generatorId, settings.stealRatio(), notify);
    }

    public List<String> openTargets() {
        return islands.allIslands().stream()
                .filter(i -> !i.shieldOn())
                .filter(i -> Bukkit.getPlayer(i.playerId()) != null)
                .map(i -> {
                    Player p = Bukkit.getPlayer(i.playerId());
                    return p == null ? i.playerId().toString() : p.getName();
                })
                .toList();
    }
}
