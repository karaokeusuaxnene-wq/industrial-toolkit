package com.toolkit.industry.block;

import com.mojang.serialization.MapCodec;
import com.toolkit.industry.ModBlockEntities;
import com.toolkit.industry.ModFluids;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.fluids.FluidStack;

public class FuelGeneratorBlock extends Block implements EntityBlock {
    public FuelGeneratorBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return simpleCodec(FuelGeneratorBlock::new);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide() || !(level.getBlockEntity(pos) instanceof FuelGeneratorBlockEntity gen)) {
            return InteractionResult.PASS;
        }
        if (stack.is(ModFluids.REFINED_OIL_BUCKET.get())) {
            FluidStack res = new FluidStack(ModFluids.REFINED_OIL.get(), 1000);
            if (gen.fill(0, res, true) == 1000) {
                gen.fill(0, res, false);
                if (!player.getAbilities().instabuild) {
                    player.setItemInHand(hand, new ItemStack(Items.BUCKET));
                }
                level.playSound(null, pos, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 1.0F, 1.0F);
                return InteractionResult.SUCCESS_SERVER;
            }
            return InteractionResult.FAIL;
        }
        if (stack.is(Items.BUCKET)) {
            if (gen.fluid.getAmount() >= 1000) {
                FluidStack drained = gen.drain(0, 1000, false);
                if (!drained.isEmpty()) {
                    ItemStack filled = new ItemStack(ModFluids.REFINED_OIL_BUCKET.get());
                    if (!player.getAbilities().instabuild) {
                        stack.shrink(1);
                        if (stack.isEmpty()) {
                            player.setItemInHand(hand, filled);
                        } else if (!player.getInventory().add(filled)) {
                            player.drop(filled, false);
                        }
                    }
                    level.playSound(null, pos, SoundEvents.BUCKET_FILL, SoundSource.BLOCKS, 1.0F, 1.0F);
                    return InteractionResult.SUCCESS_SERVER;
                }
            }
            return InteractionResult.FAIL;
        }
        return InteractionResult.PASS;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof FuelGeneratorBlockEntity be && player instanceof ServerPlayer sp) {
            sp.openMenu(be);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, Direction direction) {
        if (level.getBlockEntity(pos) instanceof FuelGeneratorBlockEntity be) {
            return (int) Math.min(15, (long) be.fluid.getAmount() * 15 / FuelGeneratorBlockEntity.TANK_CAP);
        }
        return 0;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new FuelGeneratorBlockEntity(pos, state);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide() || type != ModBlockEntities.FUEL_GENERATOR.get()) {
            return null;
        }
        return (BlockEntityTicker<T>) (BlockEntityTicker<FuelGeneratorBlockEntity>) FuelGeneratorBlockEntity::serverTick;
    }
}
