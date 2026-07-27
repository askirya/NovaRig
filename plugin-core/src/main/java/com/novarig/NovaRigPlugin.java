package com.novarig;

import com.novarig.admin.NovaMenuCommand;
import com.novarig.admin.NovaRigCommand;
import com.novarig.auction.AuctionCommand;
import com.novarig.auction.AuctionRepository;
import com.novarig.auction.AuctionService;
import com.novarig.auction.EscrowService;
import com.novarig.auction.InMemoryAuctionRepository;
import com.novarig.auction.NpcCommand;
import com.novarig.auction.NpcExchangeService;
import com.novarig.auction.PostgresAuctionRepository;
import com.novarig.belt.BeltService;
import com.novarig.bootstrap.ChainConfigs;
import com.novarig.bootstrap.NovaRigConfig;
import com.novarig.bootstrap.PluginConfigs;
import com.novarig.bootstrap.ResourcePackServer;
import com.novarig.bootstrap.SeasonConfigs;
import com.novarig.chain.WithdrawCommand;
import com.novarig.chain.WithdrawService;
import com.novarig.corp.CorpCommand;
import com.novarig.corp.CorpRepository;
import com.novarig.corp.CorpService;
import com.novarig.corp.InMemoryCorpRepository;
import com.novarig.corp.PostgresCorpRepository;
import com.novarig.economy.EmitCapTracker;
import com.novarig.economy.InMemoryWalletRepository;
import com.novarig.economy.LedgerService;
import com.novarig.economy.WalletRepository;
import com.novarig.energy.EnergyRepository;
import com.novarig.energy.InMemoryEnergyRepository;
import com.novarig.energy.PostgresEnergyRepository;
import com.novarig.event.MeteorShowerEvent;
import com.novarig.generator.GeneratorRepository;
import com.novarig.generator.GeneratorService;
import com.novarig.generator.InMemoryGeneratorRepository;
import com.novarig.generator.PostgresGeneratorRepository;
import com.novarig.island.AutoDrillService;
import com.novarig.island.GeneratorGui;
import com.novarig.island.InMemoryIslandRepository;
import com.novarig.island.IslandCommand;
import com.novarig.island.IslandRepository;
import com.novarig.island.IslandService;
import com.novarig.island.OreRegenService;
import com.novarig.island.PostgresIslandRepository;
import com.novarig.island.ProtectionAndMachineListener;
import com.novarig.island.ShieldCommand;
import com.novarig.notify.SystemNotify;
import com.novarig.persistence.Database;
import com.novarig.persistence.PostgresWalletRepository;
import com.novarig.player.PlayerJoinListener;
import com.novarig.raid.RaidCommand;
import com.novarig.raid.RaidService;
import com.novarig.resource.CustomItems;
import com.novarig.resource.ItemKeys;
import com.novarig.resource.RecipeRegistrar;
import com.novarig.store.PassService;
import com.novarig.store.StoreCommand;
import com.novarig.tutorial.TutorialService;
import com.novarig.ui.HudService;
import com.novarig.ui.MachineVisuals;
import com.novarig.ui.NovaHubGui;
import com.novarig.world.ChunkLoaderService;
import com.novarig.world.WorldService;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

import javax.sql.DataSource;

public final class NovaRigPlugin extends JavaPlugin {
    private Database database;
    private LedgerService ledgerService;
    private GeneratorService generatorService;
    private IslandService islandService;
    private HudService hudService;
    private ResourcePackServer resourcePackServer;
    private MachineVisuals machineVisuals;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        NovaRigConfig dbConfig = NovaRigConfig.from(getConfig());
        PluginConfigs configs = PluginConfigs.load(this);
        SeasonConfigs seasons = SeasonConfigs.load(this);
        ChainConfigs chain = ChainConfigs.load(this);

        WalletRepository walletRepository;
        IslandRepository islandRepository;
        GeneratorRepository generatorRepository;
        EnergyRepository energyRepository;
        AuctionRepository auctionRepository;
        CorpRepository corpRepository;
        DataSource dataSource = null;

