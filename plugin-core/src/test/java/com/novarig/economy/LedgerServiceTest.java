package com.novarig.economy;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LedgerServiceTest {
    private LedgerService ledger;
    private UUID player;

    @BeforeEach
    void setUp() {
        InMemoryWalletRepository repo = new InMemoryWalletRepository();
        ledger = new LedgerService(repo);
        player = UUID.randomUUID();
        repo.ensurePlayer(player, "Tester");
    }

    @Test
    void creditIncreasesBalanceAndWritesLedger() {
        ledger.credit(player, Currency.NOVA, new BigDecimal("12.5"), LedgerReason.ADMIN_ADJUST, "test", "1");

        Wallet wallet = ledger.getWallet(player);
        assertEquals(0, new BigDecimal("12.50000000").compareTo(wallet.nova()));
        assertEquals(1, ledger.recent(player, 10).size());
        assertEquals(0, new BigDecimal("12.5").compareTo(ledger.recent(player, 1).getFirst().amount()));
    }

    @Test
    void debitRequiresSufficientFunds() {
        ledger.credit(player, Currency.BNOVA, new BigDecimal("10"), LedgerReason.ADMIN_ADJUST, "test", "2");

        assertThrows(
                InsufficientFundsException.class,
                () -> ledger.debit(player, Currency.BNOVA, new BigDecimal("11"), LedgerReason.REPAIR, "test", "3")
        );

        assertEquals(0, new BigDecimal("10.00000000").compareTo(ledger.getWallet(player).bnova()));
    }

    @Test
    void debitReducesBalanceWithNegativeLedgerAmount() {
        ledger.credit(player, Currency.NOVA, new BigDecimal("100"), LedgerReason.DEPOSIT, "test", "4");
        LedgerEntry entry = ledger.debit(
                player, Currency.NOVA, new BigDecimal("40"), LedgerReason.AUCTION_BUY, "auction", "lot-1"
        );

        assertTrue(entry.amount().compareTo(BigDecimal.ZERO) < 0);
        assertEquals(0, new BigDecimal("60.00000000").compareTo(ledger.getWallet(player).nova()));
        assertEquals(LedgerReason.AUCTION_BUY, entry.reason());
    }

    @Test
    void rejectsNonPositiveAmounts() {
        assertThrows(
                IllegalArgumentException.class,
                () -> ledger.credit(player, Currency.AC, BigDecimal.ZERO, LedgerReason.OTHER, null, null)
        );
        assertThrows(
                IllegalArgumentException.class,
                () -> ledger.debit(player, Currency.AC, new BigDecimal("-1"), LedgerReason.OTHER, null, null)
        );
    }

    @Test
    void currenciesAreIsolated() {
        ledger.credit(player, Currency.NOVA, new BigDecimal("5"), LedgerReason.ADMIN_ADJUST, "t", "a");
        ledger.credit(player, Currency.BNOVA, new BigDecimal("7"), LedgerReason.ADMIN_ADJUST, "t", "b");
        ledger.credit(player, Currency.AC, new BigDecimal("9"), LedgerReason.ADMIN_ADJUST, "t", "c");

        Wallet wallet = ledger.getWallet(player);
        assertEquals(0, new BigDecimal("5.00000000").compareTo(wallet.nova()));
        assertEquals(0, new BigDecimal("7.00000000").compareTo(wallet.bnova()));
        assertEquals(0, new BigDecimal("9.00000000").compareTo(wallet.ac()));
    }
}
