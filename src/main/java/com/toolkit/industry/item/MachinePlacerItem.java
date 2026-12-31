package com.toolkit.industry.item;

import com.toolkit.industry.block.MachineStructures;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;

/**
 * «一个物品 = 一整台大机器» 的放置物品：
 * 右键地面 → 一次性生成整台多方块（精密制造台 24 格 / 数字采矿机 27 格），消耗 1 个物品；
 * 空间不够时提示「空间不足」并不消耗。
 */
public class MachinePlacerItem extends BlockItem {
    public enum Kind {
        PRECISION_FAB,
        DIGITAL_MINER
    }

    private final Kind kind;

    public MachinePlacerItem(Block block, Kind kind, Properties properties) {
        super(block, properties);
        this.kind = kind;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        Player player = context.getPlayer();
        BlockPos clicked = context.getClickedPos();
        BlockPos anchor = level.getBlockState(clicked).canBeReplaced() ? clicked : clicked.relative(context.getClickedFace());
        Direction facing = context.getHorizontalDirection().getOpposite();
        boolean ok = kind == Kind.PRECISION_FAB
                ? MachineStructures.placeFab(level, anchor, facing)
                : MachineStructures.placeDigital(level, anchor, facing);
        if (!ok) {
            if (player != null) {
                player.displayClientMessage(Component.translatable("message.industry.no_space"), true);
            }
            return InteractionResult.FAIL;
        }
        if (!level.isClientSide()) {
            level.playSound(null, anchor, SoundType.METAL.getPlaceSound(), SoundSource.BLOCKS, 1.0F, 1.0F);
            if (player == null || !player.getAbilities().instabuild) {
                ItemStack stack = context.getItemInHand();
                stack.shrink(1);
            }
        }
        return InteractionResult.SUCCESS;
    }
}
