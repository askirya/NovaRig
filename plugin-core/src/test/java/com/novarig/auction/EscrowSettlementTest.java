package com.novarig.auction;

import com.novarig.economy.Currency;
import com.novarig.economy.InMemoryWalletRepository;
import com.novarig.economy.LedgerReason;
import com.novarig.economy.LedgerService;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Buy-order escrow settlement without Bukkit: lock → fulfill → refund remainder.
 */
class EscrowSettlementTest {
    @Test
    void escrowLocksBuyerFundsAndPaysSellerOnFulfill() {
        InMemoryWalletRepository wallets = new InMemoryWalletRepository();
        LedgerService ledger = new LedgerService(wallets);
        UUID buyer = UUID.randomUUID();
        UUID seller = UUID.randomUUID();
        wallets.ensurePlayer(buyer, "Buyer");
        wallets.ensurePlayer(seller, "Seller");

        ledger.credit(buyer, Currency.NOVA, new BigDecimal("100"), LedgerReason.ADMIN_ADJUST, "t", "1");

        BigDecimal pricePerUnit = new BigDecimal("10.00");
        int amount = 4;
        BigDecimal escrow = pricePerUnit.multiply(BigDecimal.valueOf(amount)).setScale(8, java.math.RoundingMode.HALF_UP);

        ledger.debit(buyer, Currency.NOVA, escrow, LedgerReason.OTHER, "escrow", "buy-order");
        assertEquals(0, new BigDecimal("60.00000000").compareTo(ledger.getWallet(buyer).nova()));

        InMemoryBuyOrderRepository repo = new InMemoryBuyOrderRepository();
        BuyOrder order = repo.insert(buyer, "lunar_regolith", amount, pricePerUnit, escrow);

        int give = 3;
        BigDecimal pay = pricePerUnit.multiply(BigDecimal.valueOf(give)).setScale(8, java.math.RoundingMode.HALF_UP);
        ledger.credit(seller, Currency.NOVA, pay, LedgerReason.AUCTION_SELL, "escrow", String.valueOf(order.id()));
        int filled = give;
        boolean active = filled < amount;
        BigDecimal escrowLeft = escrow.subtract(pay).max(BigDecimal.ZERO);
        repo.updateFilled(order.id(), filled, active, escrowLeft);

        assertTrue(active);
        assertEquals(0, pay.compareTo(ledger.getWallet(seller).nova()));
        assertEquals(0, escrowLeft.compareTo(new BigDecimal("10.00000000")));

        // Complete remaining unit and refund leftover escrow if any
        BigDecimal pay2 = pricePerUnit;
        ledger.credit(seller, Currency.NOVA, pay2, LedgerReason.AUCTION_SELL, "escrow", String.valueOf(order.id()));
        escrowLeft = escrowLeft.subtract(pay2).max(BigDecimal.ZERO);
        repo.updateFilled(order.id(), amount, false, escrowLeft);
        assertFalse(repo.findActive(order.id()).isPresent());
        assertEquals(0, new BigDecimal("40.00000000").compareTo(ledger.getWallet(seller).nova()));
        assertEquals(0, BigDecimal.ZERO.compareTo(escrowLeft));
    }
}
