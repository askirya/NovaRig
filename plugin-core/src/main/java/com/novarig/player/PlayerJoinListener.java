package com.novarig.player;

import com.novarig.economy.WalletRepository;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

import java.util.Objects;

public final class PlayerJoinListener implements Listener {
    private final WalletRepository walletRepository;

    public PlayerJoinListener(WalletRepository walletRepository) {
        this.walletRepository = Objects.requireNonNull(walletRepository, "walletRepository");
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        walletRepository.ensurePlayer(event.getPlayer().getUniqueId(), event.getPlayer().getName());
    }
}
