package com.toolkit.industry.item;

import java.util.ArrayList;
import java.util.List;

import com.toolkit.industry.block.BombBlock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** 遥控起爆器：右键炸弹绑定（最多 8 个），右键空气/潜行清空方式引爆 64 格内所有已绑炸弹。 */
public class RemoteDetonatorItem extends Item {
    public static final int MAX_BOUND = 8;
    public static final double RANGE = 64.0;
    public static final int FUSE = 15;

    public RemoteDetonatorItem(Properties properties) {
        super(properties);
    }

    public record Bound(String dim, BlockPos pos) {
    }

    private static List<Bound> read(ItemStack stack) {
        List<Bound> list = new ArrayList<>();
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null) return list;
        CompoundTag tag = data.copyTag();
        var opt = tag.getList("Bound");
        if (opt.isEmpty()) return list;
        ListTag lt = opt.get();
        for (int i = 0; i < lt.size(); i++) {
            if (lt.get(i) instanceof CompoundTag c) {
                String dim = c.getStringOr("Dim", "");
                int x = c.getIntOr("X", 0), y = c.getIntOr("Y", 0), z = c.getIntOr("Z", 0);
                list.add(new Bound(dim, new BlockPos(x, y, z)));
            }
        }
        return list;
    }

    private static void write(ItemStack stack, List<Bound> list) {
        CompoundTag tag = new CompoundTag();
        ListTag lt = new ListTag();
        for (Bound b : list) {
            CompoundTag c = new CompoundTag();
            c.putString("Dim", b.dim());
            c.putInt("X", b.pos().getX());
            c.putInt("Y", b.pos().getY());
            c.putInt("Z", b.pos().getZ());
            lt.add(c);
        }
        tag.put("Bound", lt);
        CustomData.set(DataComponents.CUSTOM_DATA, stack, tag);
    }

    private static String dimKey(Level level) {
        return level.dimension().identifier().toString();
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Level level = ctx.getLevel();
        Player player = ctx.getPlayer();
        if (player == null) return InteractionResult.PASS;
        ItemStack stack = ctx.getItemInHand();
        BlockPos pos = ctx.getClickedPos();
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof BombBlock) {
            if (!level.isClientSide()) {
                toggleBind(level, player, stack, pos);
            }
            return InteractionResult.SUCCESS;
        }
        if (!level.isClientSide()) {
            trigger(level, player, stack);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide()) {
            if (player.isShiftKeyDown()) {
                write(stack, new ArrayList<>());
                player.displayClientMessage(Component.translatable("message.industry.detonator_cleared"), true);
            } else {
                trigger(level, player, stack);
            }
        }
        return InteractionResult.SUCCESS;
    }

    private static void toggleBind(Level level, Player player, ItemStack stack, BlockPos pos) {
        List<Bound> list = read(stack);
        String dim = dimKey(level);
        boolean removed = list.removeIf(b -> b.dim().equals(dim) && b.pos().equals(pos));
        if (removed) {
            write(stack, list);
            player.displayClientMessage(Component.translatable("message.industry.detonator_unbind", list.size(), MAX_BOUND), true);
            return;
        }
        if (list.size() >= MAX_BOUND) {
            player.displayClientMessage(Component.translatable("message.industry.detonator_full", MAX_BOUND), true);
            return;
        }
        list.add(new Bound(dim, pos.immutable()));
        write(stack, list);
        player.displayClientMessage(Component.translatable("message.industry.detonator_bound", list.size(), MAX_BOUND), true);
    }

    private static void trigger(Level level, Player player, ItemStack stack) {
        List<Bound> list = read(stack);
        if (list.isEmpty()) {
            player.displayClientMessage(Component.translatable("message.industry.detonator_none"), true);
            return;
        }
        String dim = dimKey(level);
        List<Bound> remain = new ArrayList<>();
        int fired = 0;
        int skipped = 0;
        for (Bound b : list) {
            if (!b.dim().equals(dim)) {
                remain.add(b);
                continue;
            }
            if (b.pos().distSqr(player.blockPosition()) > RANGE * RANGE) {
                skipped++;
                remain.add(b);
                continue;
            }
            BlockState state = level.getBlockState(b.pos());
            if (state.getBlock() instanceof BombBlock bomb) {
                BombBlock.prime(level, b.pos(), state, FUSE, bomb.power);
                fired++;
            }
        }
        write(stack, remain);
        if (fired > 0) {
            player.displayClientMessage(Component.translatable("message.industry.detonator_fired", fired, skipped), true);
        } else if (skipped > 0) {
            player.displayClientMessage(Component.translatable("message.industry.detonator_too_far", skipped), true);
        } else {
            player.displayClientMessage(Component.translatable("message.industry.detonator_none"), true);
        }
    }
}
