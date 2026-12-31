package com.toolkit.industry;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import com.toolkit.industry.brewery.AutoBrewerySelfTest;

import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

@Mod(IndustryMod.MODID)
public class IndustryMod {
    public static final String MODID = "industry";

    public IndustryMod(IEventBus modBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.COMMON, IndustryConfig.SPEC);
        ModFluids.FLUID_TYPES.register(modBus);
        ModFluids.FLUIDS.register(modBus);
        ModFluids.BLOCKS.register(modBus);
        ModFluids.ITEMS.register(modBus);
        ModBlocks.BLOCKS.register(modBus);
        ModItems.ITEMS.register(modBus);
        ModBlockEntities.BLOCK_ENTITIES.register(modBus);
        ModEntities.ENTITY_TYPES.register(modBus);
        ModMenus.MENUS.register(modBus);
        ModTabs.TABS.register(modBus);
        NeoForge.EVENT_BUS.addListener(SelfTest::onServerStarted);
        NeoForge.EVENT_BUS.addListener(SelfTest::onServerTick);
        // 自动化炼药台自检（仅 -Dindustry.brewery.selftest=1 时其内部 ENABLED 才为真，方法自身会判空）
        NeoForge.EVENT_BUS.addListener(ServerStartedEvent.class, AutoBrewerySelfTest::onServerStarted);
        NeoForge.EVENT_BUS.addListener(ServerTickEvent.Post.class, AutoBrewerySelfTest::onServerTick);
    }
}
