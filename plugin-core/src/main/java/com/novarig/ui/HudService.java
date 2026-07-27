package com.novarig.ui;

import com.novarig.economy.LedgerService;
import com.novarig.economy.Wallet;
import com.novarig.generator.GeneratorService;
import com.novarig.store.PassService;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.Criteria;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Scoreboard;

import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class HudService {
    private final LedgerService ledger;
    private final GeneratorService generators;
    private final PassService pass;
    private final Map<UUID, BossBar> bars = new ConcurrentHashMap<>();

    public HudService(LedgerService ledger, GeneratorService generators, PassService pass) {
        this.ledger = ledger;
        this.generators = generators;
        this.pass = pass;
    }

    public void refresh(Player player) {
        Wallet wallet = ledger.getWallet(player.getUniqueId());
        double hashrate = generators.hashratePerMinute(player.getUniqueId());
        boolean activePass = pass.hasPass(player.getUniqueId());
        var snap = generators.powerSnapshot(player.getUniqueId());
        float powerRatio = snap.demand() <= 0 ? 1f : (float) Math.min(1.0, snap.supply() / Math.max(0.01, snap.demand()));

        Scoreboard board = Bukkit.getScoreboardManager().getNewScoreboard();
        Objective objective = board.registerNewObjective(
                "novarig",
                Criteria.DUMMY,
                Component.text("✦ NOVARIG", CosmicTheme.NEBULA)
        );
        objective.setDisplaySlot(DisplaySlot.SIDEBAR);

        // Scoreboard lines: unique strings required
        objective.getScore("§5§l  NEBULA LINK").setScore(8);
        objective.getScore("§8────────────").setScore(7);
        objective.getScore("§d◆ §fNOVA §d" + wallet.nova().setScale(2, java.math.RoundingMode.HALF_UP)).setScore(6);
        objective.getScore("§5◇ §fbound §5" + wallet.bnova().setScale(2, java.math.RoundingMode.HALF_UP)).setScore(5);
        objective.getScore("§7✧ hash §f" + String.format(Locale.US, "%.3f/m", hashrate)).setScore(4);
        objective.getScore("§8· · · · · ·").setScore(3);
        objective.getScore(String.format(Locale.US, "§d⚡ §f%.0f§8/§d%.0f EU", snap.supply(), snap.demand())).setScore(2);
        if (activePass) {
            objective.getScore("§5★ §dASTRAL PASS").setScore(1);
        } else {
            objective.getScore("§8★ pass offline").setScore(1);
        }
        objective.getScore("§5✦ §7/nova hub").setScore(0);
        player.setScoreboard(board);

        BossBar bar = bars.computeIfAbsent(player.getUniqueId(), id -> {
            BossBar created = BossBar.bossBar(
                    Component.text("NOVA FIELD", CosmicTheme.PLASMA),
                    1f,
                    BossBar.Color.PURPLE,
                    BossBar.Overlay.NOTCHED_10
            );
            player.showBossBar(created);
            return created;
        });
        bar.name(Component.text("◈ NOVA FIELD  ·  power " + Math.round(powerRatio * 100) + "%", CosmicTheme.STAR));
        bar.progress(Math.max(0.05f, powerRatio));
        bar.color(powerRatio < 0.35f ? BossBar.Color.RED : BossBar.Color.PURPLE);
    }

    public void clear(Player player) {
        BossBar bar = bars.remove(player.getUniqueId());
        if (bar != null) {
            player.hideBossBar(bar);
        }
    }
}
