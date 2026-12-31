package com.toolkit.industry.block;

public enum AccumulatorTier {
    BASIC(100000, 20),
    ADVANCED(500000, 60),
    SUPER(2500000, 150);

    public final int capacity;
    public final int rate;

    AccumulatorTier(int capacity, int rate) {
        this.capacity = capacity;
        this.rate = rate;
    }
}
