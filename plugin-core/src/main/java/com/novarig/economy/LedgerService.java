package com.novarig.economy;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Single write path for all currency mutations.
 */
public final class LedgerService {
    private final WalletRepository repository;

    public LedgerService(WalletRepository repository) {
        this.repository = Objects.requireNonNull(repository, "repository");
    }

    public Wallet getWallet(UUID playerId) {
        return repository.getOrCreateWallet(playerId);
    }

    public LedgerEntry credit(
            UUID playerId,
            Currency currency,
            BigDecimal amount,
            LedgerReason reason,
            String refType,
            String refId
    ) {
        requirePositive(amount);
        Wallet wallet = repository.getOrCreateWallet(playerId);
        BigDecimal after = wallet.balance(currency).add(amount);
        return repository.applyBalanceChange(playerId, currency, amount, after, reason, refType, refId);
    }

    public LedgerEntry debit(
            UUID playerId,
            Currency currency,
            BigDecimal amount,
            LedgerReason reason,
            String refType,
            String refId
    ) {
        requirePositive(amount);
        Wallet wallet = repository.getOrCreateWallet(playerId);
        BigDecimal current = wallet.balance(currency);
        if (current.compareTo(amount) < 0) {
            throw new InsufficientFundsException(
                    currency,
                    "need " + amount.toPlainString() + ", have " + current.toPlainString()
            );
        }
        BigDecimal after = current.subtract(amount);
        return repository.applyBalanceChange(playerId, currency, amount.negate(), after, reason, refType, refId);
    }

    public List<LedgerEntry> recent(UUID playerId, int limit) {
        return repository.recentEntries(playerId, limit);
    }

    private static void requirePositive(BigDecimal amount) {
        Objects.requireNonNull(amount, "amount");
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("amount must be > 0");
        }
    }
}
