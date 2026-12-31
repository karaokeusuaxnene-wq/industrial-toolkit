package com.toolkit.industry.block;

import com.mojang.serialization.MapCodec;

import net.minecraft.world.level.block.Block;

/** 数字采矿机发光面板（无状态满格方块）。单独成类是为了结构校验时能按类型判断。 */
public class DigitalMiningPanelBlock extends Block {
    public DigitalMiningPanelBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return simpleCodec(DigitalMiningPanelBlock::new);
    }
}
