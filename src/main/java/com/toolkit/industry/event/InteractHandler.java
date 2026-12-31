package com.toolkit.industry.event;

import com.toolkit.industry.IndustryMod;
import com.toolkit.industry.entity.PoweredIronBoatEntity;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * 动力铁船骑乘时的右键加油。
 * 原版骑在载具上时，准星射线从玩家眼睛出发，通常不会命中脚下的船，实体 interact 收不到调用；
 * 这里直接接管玩家的右键交互事件，判定「玩家正骑在动力铁船上」即可。
 */
@EventBusSubscriber(modid = IndustryMod.MODID)
public final class InteractHandler {
    private InteractHandler() {
    }

    @SubscribeEvent
    public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        if (event.getLevel().isClientSide()) {
            return;
        }
        if (event.getEntity().getVehicle() instanceof PoweredIronBoatEntity boat
                && boat.tryRefuel(event.getEntity(), event.getHand())) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
        }
    }

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.getLevel().isClientSide()) {
            return;
        }
        if (event.getEntity().getVehicle() instanceof PoweredIronBoatEntity boat
                && boat.tryRefuel(event.getEntity(), event.getHand())) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
        }
    }

    /** 空手对空气右键只在客户端触发，油量本身是同步数据，直接本地提示即可。 */
    @SubscribeEvent
    public static void onRightClickEmpty(PlayerInteractEvent.RightClickEmpty event) {
        if (!event.getEntity().level().isClientSide()) {
            return;
        }
        if (event.getHand() != InteractionHand.MAIN_HAND) {
            return;
        }
        if (event.getEntity().getVehicle() instanceof PoweredIronBoatEntity boat) {
            boat.showFuel(event.getEntity());
        }
    }
}
