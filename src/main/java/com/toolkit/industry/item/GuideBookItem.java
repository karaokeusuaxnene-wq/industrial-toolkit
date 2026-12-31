package com.toolkit.industry.item;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

/** 玩法指导手册：右键打开多页说明书（客户端界面 GuideBookScreen）。 */
public class GuideBookItem extends Item {
    public GuideBookItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (level.isClientSide()) {
            com.toolkit.industry.client.GuideBookScreen.open();
        }
        return InteractionResult.SUCCESS;
    }
}
