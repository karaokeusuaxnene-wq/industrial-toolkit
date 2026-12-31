package com.toolkit.industry.block;

import com.mojang.serialization.MapCodec;
import com.toolkit.industry.ModBlockEntities;
import com.toolkit.industry.energy.EnergyEndpoint;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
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

public class WirelessTransmitterBlock extends Block implements EntityBlock {
    public final TransmitterTier tier;

    public WirelessTransmitterBlock(TransmitterTier tier, Properties properties) {
        super(properties);
        this.tier = tier;
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return simpleCodec(p -> new WirelessTransmitterBlock(tier, p));
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide()) {
            boolean onAcc = level.getBlockEntity(pos.below()) instanceof EnergyEndpoint.Storage;
            String key = onAcc ? "message.industry.transmitter_ok" : "message.industry.transmitter_no_base";
            player.displayClientMessage(Component.translatable(key, tier.radius, (int) Math.round((1.0f - tier.loss) * 100)).withStyle(onAcc ? ChatFormatting.GREEN : ChatFormatting.RED), true);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new WirelessTransmitterBlockEntity(pos, state);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide() || type != ModBlockEntities.WIRELESS_TRANSMITTER.get()) {
            return null;
        }
        return (BlockEntityTicker<T>) (BlockEntityTicker<WirelessTransmitterBlockEntity>) WirelessTransmitterBlockEntity::serverTick;
    }
}