        if (dbConfig.memoryMode()) {
            getLogger().warning("database.memory-mode=true — non-persistent Phase 4 data");
            walletRepository = new InMemoryWalletRepository();
            islandRepository = new InMemoryIslandRepository();
            generatorRepository = new InMemoryGeneratorRepository();
            energyRepository = new InMemoryEnergyRepository();
            auctionRepository = new InMemoryAuctionRepository();
            corpRepository = new InMemoryCorpRepository();
        } else {
            database = new Database(
                    dbConfig.jdbcUrl(),
                    dbConfig.dbUsername(),
                    dbConfig.dbPassword(),
                    dbConfig.poolSize()
            );
            try {
                database.migrate();
            } catch (Exception e) {
                getLogger().severe("Database migration failed: " + e.getMessage());
                getServer().getPluginManager().disablePlugin(this);
                return;
            }
            dataSource = database.dataSource();
            walletRepository = new PostgresWalletRepository(dataSource);
            islandRepository = new PostgresIslandRepository(dataSource);
            generatorRepository = new PostgresGeneratorRepository(dataSource);
            energyRepository = new PostgresEnergyRepository(dataSource);
            auctionRepository = new PostgresAuctionRepository(dataSource);
            corpRepository = new PostgresCorpRepository(dataSource);
        }

        ledgerService = new LedgerService(walletRepository);
        SystemNotify notify = new SystemNotify();
        TutorialService tutorial = new TutorialService(notify, dataSource);
        ItemKeys itemKeys = new ItemKeys(this);
        CustomItems items = new CustomItems(itemKeys);
        new RecipeRegistrar(this, items).register();

        WorldService worlds = new WorldService(this, configs.islands());
        worlds.bootstrap();

        EmitCapTracker caps = new EmitCapTracker(
                configs.economy().playerEmitCapPerHour(),
                configs.economy().serverEmitCapPerHour()
        );

        PassService passService = new PassService(ledgerService, seasons.pass(), notify, dataSource);

        generatorService = new GeneratorService(
                generatorRepository, energyRepository, islandRepository, configs, caps, ledgerService, items, notify,
                tutorial, seasons.season().emitMultiplier()
        );
        islandService = new IslandService(this, islandRepository, configs, ledgerService, worlds, items, notify);
        ChunkLoaderService chunkLoaders = new ChunkLoaderService(this, notify, dataSource);
        chunkLoaders.loadAllTickets();
        AutoDrillService autoDrills = new AutoDrillService(this, items, notify, dataSource);

        BeltService beltService = new BeltService(this, configs, worlds, items, notify, ledgerService);
        beltService.bootstrap();

        AuctionService auctionService = new AuctionService(
                auctionRepository, ledgerService, configs, items, notify, tutorial, passService
        );
        EscrowService escrowService = new EscrowService(ledgerService, items, notify, dataSource);
        NpcExchangeService npc = new NpcExchangeService(
                configs.npc().regolithPriceNova(), configs.npc().dailyLimit()
        );
        CorpService corpService = new CorpService(
                corpRepository, ledgerService, seasons.corporations(), items, notify, worlds
        );
        RaidService raidService = new RaidService(
                this, islandService, generatorService, ledgerService, seasons.raids(), notify
        );
        WithdrawService withdrawService = new WithdrawService(
                ledgerService, passService, chain, notify, dataSource
        );
        MeteorShowerEvent meteor = new MeteorShowerEvent(
                this, islandService, items, notify, seasons.meteor(), seasons.season()
        );
        meteor.schedule();

        hudService = new HudService(ledgerService, generatorService, passService);
        GeneratorGui generatorGui = new GeneratorGui(generatorService, passService, notify);
        NovaHubGui novaHub = new NovaHubGui(ledgerService, generatorService, islandService, notify);
        OreRegenService oreRegen = new OreRegenService(this, islandService, configs);

