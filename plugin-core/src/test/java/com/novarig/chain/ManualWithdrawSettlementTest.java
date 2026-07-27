package com.novarig.chain;

import com.novarig.economy.Currency;
import com.novarig.economy.InMemoryWalletRepository;
import com.novarig.economy.LedgerReason;
import com.novarig.economy.LedgerService;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Manual withdraw: debit gross, fee tracked in reserve, reject refunds gross.
 */
class ManualWithdrawSettlementTest {
    @Test
    void requestDebitsGrossAndTracksFeeInReserve() {
        InMemoryWalletRepository wallets = new InMemoryWalletRepository();
        LedgerService ledger = new LedgerService(wallets);
        UUID player = UUID.randomUUID();
        wallets.ensurePlayer(player, "Miner");
        ledger.credit(player, Currency.NOVA, new BigDecimal("100"), LedgerReason.ADMIN_ADJUST, "t", "1");

        InMemoryWithdrawRepository repo = new InMemoryWithdrawRepository();
        BigDecimal amount = new BigDecimal("40.00000000");
        double feeRate = 0.05;
        BigDecimal fee = amount.multiply(BigDecimal.valueOf(feeRate)).setScale(8, java.math.RoundingMode.HALF_UP);
        BigDecimal net = amount.subtract(fee);

        ledger.debit(player, Currency.NOVA, amount, LedgerReason.WITHDRAW, "withdraw", "request");
        repo.addReserve(fee);
        WithdrawRequest req = repo.insert(player, amount, fee, net);

        assertEquals(0, new BigDecimal("60.00000000").compareTo(ledger.getWallet(player).nova()));
        assertEquals(0, fee.compareTo(repo.reserveBalance()));
        assertEquals(WithdrawRequest.Status.PENDING, req.status());
        assertEquals(0, net.compareTo(new BigDecimal("38.00000000")));
    }

    @Test
    void rejectRefundsGrossAndClearsReserveFee() {
        InMemoryWalletRepository wallets = new InMemoryWalletRepository();
        LedgerService ledger = new LedgerService(wallets);
        UUID player = UUID.randomUUID();
        wallets.ensurePlayer(player, "Miner");
        ledger.credit(player, Currency.NOVA, new BigDecimal("100"), LedgerReason.ADMIN_ADJUST, "t", "1");

        InMemoryWithdrawRepository repo = new InMemoryWithdrawRepository();
        BigDecimal amount = new BigDecimal("20.00000000");
        BigDecimal fee = new BigDecimal("1.00000000");
        BigDecimal net = new BigDecimal("19.00000000");
        ledger.debit(player, Currency.NOVA, amount, LedgerReason.WITHDRAW, "withdraw", "request");
        repo.addReserve(fee);
        WithdrawRequest req = repo.insert(player, amount, fee, net);

        assertTrue(repo.updateStatus(req.id(), WithdrawRequest.Status.REJECTED, null, "test"));
        ledger.credit(player, Currency.NOVA, amount, LedgerReason.WITHDRAW, "withdraw", "reject-refund");
        repo.addReserve(fee.negate());

        assertEquals(0, new BigDecimal("100.00000000").compareTo(ledger.getWallet(player).nova()));
        assertEquals(0, BigDecimal.ZERO.compareTo(repo.reserveBalance()));
    }
}
