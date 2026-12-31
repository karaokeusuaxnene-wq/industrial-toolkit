package com.toolkit.industry.energy;

/**
 * 多方块结构件代理：结构件自己的方块实体不做能量逻辑，统一转发到核心方块实体。
 * 解析入口见 {@link EnergyEndpoints#of(net.minecraft.world.level.block.entity.BlockEntity)}。
 */
public interface EnergyEndpointProxy {
    /** 返回真正负责收/放电的端点；结构不存在 / 非服务端时返回 null。 */
    EnergyEndpoint resolveEndpoint();
}
