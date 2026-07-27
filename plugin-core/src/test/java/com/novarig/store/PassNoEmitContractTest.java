package com.novarig.store;

import com.novarig.bootstrap.SeasonConfigs;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Contract: Pass config is QoL-only — no emit / hashrate / multiplier fields.
 * (PassService itself depends on Bukkit Player; settings are the durable contract.)
 */
class PassNoEmitContractTest {
    @Test
    void passSettingsDoNotCarryEmitFields() {
        Set<String> components = Arrays.stream(SeasonConfigs.PassSettings.class.getRecordComponents())
                .map(c -> c.getName().toLowerCase())
                .collect(Collectors.toSet());
        assertFalse(components.stream().anyMatch(n -> n.contains("emit") || n.contains("hash") || n.contains("multi")));
        assertTrue(components.contains("autoscollect"));
        assertTrue(components.contains("extraauctionslots"));
        assertTrue(components.contains("freerepairdaily"));
        assertEquals(6, components.size());
    }
}
