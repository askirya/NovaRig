package com.novarig.ui;

import com.novarig.economy.LedgerService;
import com.novarig.economy.Wallet;
import com.novarig.generator.GeneratorService;
import com.novarig.store.PassService;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.Criteria;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Scoreboard;

import java.util.Locale;

public final class HudService {
    private static final TextColor ACCENT = TextColor.color(0x4FC3F7);
    private static final TextColor PASS = TextColor.color(0xB388FF);

    private final LedgerService ledger;
    private final GeneratorService generators;
    private final PassService pass;

    public HudService(LedgerService ledger, GeneratorService generators, PassService pass) {
        this.ledger = ledger;
        this.generators = generators;
        this.pass = pass;
    }

    public void refresh(Player player) {
        Wallet wallet = ledger.getWallet(player.getUniqueId());
        double hashrate = generators.hashratePerMinute(player.getUniqueId());
        boolean activePass = pass.hasPass(player.getUniqueId());

        Scoreboard board = Bukkit.getScoreboardManager().getNewScoreboard();
        Objective objective = board.registerNewObjective(
                "novarig",
                Criteria.DUMMY,
                Component.text(activePass ? "NovaRig ★" : "NovaRig", activePass ? PASS : ACCENT)
        );
        objective.setDisplaySlot(DisplaySlot.SIDEBAR);
        objective.getScore("§bNOVA §f" + wallet.nova().setScale(2, java.math.RoundingMode.HALF_UP)).setScore(3);
        objective.getScore("§3bNOVA §f" + wallet.bnova().setScale(2, java.math.RoundingMode.HALF_UP)).setScore(2);
        objective.getScore("§7Hash §f" + String.format(Locale.US, "%.3f/m", hashrate)).setScore(1);
        if (activePass) {
            objective.getScore("§dPass §fON").setScore(0);
        }
        player.setScoreboard(board);
    }
}
