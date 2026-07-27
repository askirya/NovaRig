package com.novarig.economy;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

class WalletTest {
    @Test
    void withBalanceOnlyChangesRequestedCurrency() {
        UUID id = UUID.randomUUID();
        Wallet wallet = Wallet.zero(id)
                .withBalance(Currency.NOVA, new BigDecimal("1.23"))
                .withBalance(Currency.BNOVA, new BigDecimal("4.56"));

        assertEquals(0, new BigDecimal("1.23000000").compareTo(wallet.nova()));
        assertEquals(0, new BigDecimal("4.56000000").compareTo(wallet.bnova()));
        assertEquals(0, BigDecimal.ZERO.setScale(8).compareTo(wallet.ac()));
        assertEquals(id, wallet.playerId());
    }
}
