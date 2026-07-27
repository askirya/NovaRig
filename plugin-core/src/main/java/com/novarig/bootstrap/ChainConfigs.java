package com.novarig.bootstrap;

import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.math.BigDecimal;
import java.util.Objects;

/**
 * Phase 4 chain / withdraw settings. mode=manual → staff settles off-server.
 */
public final class ChainConfigs {
    private final String mode;
    private final WithdrawSettings withdraw;
    private final DepositSettings deposit;
    private final boolean trackWithdrawFees;

    public ChainConfigs(String mode, WithdrawSettings withdraw, DepositSettings deposit, boolean trackWithdrawFees) {
        this.mode = mode;
        this.withdraw = withdraw;
        this.deposit = deposit;
        this.trackWithdrawFees = trackWithdrawFees;
    }

    public static ChainConfigs load(JavaPlugin plugin) {
        File file = new File(plugin.getDataFolder(), "chain.yml");
        if (!file.exists()) {
            plugin.saveResource("chain.yml", false);
        }
        FileConfiguration yml = YamlConfiguration.loadConfiguration(file);
        WithdrawSettings withdraw = new WithdrawSettings(
                yml.getBoolean("withdraw.enabled", true),
                yml.getDouble("withdraw.fee-rate", 0.05),
                yml.getDouble("withdraw.pass-fee-rate", 0.03),
                bd(yml, "withdraw.min-amount", "10"),
                yml.getInt("withdraw.cooldown-hours", 24),
                bd(yml, "withdraw.daily-player-cap", "500"),
                bd(yml, "withdraw.daily-server-cap", "5000")
        );
        DepositSettings deposit = new DepositSettings(
                yml.getBoolean("deposit.enabled", true),
                yml.getString(
                        "deposit.instructions",
                        "Deposit is manual: pay off-site, staff credits via /novarig addbal NOVA."
                )
        );
        return new ChainConfigs(
                yml.getString("mode", "manual"),
                withdraw,
                deposit,
                yml.getBoolean("reserve.track-withdraw-fees", true)
        );
    }

    private static BigDecimal bd(FileConfiguration yml, String path, String def) {
        return new BigDecimal(Objects.requireNonNull(yml.getString(path, def)));
    }

    public String mode() {
        return mode;
    }

    public boolean manualMode() {
        return !"automated".equalsIgnoreCase(mode);
    }

    public WithdrawSettings withdraw() {
        return withdraw;
    }

    public DepositSettings deposit() {
        return deposit;
    }

    public boolean trackWithdrawFees() {
        return trackWithdrawFees;
    }

    public record WithdrawSettings(
            boolean enabled,
            double feeRate,
            double passFeeRate,
            BigDecimal minAmount,
            int cooldownHours,
            BigDecimal dailyPlayerCap,
            BigDecimal dailyServerCap
    ) {
    }

    public record DepositSettings(boolean enabled, String instructions) {
    }
}
