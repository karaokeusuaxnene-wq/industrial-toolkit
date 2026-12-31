package com.toolkit.industry.block;

import java.util.function.BiConsumer;

import com.mojang.serialization.MapCodec;
import com.toolkit.industry.ModEntities;
import com.toolkit.industry.entity.BombEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

public class BombBlock extends Block {
    public final float power;
    public final int fuse;
    public final boolean waterproof;
    /** 点燃后不受重力下落：下面被挖空也停在原地（C4 = true；化学炸弹 = false，像原版点燃的 TNT 一样下落）。 */
    public final boolean noFall;

    public BombBlock(float power, int fuse, boolean waterproof, boolean noFall, Properties properties) {
        super(properties);
        this.power = power;
        this.fuse = fuse;
        this.waterproof = waterproof;
        this.noFall = noFall;
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return simpleCodec(p -> new BombBlock(power, fuse, waterproof, noFall, p));
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (stack.is(Items.FLINT_AND_STEEL) || stack.is(Items.FIRE_CHARGE)) {
            if (!level.isClientSide()) {
                prime(level, pos, state, fuse, power);
                if (stack.is(Items.FLINT_AND_STEEL) && player instanceof net.minecraft.server.level.ServerPlayer sp) {
                    stack.hurtAndBreak(1, sp, hand == InteractionHand.MAIN_HAND ? net.minecraft.world.entity.EquipmentSlot.MAINHAND : net.minecraft.world.entity.EquipmentSlot.OFFHAND);
                }
            }
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }

    public static void prime(Level level, BlockPos pos, BlockState state, int fuseTicks, float p) {
        if (level.isClientSide()) return;
        level.removeBlock(pos, false);
        BombEntity bomb = new BombEntity(ModEntities.BOMB.get(), level);
        bomb.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        bomb.setBlockState(state);
        bomb.setFuse(fuseTicks);
        bomb.setPower(p);
        bomb.setNoFall(state.getBlock() instanceof BombBlock b && b.noFall);
        level.addFreshEntity(bomb);
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighborBlock, net.minecraft.world.level.redstone.Orientation orientation, boolean movedByPiston) {
        if (!level.isClientSide() && level.hasNeighborSignal(pos)) {
            prime(level, pos, state, fuse, power);
        }
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        if (!level.isClientSide() && level.hasNeighborSignal(pos)) {
            prime(level, pos, state, fuse, power);
        }
    }

    @Override
    protected void onExplosionHit(BlockState state, ServerLevel level, BlockPos pos, Explosion explosion, BiConsumer<ItemStack, BlockPos> dropConsumer) {
        int f = 10 + level.random.nextInt(20);
        prime(level, pos, state, f, power);
    }
}
