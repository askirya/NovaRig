package com.novarig.bootstrap;

import org.bukkit.configuration.file.FileConfiguration;

public final class NovaRigConfig {
    private final String jdbcUrl;
    private final String dbUsername;
    private final String dbPassword;
    private final int poolSize;
    private final boolean memoryMode;

    public NovaRigConfig(
            String jdbcUrl,
            String dbUsername,
            String dbPassword,
            int poolSize,
            boolean memoryMode
    ) {
        this.jdbcUrl = jdbcUrl;
        this.dbUsername = dbUsername;
        this.dbPassword = dbPassword;
        this.poolSize = poolSize;
        this.memoryMode = memoryMode;
    }

    public static NovaRigConfig from(FileConfiguration config) {
        return new NovaRigConfig(
                config.getString("database.jdbc-url", "jdbc:postgresql://127.0.0.1:5432/novarig"),
                config.getString("database.username", "novarig"),
                config.getString("database.password", "novarig"),
                config.getInt("database.pool-size", 5),
                config.getBoolean("database.memory-mode", false)
        );
    }

    public String jdbcUrl() {
        return jdbcUrl;
    }

    public String dbUsername() {
        return dbUsername;
    }

    public String dbPassword() {
        return dbPassword;
    }

    public int poolSize() {
        return poolSize;
    }

    public boolean memoryMode() {
        return memoryMode;
    }
}
