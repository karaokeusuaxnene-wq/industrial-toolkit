package com.toolkit.industry.network;

import com.toolkit.industry.IndustryMod;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** 客户端 → 服务端：在管道配置界面里点某一面的「过滤」，请求打开该面的过滤白名单界面。 */
public record OpenPipeFilterPayload(BlockPos pos, int face) implements CustomPacketPayload {
    public static final Type<OpenPipeFilterPayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(IndustryMod.MODID, "open_pipe_filter"));
    public static final StreamCodec<RegistryFriendlyByteBuf, OpenPipeFilterPayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, OpenPipeFilterPayload::pos,
            ByteBufCodecs.VAR_INT, OpenPipeFilterPayload::face,
            OpenPipeFilterPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
