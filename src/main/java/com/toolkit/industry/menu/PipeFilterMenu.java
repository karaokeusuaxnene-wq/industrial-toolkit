package com.toolkit.industry.menu;

import com.toolkit.industry.ModMenus;
import com.toolkit.industry.block.LogisticsPipeBlockEntity;

import io.netty.buffer.ByteBuf;
import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** 管道过滤：9 格白名单槽位 (8+col*18, 20)，标准背包 y=84/142；face 由打开菜单时的附加数据传入。 */
public class PipeFilterMenu extends AbstractContainerMenu {
    public static final int FILTER_SLOTS = 9;
    private final int face;
    private final Container container;

    /** 服务端构造：直接操作管道方块实体的过滤表。 */
    public PipeFilterMenu(int id, Inventory inv, LogisticsPipeBlockEntity pipe, int face) {
        this(id, inv, new PipeFilterContainer(pipe, face), face);
    }

    /** 客户端构造：读附加数据里的面序号，槽位用本地 SimpleContainer 镜像。 */
    public PipeFilterMenu(int id, Inventory inv, RegistryFriendlyByteBuf buf) {
        this(id, inv, new SimpleContainer(FILTER_SLOTS), buf.readVarInt());
        registerClientSide();
    }

    private void registerClientSide() {
        // nothing extra: 槽位布局已在公共构造器里建好
    }

    private PipeFilterMenu(int id, Inventory inv, Container container, int face) {
        super(ModMenus.PIPE_FILTER.get(), id);
        this.container = container;
        this.face = face;
        checkContainerSize(container, FILTER_SLOTS);
        for (int col = 0; col < FILTER_SLOTS; col++) {
            this.addSlot(new Slot(container, col, 8 + col * 18, 20));
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(inv, col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(inv, col, 8 + col * 18, 142));
        }
    }

    public int face() {
        return face;
    }

    @Override
    public boolean stillValid(Player player) {
        return container.stillValid(player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack result = ItemStack.EMPTY;
        Slot slot = this.slots.get(index);
        if (slot == null || !slot.hasItem()) return result;
        ItemStack stack = slot.getItem();
        result = stack.copy();
        if (index < FILTER_SLOTS) {
            if (!this.moveItemStackTo(stack, FILTER_SLOTS, FILTER_SLOTS + 36, true)) return ItemStack.EMPTY;
        } else if (this.moveItemStackTo(stack, 0, FILTER_SLOTS, false)) {
            // moved into filter
        } else if (index < FILTER_SLOTS + 27) {
            if (!this.moveItemStackTo(stack, FILTER_SLOTS + 27, FILTER_SLOTS + 36, false)) return ItemStack.EMPTY;
        } else {
            if (!this.moveItemStackTo(stack, FILTER_SLOTS, FILTER_SLOTS + 27, false)) return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        if (stack.getCount() == result.getCount()) return ItemStack.EMPTY;
        slot.onTake(player, stack);
        return result;
    }

    /** 把管道的 6 面 × 9 格过滤表之一适配成 9 格 Container。 */
    public static final class PipeFilterContainer implements Container {
        private final LogisticsPipeBlockEntity pipe;
        private final int face;

        public PipeFilterContainer(LogisticsPipeBlockEntity pipe, int face) {
            this.pipe = pipe;
            this.face = face;
        }

        @Override
        public int getContainerSize() {
            return FILTER_SLOTS;
        }

        @Override
        public boolean isEmpty() {
            for (int i = 0; i < FILTER_SLOTS; i++) {
                if (!getItem(i).isEmpty()) return false;
            }
            return true;
        }

        @Override
        public ItemStack getItem(int slot) {
            return pipe.filters.get(face * FILTER_SLOTS + slot);
        }

        @Override
        public ItemStack removeItem(int slot, int amount) {
            ItemStack out = ContainerHelper.removeItem(pipe.filters, face * FILTER_SLOTS + slot, amount);
            if (!out.isEmpty()) pipe.setChanged();
            return out;
        }

        @Override
        public ItemStack removeItemNoUpdate(int slot) {
            ItemStack out = ContainerHelper.takeItem(pipe.filters, face * FILTER_SLOTS + slot);
            pipe.setChanged();
            return out;
        }

        @Override
        public void setItem(int slot, ItemStack stack) {
            pipe.filters.set(face * FILTER_SLOTS + slot, stack);
            pipe.setChanged();
        }

        @Override
        public boolean canPlaceItem(int slot, ItemStack stack) {
            return true;
        }

        @Override
        public void setChanged() {
            pipe.setChanged();
        }

        @Override
        public boolean stillValid(Player player) {
            return Container.stillValidBlockEntity(pipe, player);
        }

        @Override
        public void clearContent() {
            for (int i = 0; i < FILTER_SLOTS; i++) {
                pipe.filters.set(face * FILTER_SLOTS + i, ItemStack.EMPTY);
            }
            pipe.setChanged();
        }
    }
}
