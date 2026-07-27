package com.novarig.economy;

import java.math.BigDecimal;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Sliding-hour emit caps (player + server). Thread-safe enough for scheduler ticks.
 */
public final class EmitCapTracker {
    private final BigDecimal playerCapPerHour;
    private final BigDecimal serverCapPerHour;
    private final Map<java.util.UUID, Window> players = new ConcurrentHashMap<>();
    private final AtomicReference<Window> server = new AtomicReference<>(Window.fresh());

    public EmitCapTracker(BigDecimal playerCapPerHour, BigDecimal serverCapPerHour) {
        this.playerCapPerHour = playerCapPerHour;
        this.serverCapPerHour = serverCapPerHour;
    }

    /**
     * @return allowed portion of requested gross in [0, requested]
     */
    public BigDecimal allow(java.util.UUID playerId, BigDecimal requested, long nowMillis) {
        if (requested.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO.setScale(8);
        }
        BigDecimal afterPlayer = clamp(requested, remaining(players.computeIfAbsent(playerId, id -> Window.fresh()), playerCapPerHour, nowMillis));
        BigDecimal afterServer = clamp(afterPlayer, remaining(server.get(), serverCapPerHour, nowMillis));
        if (afterServer.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO.setScale(8);
        }
        consume(players.get(playerId), afterServer, nowMillis);
        consumeServer(afterServer, nowMillis);
        return afterServer.setScale(8, java.math.RoundingMode.HALF_UP);
    }

    private void consumeServer(BigDecimal amount, long nowMillis) {
        server.updateAndGet(w -> {
            Window cur = refresh(w, nowMillis);
            return new Window(cur.windowStartMillis, cur.emitted.add(amount));
        });
    }

    private static void consume(Window window, BigDecimal amount, long nowMillis) {
        Window cur = refresh(window, nowMillis);
        window.windowStartMillis = cur.windowStartMillis;
        window.emitted = cur.emitted.add(amount);
    }

    private static BigDecimal remaining(Window window, BigDecimal cap, long nowMillis) {
        Window cur = refresh(window, nowMillis);
        window.windowStartMillis = cur.windowStartMillis;
        window.emitted = cur.emitted;
        return cap.subtract(cur.emitted).max(BigDecimal.ZERO);
    }

    private static Window refresh(Window window, long nowMillis) {
        if (nowMillis - window.windowStartMillis >= 3_600_000L) {
            return Window.fresh(nowMillis);
        }
        return window;
    }

    private static BigDecimal clamp(BigDecimal requested, BigDecimal remaining) {
        return requested.min(remaining).max(BigDecimal.ZERO);
    }

    private static final class Window {
        private long windowStartMillis;
        private BigDecimal emitted;

        private Window(long windowStartMillis, BigDecimal emitted) {
            this.windowStartMillis = windowStartMillis;
            this.emitted = emitted;
        }

        static Window fresh() {
            return fresh(System.currentTimeMillis());
        }

        static Window fresh(long now) {
            return new Window(now, BigDecimal.ZERO.setScale(8));
        }
    }
}
