package com.toolkit.industry.block;

public enum TankTier {
    SMALL(8000),
    MEDIUM(32000),
    LARGE(128000);

    public final int capacity;

    TankTier(int capacity) {
        this.capacity = capacity;
    }
}
