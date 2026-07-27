package com.novarig.economy;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Persistence port for wallets and append-only ledger rows.
 * Balance changes must always go through {@link LedgerService}.
 */
public interface WalletRepository {
    void ensurePlayer(UUID playerId, String name);

    Wallet getOrCreateWallet(UUID playerId);

    Optional<Wallet> findWallet(UUID playerId);

    /**
     * Atomically updates wallet balance and inserts a ledger row.
     * Implementations must run both in one transaction.
     */
    LedgerEntry applyBalanceChange(
            UUID playerId,
            Currency currency,
            BigDecimal delta,
            BigDecimal balanceAfter,
            LedgerReason reason,
            String refType,
            String refId
    );

    List<LedgerEntry> recentEntries(UUID playerId, int limit);
}
