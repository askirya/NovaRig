package com.novarig.player;

import com.novarig.bootstrap.NovaRigConfig;
import com.novarig.bootstrap.ResourcePackServer;
import com.novarig.economy.WalletRepository;
import com.novarig.island.IslandService;
import com.novarig.notify.SystemNotify;
import com.novarig.tutorial.TutorialService;
import com.novarig.ui.CosmicTheme;
import com.novarig.ui.HudService;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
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
    private final NovaRigConfig config;
    private final SystemNotify notify;
    private final ResourcePackServer packServer;

    public PlayerJoinListener(
            WalletRepository walletRepository,
            IslandService islands,
            HudService hud,
            TutorialService tutorial,
            NovaRigConfig config,
            SystemNotify notify,
            ResourcePackServer packServer
    ) {
        this.walletRepository = Objects.requireNonNull(walletRepository);
        this.islands = Objects.requireNonNull(islands);
        this.hud = Objects.requireNonNull(hud);
        this.tutorial = Objects.requireNonNull(tutorial);
        this.config = Objects.requireNonNull(config);
        this.notify = Objects.requireNonNull(notify);
        this.packServer = packServer;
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
        offerResourcePack(player);
        CosmicTheme.flashTitle(
                player,
                first ? "WELCOME ABOARD" : "LINK RESTORED",
                first ? "Your asteroid awaits · /nova" : "Nebula systems online"
        );
        if (first) {
            notify.panel(player, "NOVARIG");
            player.sendMessage(CosmicTheme.tip("Open /nova for the holo hub · place Energy Core + Solar"));
        }
    }

    private void offerResourcePack(org.bukkit.entity.Player player) {
        String url;
        String sha1;
        if (packServer != null && packServer.available()) {
            url = packServer.url();
            sha1 = packServer.sha1();
        } else if (config.hasResourcePack()) {
            url = config.resourcePackUrl();
            sha1 = config.resourcePackSha1() == null ? "" : config.resourcePackSha1().trim();
        } else {
            return;
        }
        byte[] hash = sha1.isEmpty() ? new byte[0] : hexToBytes(sha1);
        try {
            player.setResourcePack(
                    url,
                    hash,
                    Component.text(config.resourcePackPrompt(), NamedTextColor.LIGHT_PURPLE),
                    config.resourcePackRequired()
            );
        } catch (Exception e) {
            notify.warn(player, "Resource pack offer failed — enable pack manually");
        }
    }

    private static byte[] hexToBytes(String hex) {
        String clean = hex.replace(" ", "");
        if (clean.length() % 2 != 0) {
            return new byte[0];
        }
        byte[] out = new byte[clean.length() / 2];
        for (int i = 0; i < out.length; i++) {
            out[i] = (byte) Integer.parseInt(clean.substring(i * 2, i * 2 + 2), 16);
        }
        return out;
    }
}
