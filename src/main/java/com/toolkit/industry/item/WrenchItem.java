package com.toolkit.industry.item;

import java.util.Locale;

import com.toolkit.industry.block.LogisticsPipeBlockEntity;
import com.toolkit.industry.block.PowerOutputBlockEntity;
import com.toolkit.industry.energy.TransformerBlockEntity;
import com.toolkit.industry.menu.PipeFilterMenu;

import net.minecraft.world.SimpleMenuProvider;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/** 扳手：右键管道面切换 无/输出/输入；右键大型内燃机控制器查看结构状态。 */
public class WrenchItem extends Item {
    public WrenchItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Level level = ctx.getLevel();
        BlockPos pos = ctx.getClickedPos();
        Player player = ctx.getPlayer();
        if (player == null) return InteractionResult.PASS;
        if (level.getBlockEntity(pos) instanceof LogisticsPipeBlockEntity pipe) {
            if (ctx.isSecondaryUseActive() || player.isShiftKeyDown()) {
                if (!level.isClientSide() && player instanceof net.minecraft.server.level.ServerPlayer sp) {
                    Direction face = ctx.getClickedFace();
                    int idx = face.ordinal();
                    Component title = Component.translatable("container.industry.pipe_filter")
                            .append(" · " + face.name().toLowerCase(Locale.ROOT) + " · " + pipe.modeName(idx));
                    sp.openMenu(new SimpleMenuProvider((id, inv, p) -> new PipeFilterMenu(id, inv, pipe, idx), title),
                            buf -> buf.writeVarInt(idx));
                }
                return InteractionResult.SUCCESS;
            }
            if (!level.isClientSide()) {
                Direction face = ctx.getClickedFace();
                int idx = face.ordinal();
                pipe.modes[idx] = LogisticsPipeBlockEntity.nextMode(pipe.modes[idx]);
                pipe.setChanged();
                String key = switch (pipe.modes[idx]) {
                    case LogisticsPipeBlockEntity.MODE_OUT -> "message.industry.pipe_out";
                    case LogisticsPipeBlockEntity.MODE_IN -> "message.industry.pipe_in";
                    default -> "message.industry.pipe_none";
                };
                player.displayClientMessage(Component.translatable(key, face.name().toLowerCase(Locale.ROOT)), true);
            }
            return InteractionResult.SUCCESS;
        }
        if (level.getBlockEntity(pos) instanceof TransformerBlockEntity tf) {
            if (!level.isClientSide()) {
                Direction f = tf.facing();
                player.displayClientMessage(Component.translatable("message.industry.transformer_info",
                        tf.tier().rate, Math.round(tf.tier().loss * 100), Component.translatable("message.industry.dir." + f.getName())), true);
            }
            return InteractionResult.SUCCESS;
        }
        if (level.getBlockEntity(pos) instanceof PowerOutputBlockEntity engine) {
            if (!level.isClientSide() && level instanceof ServerLevel sl) {
                engine.validate(sl);
                if (engine.valid) {
                    player.displayClientMessage(Component.translatable("message.industry.engine_valid",
                            engine.units, (int) Math.round(engine.efficiency * 100), String.format(Locale.ROOT, "%.1f", engine.outputW)), true);
                } else {
                    player.displayClientMessage(Component.translatable("message.industry.engine_invalid"), true);
                }
            }
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }
}
