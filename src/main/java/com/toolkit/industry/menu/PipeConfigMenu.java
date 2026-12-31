package com.toolkit.industry.menu;

import com.toolkit.industry.ModMenus;
import com.toolkit.industry.block.LogisticsPipeBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;

/**
 * 管道配置界面（无物品槽）：6 个面各一行，点按钮轮换该面模式 无 → 输出 → 输入 → 无。
 * 模式存于 {@link LogisticsPipeBlockEntity#modes}，用 ContainerData 把 6 面模式同步到客户端按钮文字；
 * 按钮 id 就是面序号（Direction.ordinal()：0 下、1 上、2 北、3 南、4 西、5 东）。
 */
public class PipeConfigMenu extends AbstractContainerMenu {
    public static final int DATA_COUNT = 6;
    public static final int FACES = 6;

    private final LogisticsPipeBlockEntity pipe; // 仅服务端非空
    private final ContainerData data;
    private final BlockPos pos;

    /** 服务端构造：直接操作管道方块实体。 */
    public PipeConfigMenu(int id, Inventory inv, LogisticsPipeBlockEntity pipe) {
        this(id, inv, pipe, pipeData(pipe), pipe.getBlockPos());
    }

    /** 客户端构造：读方块坐标，模式用本地 SimpleContainerData 接收服务端同步。 */
    public PipeConfigMenu(int id, Inventory inv, RegistryFriendlyByteBuf buf) {
        this(id, inv, null, new SimpleContainerData(DATA_COUNT), buf.readBlockPos());
    }

    private PipeConfigMenu(int id, Inventory inv, LogisticsPipeBlockEntity pipe, ContainerData data, BlockPos pos) {
        super(ModMenus.PIPE_CONFIG.get(), id);
        checkContainerDataCount(data, DATA_COUNT);
        this.pipe = pipe;
        this.data = data;
        this.pos = pos;
        this.addDataSlots(data);
    }

    private static ContainerData pipeData(LogisticsPipeBlockEntity pipe) {
        return new ContainerData() {
            @Override
            public int get(int index) {
                return index >= 0 && index < FACES ? pipe.modes[index] : 0;
            }

            @Override
            public void set(int index, int value) {
                if (index >= 0 && index < FACES) pipe.modes[index] = (byte) value;
            }

            @Override
            public int getCount() {
                return DATA_COUNT;
            }
        };
    }

    public int getFaceMode(int face) {
        return face >= 0 && face < FACES ? data.get(face) : 0;
    }

    public BlockPos pipePos() {
        return pos;
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (pipe == null || id < 0 || id >= FACES) return false;
        pipe.cycleFaceMode(id);
        return true;
    }

    @Override
    public boolean stillValid(Player player) {
        if (pipe != null) return Container.stillValidBlockEntity(pipe, player);
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }
}
