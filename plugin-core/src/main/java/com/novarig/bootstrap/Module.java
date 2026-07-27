package com.novarig.bootstrap;

/**
 * Lifecycle hook for feature modules. Phase 0 only wires economy/player/admin.
 */
public interface Module {
    String name();

    void onEnable();

    void onDisable();
}
