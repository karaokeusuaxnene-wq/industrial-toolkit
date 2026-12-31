package com.toolkit.industry;

import com.toolkit.industry.entity.BombEntity;
import com.toolkit.industry.entity.IronBoatEntity;
import com.toolkit.industry.entity.PoweredIronBoatEntity;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES = DeferredRegister.create(Registries.ENTITY_TYPE, IndustryMod.MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<IronBoatEntity>> IRON_BOAT = ENTITY_TYPES.register("iron_boat", () ->
            EntityType.Builder.<IronBoatEntity>of(IronBoatEntity::new, MobCategory.MISC)
                    .sized(1.375F, 0.5625F).eyeHeight(0.5625F).clientTrackingRange(10)
                    .build(ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath(IndustryMod.MODID, "iron_boat"))));
    public static final DeferredHolder<EntityType<?>, EntityType<PoweredIronBoatEntity>> POWERED_IRON_BOAT = ENTITY_TYPES.register("powered_iron_boat", () ->
            EntityType.Builder.<PoweredIronBoatEntity>of(PoweredIronBoatEntity::new, MobCategory.MISC)
                    .sized(1.375F, 0.5625F).eyeHeight(0.5625F).clientTrackingRange(10)
                    .build(ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath(IndustryMod.MODID, "powered_iron_boat"))));
    public static final DeferredHolder<EntityType<?>, EntityType<BombEntity>> BOMB = ENTITY_TYPES.register("bomb", () ->
            EntityType.Builder.<BombEntity>of(BombEntity::new, MobCategory.MISC)
                    .sized(0.98F, 0.98F).eyeHeight(0.15F).clientTrackingRange(10).updateInterval(10)
                    .build(ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath(IndustryMod.MODID, "bomb"))));

    private ModEntities() {
    }
}
