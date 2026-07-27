package com.novarig.corp;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

public final class InMemoryCorpRepository implements CorpRepository {
    private final Map<Long, Corporation> byId = new ConcurrentHashMap<>();
    private final Map<UUID, Long> memberToCorp = new ConcurrentHashMap<>();
    private final Map<Long, Map<UUID, String>> members = new ConcurrentHashMap<>();
    private final Map<Long, Map<String, Integer>> warehouse = new ConcurrentHashMap<>();
    private final AtomicLong seq = new AtomicLong(1);

    @Override
    public Corporation create(String name, String tag, UUID ownerId) {
        long id = seq.getAndIncrement();
        Corporation corp = new Corporation(id, name, tag, ownerId, BigDecimal.ZERO.setScale(8), 1);
        byId.put(id, corp);
        members.put(id, new ConcurrentHashMap<>());
        warehouse.put(id, new ConcurrentHashMap<>());
        addMember(id, ownerId, "OWNER");
        return corp;
    }

    @Override
    public Optional<Corporation> findById(long id) {
        return Optional.ofNullable(byId.get(id));
    }

    @Override
    public Optional<Corporation> findByPlayer(UUID playerId) {
        Long corpId = memberToCorp.get(playerId);
        return corpId == null ? Optional.empty() : findById(corpId);
    }

    @Override
    public Optional<Corporation> findByTag(String tag) {
        return byId.values().stream().filter(c -> c.tag().equalsIgnoreCase(tag)).findFirst();
    }

    @Override
    public void addMember(long corpId, UUID playerId, String role) {
        members.computeIfAbsent(corpId, id -> new ConcurrentHashMap<>()).put(playerId, role);
        memberToCorp.put(playerId, corpId);
    }

    @Override
    public void removeMember(UUID playerId) {
        Long corpId = memberToCorp.remove(playerId);
        if (corpId != null) {
            Map<UUID, String> map = members.get(corpId);
            if (map != null) {
                map.remove(playerId);
            }
        }
    }

    @Override
    public List<UUID> members(long corpId) {
        Map<UUID, String> map = members.getOrDefault(corpId, Map.of());
        return new ArrayList<>(map.keySet());
    }

    @Override
    public int memberCount(long corpId) {
        return members.getOrDefault(corpId, Map.of()).size();
    }

    @Override
    public void setBank(long corpId, BigDecimal bnova) {
        Corporation c = byId.get(corpId);
        if (c == null) {
            return;
        }
        byId.put(corpId, new Corporation(c.id(), c.name(), c.tag(), c.ownerId(), bnova, c.level()));
    }

    @Override
    public Map<String, Integer> warehouse(long corpId) {
        return new HashMap<>(warehouse.getOrDefault(corpId, Map.of()));
    }

    @Override
    public void setWarehouseAmount(long corpId, String itemKey, int amount) {
        Map<String, Integer> map = warehouse.computeIfAbsent(corpId, id -> new ConcurrentHashMap<>());
        if (amount <= 0) {
            map.remove(itemKey);
        } else {
            map.put(itemKey, amount);
        }
    }
}
