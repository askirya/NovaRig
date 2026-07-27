package com.novarig.ui;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.title.Title;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

import java.time.Duration;

/**
 * NovaRig Phase 5 visual language — violet / nebula / holo chrome.
 * Explicit product direction: purple-cosmic (not vanilla cyan).
 */
public final class CosmicTheme {
    public static final TextColor VOID = TextColor.color(0x1A1028);
    public static final TextColor NEBULA = TextColor.color(0x7C4DFF);
    public static final TextColor PLASMA = TextColor.color(0xB388FF);
    public static final TextColor STAR = TextColor.color(0xE1BEE7);
    public static final TextColor AURORA = TextColor.color(0xCE93D8);
    public static final TextColor CYBER = TextColor.color(0xEA80FC);
    public static final TextColor GOLD = TextColor.color(0xFFD54F);
    public static final TextColor DANGER = TextColor.color(0xFF5252);
    public static final TextColor OK = TextColor.color(0x69F0AE);
    public static final TextColor MUTED = TextColor.color(0x9E9E9E);
    public static final TextColor PANEL = TextColor.color(0x311B92);

    private CosmicTheme() {
    }

    public static Component brand() {
        return Component.text("✦ NOVA", NEBULA)
                .append(Component.text("RIG", PLASMA))
                .decorate(TextDecoration.BOLD);
    }

    public static Component prefix() {
        return Component.text("「", PANEL)
                .append(Component.text("NOVA", NEBULA).decorate(TextDecoration.BOLD))
                .append(Component.text("」 ", PANEL));
    }

    public static Component header(String title) {
        return Component.text("◈ ", CYBER)
                .append(Component.text(title, STAR).decorate(TextDecoration.BOLD))
                .append(Component.text(" ◈", CYBER));
    }

    public static Component divider() {
        return Component.text("┈┈┈┈┈┈┈┈┈┈┈┈┈┈┈┈┈┈┈┈", PANEL);
    }

    public static Component line(String label, String value) {
        return Component.text("  ◇ ", AURORA)
                .append(Component.text(label + " ", MUTED))
                .append(Component.text(value, STAR));
    }

    public static Component tip(String text) {
        return Component.text("  ↳ ", PANEL).append(Component.text(text, MUTED));
    }

    public static Component ok(String text) {
        return Component.text(text, OK);
    }

    public static Component warn(String text) {
        return Component.text(text, GOLD);
    }

    public static Component err(String text) {
        return Component.text(text, DANGER);
    }

    public static Component accent(String text) {
        return Component.text(text, PLASMA);
    }

    public static Component guiTitle(String title) {
        return Component.text("✧ ", CYBER)
                .append(Component.text(title, NEBULA).decorate(TextDecoration.BOLD))
                .append(Component.text(" ✧", CYBER));
    }

    public static void flashTitle(Player player, String title, String subtitle) {
        player.showTitle(Title.title(
                Component.text(title, NEBULA).decorate(TextDecoration.BOLD),
                Component.text(subtitle, AURORA),
                Title.Times.times(Duration.ofMillis(250), Duration.ofSeconds(2), Duration.ofMillis(500))
        ));
    }

    public static void action(Player player, String text) {
        player.sendActionBar(Component.text("✦ ", CYBER).append(Component.text(text, STAR)));
    }

    public static void chime(Player player) {
        player.playSound(player.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_CHIME, 0.55f, 1.35f);
    }

    public static void pulse(Player player) {
        player.playSound(player.getLocation(), Sound.BLOCK_BEACON_AMBIENT, 0.35f, 1.8f);
    }

    public static void success(Player player) {
        player.playSound(player.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.6f, 1.4f);
    }

    public static NamedTextColor statusColor(String status) {
        return switch (status) {
            case "ACTIVE" -> NamedTextColor.GREEN;
            case "DEGRADED" -> NamedTextColor.GOLD;
            default -> NamedTextColor.RED;
        };
    }
}
