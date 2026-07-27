package com.novarig.economy;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EmitCapTrackerTest {
    @Test
    void capsPlayerEmission() {
        EmitCapTracker tracker = new EmitCapTracker(new BigDecimal("1.00"), new BigDecimal("100"));
        UUID player = UUID.randomUUID();
        long now = 1_000_000L;

        BigDecimal first = tracker.allow(player, new BigDecimal("0.60"), now);
        BigDecimal second = tracker.allow(player, new BigDecimal("0.60"), now);
        BigDecimal third = tracker.allow(player, new BigDecimal("0.60"), now);

        assertEquals(0, new BigDecimal("0.60000000").compareTo(first));
        assertEquals(0, new BigDecimal("0.40000000").compareTo(second));
        assertEquals(0, BigDecimal.ZERO.setScale(8).compareTo(third));
    }

    @Test
    void serverCapSharedAcrossPlayers() {
        EmitCapTracker tracker = new EmitCapTracker(new BigDecimal("100"), new BigDecimal("1.00"));
        long now = 2_000_000L;
        BigDecimal a = tracker.allow(UUID.randomUUID(), new BigDecimal("0.7"), now);
        BigDecimal b = tracker.allow(UUID.randomUUID(), new BigDecimal("0.7"), now);
        assertEquals(0, new BigDecimal("0.70000000").compareTo(a));
        assertTrue(b.compareTo(new BigDecimal("0.30000000")) == 0);
    }
}
