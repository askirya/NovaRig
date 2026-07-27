package com.novarig.player;

import com.novarig.economy.WalletRepository;
import com.novarig.island.IslandService;
import com.novarig.tutorial.TutorialService;
import com.novarig.ui.HudService;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

import java.util.Objects;

public final class PlayerJoinListener implements Listener {
    private final WalletRepository walletRepository;
    private final IslandService islands;
    private final HudService hud;
    private final TutorialService tutorial;

    public PlayerJoinListener(
            WalletRepository walletRepository,
            IslandService islands,
            HudService hud,
            TutorialService tutorial
    ) {
        this.walletRepository = Objects.requireNonNull(walletRepository);
        this.islands = Objects.requireNonNull(islands);
        this.hud = Objects.requireNonNull(hud);
        this.tutorial = Objects.requireNonNull(tutorial);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        var player = event.getPlayer();
        walletRepository.ensurePlayer(player.getUniqueId(), player.getName());
        tutorial.load(player.getUniqueId());
        boolean first = islands.find(player.getUniqueId()).isEmpty();
        islands.ensureIsland(player);
        if (first) {
            islands.teleportHome(player);
        }
        hud.refresh(player);
    }
}
