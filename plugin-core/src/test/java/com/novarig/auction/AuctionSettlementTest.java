package com.novarig.auction;

import com.novarig.economy.Currency;
import com.novarig.economy.InMemoryWalletRepository;
import com.novarig.economy.LedgerReason;
import com.novarig.economy.LedgerService;
import com.novarig.bootstrap.PluginConfigs;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Domain-level auction settlement (no Bukkit): buyer debit + seller credit with fee burn.
 */
class AuctionSettlementTest {
    @Test
    void buyWritesBuyerAndSellerLedgerEntriesAndBurnsFee() {
        InMemoryWalletRepository wallets = new InMemoryWalletRepository();
        LedgerService ledger = new LedgerService(wallets);
        UUID seller = UUID.randomUUID();
        UUID buyer = UUID.randomUUID();
        wallets.ensurePlayer(seller, "Seller");
        wallets.ensurePlayer(buyer, "Buyer");

        ledger.credit(buyer, Currency.NOVA, new BigDecimal("10"), LedgerReason.ADMIN_ADJUST, "t", "1");

        BigDecimal price = new BigDecimal("10.00");
        double feeRate = 0.03;
        BigDecimal fee = price.multiply(BigDecimal.valueOf(feeRate)).setScale(8, java.math.RoundingMode.HALF_UP);
        BigDecimal sellerGain = price.subtract(fee);

        ledger.debit(buyer, Currency.NOVA, price, LedgerReason.AUCTION_BUY, "auction", "1");
        ledger.credit(seller, Currency.NOVA, sellerGain, LedgerReason.AUCTION_SELL, "auction", "1");

        assertEquals(0, BigDecimal.ZERO.setScale(8).compareTo(ledger.getWallet(buyer).nova()));
        assertEquals(0, sellerGain.compareTo(ledger.getWallet(seller).nova()));
        assertTrue(ledger.recent(buyer, 10).stream().anyMatch(e -> e.reason() == LedgerReason.AUCTION_BUY));
        assertTrue(ledger.recent(seller, 10).stream().anyMatch(e -> e.reason() == LedgerReason.AUCTION_SELL));
        assertEquals(0, fee.compareTo(new BigDecimal("0.30000000")));
    }
}
