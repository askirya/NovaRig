package com.novarig.corp;

import java.math.BigDecimal;
import java.util.UUID;

public final class Corporation {
    private final long id;
    private final String name;
    private final String tag;
    private final UUID ownerId;
    private final BigDecimal bankBnova;
    private final int level;

    public Corporation(long id, String name, String tag, UUID ownerId, BigDecimal bankBnova, int level) {
        this.id = id;
        this.name = name;
        this.tag = tag;
        this.ownerId = ownerId;
        this.bankBnova = bankBnova;
        this.level = level;
    }

    public long id() {
        return id;
    }

    public String name() {
        return name;
    }

    public String tag() {
        return tag;
    }

    public UUID ownerId() {
        return ownerId;
    }

    public BigDecimal bankBnova() {
        return bankBnova;
    }

    public int level() {
        return level;
    }
}
