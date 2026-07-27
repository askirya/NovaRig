package com.novarig.auction;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Newbie NPC exchanger daily limits (in-memory per session day key; Postgres-backed optional later).
 */
public final class NpcExchangeService {
    private final Map<String, Integer> used = new HashMap<>();
    private final BigDecimal pricePerRegolith;
    private final int dailyLimit;

    public NpcExchangeService(BigDecimal pricePerRegolith, int dailyLimit) {
        this.pricePerRegolith = pricePerRegolith;
        this.dailyLimit = dailyLimit;
    }

    public int remaining(UUID playerId) {
        String key = dayKey(playerId);
        return Math.max(0, dailyLimit - used.getOrDefault(key, 0));
    }

    public int consume(UUID playerId, int amount) {
        String key = dayKey(playerId);
        int have = used.getOrDefault(key, 0);
        int can = Math.min(amount, Math.max(0, dailyLimit - have));
        used.put(key, have + can);
        return can;
    }

    public BigDecimal pricePerRegolith() {
        return pricePerRegolith;
    }

    private static String dayKey(UUID playerId) {
        return playerId + "|" + java.time.LocalDate.now(java.time.ZoneOffset.UTC);
    }
}
