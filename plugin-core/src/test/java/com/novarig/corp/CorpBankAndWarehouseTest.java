package com.novarig.corp;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CorpBankAndWarehouseTest {
    @Test
    void createAddsOwnerAndSupportsBankAndWarehouse() {
        InMemoryCorpRepository repo = new InMemoryCorpRepository();
        UUID owner = UUID.randomUUID();
        UUID member = UUID.randomUUID();

        Corporation corp = repo.create("Star Miners", "STAR", owner);
        assertEquals(1, repo.memberCount(corp.id()));
        assertTrue(repo.findByPlayer(owner).isPresent());
        assertTrue(repo.findByTag("star").isPresent());

        repo.addMember(corp.id(), member, "MEMBER");
        assertEquals(2, repo.memberCount(corp.id()));

        repo.setBank(corp.id(), new BigDecimal("150.00000000"));
        assertEquals(0, new BigDecimal("150.00000000").compareTo(repo.findById(corp.id()).orElseThrow().bankBnova()));

        repo.setWarehouseAmount(corp.id(), "lunar_regolith", 64);
        repo.setWarehouseAmount(corp.id(), "photon_shard", 3);
        assertEquals(64, repo.warehouse(corp.id()).get("lunar_regolith"));
        assertEquals(3, repo.warehouse(corp.id()).get("photon_shard"));

        repo.setWarehouseAmount(corp.id(), "photon_shard", 0);
        assertFalseContains(repo, corp.id(), "photon_shard");
    }

    private static void assertFalseContains(InMemoryCorpRepository repo, long corpId, String key) {
        org.junit.jupiter.api.Assertions.assertFalse(repo.warehouse(corpId).containsKey(key));
    }
}
