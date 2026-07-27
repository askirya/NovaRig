package com.novarig.auction;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

public final class InMemoryBuyOrderRepository {
    private final Map<Long, BuyOrder> byId = new ConcurrentHashMap<>();
    private final AtomicLong seq = new AtomicLong(1);

    public BuyOrder insert(UUID buyerId, String itemKey, int amount, BigDecimal pricePerUnit, BigDecimal escrow) {
        long id = seq.getAndIncrement();
        BuyOrder order = new BuyOrder(id, buyerId, itemKey, amount, pricePerUnit, escrow, 0, true, Instant.now());
        byId.put(id, order);
        return order;
    }

    public Optional<BuyOrder> findActive(long id) {
        return Optional.ofNullable(byId.get(id)).filter(BuyOrder::active);
    }

    public List<BuyOrder> listActive(int limit) {
        return byId.values().stream().filter(BuyOrder::active).limit(limit).toList();
    }

    public void updateFilled(long id, int filled, boolean active, BigDecimal escrowLeft) {
        BuyOrder o = byId.get(id);
        if (o == null) {
            return;
        }
        byId.put(id, new BuyOrder(
                o.id(), o.buyerId(), o.itemKey(), o.amount(), o.pricePerUnit(),
                escrowLeft, filled, active, o.createdAt()
        ));
    }

    public void deactivate(long id) {
        findActive(id).ifPresent(o -> updateFilled(id, o.filled(), false, o.escrowNova()));
    }
}
