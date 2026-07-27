package com.novarig.economy;

/**
 * Why a ledger row was written. Extend as features land; never reuse meanings.
 */
public enum LedgerReason {
    PLAYER_CREATE,
    ADMIN_ADJUST,
    GENERATOR_TICK,
    GENERATOR_COLLECT,
    AUCTION_BUY,
    AUCTION_SELL,
    AUCTION_FEE,
    REPAIR,
    ISLAND_EXPAND,
    WITHDRAW_FEE,
    DEPOSIT,
    WITHDRAW,
    NPC_EXCHANGE,
    OTHER
}
