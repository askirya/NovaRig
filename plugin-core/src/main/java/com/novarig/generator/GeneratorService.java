package com.novarig.generator;

import com.novarig.bootstrap.PluginConfigs;
import com.novarig.economy.Currency;
import com.novarig.economy.EmitCapTracker;
import com.novarig.economy.InsufficientFundsException;
import com.novarig.economy.LedgerReason;
import com.novarig.economy.LedgerService;
import com.novarig.energy.EnergyNode;
import com.novarig.energy.EnergyPriorityAllocator;
import com.novarig.energy.EnergyRepository;
import com.novarig.island.AsteroidBiome;
import com.novarig.island.IslandRecord;
import com.novarig.island.IslandRepository;
import com.novarig.notify.SystemNotify;
import com.novarig.resource.CustomItems;
import com.novarig.resource.ItemKeys;
import com.novarig.tutorial.TutorialService;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public final class GeneratorService {
    private final GeneratorRepository generators;
    private final EnergyRepository energy;
    private final IslandRepository islands;
    private final Map<String, GeneratorTypeConfig> types;
    private final PluginConfigs.IslandSettings islandSettings;
    private final PluginConfigs.EconomySettings economy;
    private final PluginConfigs.EnergySettings energySettings;
    private final EmitCapTracker caps;
    private final LedgerService ledger;
    private final CustomItems items;
    private final SystemNotify notify;
    private final TutorialService tutorial;
    private final double seasonEmitMultiplier;

    public GeneratorService(
            GeneratorRepository generators,
            EnergyRepository energy,
            IslandRepository islands,
            PluginConfigs configs,
            EmitCapTracker caps,
            LedgerService ledger,
            CustomItems items,
            SystemNotify notify,
            TutorialService tutorial,
            double seasonEmitMultiplier
    ) {
        this.generators = generators;
        this.energy = energy;
        this.islands = islands;
        this.types = configs.generators();
        this.islandSettings = configs.islands();
        this.economy = configs.economy();
        this.energySettings = configs.energy();
        this.caps = caps;
        this.ledger = ledger;
        this.items = items;
        this.notify = notify;
        this.tutorial = tutorial;
        this.seasonEmitMultiplier = seasonEmitMultiplier;
    }

    public Optional<GeneratorTypeConfig> type(String id) {
        return Optional.ofNullable(types.get(id));
    }

    public Optional<GeneratorRecord> find(long id) {
        return generators.findById(id);
    }

    public List<GeneratorRecord> ownedBy(UUID playerId) {
        return generators.findByOwner(playerId);
    }

    public Optional<GeneratorRecord> at(Block block) {
        return generators.findByLocation(block.getWorld().getName(), block.getX(), block.getY(), block.getZ());
    }

    public Optional<EnergyNode> energyAt(Block block) {
        return energy.findByLocation(block.getWorld().getName(), block.getX(), block.getY(), block.getZ());
    }

    public java.util.List<GeneratorRecord> allGenerators() {
        return generators.findAll();
    }

    public java.util.List<EnergyNode> allEnergy() {
        return energy.findAll();
    }

    public boolean placeGenerator(Player player, Block block, String typeId) {
        GeneratorTypeConfig type = types.get(typeId);
        if (type == null) {
            return false;
        }
        if (generators.findByLocation(block.getWorld().getName(), block.getX(), block.getY(), block.getZ()).isPresent()) {
            notify.warn(player, "Machine slot occupied");
            return false;
        }
        Material material = Material.matchMaterial(type.placeMaterial());
        if (material == null) {
            material = Material.GOLD_BLOCK;
        }
        block.setType(material, false);
        Instant now = Instant.now();
        GeneratorRecord draft = new GeneratorRecord(
                0L, player.getUniqueId(), typeId,
                block.getWorld().getName(), block.getX(), block.getY(), block.getZ(),
                0, 0, type.defaultPriority(),
                BigDecimal.ZERO.setScale(8), BigDecimal.ZERO.setScale(8),
                now, false, GeneratorStatus.STOPPED
        );
        generators.insert(draft);
        tutorial.onGeneratorPlaced(player);
        notify.info(player, type.displayName() + " online — priority " + type.defaultPriority()
                + (type.requiresFuel() ? " • needs fuel" : ""));
        return true;
    }

    public boolean placeEnergyCore(Player player, Block block) {
        return placeEnergyNode(player, block, energySettings.coreOutput(), energySettings.coreRadius(),
                energySettings.placeMaterial(), "Energy Core");
    }

    public boolean placeRtg(Player player, Block block) {
        return placeEnergyNode(player, block, energySettings.rtgOutput(), energySettings.rtgRadius(),
                energySettings.rtgPlaceMaterial(), "RTG Reactor");
    }

    private boolean placeEnergyNode(
            Player player, Block block, double output, double radius, String placeMaterial, String label
    ) {
        if (energy.findByLocation(block.getWorld().getName(), block.getX(), block.getY(), block.getZ()).isPresent()) {
            notify.warn(player, "Energy node slot occupied");
            return false;
        }
        Material material = Material.matchMaterial(placeMaterial);
        if (material == null) {
            material = Material.SEA_LANTERN;
        }
        block.setType(material, false);
        energy.insert(new EnergyNode(
                0L, player.getUniqueId(), block.getWorld().getName(),
                block.getX(), block.getY(), block.getZ(), output, radius
        ));
        if (label.contains("Energy Core")) {
            tutorial.onEnergyPlaced(player);
        }
        notify.info(player, label + " radiating • " + output + " EU / r=" + (int) radius);
        return true;
    }

    public void breakMachine(Player player, Block block, boolean dropItems) {
        generators.findByLocation(block.getWorld().getName(), block.getX(), block.getY(), block.getZ())
                .ifPresent(g -> {
                    if (!g.ownerId().equals(player.getUniqueId()) && !player.hasPermission("novarig.admin")) {
                        return;
                    }
                    generators.delete(g.id());
                    if (dropItems && player.getGameMode() != GameMode.CREATIVE) {
                        ItemStack drop = itemForType(g.typeId());
                        if (drop != null) {
                            block.getWorld().dropItemNaturally(block.getLocation(), drop);
                        }
                    }
                });
        energy.findByLocation(block.getWorld().getName(), block.getX(), block.getY(), block.getZ())
                .ifPresent(n -> {
                    if (!n.ownerId().equals(player.getUniqueId()) && !player.hasPermission("novarig.admin")) {
                        return;
                    }
                    energy.delete(n.id());
                    if (dropItems && player.getGameMode() != GameMode.CREATIVE) {
                        boolean rtg = Math.abs(n.outputEu() - energySettings.rtgOutput()) < 0.01;
                        block.getWorld().dropItemNaturally(
                                block.getLocation(),
                                rtg ? items.rtg(1) : items.energyCore(1)
                        );
                    }
                });
    }

    public void tickAll() {
        Instant now = Instant.now();
        long nowMs = now.toEpochMilli();
        Map<UUID, Boolean> online = new HashMap<>();
        Map<UUID, List<GeneratorRecord>> byOwner = new HashMap<>();
        for (GeneratorRecord g : generators.findAll()) {
            byOwner.computeIfAbsent(g.ownerId(), id -> new ArrayList<>()).add(g);
        }
        for (Map.Entry<UUID, List<GeneratorRecord>> entry : byOwner.entrySet()) {
            Set<Long> powered = resolvePowered(entry.getValue());
            for (GeneratorRecord g : entry.getValue()) {
                tickOne(g, now, nowMs, online, powered.contains(g.id()));
            }
        }
    }

    private Set<Long> resolvePowered(List<GeneratorRecord> gens) {
        if (!energySettings.priorityAllocation()) {
            Set<Long> all = new HashSet<>();
            for (GeneratorRecord g : gens) {
                GeneratorTypeConfig type = types.get(g.typeId());
                if (type == null) {
                    continue;
                }
                double available = energy.availableEnergyAt(g.world(), g.x(), g.y(), g.z());
                if (available >= type.energyRequired()) {
                    all.add(g.id());
                }
            }
            return all;
        }

        List<EnergyPriorityAllocator.Demand> demands = new ArrayList<>();
        Set<Long> coveringNodeIds = new HashSet<>();
        double supply = 0;
        List<EnergyNode> nodes = energy.findAll();

        for (GeneratorRecord g : gens) {
            GeneratorTypeConfig type = types.get(g.typeId());
            if (type == null) {
                continue;
            }
            World world = Bukkit.getWorld(g.world());
            if (world == null) {
                continue;
            }
            boolean linked = false;
            for (EnergyNode node : nodes) {
                if (!node.ownerId().equals(g.ownerId())) {
                    continue;
                }
                if (node.covers(g.world(), g.x(), g.y(), g.z())) {
                    linked = true;
                    if (coveringNodeIds.add(node.id())) {
                        supply += node.outputEu();
                    }
                }
            }
            boolean skyOk = !type.requiresSky() || hasSkyAccess(world, g.x(), g.y(), g.z());
            boolean fuelOk = FuelCalculator.hasFuelForTick(g.fuelAmount(), type.requiresFuel());
            if (linked && skyOk && fuelOk) {
                demands.add(new EnergyPriorityAllocator.Demand(g.id(), type.energyRequired(), g.energyPriority()));
            }
        }
        return EnergyPriorityAllocator.allocate(supply, demands);
    }

    private void tickOne(
            GeneratorRecord g, Instant now, long nowMs, Map<UUID, Boolean> onlineCache, boolean powered
    ) {
        GeneratorTypeConfig type = types.get(g.typeId());
        if (type == null) {
            return;
        }
        World world = Bukkit.getWorld(g.world());
        if (world == null) {
            return;
        }

        AsteroidBiome biome = islands.findByPlayer(g.ownerId())
                .map(IslandRecord::biome)
                .map(AsteroidBiome::parse)
                .orElse(AsteroidBiome.VOLCANIC);

        boolean skyOk = !type.requiresSky() || hasSkyAccess(world, g.x(), g.y(), g.z());
        boolean fuelOk = FuelCalculator.hasFuelForTick(g.fuelAmount(), type.requiresFuel());
        double energyFactor = (powered && skyOk && fuelOk) ? 1.0 : 0.0;
        if (type.requiresSky()) {
            energyFactor *= biome.solarMultiplier();
        }

        int same = generators.countSameTypeNear(
                g.typeId(), g.world(), g.x(), g.y(), g.z(),
                islandSettings.interferenceRadius(), g.id()
        );
        double interference = InterferenceCalculator.factor(same, islandSettings.interferencePenalty());
        double wearFactor = GeneratorTickCalculator.wearFactor(g.wear(), islandSettings.wearMinFactor());

        boolean isOnline = onlineCache.computeIfAbsent(g.ownerId(), id -> Bukkit.getPlayer(id) != null);
        double onlineFactor = isOnline ? 1.0 : economy.offlineEmitFactor();

        double elapsed = Math.max(0, (now.toEpochMilli() - g.lastProcessedAt().toEpochMilli()) / 1000.0);
        elapsed = Math.min(elapsed, 3600.0);

        int fuelLeft = g.fuelAmount();
        if (type.requiresFuel() && energyFactor > 0 && elapsed > 0) {
            int burned = FuelCalculator.consume(fuelLeft, type.fuelPerMinute(), elapsed);
            fuelLeft = Math.max(0, fuelLeft - burned);
        }

        BigDecimal gross = GeneratorTickCalculator.grossEmit(
                type.basePerMinute(),
                elapsed,
                interference,
                energyFactor,
                wearFactor,
                onlineFactor,
                seasonEmitMultiplier
        );
        BigDecimal allowed = caps.allow(g.ownerId(), gross, nowMs);
        BigDecimal bound = GeneratorTickCalculator.boundShare(allowed, economy.boundRatio());
        BigDecimal liquid = GeneratorTickCalculator.liquidShare(allowed, bound);

        double newWear = g.wear();
        if (energyFactor > 0 && elapsed > 0) {
            double wearRate = type.wearPerMinute() * biome.wearMultiplier();
            newWear = GeneratorTickCalculator.applyWear(g.wear(), wearRate, elapsed);
        }

        GeneratorStatus status;
        if (!fuelOk && type.requiresFuel()) {
            status = GeneratorStatus.STOPPED;
        } else if (energyFactor <= 0 || newWear >= 1.0) {
            status = GeneratorStatus.STOPPED;
        } else if (interference < 0.999 || newWear > 0.35 || (type.requiresFuel() && fuelLeft < 4)) {
            status = GeneratorStatus.DEGRADED;
        } else {
            status = GeneratorStatus.ACTIVE;
        }

        boolean energyOkFlag = powered && skyOk && fuelOk;
        generators.updateTickState(
                g.id(), newWear, fuelLeft,
                g.accumulatedNova().add(liquid),
                g.accumulatedBnova().add(bound),
                now, energyOkFlag, status
        );

        Player owner = Bukkit.getPlayer(g.ownerId());
        if (owner != null) {
            if (!powered) {
                notify.quiet(owner, "Generator #" + g.id() + " stopped — low priority / no energy");
            } else if (!skyOk && type.requiresSky()) {
                notify.quiet(owner, "Generator #" + g.id() + " stopped — no sky access");
            } else if (!fuelOk && type.requiresFuel()) {
                notify.quiet(owner, "Generator #" + g.id() + " stopped — no fuel");
            }
        }
    }

    public void autoCollectAll(java.util.function.Predicate<UUID> eligible) {
        for (GeneratorRecord g : generators.findAll()) {
            if (!eligible.test(g.ownerId())) {
                continue;
            }
            Player owner = Bukkit.getPlayer(g.ownerId());
            if (owner == null) {
                continue;
            }
            if (g.accumulatedNova().signum() > 0 || g.accumulatedBnova().signum() > 0) {
                collect(owner, g.id());
            }
        }
    }

    public CollectResult collect(Player player, long generatorId) {
        Optional<GeneratorRecord> opt = generators.findById(generatorId);
        if (opt.isEmpty()) {
            return CollectResult.fail("Generator not found");
        }
        GeneratorRecord g = opt.get();
        if (!g.ownerId().equals(player.getUniqueId()) && !player.hasPermission("novarig.admin")) {
            return CollectResult.fail("Not your generator");
        }
        return collectInternal(player.getUniqueId(), g, BigDecimal.ONE, true);
    }

    /**
     * Raid steal: transfers a ratio of buffered tokens to attacker and clears buffer.
     */
    public boolean raidSteal(Player attacker, long generatorId, double ratio, SystemNotify notify) {
        Optional<GeneratorRecord> opt = generators.findById(generatorId);
        if (opt.isEmpty()) {
            return false;
        }
        GeneratorRecord g = opt.get();
        if (g.ownerId().equals(attacker.getUniqueId())) {
            return false;
        }
        BigDecimal ratioBd = BigDecimal.valueOf(Math.max(0, Math.min(1, ratio)));
        CollectResult result = collectInternal(attacker.getUniqueId(), g, ratioBd, false);
        if (!result.success()) {
            notify.warn(attacker, result.message());
            return false;
        }
        notify.extracted(attacker, result.nova().add(result.bnova()).doubleValue(), "RAID #" + g.id());
        Player owner = Bukkit.getPlayer(g.ownerId());
        if (owner != null) {
            notify.warn(owner, "Raid theft on generator #" + g.id());
        }
        return true;
    }

    private CollectResult collectInternal(UUID creditTo, GeneratorRecord g, BigDecimal ratio, boolean tutorial) {
        BigDecimal nova = g.accumulatedNova().multiply(ratio).setScale(8, java.math.RoundingMode.HALF_UP);
        BigDecimal bnova = g.accumulatedBnova().multiply(ratio).setScale(8, java.math.RoundingMode.HALF_UP);
        if (nova.compareTo(BigDecimal.ZERO) <= 0 && bnova.compareTo(BigDecimal.ZERO) <= 0) {
            return CollectResult.fail("Nothing to collect");
        }
        if (nova.compareTo(BigDecimal.ZERO) > 0) {
            ledger.credit(creditTo, Currency.NOVA, nova, LedgerReason.GENERATOR_COLLECT, "generator", String.valueOf(g.id()));
        }
        if (bnova.compareTo(BigDecimal.ZERO) > 0) {
            ledger.credit(creditTo, Currency.BNOVA, bnova, LedgerReason.GENERATOR_COLLECT, "generator", String.valueOf(g.id()));
        }
        BigDecimal leftNova = g.accumulatedNova().subtract(nova).max(BigDecimal.ZERO).setScale(8, java.math.RoundingMode.HALF_UP);
        BigDecimal leftBnova = g.accumulatedBnova().subtract(bnova).max(BigDecimal.ZERO).setScale(8, java.math.RoundingMode.HALF_UP);
        generators.setAccumulated(g.id(), leftNova, leftBnova);
        if (tutorial) {
            Player p = Bukkit.getPlayer(creditTo);
            if (p != null) {
                this.tutorial.onCollect(p);
                notify.extracted(p, nova.add(bnova).doubleValue(), "Generator #" + g.id());
            }
        }
        return CollectResult.ok(nova, bnova);
    }

    public boolean repair(Player player, long generatorId) {
        return repair(player, generatorId, false);
    }

    public boolean repair(Player player, long generatorId, boolean waiveParts) {
        Optional<GeneratorRecord> opt = generators.findById(generatorId);
        if (opt.isEmpty()) {
            return false;
        }
        GeneratorRecord g = opt.get();
        if (!g.ownerId().equals(player.getUniqueId())) {
            return false;
        }
        if (!waiveParts && !consumeOne(player, ItemKeys.PARTS_BASIC)) {
            notify.warn(player, "Need Basic Parts to repair");
            return false;
        }
        generators.updateTickState(
                g.id(), 0, g.fuelAmount(), g.accumulatedNova(), g.accumulatedBnova(),
                g.lastProcessedAt(), g.energyOk(),
                g.energyOk() ? GeneratorStatus.ACTIVE : GeneratorStatus.STOPPED
        );
        notify.info(player, "Generator #" + g.id() + " repaired" + (waiveParts ? " (Pass free)" : ""));
        return true;
    }

    public boolean refuel(Player player, long generatorId, int amount) {
        Optional<GeneratorRecord> opt = generators.findById(generatorId);
        if (opt.isEmpty()) {
            return false;
        }
        GeneratorRecord g = opt.get();
        if (!g.ownerId().equals(player.getUniqueId())) {
            return false;
        }
        GeneratorTypeConfig type = types.get(g.typeId());
        if (type == null || !type.requiresFuel()) {
            notify.warn(player, "This generator needs no fuel");
            return false;
        }
        int space = Math.max(0, type.maxFuel() - g.fuelAmount());
        int want = Math.min(amount, space);
        if (want <= 0) {
            notify.warn(player, "Fuel tank full");
            return false;
        }
        int taken = consumeUpTo(player, type.fuelItemId(), want);
        if (taken <= 0) {
            notify.warn(player, "Need " + type.fuelItemId() + " in inventory");
            return false;
        }
        generators.updateTickState(
                g.id(), g.wear(), g.fuelAmount() + taken,
                g.accumulatedNova(), g.accumulatedBnova(),
                g.lastProcessedAt(), g.energyOk(), g.status()
        );
        notify.info(player, "Refueled #" + g.id() + " +" + taken + " (tank " + (g.fuelAmount() + taken) + "/" + type.maxFuel() + ")");
        return true;
    }

    public boolean setPriority(Player player, long generatorId, int priority) {
        Optional<GeneratorRecord> opt = generators.findById(generatorId);
        if (opt.isEmpty()) {
            return false;
        }
        GeneratorRecord g = opt.get();
        if (!g.ownerId().equals(player.getUniqueId()) && !player.hasPermission("novarig.admin")) {
            return false;
        }
        int p = Math.max(1, Math.min(10, priority));
        generators.updatePriority(g.id(), p);
        notify.info(player, "Generator #" + g.id() + " priority set to " + p);
        return true;
    }

    public boolean upgradeSolar(Player player, long generatorId) {
        Optional<GeneratorRecord> opt = generators.findById(generatorId);
        if (opt.isEmpty()) {
            return false;
        }
        GeneratorRecord g = opt.get();
        if (!g.ownerId().equals(player.getUniqueId())) {
            return false;
        }
        if (!ItemKeys.SOLAR_MK1.equals(g.typeId())) {
            notify.warn(player, "Only Solar Mk.I can upgrade here");
            return false;
        }
        if (!types.containsKey(ItemKeys.SOLAR_MK1_PLUS)) {
            notify.warn(player, "Upgrade type missing from config");
            return false;
        }
        if (ledger.getWallet(player.getUniqueId()).bnova().compareTo(economy.solarUpgradeCostBnova()) < 0) {
            notify.warn(player, "Need " + economy.solarUpgradeCostBnova().toPlainString() + " bNOVA");
            return false;
        }
        if (countItem(player, ItemKeys.PARTS_BASIC) < economy.solarUpgradeParts()) {
            notify.warn(player, "Need " + economy.solarUpgradeParts() + " Basic Parts");
            return false;
        }
        for (int i = 0; i < economy.solarUpgradeParts(); i++) {
            consumeOne(player, ItemKeys.PARTS_BASIC);
        }
        try {
            ledger.debit(
                    player.getUniqueId(), Currency.BNOVA, economy.solarUpgradeCostBnova(),
                    LedgerReason.OTHER, "upgrade", String.valueOf(g.id())
            );
        } catch (InsufficientFundsException e) {
            notify.warn(player, "Need " + economy.solarUpgradeCostBnova().toPlainString() + " bNOVA");
            return false;
        }
        generators.updateType(g.id(), ItemKeys.SOLAR_MK1_PLUS);
        notify.info(player, "Generator #" + g.id() + " upgraded to Solar Mk.I+");
        return true;
    }

    public double hashratePerMinute(UUID playerId) {
        double sum = 0;
        for (GeneratorRecord g : generators.findByOwner(playerId)) {
            GeneratorTypeConfig type = types.get(g.typeId());
            if (type == null || !g.energyOk() || g.status() == GeneratorStatus.STOPPED) {
                continue;
            }
            int same = generators.countSameTypeNear(
                    g.typeId(), g.world(), g.x(), g.y(), g.z(),
                    islandSettings.interferenceRadius(), g.id()
            );
            double interference = InterferenceCalculator.factor(same, islandSettings.interferencePenalty());
            double wearFactor = GeneratorTickCalculator.wearFactor(g.wear(), islandSettings.wearMinFactor());
            sum += type.basePerMinute().doubleValue() * interference * wearFactor;
        }
        return sum;
    }

    public double interferenceFactor(GeneratorRecord g) {
        int same = generators.countSameTypeNear(
                g.typeId(), g.world(), g.x(), g.y(), g.z(),
                islandSettings.interferenceRadius(), g.id()
        );
        return InterferenceCalculator.factor(same, islandSettings.interferencePenalty());
    }

    public PowerSnapshot powerSnapshot(UUID playerId) {
        List<GeneratorRecord> gens = generators.findByOwner(playerId);
        Set<Long> powered = resolvePowered(gens);
        double demand = 0;
        double supply = 0;
        Set<Long> nodes = new HashSet<>();
        for (GeneratorRecord g : gens) {
            GeneratorTypeConfig type = types.get(g.typeId());
            if (type == null) {
                continue;
            }
            demand += type.energyRequired();
            for (EnergyNode node : energy.findByOwner(playerId)) {
                if (node.covers(g.world(), g.x(), g.y(), g.z()) && nodes.add(node.id())) {
                    supply += node.outputEu();
                }
            }
        }
        return new PowerSnapshot(supply, demand, powered.size(), gens.size());
    }

    private int countItem(Player player, String itemId) {
        int total = 0;
        for (ItemStack stack : player.getInventory().getContents()) {
            if (items.is(stack, itemId)) {
                total += stack.getAmount();
            }
        }
        return total;
    }

    private ItemStack itemForType(String typeId) {
        return switch (typeId) {
            case ItemKeys.SOLAR_MK1 -> items.solarMk1(1);
            case ItemKeys.SOLAR_MK1_PLUS -> items.solarMk1Plus(1);
            case ItemKeys.QUANTUM_COLLECTOR -> items.quantumCollector(1);
            case ItemKeys.FUSION_REACTOR -> items.fusionReactor(1);
            case ItemKeys.GRAVITY_WELL -> items.gravityWell(1);
            default -> null;
        };
    }

    private boolean consumeOne(Player player, String itemId) {
        return consumeUpTo(player, itemId, 1) == 1;
    }

    private int consumeUpTo(Player player, String itemId, int max) {
        int left = max;
        var inv = player.getInventory();
        for (int i = 0; i < inv.getSize() && left > 0; i++) {
            var stack = inv.getItem(i);
            if (!items.is(stack, itemId)) {
                continue;
            }
            int take = Math.min(left, stack.getAmount());
            stack.setAmount(stack.getAmount() - take);
            if (stack.getAmount() <= 0) {
                inv.setItem(i, null);
            }
            left -= take;
        }
        return max - left;
    }

    private static boolean hasSkyAccess(World world, int x, int y, int z) {
        return world.getHighestBlockYAt(x, z) <= y;
    }

    public record CollectResult(boolean success, String message, BigDecimal nova, BigDecimal bnova) {
        static CollectResult ok(BigDecimal nova, BigDecimal bnova) {
            return new CollectResult(true, "ok", nova, bnova);
        }

        static CollectResult fail(String message) {
            return new CollectResult(false, message, BigDecimal.ZERO, BigDecimal.ZERO);
        }
    }

    public record PowerSnapshot(double supply, double demand, int poweredGens, int totalGens) {
    }
}
