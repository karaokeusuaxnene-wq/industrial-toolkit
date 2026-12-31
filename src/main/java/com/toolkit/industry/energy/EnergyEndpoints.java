package com.toolkit.industry.energy;

import net.minecraft.world.level.block.entity.BlockEntity;

/** 统一解析方块实体背后的真实能量端点：结构件代理 → 核心；普通机器 → 自身。 */
public final class EnergyEndpoints {
    private EnergyEndpoints() {
    }

    public static EnergyEndpoint of(BlockEntity be) {
        if (be == null) return null;
        if (be instanceof EnergyEndpointProxy proxy) return proxy.resolveEndpoint();
        return be instanceof EnergyEndpoint ep ? ep : null;
    }
}
