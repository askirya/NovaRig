package com.novarig.notify;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.entity.Player;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class SystemNotify {
    private static final TextColor ACCENT = TextColor.color(0x4FC3F7);
    private static final long QUIET_COOLDOWN_MS = 8_000L;

    private final Map<String, Long> lastQuiet = new ConcurrentHashMap<>();

    public void info(Player player, String message) {
        player.sendMessage(prefix().append(Component.text(message, ACCENT)));
    }

    public void warn(Player player, String message) {
        player.sendMessage(prefix().append(Component.text(message, NamedTextColor.GOLD)));
    }

    public void error(Player player, String message) {
        player.sendMessage(prefix().append(Component.text(message, NamedTextColor.RED)));
    }

    public void quiet(Player player, String message) {
        String key = player.getUniqueId() + "|" + message;
        long now = System.currentTimeMillis();
        Long prev = lastQuiet.get(key);
        if (prev != null && now - prev < QUIET_COOLDOWN_MS) {
            return;
        }
        lastQuiet.put(key, now);
        player.sendMessage(prefix().append(Component.text(message, NamedTextColor.DARK_AQUA)));
    }

    public void extracted(Player player, double amount, String source) {
        player.sendMessage(prefix().append(Component.text(
                "NOVA EXTRACTED • +" + String.format(java.util.Locale.US, "%.2f", amount) + " • " + source,
                ACCENT
        )));
    }

    private static Component prefix() {
        return Component.text("NOVA SYS • ", ACCENT);
    }
}
