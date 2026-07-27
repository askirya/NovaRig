package com.novarig.notify;

import com.novarig.ui.CosmicTheme;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class SystemNotify {
    private static final long QUIET_COOLDOWN_MS = 8_000L;

    private final Map<String, Long> lastQuiet = new ConcurrentHashMap<>();

    public void info(Player player, String message) {
        player.sendMessage(CosmicTheme.prefix().append(CosmicTheme.accent(message)));
        CosmicTheme.chime(player);
    }

    public void warn(Player player, String message) {
        player.sendMessage(CosmicTheme.prefix().append(CosmicTheme.warn(message)));
    }

    public void error(Player player, String message) {
        player.sendMessage(CosmicTheme.prefix().append(CosmicTheme.err(message)));
    }

    public void quiet(Player player, String message) {
        String key = player.getUniqueId() + "|" + message;
        long now = System.currentTimeMillis();
        Long prev = lastQuiet.get(key);
        if (prev != null && now - prev < QUIET_COOLDOWN_MS) {
            return;
        }
        lastQuiet.put(key, now);
        player.sendMessage(CosmicTheme.prefix().append(Component.text(message, CosmicTheme.AURORA)));
    }

    public void extracted(Player player, double amount, String source) {
        String text = String.format(java.util.Locale.US, "EXTRACT +%.2f  ·  %s", amount, source);
        player.sendMessage(CosmicTheme.prefix().append(Component.text(text, CosmicTheme.OK)));
        CosmicTheme.action(player, text);
        CosmicTheme.success(player);
    }

    public void panel(Player player, String title) {
        player.sendMessage(Component.empty());
        player.sendMessage(CosmicTheme.header(title));
        player.sendMessage(CosmicTheme.divider());
    }
}
