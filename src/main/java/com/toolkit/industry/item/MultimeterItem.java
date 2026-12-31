package com.toolkit.industry.item;

import java.util.Locale;

import com.toolkit.industry.block.LogisticsPipeBlockEntity;
import com.toolkit.industry.energy.EnergyEndpoint;
import com.toolkit.industry.energy.EnergyNetwork;
import com.toolkit.industry.energy.FluidHolder;
import com.toolkit.industry.energy.WireBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.fluids.FluidStack;

/** 万用表：查看电线网络/机器能量/储罐流体。 */
public class MultimeterItem extends Item {
    public MultimeterItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Level level = ctx.getLevel();
        Player player = ctx.getPlayer();
        if (player == null) return InteractionResult.PASS;
        BlockPos pos = ctx.getClickedPos();
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        BlockEntity be = level.getBlockEntity(pos);
        if (be instanceof WireBlockEntity wire && level instanceof ServerLevel sl) {
            long[] info = EnergyNetwork.inspect(sl, pos);
            String msg = String.format(Locale.ROOT, "[Wire %s] %d EU | net: %d wires, eta=%.2f, flow=%d W, cap=%d EU, stored=%d EU",
                    wire.tier().id, wire.energy, info[0], info[1] / 1000.0, info[2], info[3], info[4]);
            player.displayClientMessage(Component.literal(msg), false);
            return InteractionResult.SUCCESS;
        }
        EnergyEndpoint ep = com.toolkit.industry.energy.EnergyEndpoints.of(be);
        if (ep != null) {
            player.displayClientMessage(Component.literal(String.format(Locale.ROOT, "[Energy] %d / %d EU", ep.getEnergyStored(), ep.getMaxEnergyStored())), false);
            return InteractionResult.SUCCESS;
        }
        if (be instanceof LogisticsPipeBlockEntity pipe) {
            StringBuilder sb = new StringBuilder("[Pipe] modes:");
            for (int i = 0; i < 6; i++) sb.append(' ').append(i).append('=').append(pipe.modeName(i));
            player.displayClientMessage(Component.literal(sb.toString()), false);
            return InteractionResult.SUCCESS;
        }
        if (be instanceof FluidHolder fh) {
            for (int t = 0; t < fh.getTankCount(); t++) {
                FluidStack fs = fh.getFluid(t);
                String name = fs.isEmpty() ? "-" : fs.getHoverName().getString();
                player.displayClientMessage(Component.literal(String.format(Locale.ROOT, "[Tank %d] %s %d / %d mB", t, name, fs.getAmount(), fh.getCapacity(t))), false);
            }
            return InteractionResult.SUCCESS;
        }
        player.displayClientMessage(Component.translatable("message.industry.multimeter_none"), true);
        return InteractionResult.SUCCESS;
    }
}
