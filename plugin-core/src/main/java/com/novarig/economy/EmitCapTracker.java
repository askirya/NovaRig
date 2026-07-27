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
    private final AtomicReference<BigDecimal> lifetimeEmitted = new AtomicReference<>(BigDecimal.ZERO.setScale(8));

    public EmitCapTracker(BigDecimal playerCapPerHour, BigDecimal serverCapPerHour) {
        this.playerCapPerHour = playerCapPerHour;
        this.serverCapPerHour = serverCapPerHour;
    }

    public BigDecimal playerCapPerHour() {
        return playerCapPerHour;
    }

    public BigDecimal serverCapPerHour() {
        return serverCapPerHour;
    }

    public CapSnapshot snapshot(java.util.UUID playerId, long nowMillis) {
        Window serverW = refresh(server.get(), nowMillis);
        server.set(serverW);
        BigDecimal serverEmitted = serverW.emitted;
        BigDecimal serverRemaining = serverCapPerHour.subtract(serverEmitted).max(BigDecimal.ZERO);
        BigDecimal playerEmitted = BigDecimal.ZERO.setScale(8);
        BigDecimal playerRemaining = playerCapPerHour;
        if (playerId != null) {
            Window pw = players.computeIfAbsent(playerId, id -> Window.fresh());
            Window cur = refresh(pw, nowMillis);
            pw.windowStartMillis = cur.windowStartMillis;
            pw.emitted = cur.emitted;
            playerEmitted = cur.emitted;
            playerRemaining = playerCapPerHour.subtract(cur.emitted).max(BigDecimal.ZERO);
        }
        return new CapSnapshot(
                playerCapPerHour, serverCapPerHour,
                playerEmitted, playerRemaining,
                serverEmitted, serverRemaining,
                lifetimeEmitted.get()
        );
    }

    public record CapSnapshot(
            BigDecimal playerCap,
            BigDecimal serverCap,
            BigDecimal playerEmittedThisHour,
            BigDecimal playerRemaining,
            BigDecimal serverEmittedThisHour,
            BigDecimal serverRemaining,
            BigDecimal lifetimeEmitted
    ) {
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
        lifetimeEmitted.updateAndGet(v -> v.add(afterServer).setScale(8, java.math.RoundingMode.HALF_UP));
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
