package com.novarig.ui;

import com.novarig.economy.LedgerService;
import com.novarig.economy.Wallet;
import com.novarig.generator.GeneratorService;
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

    private final LedgerService ledger;
    private final GeneratorService generators;

    public HudService(LedgerService ledger, GeneratorService generators) {
        this.ledger = ledger;
        this.generators = generators;
    }

    public void refresh(Player player) {
        Wallet wallet = ledger.getWallet(player.getUniqueId());
        double hashrate = generators.hashratePerMinute(player.getUniqueId());

        Scoreboard board = Bukkit.getScoreboardManager().getNewScoreboard();
        Objective objective = board.registerNewObjective(
                "novarig",
                Criteria.DUMMY,
                Component.text("NovaRig", ACCENT)
        );
        objective.setDisplaySlot(DisplaySlot.SIDEBAR);
        objective.getScore("§bNOVA §f" + wallet.nova().setScale(2, java.math.RoundingMode.HALF_UP)).setScore(3);
        objective.getScore("§3bNOVA §f" + wallet.bnova().setScale(2, java.math.RoundingMode.HALF_UP)).setScore(2);
        objective.getScore("§7Hash §f" + String.format(Locale.US, "%.3f/m", hashrate)).setScore(1);
        player.setScoreboard(board);
    }
}
