package com.novarig.corp;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public interface CorpRepository {
    Corporation create(String name, String tag, UUID ownerId);

    Optional<Corporation> findById(long id);

    Optional<Corporation> findByPlayer(UUID playerId);

    Optional<Corporation> findByTag(String tag);

    void addMember(long corpId, UUID playerId, String role);

    void removeMember(UUID playerId);

    List<UUID> members(long corpId);

    int memberCount(long corpId);

    void setBank(long corpId, BigDecimal bnova);

    Map<String, Integer> warehouse(long corpId);

    void setWarehouseAmount(long corpId, String itemKey, int amount);
}
