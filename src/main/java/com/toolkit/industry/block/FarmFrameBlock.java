package com.toolkit.industry.block;

import com.mojang.serialization.MapCodec;

import net.minecraft.world.level.block.Block;

/** 农机机架：与 1 个农机核心拼成水平 2×2 才生效。 */
public class FarmFrameBlock extends Block {
    public FarmFrameBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return simpleCodec(FarmFrameBlock::new);
    }
}
