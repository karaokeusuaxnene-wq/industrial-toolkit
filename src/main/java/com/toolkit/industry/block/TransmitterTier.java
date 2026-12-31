package com.toolkit.industry.block;

public enum TransmitterTier {
    BASIC(8, 0.30f, 20),
    ADVANCED(16, 0.15f, 60),
    HIGH_FREQ(32, 0.05f, 150);

    public final int radius;
    public final float loss;
    public final int power;

    TransmitterTier(int radius, float loss, int power) {
        this.radius = radius;
        this.loss = loss;
        this.power = power;
    }
}
