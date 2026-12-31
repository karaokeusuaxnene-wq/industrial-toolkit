package com.toolkit.industry.network;

import com.toolkit.industry.IndustryMod;
import com.toolkit.industry.ModFluids;
import com.toolkit.industry.entity.PoweredIronBoatEntity;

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
