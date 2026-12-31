package com.toolkit.industry.energy;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import com.toolkit.industry.ModBlocks;
import com.toolkit.industry.ModItems;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** 爆破采矿：自制炸弹爆炸时，对被炸掉的矿石按表补一份产出（单次有上限，离爆心近的优先）。 */
public final class BlastMining {
    private BlastMining() {
    }

    public record OreHit(BlockPos pos, Block block) {
    }

    /** 爆炸前扫描：记录立方体内所有矿石方块。 */
    public static List<OreHit> collectOres(ServerLevel level, BlockPos center, int radius) {
        List<OreHit> list = new ArrayList<>();
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dy = -radius; dy <= radius; dy++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    m.set(center.getX() + dx, center.getY() + dy, center.getZ() + dz);
                    Block b = level.getBlockState(m).getBlock();
                    if (isBlastOre(b)) {
                        list.add(new OreHit(m.immutable(), b));
                    }
                }
            }
        }
        return list;
    }

    public static boolean isBlastOre(Block b) {
        return b == Blocks.COAL_ORE || b == Blocks.DEEPSLATE_COAL_ORE
                || b == Blocks.IRON_ORE || b == Blocks.DEEPSLATE_IRON_ORE
                || b == Blocks.COPPER_ORE || b == Blocks.DEEPSLATE_COPPER_ORE
                || b == Blocks.GOLD_ORE || b == Blocks.DEEPSLATE_GOLD_ORE || b == Blocks.NETHER_GOLD_ORE
                || b == Blocks.REDSTONE_ORE || b == Blocks.DEEPSLATE_REDSTONE_ORE
                || b == Blocks.LAPIS_ORE || b == Blocks.DEEPSLATE_LAPIS_ORE
                || b == Blocks.DIAMOND_ORE || b == Blocks.DEEPSLATE_DIAMOND_ORE
                || b == Blocks.EMERALD_ORE || b == Blocks.DEEPSLATE_EMERALD_ORE
                || b == Blocks.NETHER_QUARTZ_ORE || b == Blocks.ANCIENT_DEBRIS
                || b == ModBlocks.SULFUR_ORE.get() || b == ModBlocks.NITRATE_ORE.get() || b == ModBlocks.TUNGSTEN_ORE.get();
    }

    private static ItemStack baseDrop(Block b) {
        if (b == Blocks.COAL_ORE || b == Blocks.DEEPSLATE_COAL_ORE) return new ItemStack(Items.COAL, 1);
        if (b == Blocks.IRON_ORE || b == Blocks.DEEPSLATE_IRON_ORE) return new ItemStack(Items.RAW_IRON, 1);
        if (b == Blocks.COPPER_ORE || b == Blocks.DEEPSLATE_COPPER_ORE) return new ItemStack(Items.RAW_COPPER, 1);
        if (b == Blocks.GOLD_ORE || b == Blocks.DEEPSLATE_GOLD_ORE || b == Blocks.NETHER_GOLD_ORE) return new ItemStack(Items.RAW_GOLD, 1);
        if (b == Blocks.REDSTONE_ORE || b == Blocks.DEEPSLATE_REDSTONE_ORE) return new ItemStack(Items.REDSTONE, 2);
        if (b == Blocks.LAPIS_ORE || b == Blocks.DEEPSLATE_LAPIS_ORE) return new ItemStack(Items.LAPIS_LAZULI, 2);
        if (b == Blocks.DIAMOND_ORE || b == Blocks.DEEPSLATE_DIAMOND_ORE) return new ItemStack(Items.DIAMOND, 1);
        if (b == Blocks.EMERALD_ORE || b == Blocks.DEEPSLATE_EMERALD_ORE) return new ItemStack(Items.EMERALD, 1);
        if (b == Blocks.NETHER_QUARTZ_ORE) return new ItemStack(Items.QUARTZ, 2);
        if (b == Blocks.ANCIENT_DEBRIS) return new ItemStack(Items.ANCIENT_DEBRIS, 1);
        if (b == ModBlocks.SULFUR_ORE.get()) return new ItemStack(ModItems.SULFUR_DUST.get(), 1);
        if (b == ModBlocks.NITRATE_ORE.get()) return new ItemStack(ModItems.NITRATE_DUST.get(), 1);
        if (b == ModBlocks.TUNGSTEN_ORE.get()) return new ItemStack(ModItems.RAW_TUNGSTEN.get(), 1);
        return ItemStack.EMPTY;
    }

    private static boolean bonusChance(Block b) {
        return b == Blocks.COAL_ORE || b == Blocks.DEEPSLATE_COAL_ORE
                || b == Blocks.IRON_ORE || b == Blocks.DEEPSLATE_IRON_ORE
                || b == Blocks.COPPER_ORE || b == Blocks.DEEPSLATE_COPPER_ORE
                || b == Blocks.GOLD_ORE || b == Blocks.DEEPSLATE_GOLD_ORE || b == Blocks.NETHER_GOLD_ORE
                || b == ModBlocks.TUNGSTEN_ORE.get();
    }

    /** 爆炸后结算：被炸成空气的矿按表补产出并生成掉落物，返回总份数。 */
    public static int award(ServerLevel level, Vec3 center, List<OreHit> hits, int cap) {
        if (hits.isEmpty()) {
            return 0;
        }
        List<OreHit> destroyed = new ArrayList<>();
        for (OreHit h : hits) {
            if (level.getBlockState(h.pos()).isAir()) {
                destroyed.add(h);
            }
        }
        if (destroyed.isEmpty()) {
            return 0;
        }
        destroyed.sort(Comparator.comparingDouble(h -> h.pos().distSqr(BlockPos.containing(center))));
        RandomSource random = level.random;
        int count = Math.min(cap, destroyed.size());
        int total = 0;
        for (int i = 0; i < count; i++) {
            OreHit h = destroyed.get(i);
            ItemStack drop = baseDrop(h.block());
            if (drop.isEmpty()) continue;
            if (bonusChance(h.block()) && random.nextFloat() < 0.25F) {
                drop.grow(1);
            }
            total += drop.getCount();
            ItemEntity ie = new ItemEntity(level, h.pos().getX() + 0.5, h.pos().getY() + 0.3, h.pos().getZ() + 0.5, drop);
            ie.setDefaultPickUpDelay();
            ie.setDeltaMovement((random.nextDouble() - 0.5) * 0.2, 0.25 + random.nextDouble() * 0.15, (random.nextDouble() - 0.5) * 0.2);
            level.addFreshEntity(ie);
        }
        if (total > 0) {
            for (var sp : level.getPlayers(p -> p.distanceToSqr(center) <= 256.0)) {
                sp.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.industry.blast_mining", total), true);
            }
        }
        return total;
    }
}
