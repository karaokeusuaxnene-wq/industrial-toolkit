package com.toolkit.industry;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public final class ModFluids {
    public static final DeferredRegister<FluidType> FLUID_TYPES = DeferredRegister.create(NeoForgeRegistries.Keys.FLUID_TYPES, IndustryMod.MODID);
    public static final DeferredRegister<Fluid> FLUIDS = DeferredRegister.create(Registries.FLUID, IndustryMod.MODID);
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(IndustryMod.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(IndustryMod.MODID);

    public static final DeferredHolder<FluidType, FluidType> CRUDE_OIL_TYPE = FLUID_TYPES.register("crude_oil", () -> new FluidType(FluidType.Properties.create()
            .descriptionId("fluid_type.industry.crude_oil").density(900).viscosity(1500).temperature(300).canConvertToSource(false).canDrown(false).supportsBoating(false)));
    public static final DeferredHolder<FluidType, FluidType> REFINED_OIL_TYPE = FLUID_TYPES.register("refined_oil", () -> new FluidType(FluidType.Properties.create()
            .descriptionId("fluid_type.industry.refined_oil").density(820).viscosity(900).temperature(300).canConvertToSource(false).canDrown(false).supportsBoating(false)));

    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> CRUDE_OIL = FLUIDS.register("crude_oil", () -> new BaseFlowingFluid.Source(crudeProps()));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> CRUDE_OIL_FLOWING = FLUIDS.register("crude_oil_flowing", () -> new BaseFlowingFluid.Flowing(crudeProps()));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> REFINED_OIL = FLUIDS.register("refined_oil", () -> new BaseFlowingFluid.Source(refinedProps()));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> REFINED_OIL_FLOWING = FLUIDS.register("refined_oil_flowing", () -> new BaseFlowingFluid.Flowing(refinedProps()));

    public static final DeferredBlock<LiquidBlock> CRUDE_OIL_BLOCK = BLOCKS.registerBlock("crude_oil", props -> new LiquidBlock(CRUDE_OIL.get(), props),
            props -> props.mapColor(MapColor.COLOR_BLACK).replaceable().noCollision().strength(100.0F).pushReaction(PushReaction.DESTROY).noLootTable().liquid().sound(SoundType.EMPTY));
    public static final DeferredBlock<LiquidBlock> REFINED_OIL_BLOCK = BLOCKS.registerBlock("refined_oil", props -> new LiquidBlock(REFINED_OIL.get(), props),
            props -> props.mapColor(MapColor.COLOR_ORANGE).replaceable().noCollision().strength(100.0F).pushReaction(PushReaction.DESTROY).noLootTable().liquid().sound(SoundType.EMPTY));

    public static final DeferredItem<BucketItem> CRUDE_OIL_BUCKET = ITEMS.registerItem("crude_oil_bucket", props -> new BucketItem(CRUDE_OIL.get(), props), props -> props.craftRemainder(Items.BUCKET).stacksTo(1));
    public static final DeferredItem<BucketItem> REFINED_OIL_BUCKET = ITEMS.registerItem("refined_oil_bucket", props -> new BucketItem(REFINED_OIL.get(), props), props -> props.craftRemainder(Items.BUCKET).stacksTo(1));

    private static BaseFlowingFluid.Properties crudeProps() {
        return new BaseFlowingFluid.Properties(CRUDE_OIL_TYPE, CRUDE_OIL, CRUDE_OIL_FLOWING)
                .bucket(CRUDE_OIL_BUCKET).block(CRUDE_OIL_BLOCK).slopeFindDistance(2).levelDecreasePerBlock(4).explosionResistance(100.0F).tickRate(20);
    }

    private static BaseFlowingFluid.Properties refinedProps() {
        return new BaseFlowingFluid.Properties(REFINED_OIL_TYPE, REFINED_OIL, REFINED_OIL_FLOWING)
                .bucket(REFINED_OIL_BUCKET).block(REFINED_OIL_BLOCK).slopeFindDistance(2).levelDecreasePerBlock(4).explosionResistance(100.0F).tickRate(20);
    }

    private ModFluids() {
    }
}
