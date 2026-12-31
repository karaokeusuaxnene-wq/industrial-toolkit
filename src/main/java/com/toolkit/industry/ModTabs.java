package com.toolkit.industry;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModTabs {
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, IndustryMod.MODID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> INDUSTRY = TABS.register("industry", () ->
            CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.industry"))
                    .icon(() -> new ItemStack(ModBlocks.SMALL_COMBUSTION_ENGINE.get()))
                    .displayItems((params, output) -> {
                        for (var item : ModItems.CREATIVE) {
                            output.accept(item.get());
                        }
                        output.accept(ModFluids.CRUDE_OIL_BUCKET.get());
                        output.accept(ModFluids.REFINED_OIL_BUCKET.get());
                    })
                    .build());

    private ModTabs() {
    }
}
