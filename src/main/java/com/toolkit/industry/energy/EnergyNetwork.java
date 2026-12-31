package com.toolkit.industry.energy;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.toolkit.industry.ModBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * 电线网络结算。
 * 规则：损耗与通过上限取整段连通电线里的最低档（最差那根），与长度无关；
 * 发电/蓄电器送入的电能乘一次该系数，用电器从电线取走不再扣。
 */
public final class EnergyNetwork {
    private EnergyNetwork() {
    }

    /** 电线连通块内查找（含起点的所有电线），上限 4096 根。 */
    public static List<WireBlockEntity> collectWires(ServerLevel level, BlockPos start) {
        List<WireBlockEntity> wires = new ArrayList<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        Set<BlockPos> seen = new HashSet<>();
        queue.add(start);
        seen.add(start);
        while (!queue.isEmpty() && wires.size() < 4096) {
            BlockPos p = queue.poll();
            if (level.getBlockEntity(p) instanceof WireBlockEntity w) {
                wires.add(w);
            }
            for (Direction d : Direction.values()) {
                BlockPos n = p.relative(d);
                if (seen.add(n) && level.getBlockState(n).getBlock() instanceof WireBlock) {
                    queue.add(n);
                }
            }
        }
        return wires;
    }

    public static void update(ServerLevel level, BlockPos start, WireBlockEntity startBe, long gameTime) {
        List<WireBlockEntity> wires = collectWires(level, start);
        if (wires.isEmpty()) {
            return;
        }
        float eta = 1.0f;
        int flow = Integer.MAX_VALUE;
        long totalCap = 0;
        long pool = 0;
        // 端点分类：同一台变压器在输入侧是负载、在输出侧是电源（取决于相邻电线在它的哪一面）
        java.util.Map<BlockPos, EnergyEndpoint> consumerMap = new java.util.LinkedHashMap<>();
        java.util.Map<BlockPos, EnergyEndpoint.Generator> generatorMap = new java.util.LinkedHashMap<>();
        java.util.Map<BlockPos, EnergyEndpoint.Storage> storageMap = new java.util.LinkedHashMap<>();
        for (WireBlockEntity w : wires) {
            w.lastNetworkTick = gameTime;
            WireTier t = w.tier();
            eta = Math.min(eta, t.loss);
            flow = Math.min(flow, t.flow);
            totalCap += t.capacity;
            pool += w.energy;
            BlockPos wp = w.getBlockPos();
            for (Direction d : Direction.values()) {
                BlockPos n = wp.relative(d);
                if (level.getBlockState(n).getBlock() instanceof WireBlock) {
                    continue;
                }
                BlockEntity be = level.getBlockEntity(n);
                EnergyEndpoint ep = EnergyEndpoints.of(be);
                if (ep == null) {
                    continue;
                }
                // 多方块结构件的代理方块实体会解析到同一个核心端点：按端点对象去重，避免一份机器被重复请求多份功率
                if (ep instanceof EnergyEndpoint.Storage s) {
                    if (!storageMap.containsValue(s)) storageMap.put(n, s);
                } else if (ep instanceof TransformerBlockEntity tf) {
                    if (tf.isOutputFace(wp)) {
                        generatorMap.putIfAbsent(n, tf);
                    } else {
                        consumerMap.putIfAbsent(n, tf);
                    }
                } else if (ep instanceof EnergyEndpoint.Generator g) {
                    if (!generatorMap.containsValue(g)) generatorMap.put(n, g);
                } else {
                    if (!consumerMap.containsValue(ep)) consumerMap.put(n, ep);
                }
            }
        }
        List<EnergyEndpoint> consumers = new ArrayList<>(consumerMap.values());
        List<EnergyEndpoint.Generator> generators = new ArrayList<>(generatorMap.values());
        List<EnergyEndpoint.Storage> storages = new ArrayList<>(storageMap.values());
        long budget = flow;
        int n = consumers.size();
        long[] need = new long[n];
        for (int i = 0; i < n; i++) {
            need[i] = Math.max(0, consumers.get(i).getPullRequest());
        }
        // 1) 用电器直接从电线取电（不再扣损耗）
        long deficit = 0;
        for (int i = 0; i < n; i++) {
            if (need[i] <= 0) continue;
            long give = Math.min(pool, need[i]);
            if (give <= 0) break;
            long got = consumers.get(i).acceptEnergy(give);
            pool -= got;
            need[i] -= got;
        }
        for (int i = 0; i < n; i++) {
            deficit += Math.max(0, need[i]);
        }
        // 2) 电线不够 → 蓄电器放电注入电线（扣一次损耗）
        if (deficit > 0) {
            for (EnergyEndpoint.Storage s : storages) {
                if (deficit <= 0 || budget <= 0) break;
                long want = Math.min(s.requestDischarge(), Math.min(budget, (long) Math.ceil(deficit / eta)));
                if (want <= 0) continue;
                long out = s.discharge(want);
                if (out > 0) {
                    long in = (long) Math.floor(out * eta);
                    pool += in;
                    budget -= out;
                }
            }
            for (int i = 0; i < n; i++) {
                if (need[i] <= 0 || pool <= 0) continue;
                long give = Math.min(pool, need[i]);
                if (give <= 0) break;
                long got = consumers.get(i).acceptEnergy(give);
                pool -= got;
                need[i] -= got;
            }
        }
        // 3) 发电机把电送入电线（扣一次损耗，受网络剩余容量与通过上限约束）
        for (EnergyEndpoint.Generator g : generators) {
            if (budget <= 0) break;
            long room = totalCap - pool;
            if (room <= 0) break;
            long maxOut = Math.min(budget, (long) Math.floor(room / eta));
            if (maxOut <= 0) break;
            long out = g.generate(maxOut);
            if (out > 0) {
                pool += (long) Math.floor(out * eta);
                budget -= out;
            }
        }
        // 4) 电线余电给蓄电器充电
        for (EnergyEndpoint.Storage s : storages) {
            if (pool <= 0) break;
            long want = Math.min(Math.min(s.requestCharge(), pool), totalCap - pool + pool);
            if (want <= 0) continue;
            long got = s.acceptCharge(want);
            pool -= got;
        }
        // 5) 把剩余电量平分回每根电线
        if (pool < 0) pool = 0;
        if (pool > totalCap) pool = totalCap;
        long base = pool / wires.size();
        long rem = pool % wires.size();
        for (int i = 0; i < wires.size(); i++) {
            WireBlockEntity w = wires.get(i);
            long v = base + (i < rem ? 1 : 0);
            if (v > w.tier().capacity) v = w.tier().capacity;
            int nv = (int) Math.min(Integer.MAX_VALUE, v);
            if (w.energy != nv) {
                w.energy = nv;
                w.setChanged();
            }
        }
    }

