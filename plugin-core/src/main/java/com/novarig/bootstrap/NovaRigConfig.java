package com.novarig.bootstrap;

import org.bukkit.configuration.file.FileConfiguration;

public final class NovaRigConfig {
    private final String jdbcUrl;
    private final String dbUsername;
    private final String dbPassword;
    private final int poolSize;
    private final boolean memoryMode;
    private final String resourcePackUrl;
    private final String resourcePackSha1;
    private final boolean resourcePackRequired;
    private final String resourcePackPrompt;
    private final boolean resourcePackServe;
    private final int resourcePackPort;
    private final String resourcePackPublicHost;

    public NovaRigConfig(
            String jdbcUrl,
            String dbUsername,
            String dbPassword,
            int poolSize,
            boolean memoryMode,
            String resourcePackUrl,
            String resourcePackSha1,
            boolean resourcePackRequired,
            String resourcePackPrompt,
            boolean resourcePackServe,
            int resourcePackPort,
            String resourcePackPublicHost
    ) {
        this.jdbcUrl = jdbcUrl;
        this.dbUsername = dbUsername;
        this.dbPassword = dbPassword;
        this.poolSize = poolSize;
        this.memoryMode = memoryMode;
        this.resourcePackUrl = resourcePackUrl;
        this.resourcePackSha1 = resourcePackSha1;
        this.resourcePackRequired = resourcePackRequired;
        this.resourcePackPrompt = resourcePackPrompt;
        this.resourcePackServe = resourcePackServe;
        this.resourcePackPort = resourcePackPort;
        this.resourcePackPublicHost = resourcePackPublicHost;
    }

    public static NovaRigConfig from(FileConfiguration config) {
        return new NovaRigConfig(
                config.getString("database.jdbc-url", "jdbc:postgresql://127.0.0.1:5432/novarig"),
                config.getString("database.username", "novarig"),
                config.getString("database.password", "novarig"),
                config.getInt("database.pool-size", 5),
                config.getBoolean("database.memory-mode", false),
                config.getString("resource-pack.url", ""),
                config.getString("resource-pack.sha1", ""),
                config.getBoolean("resource-pack.required", false),
                config.getString(
                        "resource-pack.prompt",
                        "NovaRig industrial textures — accept the resource pack for machine icons."
                ),
                config.getBoolean("resource-pack.serve", true),
                config.getInt("resource-pack.port", 8163),
                config.getString("resource-pack.public-host", "")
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

    public String resourcePackUrl() {
        return resourcePackUrl;
    }

    public String resourcePackSha1() {
        return resourcePackSha1;
    }

    public boolean resourcePackRequired() {
        return resourcePackRequired;
    }

    public String resourcePackPrompt() {
        return resourcePackPrompt;
    }

    public boolean resourcePackServe() {
        return resourcePackServe;
    }

    public int resourcePackPort() {
        return resourcePackPort;
    }

    public String resourcePackPublicHost() {
        return resourcePackPublicHost;
    }

    public boolean hasResourcePack() {
        return resourcePackUrl != null && !resourcePackUrl.isBlank();
    }
}
