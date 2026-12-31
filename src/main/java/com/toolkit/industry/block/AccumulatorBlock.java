package com.toolkit.industry.block;

import com.mojang.serialization.MapCodec;
import com.toolkit.industry.ModBlockEntities;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

public class AccumulatorBlock extends Block implements EntityBlock {
    public final AccumulatorTier tier;

    public AccumulatorBlock(AccumulatorTier tier, Properties properties) {
        super(properties);
        this.tier = tier;
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return simpleCodec(p -> new AccumulatorBlock(tier, p));
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof AccumulatorBlockEntity be && player instanceof ServerPlayer sp) {
            sp.openMenu(be);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, net.minecraft.core.Direction direction) {
        if (level.getBlockEntity(pos) instanceof AccumulatorBlockEntity be) {
            int cap = be.tier().capacity;
            return cap <= 0 ? 0 : (int) Math.min(15, be.energy * 15 / cap);
        }
        return 0;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new AccumulatorBlockEntity(pos, state);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide() || type != ModBlockEntities.ACCUMULATOR.get()) {
            return null;
        }
        return (BlockEntityTicker<T>) (BlockEntityTicker<AccumulatorBlockEntity>) AccumulatorBlockEntity::serverTick;
    }
}