    /** 发电/储能把电直接推给相邻的非电线端点：返回实际送出的能量。 */
    public static long pushDirect(net.minecraft.world.level.Level level, BlockPos pos, long maxOut) {
        long remaining = maxOut;
        long sent = 0;
        if (level == null) return 0;
        for (Direction d : Direction.values()) {
            if (remaining <= 0) break;
            BlockPos np = pos.relative(d);
            BlockEntity be = level.getBlockEntity(np);
            if (be == null || be instanceof WireBlockEntity) continue;
            EnergyEndpoint ep = EnergyEndpoints.of(be);
            if (ep == null) continue;
            long want;
            if (ep instanceof EnergyEndpoint.Storage s) {
                want = s.requestCharge();
            } else if (ep instanceof TransformerBlockEntity tf) {
                if (tf.isOutputFace(pos)) continue; // 正面是它的输出侧，不往里灌
                want = tf.getPullRequest();
            } else if (ep instanceof EnergyEndpoint.Generator) {
                continue;
            } else {
                want = ep.getPullRequest();
            }
            want = Math.min(want, remaining);
            if (want <= 0) continue;
            long got = (ep instanceof EnergyEndpoint.Storage s) ? s.acceptCharge(want) : ep.acceptEnergy(want);
            remaining -= got;
            sent += got;
        }
        return sent;
    }

