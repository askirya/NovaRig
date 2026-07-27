package com.novarig.island;

import com.novarig.generator.GeneratorService;
import com.novarig.notify.SystemNotify;
import com.novarig.raid.RaidService;
import com.novarig.resource.CustomItems;
import com.novarig.resource.ItemKeys;
import com.novarig.tutorial.TutorialService;
import com.novarig.ui.MachineVisuals;
import com.novarig.world.ChunkLoaderService;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

public final class ProtectionAndMachineListener implements Listener {
    private final IslandService islands;
    private final GeneratorService generators;
    private final ChunkLoaderService chunkLoaders;
    private final AutoDrillService autoDrills;
    private final CustomItems items;
    private final SystemNotify notify;
    private final TutorialService tutorial;
    private final GeneratorGui generatorGui;
    private final RaidService raids;
    private final MachineVisuals visuals;

    public ProtectionAndMachineListener(
            IslandService islands,
            GeneratorService generators,
            ChunkLoaderService chunkLoaders,
            AutoDrillService autoDrills,
            CustomItems items,
            SystemNotify notify,
            TutorialService tutorial,
            GeneratorGui generatorGui,
            RaidService raids,
            MachineVisuals visuals
    ) {
        this.islands = islands;
        this.generators = generators;
        this.chunkLoaders = chunkLoaders;
        this.autoDrills = autoDrills;
        this.items = items;
        this.notify = notify;
        this.tutorial = tutorial;
        this.generatorGui = generatorGui;
        this.raids = raids;
        this.visuals = visuals;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        Player player = event.getPlayer();
        if (!islands.canBuild(player, event.getBlock().getLocation())) {
            event.setCancelled(true);
            notify.warn(player, "Shield active — build denied");
            return;
        }

        ItemStack stack = event.getItemInHand();
        var id = items.idOf(stack);
        if (id.isEmpty()) {
            return;
        }
        event.setCancelled(true);
        Block block = event.getBlockPlaced();
        boolean ok = switch (id.get()) {
            case ItemKeys.SOLAR_MK1 -> generators.placeGenerator(player, block, ItemKeys.SOLAR_MK1);
            case ItemKeys.SOLAR_MK1_PLUS -> generators.placeGenerator(player, block, ItemKeys.SOLAR_MK1_PLUS);
            case ItemKeys.QUANTUM_COLLECTOR -> generators.placeGenerator(player, block, ItemKeys.QUANTUM_COLLECTOR);
            case ItemKeys.FUSION_REACTOR -> generators.placeGenerator(player, block, ItemKeys.FUSION_REACTOR);
            case ItemKeys.GRAVITY_WELL -> generators.placeGenerator(player, block, ItemKeys.GRAVITY_WELL);
            case ItemKeys.ENERGY_CORE -> generators.placeEnergyCore(player, block);
            case ItemKeys.RTG -> generators.placeRtg(player, block);
            case ItemKeys.CHUNK_LOADER -> chunkLoaders.place(player, block);
            case ItemKeys.AUTO_DRILL -> autoDrills.place(player, block);
            default -> false;
        };
        if (ok && player.getGameMode() != GameMode.CREATIVE) {
            stack.setAmount(stack.getAmount() - 1);
        }
        if (ok) {
            generators.at(block).ifPresent(g -> {
                String name = generators.type(g.typeId()).map(t -> t.displayName()).orElse(g.typeId());
                visuals.spawnGenerator(g, name);
            });
            if (ItemKeys.ENERGY_CORE.equals(id.get()) || ItemKeys.RTG.equals(id.get())) {
                generators.energyAt(block).ifPresent(n ->
                        visuals.spawnEnergy(n, ItemKeys.RTG.equals(id.get()) ? "RTG Reactor" : "Energy Core"));
            }
            if (ItemKeys.AUTO_DRILL.equals(id.get())) {
                visuals.spawnGeneric(
                        block.getWorld().getName(), block.getX(), block.getY(), block.getZ(),
                        items.autoDrill(1), "Auto-Drill", "mining when online");
            }
            if (ItemKeys.CHUNK_LOADER.equals(id.get())) {
                visuals.spawnGeneric(
                        block.getWorld().getName(), block.getX(), block.getY(), block.getZ(),
                        items.chunkLoader(1), "Chunk Loader", "offline emit anchor");
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        Player player = event.getPlayer();
        Block block = event.getBlock();
        if (!islands.canBuild(player, block.getLocation())) {
            event.setCancelled(true);
            notify.warn(player, "Shield active — break denied");
            return;
        }

        if (generators.at(block).isPresent()
                || block.getType() == Material.SEA_LANTERN
                || block.getType() == Material.GOLD_BLOCK
                || block.getType() == Material.DIAMOND_BLOCK
                || block.getType() == Material.EMERALD_BLOCK
                || block.getType() == Material.OBSIDIAN
                || block.getType() == Material.REDSTONE_LAMP) {
            visuals.removeAt(block.getWorld().getName(), block.getX(), block.getY(), block.getZ());
            generators.breakMachine(player, block, true);
        }
        if (chunkLoaders.at(block).isPresent() || block.getType() == Material.LODESTONE) {
            boolean wasLoader = chunkLoaders.at(block).isPresent();
            if (wasLoader) {
                visuals.removeAt(block.getWorld().getName(), block.getX(), block.getY(), block.getZ());
            }
            chunkLoaders.breakAt(player, block);
            if (wasLoader && player.getGameMode() != GameMode.CREATIVE) {
                event.setDropItems(false);
                block.getWorld().dropItemNaturally(block.getLocation(), items.chunkLoader(1));
            }
        }
        if (autoDrills.at(block).isPresent() || block.getType() == Material.DISPENSER) {
            if (autoDrills.at(block).isPresent()) {
                event.setDropItems(false);
                visuals.removeAt(block.getWorld().getName(), block.getX(), block.getY(), block.getZ());
                autoDrills.breakAt(player, block);
            }
        }

        if (block.getType() == Material.COARSE_DIRT && islands.findAt(block.getLocation()).isPresent()) {
            event.setDropItems(false);
            int amount = MagmaticYield.roll(islands.oreYieldMultiplier(player.getUniqueId()));
            block.getWorld().dropItemNaturally(block.getLocation(), items.lunarRegolith(amount));
            tutorial.onMineRegolith(player);
        }
        if (block.getType() == Material.NETHER_QUARTZ_ORE && islands.findAt(block.getLocation()).isPresent()) {
            event.setDropItems(false);
            int amount = MagmaticYield.roll(islands.oreYieldMultiplier(player.getUniqueId()));
            block.getWorld().dropItemNaturally(block.getLocation(), items.stellarQuartz(amount));
            if (islands.biomeOf(player.getUniqueId()) == AsteroidBiome.SHADOW
                    && java.util.concurrent.ThreadLocalRandom.current().nextDouble() < 0.04) {
                block.getWorld().dropItemNaturally(block.getLocation(), items.darkMatter(1));
                notify.info(player, "Shadow vein • Dark Matter fragment");
            }
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onInteract(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) {
            return;
        }
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK || event.getClickedBlock() == null) {
            return;
        }
        generators.at(event.getClickedBlock()).ifPresent(g -> {
            event.setCancelled(true);
            Player player = event.getPlayer();
            if (g.ownerId().equals(player.getUniqueId()) || player.hasPermission("novarig.admin")) {
                generatorGui.open(player, g.id());
                return;
            }
            var island = islands.find(g.ownerId());
            if (island.isPresent() && !island.get().shieldOn()) {
                raids.trySteal(player, g.id());
            } else {
                notify.warn(player, "Shield protects this generator — owner must /shield off");
            }
        });
    }
}