        MachineVisuals machineVisuals = new MachineVisuals(this, items);
        machineVisuals.start();
        getServer().getScheduler().runTaskLater(this, () -> {
            for (var g : generatorService.allGenerators()) {
                String name = generatorService.type(g.typeId()).map(t -> t.displayName()).orElse(g.typeId());
                machineVisuals.spawnGenerator(g, name);
            }
            for (var n : generatorService.allEnergy()) {
                machineVisuals.spawnEnergy(n, n.outputEu() >= 10 ? "RTG Reactor" : "Energy Core");
            }
        }, 40L);

        ResourcePackServer packServer = new ResourcePackServer(this, notify);
        packServer.start(dbConfig);
        this.resourcePackServer = packServer;
        this.machineVisuals = machineVisuals;

        getServer().getPluginManager().registerEvents(
                new PlayerJoinListener(
                        walletRepository, islandService, hudService, tutorial, dbConfig, notify, packServer),
                this);
        getServer().getPluginManager().registerEvents(
                new ProtectionAndMachineListener(
                        islandService, generatorService, chunkLoaders, autoDrills, items, notify, tutorial,
                        generatorGui, raidService, machineVisuals),
                this);
        getServer().getPluginManager().registerEvents(generatorGui, this);
        getServer().getPluginManager().registerEvents(novaHub, this);
        getServer().getPluginManager().registerEvents(beltService, this);

        bind("novarig", new NovaRigCommand(
                ledgerService, generatorService, islandService, items, notify, caps, withdrawService, chain));
        bind("nova", new NovaMenuCommand(novaHub, notify));
        bind("is", new IslandCommand(islandService, notify));
        bind("spawn", (sender, command, label, args) -> {
            if (sender instanceof org.bukkit.entity.Player player) {
                islandService.teleportHub(player);
                com.novarig.ui.CosmicTheme.flashTitle(player, "NEXUS HUB", "orbital transfer complete");
            }
            return true;
        });
        bind("shield", new ShieldCommand(islandService, notify));
        bind("auction", new AuctionCommand(auctionService, escrowService, notify));
        bind("npc", new NpcCommand(npc, items, ledgerService, notify, tutorial));
        bind("store", new StoreCommand(passService, notify));
        bind("belt", new com.novarig.belt.BeltCommand(beltService, notify));
        bind("corp", new CorpCommand(corpService, notify));
        bind("raid", new RaidCommand(raidService, notify));
        bind("withdraw", new WithdrawCommand(withdrawService, notify));

        int tickSeconds = Math.max(1, configs.islands().generatorTickSeconds());
        getServer().getScheduler().runTaskTimer(this, () -> {
            generatorService.tickAll();
            generatorService.autoCollectAll(passService::autoscollect);
            autoDrills.tick();
            getServer().getOnlinePlayers().forEach(hudService::refresh);
        }, tickSeconds * 20L, tickSeconds * 20L);

        getServer().getScheduler().runTaskTimer(this, islandService::tickVolcanicDrip, 20L * 60 * 10, 20L * 60 * 10);

        int regenSeconds = Math.max(30, configs.islands().oreRegen().intervalSeconds());
        getServer().getScheduler().runTaskTimer(this, oreRegen::tick, regenSeconds * 20L, regenSeconds * 20L);

        getLogger().info("NovaRig Phase 5 online — cosmic UI · chain=" + chain.mode()
                + " · season " + seasons.season().name());
    }

    private void bind(String name, org.bukkit.command.CommandExecutor executor) {
        PluginCommand command = getCommand(name);
        if (command == null) {
            getLogger().severe("Command '" + name + "' missing from plugin.yml");
            return;
        }
        command.setExecutor(executor);
        if (executor instanceof org.bukkit.command.TabCompleter tab) {
            command.setTabCompleter(tab);
        }
    }

    @Override
    public void onDisable() {
        if (machineVisuals != null) {
            machineVisuals.stop();
            machineVisuals = null;
        }
        if (resourcePackServer != null) {
            resourcePackServer.stop();
            resourcePackServer = null;
        }
        if (database != null) {
            database.close();
            database = null;
        }
        getLogger().info("NovaRig disabled");
    }

    public LedgerService ledgerService() {
        return ledgerService;
    }

    public GeneratorService generatorService() {
        return generatorService;
    }

    public IslandService islandService() {
        return islandService;
    }
}
