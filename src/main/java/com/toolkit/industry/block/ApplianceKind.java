package com.toolkit.industry.block;

public enum ApplianceKind {
    BREAD_MAKER("bread_maker", 4, 80),
    ELECTRIC_OVEN("electric_oven", 6, 100),
    SMALL_CRUSHER("small_crusher", 5, 60);

    public final String id;
    public final int power;
    public final int time;

    ApplianceKind(String id, int power, int time) {
        this.id = id;
        this.power = power;
        this.time = time;
    }
}
