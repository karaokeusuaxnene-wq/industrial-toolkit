package com.toolkit.industry.network;

import com.toolkit.industry.IndustryMod;
import com.toolkit.industry.ModFluids;
import com.toolkit.industry.block.LogisticsPipeBlockEntity;
import com.toolkit.industry.entity.PoweredIronBoatEntity;
import com.toolkit.industry.menu.PipeFilterMenu;

import java.util.Locale;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.SimpleMenuProvider;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

@EventBusSubscriber(modid = IndustryMod.MODID)
public final class NetworkHandler {
    private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger("IndustryBoat");

    private NetworkHandler() {
    }

    @SubscribeEvent
    public static void onRegisterPayloads(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(BoatRefuelPayload.TYPE, BoatRefuelPayload.STREAM_CODEC, NetworkHandler::onBoatRefuel);
        event.registrar("1").playToServer(OpenPipeFilterPayload.TYPE, OpenPipeFilterPayload.STREAM_CODEC, NetworkHandler::onOpenPipeFilter);
    }

    /** 管道配置界面点「过滤」：打开该面的 9 格过滤白名单（与扳手 Shift+右键同一菜单）。 */
    private static void onOpenPipeFilter(OpenPipeFilterPayload payload, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (!(ctx.player() instanceof ServerPlayer sp)) return;
            BlockPos pos = payload.pos();
            int face = payload.face();
            if (face < 0 || face > 5) return;
            if (!sp.level().isLoaded(pos)) return;
            if (sp.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) > 64.0) return;
            if (sp.level().getBlockEntity(pos) instanceof LogisticsPipeBlockEntity pipe) {
                Direction dir = Direction.from3DDataValue(face);
                Component title = Component.translatable("container.industry.pipe_filter")
                        .append(" · " + dir.name().toLowerCase(Locale.ROOT) + " · " + pipe.modeName(face));
                sp.openMenu(new SimpleMenuProvider((id, inv, p) -> new PipeFilterMenu(id, inv, pipe, face), title),
                        buf -> buf.writeVarInt(face));
            }
        });
    }

    private static void onBoatRefuel(BoatRefuelPayload payload, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (!(ctx.player() instanceof ServerPlayer sp)) {
                return;
            }
            if (!(sp.getVehicle() instanceof PoweredIronBoatEntity boat)) {
                return;
            }
            InteractionHand main = InteractionHand.MAIN_HAND;
            InteractionHand off = InteractionHand.OFF_HAND;
            boolean ok = false;
            if (sp.getItemInHand(main).is(ModFluids.REFINED_OIL_BUCKET.get())) {
                ok = boat.tryRefuel(sp, main);
            } else if (sp.getItemInHand(off).is(ModFluids.REFINED_OIL_BUCKET.get())) {
                ok = boat.tryRefuel(sp, off);
            }
            if (!ok) {
                boat.showFuel(sp);
            }
        });
    }
}
