package com.toolkit.industry.block;

import javax.annotation.Nullable;

import com.toolkit.industry.ModBlockEntities;
import com.toolkit.industry.energy.EnergyEndpoint;
import com.toolkit.industry.energy.EnergyEndpointProxy;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * 多方块结构件（数字采矿机的机壳 / 发光面板 / 能量接口；精密制造台的 7 种外壳）的代理方块实体。
 * 不做任何独立逻辑，只做两件事：
 *  1) 作为能量端点代理：相邻电线 / 发电机 / 蓄电器 / 变压器经它把电送到核心（{@link #resolveEndpoint()}）；
 *  2) 记录核心位置，右键任意一格都能打开核心界面（见 {@link MachineStructures#openDigitalMenu} / {@link MachineStructures#openFabMenu}）。
 * 旧存档里没有方块实体的结构件，会在核心第一次 tick / 被右键时由 {@link MachineStructures#ensureDigitalParts} 懒创建。
 */
public class MachinePartBlockEntity extends BlockEntity implements EnergyEndpointProxy {
    @Nullable
    private BlockPos corePos;

    public MachinePartBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.MACHINE_PART.get(), pos, state);
    }

    /** 绑定所属核心位置（不触发额外逻辑，位置变了才标脏）。 */
    public void linkCore(@Nullable BlockPos core) {
        BlockPos imm = core == null ? null : core.immutable();
        if (imm == null ? corePos != null : !imm.equals(corePos)) {
            corePos = imm;
            setChanged();
        }
    }

    @Nullable
    public BlockPos getLinkedCore() {
        return corePos;
    }

    private boolean isFabPart() {
        return this.getBlockState().getBlock() instanceof FacingBlock;
    }

    private boolean isCoreBlock(BlockPos p, ServerLevel sl) {
        var b = sl.getBlockState(p).getBlock();
        return isFabPart() ? b instanceof PrecisionFabControllerBlock : b instanceof DigitalMiningMachineBlock;
    }

    @Nullable
    @Override
    public EnergyEndpoint resolveEndpoint() {
        if (!(level instanceof ServerLevel sl)) return null;
        if (corePos != null) {
            if (sl.isInWorldBounds(corePos) && isCoreBlock(corePos, sl)) {
                BlockEntity cbe = sl.getBlockEntity(corePos);
                if (cbe instanceof EnergyEndpoint ep && !(cbe instanceof MachinePartBlockEntity)) return ep;
            }
            corePos = null;
        }
        BlockPos found = isFabPart() ? MachineStructures.findFabCore(sl, worldPosition) : MachineStructures.findDigitalCore(sl, worldPosition);
        if (found == null) return null;
        corePos = found.immutable();
        BlockEntity cbe = sl.getBlockEntity(found);
        return cbe instanceof EnergyEndpoint ep ? ep : null;
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        if (corePos != null) output.putLong("Core", corePos.asLong());
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        var opt = input.getLong("Core");
        corePos = opt.isPresent() ? BlockPos.of(opt.get()) : null;
    }
}
