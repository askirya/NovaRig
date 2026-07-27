package com.novarig.ui;

import com.novarig.energy.EnergyNode;
import com.novarig.generator.GeneratorRecord;
import com.novarig.generator.GeneratorService;
import com.novarig.resource.CustomItems;
import com.novarig.resource.ItemKeys;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Display;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.TextDisplay;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.util.Transformation;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Floating ItemDisplay + TextDisplay above placed machines so the world
 * doesn't look like plain gold/diamond blocks.
 */
public final class MachineVisuals {
    private final JavaPlugin plugin;
    private final CustomItems items;
    private final Map<String, UUID> itemDisplays = new ConcurrentHashMap<>();
    private final Map<String, UUID> textDisplays = new ConcurrentHashMap<>();
    private int spinTask = -1;

    public MachineVisuals(JavaPlugin plugin, CustomItems items) {
        this.plugin = plugin;
        this.items = items;
    }

    public void start() {
        spinTask = plugin.getServer().getScheduler().scheduleSyncRepeatingTask(plugin, this::spin, 2L, 2L);
    }

    public void stop() {
        if (spinTask != -1) {
            plugin.getServer().getScheduler().cancelTask(spinTask);
            spinTask = -1;
        }
        clearAll();
    }

    public void spawnGenerator(GeneratorRecord g, String displayName) {
        Location base = loc(g.world(), g.x(), g.y(), g.z());
        if (base.getWorld() == null) {
            return;
        }
        String key = key(g.world(), g.x(), g.y(), g.z());
        remove(key);
        ItemStack icon = iconFor(g.typeId());
        spawnPair(key, base, icon, displayName, statusLine(g));
    }

    public void spawnEnergy(EnergyNode node, String label) {
        Location base = loc(node.world(), node.x(), node.y(), node.z());
        if (base.getWorld() == null) {
            return;
        }
        String key = key(node.world(), node.x(), node.y(), node.z());
        remove(key);
        ItemStack icon = label.toLowerCase().contains("rtg") ? items.rtg(1) : items.energyCore(1);
        spawnPair(key, base, icon, label, String.format("%.0f EU · r=%d", node.outputEu(), (int) node.radius()));
    }

    public void spawnGeneric(String world, int x, int y, int z, ItemStack icon, String title, String subtitle) {
        Location base = loc(world, x, y, z);
        if (base.getWorld() == null) {
            return;
        }
        String key = key(world, x, y, z);
        remove(key);
        spawnPair(key, base, icon, title, subtitle);
    }

    public void removeAt(String world, int x, int y, int z) {
        remove(key(world, x, y, z));
    }

    public void refreshGenerator(GeneratorService generators, GeneratorRecord g) {
        String name = generators.type(g.typeId()).map(t -> t.displayName()).orElse(g.typeId());
        spawnGenerator(g, name);
    }

    public void clearAll() {
        for (String key : Map.copyOf(itemDisplays).keySet()) {
            remove(key);
        }
    }

    private void spawnPair(String key, Location base, ItemStack icon, String title, String subtitle) {
        World world = base.getWorld();
        Location itemLoc = base.clone().add(0.5, 1.35, 0.5);
        Location textLoc = base.clone().add(0.5, 1.85, 0.5);

        ItemDisplay item = world.spawn(itemLoc, ItemDisplay.class, d -> {
            d.setItemStack(icon);
            d.setBillboard(Display.Billboard.CENTER);
            d.setBrightness(new Display.Brightness(15, 15));
            d.setTransformation(new Transformation(
                    new Vector3f(0, 0, 0),
                    new AxisAngle4f(0, 0, 1, 0),
                    new Vector3f(0.55f, 0.55f, 0.55f),
                    new AxisAngle4f(0, 0, 1, 0)
            ));
            d.setPersistent(false);
        });

        TextDisplay text = world.spawn(textLoc, TextDisplay.class, d -> {
            d.text(Component.text("✦ " + title, CosmicTheme.NEBULA).decorate(TextDecoration.BOLD)
                    .append(Component.newline())
                    .append(Component.text(subtitle, CosmicTheme.AURORA)));
            d.setBillboard(Display.Billboard.CENTER);
            d.setBackgroundColor(Color.fromARGB(140, 26, 16, 40));
            d.setSeeThrough(true);
            d.setShadowed(true);
            d.setPersistent(false);
            d.setAlignment(TextDisplay.TextAlignment.CENTER);
        });

        itemDisplays.put(key, item.getUniqueId());
        textDisplays.put(key, text.getUniqueId());
    }

    private void spin() {
        float angle = (System.currentTimeMillis() % 6000L) / 6000f * ((float) Math.PI * 2f);
        for (UUID id : itemDisplays.values()) {
            var ent = Bukkit.getEntity(id);
            if (ent instanceof ItemDisplay display) {
                display.setTransformation(new Transformation(
                        new Vector3f(0, 0, 0),
                        new AxisAngle4f(angle, 0, 1, 0),
                        new Vector3f(0.55f, 0.55f, 0.55f),
                        new AxisAngle4f(0, 0, 1, 0)
                ));
            }
        }
    }

    private void remove(String key) {
        UUID itemId = itemDisplays.remove(key);
        UUID textId = textDisplays.remove(key);
        if (itemId != null) {
            var e = Bukkit.getEntity(itemId);
            if (e != null) {
                e.remove();
            }
        }
        if (textId != null) {
            var e = Bukkit.getEntity(textId);
            if (e != null) {
                e.remove();
            }
        }
    }

    private ItemStack iconFor(String typeId) {
        return switch (typeId) {
            case ItemKeys.SOLAR_MK1 -> items.solarMk1(1);
            case ItemKeys.SOLAR_MK1_PLUS -> items.solarMk1Plus(1);
            case ItemKeys.QUANTUM_COLLECTOR -> items.quantumCollector(1);
            case ItemKeys.FUSION_REACTOR -> items.fusionReactor(1);
            case ItemKeys.GRAVITY_WELL -> items.gravityWell(1);
            default -> items.energyCore(1);
        };
    }

    private static String statusLine(GeneratorRecord g) {
        return g.status().name() + " · prio " + g.energyPriority()
                + " · buf " + g.accumulatedNova().setScale(2, java.math.RoundingMode.HALF_UP);
    }

    private static Location loc(String world, int x, int y, int z) {
        World w = Bukkit.getWorld(world);
        return new Location(w, x, y, z);
    }

    private static String key(String world, int x, int y, int z) {
        return world + ":" + x + ":" + y + ":" + z;
    }
}
