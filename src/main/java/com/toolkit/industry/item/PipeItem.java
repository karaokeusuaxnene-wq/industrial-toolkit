package com.toolkit.industry.item;

import java.util.function.Consumer;

import com.toolkit.industry.block.LogisticsPipeBlock;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.block.Block;

/** 物流管道物品：物品名下面直接标出档位搬运速度与扳手用法。 */
public class PipeItem extends BlockItem {
    public PipeItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display,
            Consumer<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, display, tooltip, flag);
        int rate = getBlock() instanceof LogisticsPipeBlock p ? p.tier.unitsPerSecond : 1;
        tooltip.accept(Component.translatable("tooltip.industry.pipe_rate", rate).withStyle(ChatFormatting.AQUA));
        tooltip.accept(Component.translatable("tooltip.industry.pipe_usage").withStyle(ChatFormatting.GRAY));
    }
}
