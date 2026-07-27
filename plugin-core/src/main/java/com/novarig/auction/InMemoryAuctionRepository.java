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

public final class InMemoryAuctionRepository implements AuctionRepository {
    private final Map<Long, AuctionListing> byId = new ConcurrentHashMap<>();
    private final AtomicLong seq = new AtomicLong(1);

    @Override
    public AuctionListing insert(UUID sellerId, String itemKey, int amount, BigDecimal priceNova) {
        long id = seq.getAndIncrement();
        AuctionListing listing = new AuctionListing(id, sellerId, itemKey, amount, priceNova, Instant.now(), true);
        byId.put(id, listing);
        return listing;
    }

    @Override
    public Optional<AuctionListing> findActive(long id) {
        return Optional.ofNullable(byId.get(id)).filter(AuctionListing::active);
    }

    @Override
    public List<AuctionListing> listActive(int limit) {
        return byId.values().stream().filter(AuctionListing::active).limit(limit).toList();
    }

    @Override
    public int countActiveBySeller(UUID sellerId) {
        return (int) byId.values().stream().filter(l -> l.active() && l.sellerId().equals(sellerId)).count();
    }

    @Override
    public void deactivate(long id) {
        AuctionListing listing = byId.get(id);
        if (listing == null) {
            return;
        }
        byId.put(id, new AuctionListing(
                listing.id(), listing.sellerId(), listing.itemKey(), listing.amount(),
                listing.priceNova(), listing.createdAt(), false
        ));
    }
}
