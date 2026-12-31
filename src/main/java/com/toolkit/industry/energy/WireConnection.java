package com.toolkit.industry.energy;

import net.minecraft.util.StringRepresentable;

/** 电线某一面上的连接状态，决定该方向是否伸出线缆 / 机械接头。 */
public enum WireConnection implements StringRepresentable {
    /** 没有连接：不伸出任何东西。 */
    NONE("none"),
    /** 连接另一根电线：细线缆延伸过去。 */
    WIRE("wire"),
    /** 连接一台机器（能量端点）：细线缆 + 机械接头。 */
    MACHINE("machine");

    private final String name;

    WireConnection(String name) {
        this.name = name;
    }

    @Override
    public String getSerializedName() {
        return name;
    }
}
