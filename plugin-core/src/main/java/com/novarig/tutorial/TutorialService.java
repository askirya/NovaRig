package com.novarig.tutorial;

import com.novarig.notify.SystemNotify;
import com.novarig.persistence.PersistenceException;
import org.bukkit.entity.Player;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class TutorialService {
    public static final int STEP_MINE = 1;
    public static final int STEP_ENERGY = 2;
    public static final int STEP_SOLAR = 3;
    public static final int STEP_PLACE = 4;
    public static final int STEP_COLLECT = 5;
    public static final int STEP_MARKET = 6;

    private final Map<UUID, Integer> progress = new ConcurrentHashMap<>();
    private final SystemNotify notify;
    private final DataSource dataSource;

    public TutorialService(SystemNotify notify, DataSource dataSourceOrNull) {
        this.notify = notify;
        this.dataSource = dataSourceOrNull;
    }

    public void load(UUID playerId) {
        if (dataSource == null) {
            return;
        }
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT step FROM tutorial_progress WHERE player_id = ?")) {
            ps.setObject(1, playerId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    progress.put(playerId, rs.getInt("step"));
                }
            }
        } catch (SQLException e) {
            throw new PersistenceException("tutorial load", e);
        }
    }

    public int step(UUID playerId) {
        return progress.getOrDefault(playerId, 0);
    }

    public void onMineRegolith(Player player) {
        advance(player, STEP_MINE, "Regolith secured. Craft an Energy Core (R around Q).");
    }

    public void onEnergyPlaced(Player player) {
        advance(player, STEP_ENERGY, "Energy Core live. Craft Solar Mk.I next.");
    }

    public void onGeneratorPlaced(Player player) {
        advance(player, Math.max(STEP_SOLAR, STEP_PLACE), "Generator placed. Wait for a tick, then Collect.");
    }

    public void onCollect(Player player) {
        advance(player, STEP_COLLECT, "Tokens collected. Visit /auction or /npc in hub.");
    }

    public void onAuctionUse(Player player) {
        advance(player, STEP_MARKET, "Tutorial complete. Expand with /is expand or rename.");
    }

    private void advance(Player player, int target, String message) {
        int current = step(player.getUniqueId());
        if (current >= target) {
            return;
        }
        if (target > current + 2 && current < STEP_PLACE) {
            return;
        }
        progress.put(player.getUniqueId(), target);
        persist(player.getUniqueId(), target);
        notify.info(player, "TUTORIAL [" + target + "/6] " + message);
    }

    private void persist(UUID playerId, int step) {
        if (dataSource == null) {
            return;
        }
        String sql = """
                INSERT INTO tutorial_progress (player_id, step, updated_at)
                VALUES (?, ?, NOW())
                ON CONFLICT (player_id) DO UPDATE SET step = EXCLUDED.step, updated_at = NOW()
                """;
        try (Connection c = dataSource.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setObject(1, playerId);
            ps.setInt(2, step);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new PersistenceException("tutorial persist", e);
        }
    }
}
