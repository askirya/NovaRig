package com.novarig.chain;

import com.novarig.bootstrap.ChainConfigs;
import com.novarig.economy.Currency;
import com.novarig.economy.InsufficientFundsException;
import com.novarig.economy.LedgerReason;
import com.novarig.economy.LedgerService;
import com.novarig.notify.SystemNotify;
import com.novarig.store.PassService;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Manual withdraw queue: debit ledger now, staff pays off-server, then approve/reject.
 */
public final class WithdrawService {
    private final LedgerService ledger;
    private final PassService pass;
    private final ChainConfigs chain;
    private final SystemNotify notify;
    private final InMemoryWithdrawRepository memory;
    private final PostgresWithdrawRepository postgres;

    public WithdrawService(
            LedgerService ledger,
            PassService pass,
            ChainConfigs chain,
            SystemNotify notify,
            DataSource dataSourceOrNull
    ) {
        this.ledger = ledger;
        this.pass = pass;
        this.chain = chain;
        this.notify = notify;
        if (dataSourceOrNull == null) {
            this.memory = new InMemoryWithdrawRepository();
            this.postgres = null;
        } else {
            this.memory = null;
            this.postgres = new PostgresWithdrawRepository(dataSourceOrNull);
        }
    }

    public boolean request(Player player, BigDecimal amount) {
        ChainConfigs.WithdrawSettings w = chain.withdraw();
        if (!w.enabled()) {
            notify.warn(player, "Withdrawals disabled");
            return false;
        }
        if (amount.compareTo(w.minAmount()) < 0) {
            notify.warn(player, "Minimum withdraw " + w.minAmount().toPlainString() + " NOVA");
            return false;
        }
        Instant dayAgo = Instant.now().minus(1, ChronoUnit.DAYS);
        BigDecimal playerDay = sumPlayer(player.getUniqueId(), dayAgo);
        if (playerDay.add(amount).compareTo(w.dailyPlayerCap()) > 0) {
            notify.warn(player, "Daily player withdraw cap " + w.dailyPlayerCap().toPlainString());
            return false;
        }
        BigDecimal serverDay = sumServer(dayAgo);
        if (serverDay.add(amount).compareTo(w.dailyServerCap()) > 0) {
            notify.warn(player, "Daily server withdraw cap reached");
            return false;
        }
        Instant cooldownSince = Instant.now().minus(w.cooldownHours(), ChronoUnit.HOURS);
        boolean recentPendingOrApproved = listPlayer(player.getUniqueId(), 5).stream()
                .anyMatch(r -> !r.createdAt().isBefore(cooldownSince)
                        && (r.status() == WithdrawRequest.Status.PENDING || r.status() == WithdrawRequest.Status.APPROVED));
        if (recentPendingOrApproved && w.cooldownHours() > 0) {
            // allow multiple only if last was rejected/cancelled; block if pending exists
            boolean hasPending = listPlayer(player.getUniqueId(), 20).stream()
                    .anyMatch(r -> r.status() == WithdrawRequest.Status.PENDING);
            if (hasPending) {
                notify.warn(player, "You already have a pending withdraw request");
                return false;
            }
            boolean recentApproved = listPlayer(player.getUniqueId(), 5).stream()
                    .anyMatch(r -> r.status() == WithdrawRequest.Status.APPROVED && !r.createdAt().isBefore(cooldownSince));
            if (recentApproved) {
                notify.warn(player, "Withdraw cooldown " + w.cooldownHours() + "h");
                return false;
            }
        }

        double feeRate = pass.hasPass(player.getUniqueId()) ? w.passFeeRate() : w.feeRate();
        BigDecimal fee = amount.multiply(BigDecimal.valueOf(feeRate)).setScale(8, RoundingMode.HALF_UP);
        BigDecimal net = amount.subtract(fee);
        if (net.compareTo(BigDecimal.ZERO) <= 0) {
            notify.warn(player, "Amount too small after fee");
            return false;
        }
        try {
            ledger.debit(player.getUniqueId(), Currency.NOVA, amount, LedgerReason.WITHDRAW, "withdraw", "request");
        } catch (InsufficientFundsException e) {
            notify.warn(player, "Need " + amount.toPlainString() + " NOVA");
            return false;
        }
        // Gross debited from ledger. Fee is burned (not re-credited); net is what staff pays off-server.
        if (chain.trackWithdrawFees() && fee.compareTo(BigDecimal.ZERO) > 0) {
            addReserve(fee);
        }
        WithdrawRequest req = memory != null
                ? memory.insert(player.getUniqueId(), amount, fee, net)
                : postgres.insert(player.getUniqueId(), amount, fee, net);
        notify.info(player, "Withdraw #" + req.id() + " queued • gross " + amount.toPlainString()
                + " • fee " + fee.toPlainString() + " • net " + net.toPlainString() + " NOVA");
        notify.info(player, "Mode: MANUAL — staff pays off-server, then approves. /withdraw status");
        Bukkit.getOnlinePlayers().stream()
                .filter(p -> p.hasPermission("novarig.admin"))
                .forEach(admin -> notify.warn(admin, "New withdraw #" + req.id() + " from " + player.getName()
                        + " net " + net.toPlainString()));
        return true;
    }