    /** 蓄电器把电直接放给相邻的非电线用电器。 */
    public static long dischargeDirect(net.minecraft.world.level.Level level, BlockPos pos, long maxOut) {
        long remaining = maxOut;
        long sent = 0;
        if (level == null) return 0;
        for (Direction d : Direction.values()) {
            if (remaining <= 0) break;
            BlockEntity be = level.getBlockEntity(pos.relative(d));
            EnergyEndpoint ep = EnergyEndpoints.of(be);
            if (ep == null) continue;
            if (ep instanceof TransformerBlockEntity tf) {
                if (tf.isOutputFace(pos)) continue;
            } else if (ep instanceof EnergyEndpoint.Storage || ep instanceof EnergyEndpoint.Generator) {
                continue;
            }
            long want = Math.min(ep.getPullRequest(), remaining);
            if (want <= 0) continue;
            long got = ep.acceptEnergy(want);
            remaining -= got;
            sent += got;
        }
        return sent;
    }

    /** 用电器直接从相邻的非电线蓄电器取电。 */
    public static long pullFromStorages(net.minecraft.world.level.Level level, BlockPos pos, long maxIn) {
        long remaining = maxIn;
        long got = 0;
        if (level == null) return 0;
        for (Direction d : Direction.values()) {
            if (remaining <= 0) break;
            BlockEntity be = level.getBlockEntity(pos.relative(d));
            if (!(be instanceof EnergyEndpoint.Storage s)) continue;
            long want = Math.min(s.requestDischarge(), remaining);
            if (want <= 0) continue;
            long out = s.discharge(want);
            remaining -= out;
            got += out;
        }
        return got;
    }

    /**
     * 用电器从一整片多方块结构（所有格子的六面相邻）的蓄电器取电；
     * 同一台蓄电器会被多格贴到也只取一次（上限为它单 tick 的放电功率）。
     */
    public static long pullFromStoragesAround(net.minecraft.world.level.Level level, List<BlockPos> cells, long maxIn) {
        if (level == null || maxIn <= 0) return 0;
        long remaining = maxIn;
        java.util.Set<BlockPos> seen = new java.util.HashSet<>();
        for (BlockPos p : cells) {
            if (remaining <= 0) break;
            for (Direction d : Direction.values()) {
                if (remaining <= 0) break;
                BlockPos sp = p.relative(d);
                if (!seen.add(sp)) continue;
                BlockEntity be = level.getBlockEntity(sp);
                if (!(be instanceof EnergyEndpoint.Storage s)) continue;
                long want = Math.min(s.requestDischarge(), remaining);
                if (want <= 0) continue;
                long out = s.discharge(want);
                remaining -= out;
            }
        }
        return maxIn - remaining;
    }

    /** 电线网络汇总信息，供万用表显示。 */
    public static long[] inspect(ServerLevel level, BlockPos start) {
        List<WireBlockEntity> wires = collectWires(level, start);
        float eta = 1.0f;
        int flow = 0;
        long cap = 0;
        long stored = 0;
        for (WireBlockEntity w : wires) {
            WireTier t = w.tier();
            if (eta == 1.0f && flow == 0) {
                eta = t.loss;
                flow = t.flow;
            } else {
                eta = Math.min(eta, t.loss);
                flow = Math.min(flow, t.flow);
            }
            cap += t.capacity;
            stored += w.energy;
        }
        return new long[]{wires.size(), (long) (eta * 1000), flow, cap, stored};
    }

    public static boolean isWire(net.minecraft.world.level.block.state.BlockState state) {
        return state.getBlock() instanceof WireBlock;
    }
}
