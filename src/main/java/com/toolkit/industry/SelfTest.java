package com.toolkit.industry;

import com.toolkit.industry.block.AccumulatorBlockEntity;
import com.toolkit.industry.block.ChemicalPlantBlockEntity;
import com.toolkit.industry.block.MiningMachineBlockEntity;
import com.toolkit.industry.block.PowerOutputBlockEntity;
import com.toolkit.industry.energy.TransformerBlock;
import com.toolkit.industry.energy.WireBlock;
import com.toolkit.industry.block.PumpBlockEntity;
import net.minecraft.core.Direction;
import com.toolkit.industry.energy.WireConnection;

import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** 仅 -Dindustry.selftest=1 时生效：在出生点上空搭一个小场景，验证公式/电线/蓄电器/采矿机/掉落。 */
public final class SelfTest {
    private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger("IndustrySelfTest");
    private static boolean started;
    private static boolean failed;
    private static int ticks;
    private static ServerLevel level;
    private static BlockPos wirePos;
    private static BlockPos accPos;
    private static BlockPos minerPos;
    private static BlockPos enginePos;
    private static BlockPos plantPos;
    private static BlockPos acc2Pos;
    private static BlockPos tfAccPos;
    private static BlockPos pumpPos;
    private static BlockPos oilPos;
    private static BlockPos crusherPos;
    private static BlockPos plant2Pos;
    private static final StringBuilder details = new StringBuilder();

    private SelfTest() {
    }

    private static boolean active() {
        return System.getProperty("industry.selftest") != null;
    }

    private static void check(boolean ok, String what) {
        if (!ok) failed = true;
        details.append(ok ? "[ok]" : "[FAIL]").append(what).append(' ');
    }

