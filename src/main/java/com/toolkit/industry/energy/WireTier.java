package com.toolkit.industry.energy;

/** 电线四档：传导系数、单根容量 EU、每 tick 通过上限 W。 */
public enum WireTier {
    COPPER("copper_wire", 0.6f, 2000, 20),
    GOLD("gold_wire", 0.7f, 4000, 40),
    LOW_RESISTANCE("low_resistance_wire", 0.85f, 8000, 80),
    SUPERCONDUCTOR("superconductor_wire", 1.0f, 16000, 480);

    public final String id;
    public final float loss;
    public final int capacity;
    public final int flow;

    WireTier(String id, float loss, int capacity, int flow) {
        this.id = id;
        this.loss = loss;
        this.capacity = capacity;
        this.flow = flow;
    }
}
