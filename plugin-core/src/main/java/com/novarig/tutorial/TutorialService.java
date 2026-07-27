package com.novarig.tutorial;

import com.novarig.notify.SystemNotify;
import org.bukkit.entity.Player;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Lightweight tutorial steps 0..6 (in-memory; DB table reserved for later sync).
 */
public final class TutorialService {
    public static final int STEP_MINE = 1;
    public static final int STEP_ENERGY = 2;
    public static final int STEP_SOLAR = 3;
    public static final int STEP_PLACE = 4;
    public static final int STEP_COLLECT = 5;
    public static final int STEP_MARKET = 6;

    private final Map<UUID, Integer> progress = new ConcurrentHashMap<>();
    private final SystemNotify notify;

    public TutorialService(SystemNotify notify) {
        this.notify = notify;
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
        advance(player, STEP_MARKET, "Tutorial complete. Expand asteroid with /is expand.");
    }

    private void advance(Player player, int target, String message) {
        int current = step(player.getUniqueId());
        if (current >= target) {
            return;
        }
        // allow sequential-ish progress: only bump if within +1 or completing place after energy
        if (target > current + 2 && current < STEP_PLACE) {
            return;
        }
        progress.put(player.getUniqueId(), target);
        notify.info(player, "TUTORIAL [" + target + "/6] " + message);
    }
}
