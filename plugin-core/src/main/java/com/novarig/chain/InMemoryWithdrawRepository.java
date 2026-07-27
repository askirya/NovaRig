package com.novarig.chain;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;

public final class InMemoryWithdrawRepository {
    private final Map<Long, WithdrawRequest> byId = new ConcurrentHashMap<>();
    private final AtomicLong seq = new AtomicLong(1);
    private final AtomicReference<BigDecimal> reserve = new AtomicReference<>(BigDecimal.ZERO.setScale(8));

    public WithdrawRequest insert(UUID playerId, BigDecimal amount, BigDecimal fee, BigDecimal net) {
        long id = seq.getAndIncrement();
        WithdrawRequest req = new WithdrawRequest(
                id, playerId, amount, fee, net, WithdrawRequest.Status.PENDING,
                Instant.now(), null, null, null
        );
        byId.put(id, req);
        return req;
    }

    public Optional<WithdrawRequest> find(long id) {
        return Optional.ofNullable(byId.get(id));
    }

    public List<WithdrawRequest> listByStatus(WithdrawRequest.Status status, int limit) {
        return byId.values().stream()
                .filter(r -> r.status() == status)
                .sorted((a, b) -> a.createdAt().compareTo(b.createdAt()))
                .limit(limit)
                .toList();
    }

    public List<WithdrawRequest> listByPlayer(UUID playerId, int limit) {
        return byId.values().stream()
                .filter(r -> r.playerId().equals(playerId))
                .sorted((a, b) -> b.createdAt().compareTo(a.createdAt()))
                .limit(limit)
                .toList();
    }

    public boolean updateStatus(long id, WithdrawRequest.Status status, UUID by, String note) {
        WithdrawRequest cur = byId.get(id);
        if (cur == null || cur.status() != WithdrawRequest.Status.PENDING) {
            return false;
        }
        byId.put(id, new WithdrawRequest(
                cur.id(), cur.playerId(), cur.amountNova(), cur.feeNova(), cur.netNova(),
                status, cur.createdAt(), Instant.now(), by, note
        ));
        return true;
    }

    public BigDecimal sumNetSince(UUID playerId, Instant since, WithdrawRequest.Status... statuses) {
        java.util.Set<WithdrawRequest.Status> set = java.util.EnumSet.noneOf(WithdrawRequest.Status.class);
        for (WithdrawRequest.Status s : statuses) {
            set.add(s);
        }
        return byId.values().stream()
                .filter(r -> r.playerId().equals(playerId))
                .filter(r -> set.contains(r.status()))
                .filter(r -> !r.createdAt().isBefore(since))
                .map(WithdrawRequest::amountNova)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(8, java.math.RoundingMode.HALF_UP);
    }

    public BigDecimal sumServerNetSince(Instant since, WithdrawRequest.Status... statuses) {
        java.util.Set<WithdrawRequest.Status> set = java.util.EnumSet.noneOf(WithdrawRequest.Status.class);
        for (WithdrawRequest.Status s : statuses) {
            set.add(s);
        }
        return byId.values().stream()
                .filter(r -> set.contains(r.status()))
                .filter(r -> !r.createdAt().isBefore(since))
                .map(WithdrawRequest::amountNova)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(8, java.math.RoundingMode.HALF_UP);
    }

    public void addReserve(BigDecimal amount) {
        reserve.updateAndGet(cur -> cur.add(amount).max(BigDecimal.ZERO).setScale(8, java.math.RoundingMode.HALF_UP));
    }

    public BigDecimal reserveBalance() {
        return reserve.get();
    }

    public Optional<WithdrawRequest> findPending(long id) {
        return find(id).filter(r -> r.status() == WithdrawRequest.Status.PENDING);
    }

    public List<WithdrawRequest> allPending() {
        return new ArrayList<>(listByStatus(WithdrawRequest.Status.PENDING, 100));
    }
}
