package com.toolkit.industry.network;

import com.toolkit.industry.IndustryMod;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * 客户端 → 服务端：玩家骑在动力铁船上按了右键。
 * 客户端在按键事件里拦下这次右键并只发这个空负载，服务端按手里拿的东西决定「加油」还是「报油量」。
 * 这样不依赖原版右键盘的命中结果（骑乘时准星射线通常打不到脚下的船）。
 */
public record BoatRefuelPayload() implements CustomPacketPayload {
    public static final BoatRefuelPayload INSTANCE = new BoatRefuelPayload();
    public static final CustomPacketPayload.Type<BoatRefuelPayload> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(IndustryMod.MODID, "boat_refuel"));
    public static final StreamCodec<RegistryFriendlyByteBuf, BoatRefuelPayload> STREAM_CODEC = StreamCodec.unit(INSTANCE);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
