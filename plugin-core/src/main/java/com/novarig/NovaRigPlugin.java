package com.novarig;

import com.novarig.admin.NovaRigCommand;
import com.novarig.bootstrap.NovaRigConfig;
import com.novarig.economy.InMemoryWalletRepository;
import com.novarig.economy.LedgerService;
import com.novarig.economy.WalletRepository;
import com.novarig.persistence.Database;
import com.novarig.persistence.PostgresWalletRepository;
import com.novarig.player.PlayerJoinListener;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

public final class NovaRigPlugin extends JavaPlugin {
    private Database database;
    private LedgerService ledgerService;
    private WalletRepository walletRepository;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        NovaRigConfig config = NovaRigConfig.from(getConfig());

        if (config.memoryMode()) {
            getLogger().warning("database.memory-mode=true — using in-memory ledger (non-persistent)");
            walletRepository = new InMemoryWalletRepository();
        } else {
            database = new Database(
                    config.jdbcUrl(),
                    config.dbUsername(),
                    config.dbPassword(),
                    config.poolSize()
            );
            try {
                database.migrate();
            } catch (Exception e) {
                getLogger().severe("Database migration failed: " + e.getMessage());
                getServer().getPluginManager().disablePlugin(this);
                return;
            }
            walletRepository = new PostgresWalletRepository(database.dataSource());
        }

        ledgerService = new LedgerService(walletRepository);

        getServer().getPluginManager().registerEvents(new PlayerJoinListener(walletRepository), this);

        PluginCommand command = getCommand("novarig");
        if (command == null) {
            getLogger().severe("Command 'novarig' missing from plugin.yml");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }
        NovaRigCommand executor = new NovaRigCommand(ledgerService);
        command.setExecutor(executor);
        command.setTabCompleter(executor);

        getLogger().info("NovaRig Phase 0 online — ledger ready");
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

    public WalletRepository walletRepository() {
        return walletRepository;
    }
}
