package com.toolkit.industry.block;

import java.util.ArrayList;
import java.util.List;

import com.toolkit.industry.ModBlockEntities;
import com.toolkit.industry.energy.EnergyEndpoint;
import com.toolkit.industry.energy.WirelessReceiver;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;

/** 无线传能器：必须放在蓄电器正上方，从下方蓄电器取电，向范围内小家电广播。 */
public class WirelessTransmitterBlockEntity extends BlockEntity {
    private final List<BlockPos> receiverPositions = new ArrayList<>();
    private int refreshTimer;

    public WirelessTransmitterBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.WIRELESS_TRANSMITTER.get(), pos, state);
    }

    public TransmitterTier tier() {
        return getBlockState().getBlock() instanceof WirelessTransmitterBlock b ? b.tier : TransmitterTier.BASIC;
    }

    public void refreshReceivers(Level level) {
        receiverPositions.clear();
        TransmitterTier t = tier();
        BlockPos pos = worldPosition;
        int r = t.radius;
        int r2 = r * r;
        int minCx = (pos.getX() - r) >> 4, maxCx = (pos.getX() + r) >> 4;
        int minCz = (pos.getZ() - r) >> 4, maxCz = (pos.getZ() + r) >> 4;
        for (int cx = minCx; cx <= maxCx; cx++) {
            for (int cz = minCz; cz <= maxCz; cz++) {
                LevelChunk chunk = level.getChunk(cx, cz);
                for (BlockEntity be : chunk.getBlockEntities().values()) {
                    if (be instanceof WirelessReceiver && be.getBlockPos().distSqr(pos) <= r2) {
                        receiverPositions.add(be.getBlockPos());
                    }
                }
            }
        }
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, WirelessTransmitterBlockEntity be) {
        if (level == null || level.isClientSide()) {
            return;
        }
        TransmitterTier tier = be.tier();
        if (be.refreshTimer-- <= 0) {
            be.refreshReceivers(level);
            be.refreshTimer = 20;
        }
        if (level.hasNeighborSignal(pos)) {
            return;
        }
        if (!(level.getBlockEntity(pos.below()) instanceof EnergyEndpoint.Storage storage)) {
            return;
        }
        int totalReq = 0;
        List<WirelessReceiver> receivers = new ArrayList<>(be.receiverPositions.size());
        List<Integer> requests = new ArrayList<>(be.receiverPositions.size());
        List<WirelessReceiver> all = new ArrayList<>(be.receiverPositions.size());
        for (BlockPos p : be.receiverPositions) {
            if (level.getBlockEntity(p) instanceof WirelessReceiver wr && !((BlockEntity) wr).isRemoved()) {
                all.add(wr);
                int req = wr.getWirelessRequest();
                if (req > 0) {
                    receivers.add(wr);
                    requests.add(req);
                    totalReq += req;
                } else {
                    // 心跳：对方电满了暂时不要电，也要让它知道传能器还在（否则它 3 秒后会误判为无信号）
                    wr.acceptWireless(0);
                }
            }
        }
        if (totalReq <= 0) {
            return;
        }
        float eta = 1.0f - tier.loss;
        long desired = (long) Math.ceil(totalReq / eta);
        long out = Math.min(Math.min(desired, tier.power), storage.requestDischarge());
        if (out <= 0) {
            // 传能器在线但下游一时拿不出电（比如蓄电器空了）：仍然心跳，让用电器报「缺电」而不是「无信号」
            for (WirelessReceiver r : all) r.acceptWireless(0);
            return;
        }
        long taken = storage.discharge(out);
        long budget = (long) Math.floor(taken * eta);
        for (int i = 0; i < receivers.size() && budget > 0; i++) {
            int give = (int) Math.min(requests.get(i), budget);
            if (give > 0) {
                receivers.get(i).acceptWireless(give);
                budget -= give;
            }
        }
    }
}
