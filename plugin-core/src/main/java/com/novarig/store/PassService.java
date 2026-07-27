package com.novarig.store;

import com.novarig.bootstrap.SeasonConfigs;
import com.novarig.economy.Currency;
import com.novarig.economy.InsufficientFundsException;
import com.novarig.economy.LedgerReason;
import com.novarig.economy.LedgerService;
import com.novarig.notify.SystemNotify;
import org.bukkit.entity.Player;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Astral Pass — QoL only. Never modifies generator emit.
 */
public final class PassService {
    public record PassState(Instant activeUntil, boolean autoscollect, int extraAhSlots, String hudFrame, boolean freeRepairDaily) {
        public boolean active() {
            return activeUntil != null && activeUntil.isAfter(Instant.now());
        }
    }

    private final LedgerService ledger;
    private final SeasonConfigs.PassSettings settings;
    private final SystemNotify notify;
    private final DataSource dataSource;
    private final Map<UUID, PassState> cache = new ConcurrentHashMap<>();
    private final Map<UUID, Long> lastFreeRepairDay = new ConcurrentHashMap<>();

    public PassService(
            LedgerService ledger,
            SeasonConfigs.PassSettings settings,
            SystemNotify notify,
            DataSource dataSourceOrNull
    ) {
        this.ledger = ledger;
        this.settings = settings;
        this.notify = notify;
        this.dataSource = dataSourceOrNull;
    }

    public PassState state(UUID playerId) {
        return cache.computeIfAbsent(playerId, this::load);
    }

    public boolean hasPass(UUID playerId) {
        return state(playerId).active();
    }

    public int auctionSlotBonus(UUID playerId) {
        PassState s = state(playerId);
        return s.active() ? s.extraAhSlots() : 0;
    }

    public boolean autoscollect(UUID playerId) {
        PassState s = state(playerId);
        return s.active() && s.autoscollect();
    }

    public boolean tryFreeRepair(Player player) {
        if (!hasPass(player.getUniqueId()) || !settings.freeRepairDaily()) {
            return false;
        }
        long day = Instant.now().getEpochSecond() / 86400;
        Long prev = lastFreeRepairDay.get(player.getUniqueId());
        if (prev != null && prev == day) {
            return false;
        }
        lastFreeRepairDay.put(player.getUniqueId(), day);
        notify.info(player, "Pass free repair used for today");
        return true;
    }

    public boolean purchase(Player player) {
        try {
            ledger.debit(
                    player.getUniqueId(),
                    Currency.AC,
                    java.math.BigDecimal.valueOf(settings.priceAc()),
                    LedgerReason.OTHER,
                    "pass",
                    "purchase"
            );
        } catch (InsufficientFundsException e) {
            notify.warn(player, "Need " + settings.priceAc() + " AC (buy on site / admin grant)");
            return false;
        }
        Instant until = Instant.now().plus(settings.durationDays(), ChronoUnit.DAYS);
        PassState state = new PassState(
                until, settings.autoscollect(), settings.extraAuctionSlots(),
                settings.hudFrame(), settings.freeRepairDaily()
        );
        cache.put(player.getUniqueId(), state);
        persist(player.getUniqueId(), state);
        notify.info(player, "NovaRig Pass active until " + until
                + " • QoL only (autoscollect, AH slots, HUD) — no emit boost");
        return true;
    }

    public void info(Player player) {
        PassState s = state(player.getUniqueId());
        if (!s.active()) {
            notify.info(player, "Pass inactive — /store buy for " + settings.priceAc() + " AC");
            player.sendMessage("  Perks: autoscollect, +" + settings.extraAuctionSlots()
                    + " AH slots, HUD frame, 1 free repair/day");
            player.sendMessage("  Never: +% $NOVA emit");
            return;
        }
        notify.info(player, "Pass ACTIVE until " + s.activeUntil());
        player.sendMessage("  autoscollect=" + s.autoscollect()
                + " ahSlots=+" + s.extraAhSlots()
                + " hud=" + s.hudFrame());
    }

    private PassState load(UUID playerId) {
        if (dataSource == null) {
            return new PassState(Instant.EPOCH, false, 0, "none", false);
        }
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT * FROM player_pass WHERE player_id = ?")) {
            ps.setObject(1, playerId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return new PassState(Instant.EPOCH, false, 0, "none", false);
                }
                return new PassState(
                        rs.getTimestamp("active_until").toInstant(),
                        rs.getBoolean("autoscollect"),
                        rs.getInt("extra_ah_slots"),
                        rs.getString("hud_frame"),
                        true
                );
            }
        } catch (SQLException e) {
            return new PassState(Instant.EPOCH, false, 0, "none", false);
        }
    }

    private void persist(UUID playerId, PassState state) {
        if (dataSource == null) {
            return;
        }
        String sql = """
                INSERT INTO player_pass (player_id, active_until, autoscollect, extra_ah_slots, hud_frame)
                VALUES (?, ?, ?, ?, ?)
                ON CONFLICT (player_id) DO UPDATE SET
                  active_until = EXCLUDED.active_until,
                  autoscollect = EXCLUDED.autoscollect,
                  extra_ah_slots = EXCLUDED.extra_ah_slots,
                  hud_frame = EXCLUDED.hud_frame
                """;
        try (Connection c = dataSource.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setObject(1, playerId);
            ps.setTimestamp(2, Timestamp.from(state.activeUntil()));
            ps.setBoolean(3, state.autoscollect());
            ps.setInt(4, state.extraAhSlots());
            ps.setString(5, state.hudFrame());
            ps.executeUpdate();
        } catch (SQLException ignored) {
        }
    }
}