    public boolean approve(CommandSender admin, long id, String note) {
        Optional<WithdrawRequest> opt = find(id);
        if (opt.isEmpty() || opt.get().status() != WithdrawRequest.Status.PENDING) {
            admin.sendMessage("Request not found or not pending");
            return false;
        }
        UUID by = admin instanceof Player p ? p.getUniqueId() : null;
        boolean ok = memory != null
                ? memory.updateStatus(id, WithdrawRequest.Status.APPROVED, by, note)
                : postgres.updateStatus(id, WithdrawRequest.Status.APPROVED, by, note);
        if (!ok) {
            admin.sendMessage("Failed to approve");
            return false;
        }
        WithdrawRequest req = opt.get();
        admin.sendMessage("Approved #" + id + " — send " + req.netNova().toPlainString()
                + " NOVA off-server to player, then mark done in your ops sheet.");
        Player player = Bukkit.getPlayer(req.playerId());
        if (player != null) {
            notify.info(player, "Withdraw #" + id + " APPROVED • net " + req.netNova().toPlainString()
                    + " (manual payout)");
        }
        return true;
    }

    public boolean reject(CommandSender admin, long id, String note) {
        Optional<WithdrawRequest> opt = find(id);
        if (opt.isEmpty() || opt.get().status() != WithdrawRequest.Status.PENDING) {
            admin.sendMessage("Request not found or not pending");
            return false;
        }
        WithdrawRequest req = opt.get();
        UUID by = admin instanceof Player p ? p.getUniqueId() : null;
        boolean ok = memory != null
                ? memory.updateStatus(id, WithdrawRequest.Status.REJECTED, by, note)
                : postgres.updateStatus(id, WithdrawRequest.Status.REJECTED, by, note);
        if (!ok) {
            admin.sendMessage("Failed to reject");
            return false;
        }
        ledger.credit(req.playerId(), Currency.NOVA, req.amountNova(), LedgerReason.WITHDRAW, "withdraw", "reject-refund");
        if (chain.trackWithdrawFees() && req.feeNova().signum() > 0) {
            // fee was tracked but never left as separate ledger burn beyond debit; reverse reserve tracking only
            addReserve(req.feeNova().negate());
        }
        admin.sendMessage("Rejected #" + id + " — refunded " + req.amountNova().toPlainString() + " NOVA");
        Player player = Bukkit.getPlayer(req.playerId());
        if (player != null) {
            notify.warn(player, "Withdraw #" + id + " REJECTED — NOVA refunded"
                    + (note == null || note.isBlank() ? "" : " (" + note + ")"));
        }
        return true;
    }

    public boolean cancel(Player player, long id) {
        Optional<WithdrawRequest> opt = find(id);
        if (opt.isEmpty() || !opt.get().playerId().equals(player.getUniqueId())
                || opt.get().status() != WithdrawRequest.Status.PENDING) {
            notify.warn(player, "Pending request not found");
            return false;
        }
        WithdrawRequest req = opt.get();
        boolean ok = memory != null
                ? memory.updateStatus(id, WithdrawRequest.Status.CANCELLED, player.getUniqueId(), "player cancel")
                : postgres.updateStatus(id, WithdrawRequest.Status.CANCELLED, player.getUniqueId(), "player cancel");
        if (!ok) {
            return false;
        }
        ledger.credit(player.getUniqueId(), Currency.NOVA, req.amountNova(), LedgerReason.WITHDRAW, "withdraw", "cancel-refund");
        if (chain.trackWithdrawFees() && req.feeNova().signum() > 0) {
            addReserve(req.feeNova().negate());
        }
        notify.info(player, "Withdraw #" + id + " cancelled — refunded");
        return true;
    }

    public List<WithdrawRequest> listPending(int limit) {
        return memory != null
                ? memory.listByStatus(WithdrawRequest.Status.PENDING, limit)
                : postgres.listByStatus(WithdrawRequest.Status.PENDING, limit);
    }

    public List<WithdrawRequest> listPlayer(UUID playerId, int limit) {
        return memory != null ? memory.listByPlayer(playerId, limit) : postgres.listByPlayer(playerId, limit);
    }

    public Optional<WithdrawRequest> find(long id) {
        return memory != null ? memory.find(id) : postgres.find(id);
    }

    public BigDecimal reserveBalance() {
        return memory != null ? memory.reserveBalance() : postgres.reserveBalance();
    }

    public void showDepositHelp(Player player) {
        if (!chain.deposit().enabled()) {
            notify.warn(player, "Deposits disabled");
            return;
        }
        notify.info(player, "DEPOSIT (manual)");
        player.sendMessage("  " + chain.deposit().instructions());
        player.sendMessage("  Mode: " + chain.mode() + " — no on-chain watcher yet");
    }

    private BigDecimal sumPlayer(UUID playerId, Instant since) {
        if (memory != null) {
            return memory.sumNetSince(playerId, since, WithdrawRequest.Status.PENDING, WithdrawRequest.Status.APPROVED);
        }
        return postgres.sumAmountSince(playerId, since, WithdrawRequest.Status.PENDING, WithdrawRequest.Status.APPROVED);
    }

    private BigDecimal sumServer(Instant since) {
        if (memory != null) {
            return memory.sumServerNetSince(since, WithdrawRequest.Status.PENDING, WithdrawRequest.Status.APPROVED);
        }
        return postgres.sumAmountSince(null, since, WithdrawRequest.Status.PENDING, WithdrawRequest.Status.APPROVED);
    }

    private void addReserve(BigDecimal amount) {
        if (memory != null) {
            memory.addReserve(amount);
        } else {
            postgres.addReserve(amount);
        }
    }
}
