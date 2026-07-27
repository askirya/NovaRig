package com.novarig.auction;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AuctionRepository {
    AuctionListing insert(UUID sellerId, String itemKey, int amount, BigDecimal priceNova);

    Optional<AuctionListing> findActive(long id);

    List<AuctionListing> listActive(int limit);

    int countActiveBySeller(UUID sellerId);

    void deactivate(long id);
}
