package com.toolkit.industry.block;

import com.mojang.serialization.MapCodec;
import com.toolkit.industry.ModFluids;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.fluids.FluidStack;

public class FluidTankBlock extends Block implements EntityBlock {
    public final TankTier tier;

    public FluidTankBlock(TankTier tier, Properties properties) {
        super(properties);
        this.tier = tier;
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return simpleCodec(p -> new FluidTankBlock(tier, p));
    }

    public static Item bucketFor(FluidStack stack) {
        if (stack.isEmpty()) return Items.AIR;
        if (stack.getFluid() == ModFluids.CRUDE_OIL.get()) return ModFluids.CRUDE_OIL_BUCKET.get();
        if (stack.getFluid() == ModFluids.REFINED_OIL.get()) return ModFluids.REFINED_OIL_BUCKET.get();
        return Items.AIR;
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide() || !(level.getBlockEntity(pos) instanceof FluidTankBlockEntity tank)) {
            return InteractionResult.PASS;
        }
        if (stack.getItem() instanceof BucketItem bucket) {
            boolean ours = bucket.content == ModFluids.CRUDE_OIL.get() || bucket.content == ModFluids.REFINED_OIL.get();
            if (ours) {
                FluidStack res = new FluidStack(bucket.content, 1000);
                if (tank.fill(0, res, true) == 1000) {
                    tank.fill(0, res, false);
                    if (!player.getAbilities().instabuild) {
                        player.setItemInHand(hand, new ItemStack(Items.BUCKET));
                    }
                    level.playSound(null, pos, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 1.0F, 1.0F);
                    return InteractionResult.SUCCESS_SERVER;
                }
                return InteractionResult.FAIL;
            }
        }
        if (stack.is(Items.BUCKET)) {
            FluidStack inTank = tank.getFluid(0);
            if (!inTank.isEmpty() && inTank.getAmount() >= 1000) {
                Item bucketItem = bucketFor(inTank);
                if (bucketItem != Items.AIR) {
                    FluidStack drained = tank.drain(0, 1000, false);
                    if (!drained.isEmpty()) {
                        ItemStack filled = new ItemStack(bucketItem);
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
            }
            return InteractionResult.FAIL;
        }
        return InteractionResult.PASS;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof FluidTankBlockEntity be && player instanceof ServerPlayer sp) {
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
        if (level.getBlockEntity(pos) instanceof FluidTankBlockEntity be) {
            int cap = be.capacity();
            return cap <= 0 ? 0 : (int) Math.min(15, (long) be.fluid.getAmount() * 15 / cap);
        }
        return 0;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new FluidTankBlockEntity(pos, state);
    }
}
