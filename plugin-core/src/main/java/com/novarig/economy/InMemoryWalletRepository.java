package com.novarig.economy;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Thread-safe in-memory repository for unit tests and offline smoke.
 */
public final class InMemoryWalletRepository implements WalletRepository {
    private final Map<UUID, String> players = new ConcurrentHashMap<>();
    private final Map<UUID, Wallet> wallets = new ConcurrentHashMap<>();
    private final List<LedgerEntry> entries = new ArrayList<>();
    private final AtomicLong seq = new AtomicLong(1);
    private final Object lock = new Object();

    @Override
    public void ensurePlayer(UUID playerId, String name) {
        players.put(playerId, name);
        wallets.computeIfAbsent(playerId, Wallet::zero);
    }

    @Override
    public Wallet getOrCreateWallet(UUID playerId) {
        return wallets.computeIfAbsent(playerId, Wallet::zero);
    }

    @Override
    public Optional<Wallet> findWallet(UUID playerId) {
        return Optional.ofNullable(wallets.get(playerId));
    }

    @Override
    public LedgerEntry applyBalanceChange(
            UUID playerId,
            Currency currency,
            BigDecimal delta,
            BigDecimal balanceAfter,
            LedgerReason reason,
            String refType,
            String refId
    ) {
        synchronized (lock) {
            Wallet current = getOrCreateWallet(playerId);
            wallets.put(playerId, current.withBalance(currency, balanceAfter));
            LedgerEntry entry = new LedgerEntry(
                    seq.getAndIncrement(),
                    playerId,
                    currency,
                    delta,
                    balanceAfter,
                    reason,
                    refType,
                    refId,
                    Instant.now()
            );
            entries.add(entry);
            return entry;
        }
    }

    @Override
    public List<LedgerEntry> recentEntries(UUID playerId, int limit) {
        synchronized (lock) {
            return entries.stream()
                    .filter(e -> e.playerId().equals(playerId))
                    .sorted(Comparator.comparing(LedgerEntry::id).reversed())
                    .limit(Math.max(0, limit))
                    .toList();
        }
    }
}
