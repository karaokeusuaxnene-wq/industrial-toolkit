package com.toolkit.industry.block;

/** 物流管道三级：每秒搬运单位数（1 单位 = 1 个物品 或 200 mB 流体），travelTicks 为外观上物品穿过一格所需 tick。 */
public enum PipeTier {
    BASIC("logistics_pipe", 1, 10),
    FAST("high_speed_logistics_pipe", 2, 7),
    ULTRA("ultra_speed_logistics_pipe", 3, 5);

    public final String id;
    public final int unitsPerSecond;
    public final int travelTicks;

    PipeTier(String id, int unitsPerSecond, int travelTicks) {
        this.id = id;
        this.unitsPerSecond = unitsPerSecond;
        this.travelTicks = travelTicks;
    }
}
