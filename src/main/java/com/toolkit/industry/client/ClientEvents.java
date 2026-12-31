package com.toolkit.industry.client;

import com.toolkit.industry.IndustryMod;
import com.toolkit.industry.ModBlockEntities;
import com.toolkit.industry.ModEntities;
import com.toolkit.industry.ModFluids;
import com.toolkit.industry.ModMenus;
import com.toolkit.industry.entity.PoweredIronBoatEntity;
import com.toolkit.industry.network.BoatRefuelPayload;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.model.object.boat.BoatModel;
import net.minecraft.client.renderer.entity.BoatRenderer;
import net.minecraft.client.renderer.entity.TntRenderer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

@EventBusSubscriber(modid = IndustryMod.MODID, value = Dist.CLIENT)
public final class ClientEvents {
    private static final ModelLayerLocation IRON_BOAT_LAYER =
            new ModelLayerLocation(Identifier.fromNamespaceAndPath(IndustryMod.MODID, "boat/iron_boat"), "main");
    private static final ModelLayerLocation POWERED_BOAT_LAYER =
            new ModelLayerLocation(Identifier.fromNamespaceAndPath(IndustryMod.MODID, "boat/powered_iron_boat"), "main");

    private ClientEvents() {
    }

    /**
     * 骑在动力铁船上按右键（主/副手都算）：拦下原版这次使用，改发一个空负载给服务端；
     * 服务端按手里是不是精炼油桶决定加油还是报油量。不依赖命中射线，所以低头不低头都能触发。
     */
    @SubscribeEvent
    public static void onBoatUseKey(InputEvent.InteractionKeyMappingTriggered event) {
        if (!event.isUseItem()) {
            return;
        }
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || !(player.getVehicle() instanceof PoweredIronBoatEntity)) {
            return;
        }
        event.setCanceled(true);
        event.setSwingHand(false);
        // 两只手各触发一次按键事件：只发一个包（主手优先；主手没拿油桶而副手拿了就由副手发）
        boolean mainBucket = player.getItemInHand(InteractionHand.MAIN_HAND).is(ModFluids.REFINED_OIL_BUCKET.get());
        boolean offBucket = player.getItemInHand(InteractionHand.OFF_HAND).is(ModFluids.REFINED_OIL_BUCKET.get());
        if (event.getHand() == InteractionHand.MAIN_HAND || (offBucket && !mainBucket)) {
            ClientPacketDistributor.sendToServer(BoatRefuelPayload.INSTANCE);
        }
    }

    @SubscribeEvent
    public static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(ModMenus.SMALL_ENGINE.get(), SmallCombustionEngineScreen::new);
        event.register(ModMenus.LARGE_ENGINE.get(), LargeEngineScreen::new);
        event.register(ModMenus.FUEL_INLET.get(), FuelInletScreen::new);
        event.register(ModMenus.ACCUMULATOR.get(), AccumulatorScreen::new);
        event.register(ModMenus.FLUID_TANK.get(), FluidTankScreen::new);
        event.register(ModMenus.CHEMICAL_PLANT.get(), ChemicalPlantScreen::new);
        event.register(ModMenus.MINING_MACHINE.get(), MiningMachineScreen::new);
        event.register(ModMenus.APPLIANCE.get(), ApplianceScreen::new);
        event.register(ModMenus.PUMP.get(), PumpScreen::new);
        event.register(ModMenus.FUEL_GENERATOR.get(), FuelGeneratorScreen::new);
        event.register(ModMenus.FARM_MACHINE.get(), FarmMachineScreen::new);
        event.register(ModMenus.PIPE_FILTER.get(), PipeFilterScreen::new);
        event.register(ModMenus.PIPE_CONFIG.get(), PipeConfigScreen::new);
        event.register(ModMenus.AUTO_BREWERY.get(), AutoBreweryScreen::new);
        event.register(ModMenus.PRECISION_FAB.get(), PrecisionFabScreen::new);
        event.register(ModMenus.DIGITAL_MINING_MACHINE.get(), DigitalMiningMachineScreen::new);
    }

    @SubscribeEvent
    public static void registerLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(IRON_BOAT_LAYER, BoatModel::createBoatModel);
        event.registerLayerDefinition(POWERED_BOAT_LAYER, BoatModel::createBoatModel);
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.IRON_BOAT.get(), ctx -> new BoatRenderer(ctx, IRON_BOAT_LAYER));
        event.registerEntityRenderer(ModEntities.POWERED_IRON_BOAT.get(), ctx -> new BoatRenderer(ctx, POWERED_BOAT_LAYER));
        event.registerEntityRenderer(ModEntities.BOMB.get(), TntRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.PIPE.get(), LogisticsPipeRenderer::new);
    }

    @SubscribeEvent
    public static void registerClientExtensions(RegisterClientExtensionsEvent event) {
        event.registerFluidType(new IClientFluidTypeExtensions() {
            @Override
            public Identifier getStillTexture() {
                return Identifier.fromNamespaceAndPath(IndustryMod.MODID, "block/crude_oil_still");
            }

            @Override
            public Identifier getFlowingTexture() {
                return Identifier.fromNamespaceAndPath(IndustryMod.MODID, "block/crude_oil_flow");
            }

            @Override
            public int getTintColor() {
                return 0xFFFFFFFF;
            }
        }, ModFluids.CRUDE_OIL_TYPE.get());
        event.registerFluidType(new IClientFluidTypeExtensions() {
            @Override
            public Identifier getStillTexture() {
                return Identifier.fromNamespaceAndPath(IndustryMod.MODID, "block/refined_oil_still");
            }

            @Override
            public Identifier getFlowingTexture() {
                return Identifier.fromNamespaceAndPath(IndustryMod.MODID, "block/refined_oil_flow");
            }

            @Override
            public int getTintColor() {
                return 0xFFFFFFFF;
            }
        }, ModFluids.REFINED_OIL_TYPE.get());
    }
}
