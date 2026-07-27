package com.novarig;

import com.novarig.admin.NovaMenuCommand;
import com.novarig.admin.NovaRigCommand;
import com.novarig.auction.AuctionCommand;
import com.novarig.auction.AuctionRepository;
import com.novarig.auction.AuctionService;
import com.novarig.auction.InMemoryAuctionRepository;
import com.novarig.auction.NpcCommand;
import com.novarig.auction.NpcExchangeService;
import com.novarig.auction.PostgresAuctionRepository;
import com.novarig.belt.BeltService;
import com.novarig.bootstrap.NovaRigConfig;
import com.novarig.bootstrap.PluginConfigs;
import com.novarig.economy.EmitCapTracker;
import com.novarig.economy.InMemoryWalletRepository;
import com.novarig.economy.LedgerService;
import com.novarig.economy.WalletRepository;
import com.novarig.energy.EnergyRepository;
import com.novarig.energy.InMemoryEnergyRepository;
import com.novarig.energy.PostgresEnergyRepository;
import com.novarig.generator.GeneratorRepository;
import com.novarig.generator.GeneratorService;
import com.novarig.generator.InMemoryGeneratorRepository;
import com.novarig.generator.PostgresGeneratorRepository;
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
import com.novarig.resource.CustomItems;
import com.novarig.resource.ItemKeys;
import com.novarig.resource.RecipeRegistrar;
import com.novarig.store.StoreCommand;
import com.novarig.tutorial.TutorialService;
import com.novarig.ui.HudService;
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

    @Override
    public void onEnable() {
        saveDefaultConfig();
        NovaRigConfig dbConfig = NovaRigConfig.from(getConfig());
        PluginConfigs configs = PluginConfigs.load(this);

        WalletRepository walletRepository;
        IslandRepository islandRepository;
        GeneratorRepository generatorRepository;
        EnergyRepository energyRepository;
        AuctionRepository auctionRepository;
        DataSource dataSource = null;

        if (dbConfig.memoryMode()) {
            getLogger().warning("database.memory-mode=true — non-persistent Phase 1.5 data");
            walletRepository = new InMemoryWalletRepository();
            islandRepository = new InMemoryIslandRepository();
            generatorRepository = new InMemoryGeneratorRepository();
            energyRepository = new InMemoryEnergyRepository();
            auctionRepository = new InMemoryAuctionRepository();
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

        generatorService = new GeneratorService(
                generatorRepository, energyRepository, islandRepository, configs, caps, ledgerService, items, notify, tutorial
        );
        islandService = new IslandService(this, islandRepository, configs, ledgerService, worlds, items, notify);
        ChunkLoaderService chunkLoaders = new ChunkLoaderService(this, notify, dataSource);
        chunkLoaders.loadAllTickets();

        BeltService beltService = new BeltService(this, configs, worlds, items, notify);
        beltService.bootstrap();

        AuctionService auctionService = new AuctionService(
                auctionRepository, ledgerService, configs, items, notify, tutorial
        );
        NpcExchangeService npc = new NpcExchangeService(
                configs.npc().regolithPriceNova(), configs.npc().dailyLimit()
        );
        hudService = new HudService(ledgerService, generatorService);
        GeneratorGui generatorGui = new GeneratorGui(generatorService, notify);
        OreRegenService oreRegen = new OreRegenService(this, islandService, configs);

        getServer().getPluginManager().registerEvents(
                new PlayerJoinListener(walletRepository, islandService, hudService, tutorial), this);
        getServer().getPluginManager().registerEvents(
                new ProtectionAndMachineListener(
                        islandService, generatorService, chunkLoaders, items, notify, tutorial, generatorGui),
                this);
        getServer().getPluginManager().registerEvents(generatorGui, this);
        getServer().getPluginManager().registerEvents(beltService, this);

        bind("novarig", new NovaRigCommand(ledgerService, generatorService, islandService, items, notify));
        bind("nova", new NovaMenuCommand(ledgerService, generatorService, islandService, notify));
        bind("is", new IslandCommand(islandService, notify));
        bind("spawn", (sender, command, label, args) -> {
            if (sender instanceof org.bukkit.entity.Player player) {
                islandService.teleportHub(player);
            }
            return true;
        });
        bind("shield", new ShieldCommand(islandService, notify));
        bind("auction", new AuctionCommand(auctionService, notify));
        bind("npc", new NpcCommand(npc, items, ledgerService, notify, tutorial));
        bind("store", new StoreCommand(notify));
        bind("belt", new com.novarig.belt.BeltCommand(beltService, notify));

        int tickSeconds = Math.max(1, configs.islands().generatorTickSeconds());
        getServer().getScheduler().runTaskTimer(this, () -> {
            generatorService.tickAll();
            getServer().getOnlinePlayers().forEach(hudService::refresh);
        }, tickSeconds * 20L, tickSeconds * 20L);

        getServer().getScheduler().runTaskTimer(this, islandService::tickVolcanicDrip, 20L * 60 * 10, 20L * 60 * 10);

        int regenSeconds = Math.max(30, configs.islands().oreRegen().intervalSeconds());
        getServer().getScheduler().runTaskTimer(this, oreRegen::tick, regenSeconds * 20L, regenSeconds * 20L);

        getLogger().info("NovaRig Phase 2 online");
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