    public static void onServerStarted(ServerStartedEvent event) {
        if (!active()) return;
        try {
            check(Math.abs(IndustryConfig.largeEfficiency(1) - 0.4) < 1e-6, "eta1");
            check(Math.abs(IndustryConfig.largeEfficiency(2) - 0.6) < 1e-6, "eta2");
            check(Math.abs(IndustryConfig.largeEfficiency(3) - 0.7) < 1e-6, "eta3");
            check(Math.abs(IndustryConfig.largeEfficiency(5) - 0.775) < 1e-6, "eta5");
            check(Math.abs(IndustryConfig.largeOutput(10) - 79.92) < 0.01, "P10");
            MinecraftServer server = event.getServer();
            level = server.overworld();
            BlockPos spawn = level.getLevelData().getRespawnData().pos();
            int x = spawn.getX(), z = spawn.getZ(), y = 200;
            for (int dx = 0; dx <= 8; dx++) {
                for (int dz = -2; dz <= 4; dz++) {
                    level.setBlock(new BlockPos(x + 2 + dx, y, z + dz), Blocks.AIR.defaultBlockState(), 3);
                    level.setBlock(new BlockPos(x + 2 + dx, y + 1, z + dz), Blocks.AIR.defaultBlockState(), 3);
                    level.setBlock(new BlockPos(x + 2 + dx, y + 2, z + dz), Blocks.AIR.defaultBlockState(), 3);
                }
            }
            BlockPos c1 = new BlockPos(x + 2, y, z);
            wirePos = new BlockPos(x + 3, y, z);
            accPos = new BlockPos(x + 4, y, z);
            level.setBlock(c1, ModBlocks.CREATIVE_ENERGY.get().defaultBlockState(), 3);
            level.setBlock(wirePos, ModBlocks.COPPER_WIRE.get().defaultBlockState(), 3);
            level.setBlock(accPos, ModBlocks.ENERGY_STORAGE.get().defaultBlockState(), 3);

            minerPos = new BlockPos(x + 3, y, z + 3);
            BlockPos c2 = new BlockPos(x + 3, y + 1, z + 3);
            level.setBlock(minerPos, ModBlocks.MINING_MACHINE.get().defaultBlockState(), 3);
            level.setBlock(c2, ModBlocks.CREATIVE_ENERGY.get().defaultBlockState(), 3);
            if (level.getBlockEntity(minerPos) instanceof MiningMachineBlockEntity mm) {
                mm.setRange(0, 1);
                mm.setRange(1, 1);
                mm.setZMin(y);
                mm.setZMax(y);
                mm.setItem(MiningMachineBlockEntity.SLOT_DRILL, new ItemStack(com.toolkit.industry.ModItems.STEEL_DRILL.get()));
            }
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if (dx == 0 && dz == 0) continue;
                    level.setBlock(minerPos.offset(dx, 0, dz), Blocks.STONE.defaultBlockState(), 3);
                }
            }
            // 上层两块石头：默认 Z 区间只有机器层时不该被挖到；把 Z 上限抬到 y+1 之后才挖
            level.setBlock(minerPos.offset(1, 1, 0), Blocks.STONE.defaultBlockState(), 3);
            level.setBlock(minerPos.offset(-1, 1, 0), Blocks.STONE.defaultBlockState(), 3);
            // 大型内燃机：电能出口 + 2 热机单元 + 进料口（1 煤）
            enginePos = new BlockPos(x + 2, y, z - 2);
            level.setBlock(enginePos, ModBlocks.POWER_OUTPUT.get().defaultBlockState(), 3);
            level.setBlock(enginePos.offset(1, 0, 0), ModBlocks.HEAT_ENGINE_UNIT.get().defaultBlockState(), 3);
            level.setBlock(enginePos.offset(2, 0, 0), ModBlocks.HEAT_ENGINE_UNIT.get().defaultBlockState(), 3);
            BlockPos inletPos = enginePos.offset(3, 0, 0);
            level.setBlock(inletPos, ModBlocks.FUEL_INLET.get().defaultBlockState(), 3);
            if (level.getBlockEntity(inletPos) instanceof com.toolkit.industry.block.FuelInletBlockEntity inlet) {
                inlet.setItem(0, new ItemStack(Items.COAL, 1));
            }
            // 大型内燃机 → 电线 → 蓄电器
            level.setBlock(enginePos.above(), ModBlocks.COPPER_WIRE.get().defaultBlockState(), 3);
            acc2Pos = enginePos.above(2);
            level.setBlock(acc2Pos, ModBlocks.ENERGY_STORAGE.get().defaultBlockState(), 3);
            // 变压器链路：创造能源 → 铜线 → 变压器(朝东输出) → 铜线 → 蓄电器
            BlockPos tA = new BlockPos(x + 2, y + 2, z);
            BlockPos tB = new BlockPos(x + 3, y + 2, z);
            BlockPos tC = new BlockPos(x + 4, y + 2, z);
            BlockPos tD = new BlockPos(x + 5, y + 2, z);
            tfAccPos = new BlockPos(x + 6, y + 2, z);
            level.setBlock(tA, ModBlocks.CREATIVE_ENERGY.get().defaultBlockState(), 3);
            level.setBlock(tB, ModBlocks.COPPER_WIRE.get().defaultBlockState(), 3);
            level.setBlock(tC, ModBlocks.TRANSFORMER.get().defaultBlockState().setValue(TransformerBlock.FACING, Direction.EAST), 3);
            level.setBlock(tD, ModBlocks.COPPER_WIRE.get().defaultBlockState(), 3);
            level.setBlock(tfAccPos, ModBlocks.ENERGY_STORAGE.get().defaultBlockState(), 3);
            // 泵：创造能源 → 泵，旁边放一格原油源方块
            pumpPos = new BlockPos(x + 9, y, z + 3);
            oilPos = new BlockPos(x + 9, y, z + 2);
            level.setBlock(pumpPos, ModBlocks.PUMP.get().defaultBlockState(), 3);
            level.setBlock(new BlockPos(x + 10, y, z + 3), ModBlocks.CREATIVE_ENERGY.get().defaultBlockState(), 3);
            level.setBlock(oilPos, ModFluids.CRUDE_OIL_BLOCK.get().defaultBlockState(), 2);
            // 化工厂：上方贴创造能源，放入 木炭1 + 煤炭2 → 石油 1000 mB
            plantPos = new BlockPos(x + 8, y, z);
            level.setBlock(plantPos, ModBlocks.CHEMICAL_PLANT.get().defaultBlockState(), 3);
            level.setBlock(plantPos.above(), ModBlocks.CREATIVE_ENERGY.get().defaultBlockState(), 3);
            if (level.getBlockEntity(plantPos) instanceof ChemicalPlantBlockEntity plant) {
                plant.setItem(0, new ItemStack(Items.CHARCOAL, 1));
                plant.setItem(1, new ItemStack(Items.COAL, 2));
            }
            // 无线链 + 小型粉碎机：带电蓄电器(500EU) 顶上传能器 → 8 格内粉碎机，煤炭→碳粉
            BlockPos wAccPos = new BlockPos(x + 6, y, z + 4);
            crusherPos = new BlockPos(x + 8, y, z + 4);
            level.setBlock(wAccPos, ModBlocks.ENERGY_STORAGE.get().defaultBlockState(), 3);
            if (level.getBlockEntity(wAccPos) instanceof AccumulatorBlockEntity wacc) {
                wacc.energy = 500;
            }
            level.setBlock(wAccPos.above(), ModBlocks.BASIC_WIRELESS_TRANSMITTER.get().defaultBlockState(), 3);
            level.setBlock(crusherPos, ModBlocks.SMALL_CRUSHER.get().defaultBlockState(), 3);
            if (level.getBlockEntity(crusherPos) instanceof com.toolkit.industry.block.ApplianceBlockEntity cr) {
                cr.setItem(0, new ItemStack(Items.COAL, 1));
            }
            // 化工厂2：硫磺粉 + 硝石粉 + 木炭 → 化学火药 ×3
            plant2Pos = new BlockPos(x + 10, y, z + 4);
            level.setBlock(plant2Pos, ModBlocks.CHEMICAL_PLANT.get().defaultBlockState(), 3);
            level.setBlock(plant2Pos.above(), ModBlocks.CREATIVE_ENERGY.get().defaultBlockState(), 3);
            if (level.getBlockEntity(plant2Pos) instanceof ChemicalPlantBlockEntity p2) {
                p2.setItem(0, new ItemStack(ModItems.SULFUR_DUST.get(), 1));
                p2.setItem(1, new ItemStack(ModItems.NITRATE_DUST.get(), 1));
                p2.setItem(2, new ItemStack(Items.CHARCOAL, 1));
            }
            started = true;
            LOG.info("[IndustrySelfTest] setup done");
        } catch (Throwable t) {
            failed = true;
            details.append("[EXCEPTION]").append(t).append(' ');
            LOG.info("[IndustrySelfTest] setup exception " + t);
        }
    }

    public static void onServerTick(ServerTickEvent.Post event) {
        if (!active() || !started) return;
        ticks++;
        if (ticks == 60) {
            if (level.getBlockEntity(accPos) instanceof AccumulatorBlockEntity acc) {
                check(acc.energy > 500, "acc=" + acc.energy);
            } else {
                check(false, "acc-missing");
            }
            // 电线模型状态：左右各贴机器应为 machine，其余为 none
            BlockState ws = level.getBlockState(wirePos);
            WireConnection west = ws.getValue(WireBlock.WEST);
            WireConnection east = ws.getValue(WireBlock.EAST);
            WireConnection up = ws.getValue(WireBlock.UP);
            check(west == WireConnection.MACHINE && east == WireConnection.MACHINE && up == WireConnection.NONE,
                    "wire-state=" + west + "/" + east + "/" + up);
            BlockState es = level.getBlockState(enginePos.above());
            check(es.getValue(WireBlock.DOWN) == WireConnection.MACHINE && es.getValue(WireBlock.UP) == WireConnection.MACHINE,
                    "wire-engine-state=" + es.getValue(WireBlock.DOWN) + "/" + es.getValue(WireBlock.UP));
        }
        if (ticks == 300) {
            if (level.getBlockEntity(enginePos) instanceof PowerOutputBlockEntity eng) {
                check(eng.valid && eng.units == 2, "engine units=" + eng.units + " valid=" + eng.valid);
                check(Math.abs(eng.efficiency - 0.6) < 1e-6, "engine eff=" + eng.efficiency);
                check(eng.fuelBuffer > 0, "engine fuel=" + eng.fuelBuffer);
            } else {
                check(false, "engine-missing");
            }
            if (level.getBlockEntity(acc2Pos) instanceof AccumulatorBlockEntity a2) {
                check(a2.energy > 500, "engine->wire->acc=" + a2.energy);
            } else {
                check(false, "engine-acc-missing");
            }
            if (level.getBlockEntity(plantPos) instanceof ChemicalPlantBlockEntity plant) {
                check(plant.fluidOut.getAmount() == 1000, "plant oil=" + plant.fluidOut.getAmount());
                check(plant.fluidOut.getFluid() == ModFluids.CRUDE_OIL.get(), "plant fluid=crude");
            } else {
                check(false, "plant-missing");
            }
            if (level.getBlockEntity(tfAccPos) instanceof AccumulatorBlockEntity tfa) {
                check(tfa.energy > 500, "transformer->acc=" + tfa.energy);
            } else {
                check(false, "transformer-acc-missing");
            }
            if (level.getBlockEntity(pumpPos) instanceof PumpBlockEntity pump) {
                check(pump.fluid.getAmount() >= 1000 && level.getBlockState(oilPos).isAir(),
                        "pump=" + pump.fluid.getAmount() + "mB oilGone=" + level.getBlockState(oilPos).isAir());
            } else {
                check(false, "pump-missing");
            }
            if (level.getBlockEntity(crusherPos) instanceof com.toolkit.industry.block.ApplianceBlockEntity cr) {
                int carbon = 0;
                for (int i = 0; i < 2; i++) {
                    if (cr.getItem(i).is(ModItems.CARBON_DUST.get())) carbon += cr.getItem(i).getCount();
                }
                check(carbon == 1 && cr.getItem(0).isEmpty(), "crusher carbon=" + carbon + " status=" + cr.status + " energy=" + cr.energy);
            } else {
                check(false, "crusher-missing");
            }
            if (level.getBlockEntity(plant2Pos) instanceof ChemicalPlantBlockEntity p2) {
                ItemStack gun = p2.getItem(ChemicalPlantBlockEntity.SLOT_OUT);
                check(gun.is(ModItems.CHEMICAL_GUNPOWDER.get()) && gun.getCount() == 3, "sulfur gunpowder=" + gun.getCount() + " " + gun.getItem());
            } else {
                check(false, "plant2-missing");
            }
            if (level.getBlockEntity(minerPos) instanceof MiningMachineBlockEntity mm) {
                check(mm.blocksMined == 8, "mined=" + mm.blocksMined);
                int cobble = 0;
                for (int i = 0; i < MiningMachineBlockEntity.SIZE; i++) {
                    if (mm.getItem(i).is(Items.COBBLESTONE)) cobble += mm.getItem(i).getCount();
                }
                check(cobble == 8, "cobble=" + cobble);
                check(mm.getEnergyStored() >= 0, "miner-energy=" + mm.getEnergyStored());
                check(mm.zMin == minerPos.getY() && mm.zMax == minerPos.getY(), "zrange=" + mm.zMin + ".." + mm.zMax);
                // Z 上限抬到 y+1，同时按下「停止」：这两块上层石头不应被挖
                mm.setZMax(minerPos.getY() + 1);
                mm.toggleEnabled();
            } else {
                check(false, "miner-missing");
            }
        }
        if (ticks == 320) {
            if (level.getBlockEntity(minerPos) instanceof MiningMachineBlockEntity mm) {
                check(mm.blocksMined == 8 && mm.status == MiningMachineBlockEntity.STATUS_STOPPED,
                        "stopped mined=" + mm.blocksMined + " status=" + mm.status);
                mm.toggleEnabled();
            }
        }
        if (ticks == 360) {
            if (level.getBlockEntity(minerPos) instanceof MiningMachineBlockEntity mm) {
                check(mm.blocksMined == 10, "zrange mined=" + mm.blocksMined);
                check(mm.enabled, "resumed=" + mm.enabled);
            }
        }
        if (ticks >= 380) {
            LOG.info("[IndustrySelfTest] RESULT " + (failed ? "FAIL" : "PASS") + " :: " + details);
            started = false;
            event.getServer().halt(false);
        }
    }
}
