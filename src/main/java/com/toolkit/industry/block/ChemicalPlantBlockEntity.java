package com.toolkit.industry.block;

import java.util.ArrayList;
import java.util.List;

import com.toolkit.industry.ModBlockEntities;
import com.toolkit.industry.ModFluids;
import com.toolkit.industry.ModItems;
import com.toolkit.industry.energy.EnergyEndpoint;
import com.toolkit.industry.energy.EnergyNetwork;
import com.toolkit.industry.energy.FluidHolder;
import com.toolkit.industry.energy.ItemPort;
import com.toolkit.industry.menu.ChemicalPlantMenu;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.fluids.FluidStack;

/** 化工厂：3 物品输入 + 1 物品输出 + 1 液体输入罐 + 1 液体输出罐，10 W 有线用电。 */
public class ChemicalPlantBlockEntity extends BlockEntity implements Container, MenuProvider, ContainerData, EnergyEndpoint, ItemPort, FluidHolder {
    public static final int SIZE = 4;
    public static final int SLOT_OUT = 3;
    public static final int FLUID_CAP = 4000;
    public static final int ENERGY_CAP = 10000;
    public static final int MAX_INPUT = 60;

    public static final int DATA_PROGRESS = 0;
    public static final int DATA_MAX = 1;
    public static final int DATA_ENERGY = 2;
    public static final int DATA_CAP = 3;
    public static final int DATA_FIN = 4;
    public static final int DATA_FOUT = 5;
    public static final int DATA_STATUS = 6;
    public static final int DATA_FIN_KIND = 7;
    public static final int DATA_FOUT_KIND = 8;
    public static final int DATA_COUNT = 9;

    public static final int STATUS_IDLE = 0;
    public static final int STATUS_RUNNING = 1;
    public static final int STATUS_NO_POWER = 2;
    public static final int STATUS_NO_RECIPE = 3;

    public record ChemRecipe(String id, ItemStack[] itemInputs, FluidStack fluidInput, ItemStack itemOutput, FluidStack fluidOutput, int time, int energy) {
    }

    private static List<ChemRecipe> RECIPES = null;

    public static List<ChemRecipe> recipes() {
        if (RECIPES == null) {
            List<ChemRecipe> list = new ArrayList<>();
            list.add(new ChemRecipe("oil", new ItemStack[]{new ItemStack(Items.CHARCOAL, 1), new ItemStack(Items.COAL, 2)}, FluidStack.EMPTY, ItemStack.EMPTY, new FluidStack(ModFluids.CRUDE_OIL.get(), 1000), 100, 1000));
            list.add(new ChemRecipe("refine", new ItemStack[0], new FluidStack(ModFluids.CRUDE_OIL.get(), 1000), new ItemStack(ModItems.ALKANE_FUEL.get(), 1), new FluidStack(ModFluids.REFINED_OIL.get(), 1000), 100, 1000));
            list.add(new ChemRecipe("gunpowder", new ItemStack[]{new ItemStack(Items.CHARCOAL, 1), new ItemStack(Items.SAND, 1), new ItemStack(Items.SUGAR, 1)}, FluidStack.EMPTY, new ItemStack(ModItems.CHEMICAL_GUNPOWDER.get(), 2), FluidStack.EMPTY, 100, 600));
            list.add(new ChemRecipe("plastic", new ItemStack[]{new ItemStack(ModItems.ALKANE_FUEL.get(), 1), new ItemStack(Items.COAL, 1)}, FluidStack.EMPTY, new ItemStack(ModItems.PLASTIC.get(), 2), FluidStack.EMPTY, 100, 500));
            list.add(new ChemRecipe("purify_iron", new ItemStack[]{new ItemStack(ModItems.LOW_PURITY_IRON_ORE.get(), 2)}, FluidStack.EMPTY, new ItemStack(Items.RAW_IRON, 1), FluidStack.EMPTY, 80, 800));
            list.add(new ChemRecipe("purify_copper", new ItemStack[]{new ItemStack(ModItems.LOW_PURITY_COPPER_ORE.get(), 2)}, FluidStack.EMPTY, new ItemStack(Items.RAW_COPPER, 1), FluidStack.EMPTY, 80, 800));
            list.add(new ChemRecipe("purify_gold", new ItemStack[]{new ItemStack(ModItems.LOW_PURITY_GOLD_ORE.get(), 2)}, FluidStack.EMPTY, new ItemStack(Items.RAW_GOLD, 1), FluidStack.EMPTY, 80, 800));
            list.add(new ChemRecipe("steel", new ItemStack[]{new ItemStack(Items.IRON_INGOT, 1), new ItemStack(ModItems.CARBON_DUST.get(), 1)}, FluidStack.EMPTY, new ItemStack(ModItems.STEEL_INGOT.get(), 1), FluidStack.EMPTY, 120, 1200));
            list.add(new ChemRecipe("gunpowder_sulfur", new ItemStack[]{new ItemStack(ModItems.SULFUR_DUST.get(), 1), new ItemStack(ModItems.NITRATE_DUST.get(), 1), new ItemStack(Items.CHARCOAL, 1)}, FluidStack.EMPTY, new ItemStack(ModItems.CHEMICAL_GUNPOWDER.get(), 3), FluidStack.EMPTY, 100, 600));
            list.add(new ChemRecipe("tungsten_steel", new ItemStack[]{new ItemStack(ModItems.STEEL_INGOT.get(), 1), new ItemStack(ModItems.TUNGSTEN_INGOT.get(), 1), new ItemStack(ModItems.CARBON_DUST.get(), 1)}, FluidStack.EMPTY, new ItemStack(ModItems.TUNGSTEN_STEEL_INGOT.get(), 2), FluidStack.EMPTY, 120, 1200));
            RECIPES = list;
        }
        return RECIPES;
    }

    private final NonNullList<ItemStack> items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
    public FluidStack fluidIn = FluidStack.EMPTY;
    public FluidStack fluidOut = FluidStack.EMPTY;
    public int energy;
    public int progress;
    public int currentRecipe = -1;
    public int status = STATUS_IDLE;

    public ChemicalPlantBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.CHEMICAL_PLANT.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, ChemicalPlantBlockEntity be) {
        if (level == null || level.isClientSide()) {
            return;
        }
        boolean dirty = false;
        long room = Math.max(0, Math.min(MAX_INPUT, ENERGY_CAP - be.energy));
        if (room > 0) {
            long pulled = EnergyNetwork.pullFromStorages(level, pos, room);
            if (pulled > 0) {
                be.energy += (int) Math.min(pulled, room);
                dirty = true;
            }
        }
        // 当前配方失效检查
        if (be.currentRecipe >= 0) {
            ChemRecipe r = recipes().get(be.currentRecipe);
            if (!be.hasInputs(r) || !be.hasOutputRoom(r)) {
                be.currentRecipe = -1;
                be.progress = 0;
                dirty = true;
            }
        }
        if (be.currentRecipe < 0) {
            int found = -1;
            List<ChemRecipe> list = recipes();
            for (int i = 0; i < list.size(); i++) {
                ChemRecipe r = list.get(i);
                if (be.hasInputs(r) && be.hasOutputRoom(r)) {
                    found = i;
                    break;
                }
            }
            if (found >= 0) {
                be.currentRecipe = found;
                be.progress = 0;
                dirty = true;
            }
        }
        if (be.currentRecipe >= 0) {
            ChemRecipe r = recipes().get(be.currentRecipe);
            int perTick = Math.max(1, (int) Math.ceil((double) r.energy / r.time));
            if (be.energy >= perTick) {
                be.energy -= perTick;
                be.progress++;
                be.status = STATUS_RUNNING;
                dirty = true;
                if (be.progress >= r.time) {
                    be.finish(r);
                    be.progress = 0;
                    be.currentRecipe = -1;
                }
            } else {
                be.status = STATUS_NO_POWER;
            }
        } else {
            be.status = be.isExhausted() ? STATUS_IDLE : STATUS_NO_RECIPE;
        }
        if (dirty) {
            be.setChanged();
        }
    }

    private boolean isExhausted() {
        for (int i = 0; i < SLOT_OUT; i++) if (!items.get(i).isEmpty()) return false;
        return fluidIn.isEmpty();
    }

    private boolean hasInputs(ChemRecipe r) {
        if (!r.fluidInput().isEmpty()) {
            if (fluidIn.isEmpty() || !FluidStack.isSameFluidSameComponents(fluidIn, r.fluidInput()) || fluidIn.getAmount() < r.fluidInput().getAmount()) {
                return false;
            }
        }
        int[] avail = new int[3];
        for (int i = 0; i < 3; i++) avail[i] = items.get(i).getCount();
        for (ItemStack in : r.itemInputs()) {
            int need = in.getCount();
            for (int i = 0; i < 3 && need > 0; i++) {
                if (avail[i] > 0 && !items.get(i).isEmpty() && items.get(i).is(in.getItem())) {
                    int take = Math.min(need, avail[i]);
                    avail[i] -= take;
                    need -= take;
                }
            }
            if (need > 0) return false;
        }
        return true;
    }

    private boolean hasOutputRoom(ChemRecipe r) {
        if (!r.itemOutput().isEmpty()) {
            ItemStack out = items.get(SLOT_OUT);
            if (!out.isEmpty()) {
                if (!ItemStack.isSameItemSameComponents(out, r.itemOutput())) return false;
                if (out.getCount() + r.itemOutput().getCount() > out.getMaxStackSize()) return false;
            }
        }
        if (!r.fluidOutput().isEmpty()) {
            if (!fluidOut.isEmpty()) {
                if (!FluidStack.isSameFluidSameComponents(fluidOut, r.fluidOutput())) return false;
                if (fluidOut.getAmount() + r.fluidOutput().getAmount() > FLUID_CAP) return false;
            } else if (r.fluidOutput().getAmount() > FLUID_CAP) {
                return false;
            }
        }
        return true;
    }

    private void consumeInputs(ChemRecipe r) {
        for (ItemStack in : r.itemInputs()) {
            int need = in.getCount();
            for (int i = 0; i < 3 && need > 0; i++) {
                ItemStack s = items.get(i);
                if (!s.isEmpty() && s.is(in.getItem())) {
                    int take = Math.min(need, s.getCount());
                    s.shrink(take);
                    need -= take;
                    if (s.isEmpty()) items.set(i, ItemStack.EMPTY);
                }
            }
        }
        if (!r.fluidInput().isEmpty()) {
            if (fluidIn.getAmount() > r.fluidInput().getAmount()) {
                fluidIn.shrink(r.fluidInput().getAmount());
            } else {
                fluidIn = FluidStack.EMPTY;
            }
        }
    }

    private void finish(ChemRecipe r) {
        consumeInputs(r);
        if (!r.itemOutput().isEmpty()) {
            ItemStack out = items.get(SLOT_OUT);
            if (out.isEmpty()) {
                items.set(SLOT_OUT, r.itemOutput().copy());
            } else {
                out.grow(r.itemOutput().getCount());
            }
        }
        if (!r.fluidOutput().isEmpty()) {
            if (fluidOut.isEmpty()) {
                fluidOut = r.fluidOutput().copy();
            } else {
                fluidOut.grow(r.fluidOutput().getAmount());
            }
        }
    }

    // ---------------- EnergyEndpoint ----------------

    @Override
    public long getEnergyStored() {
        return energy;
    }

    @Override
    public long getMaxEnergyStored() {
        return ENERGY_CAP;
    }

    @Override
    public long getPullRequest() {
        return Math.max(0, Math.min(MAX_INPUT, ENERGY_CAP - energy));
    }

    @Override
    public long acceptEnergy(long amount) {
        long got = Math.min(Math.max(0, amount), Math.max(0, ENERGY_CAP - energy));
        if (got > 0) {
            energy += (int) got;
            setChanged();
        }
        return got;
    }

    // ---------------- Container ----------------

    @Override
    public int getContainerSize() {
        return SIZE;
    }

    @Override
    public boolean isEmpty() {
        for (ItemStack s : items) if (!s.isEmpty()) return false;
        return true;
    }

    @Override
    public ItemStack getItem(int slot) {
        return items.get(slot);
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        return ContainerHelper.removeItem(items, slot, amount);
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        return ContainerHelper.takeItem(items, slot);
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        items.set(slot, stack);
        if (stack.getCount() > getMaxStackSize(stack)) stack.setCount(getMaxStackSize(stack));
        setChanged();
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return slot < SLOT_OUT;
    }

    @Override
    public boolean stillValid(Player player) {
        return Container.stillValidBlockEntity(this, player);
    }

    @Override
    public void clearContent() {
        items.clear();
        fluidIn = FluidStack.EMPTY;
        fluidOut = FluidStack.EMPTY;
    }

    @Override
    public Container container() {
        return this;
    }

    @Override
    public int[] extractSlots() {
        return new int[]{SLOT_OUT};
    }

    @Override
    public int[] insertSlots() {
        return new int[]{0, 1, 2};
    }

    // ---------------- FluidHolder ----------------

    @Override
    public int getTankCount() {
        return 2;
    }

    @Override
    public FluidStack getFluid(int tank) {
        return tank == 0 ? fluidIn : fluidOut;
    }

    @Override
    public int getCapacity(int tank) {
        return FLUID_CAP;
    }

    @Override
    public boolean canFill(int tank, FluidStack resource) {
        if (tank != 0 || resource.isEmpty()) return false;
        if (fluidIn.isEmpty()) return true;
        return FluidStack.isSameFluidSameComponents(fluidIn, resource);
    }

    @Override
    public boolean canDrain(int tank) {
        return tank == 1 && !fluidOut.isEmpty();
    }

    @Override
    public int fill(int tank, FluidStack resource, boolean simulate) {
        if (!canFill(tank, resource)) return 0;
        int room = FLUID_CAP - fluidIn.getAmount();
        int filled = Math.min(room, resource.getAmount());
        if (filled <= 0) return 0;
        if (!simulate) {
            if (fluidIn.isEmpty()) fluidIn = resource.copyWithAmount(filled);
            else fluidIn.grow(filled);
            setChanged();
        }
        return filled;
    }

    @Override
    public FluidStack drain(int tank, int maxAmount, boolean simulate) {
        if (tank != 1 || fluidOut.isEmpty() || maxAmount <= 0) return FluidStack.EMPTY;
        int amt = Math.min(maxAmount, fluidOut.getAmount());
        FluidStack out = fluidOut.copyWithAmount(amt);
        if (!simulate) {
            if (fluidOut.getAmount() > amt) fluidOut.shrink(amt);
            else fluidOut = FluidStack.EMPTY;
            setChanged();
        }
        return out;
    }

    // ---------------- Data / Menu ----------------

    @Override
    public int get(int index) {
        return switch (index) {
            case DATA_PROGRESS -> progress;
            case DATA_MAX -> currentRecipe >= 0 ? recipes().get(currentRecipe).time() : 0;
            case DATA_ENERGY -> energy;
            case DATA_CAP -> ENERGY_CAP;
            case DATA_FIN -> fluidIn.getAmount();
            case DATA_FOUT -> fluidOut.getAmount();
            case DATA_STATUS -> status;
            case DATA_FIN_KIND -> FluidTankBlockEntity.fluidKind(fluidIn);
            case DATA_FOUT_KIND -> FluidTankBlockEntity.fluidKind(fluidOut);
            default -> 0;
        };
    }

    @Override
    public void set(int index, int value) {
        switch (index) {
            case DATA_PROGRESS -> progress = value;
            case DATA_MAX -> {
            }
            case DATA_ENERGY -> energy = value;
            case DATA_FIN -> {
            }
            case DATA_FOUT -> {
            }
            case DATA_STATUS -> status = value;
            default -> {
            }
        }
    }

    @Override
    public int getCount() {
        return DATA_COUNT;
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("container.industry.chemical_plant");
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
        return new ChemicalPlantMenu(id, inv, this);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        ContainerHelper.saveAllItems(output, items);
        output.putInt("Energy", energy);
        output.putInt("Progress", progress);
        output.putString("Recipe", currentRecipe >= 0 ? recipes().get(currentRecipe).id() : "");
        saveFluid(output, "In", fluidIn);
        saveFluid(output, "Out", fluidOut);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        ContainerHelper.loadAllItems(input, items);
        energy = input.getIntOr("Energy", 0);
        progress = input.getIntOr("Progress", 0);
        String rid = input.getStringOr("Recipe", "");
        currentRecipe = -1;
        for (int i = 0; i < recipes().size(); i++) {
            if (recipes().get(i).id().equals(rid)) {
                currentRecipe = i;
                break;
            }
        }
        fluidIn = loadFluid(input, "In");
        fluidOut = loadFluid(input, "Out");
    }

    private static void saveFluid(ValueOutput output, String prefix, FluidStack stack) {
        output.putInt(prefix + "Amt", stack.getAmount());
        output.putString(prefix + "Fluid", stack.isEmpty() ? "" : BuiltInRegistries.FLUID.getKey(stack.getFluid()).toString());
    }

    private static FluidStack loadFluid(ValueInput input, String prefix) {
        int amt = input.getIntOr(prefix + "Amt", 0);
        String id = input.getStringOr(prefix + "Fluid", "");
        if (amt <= 0 || id.isEmpty()) return FluidStack.EMPTY;
        Identifier key = Identifier.tryParse(id);
        if (key == null) return FluidStack.EMPTY;
        Fluid f = BuiltInRegistries.FLUID.getValue(key);
        if (f == null) return FluidStack.EMPTY;
        return new FluidStack(f, Math.min(amt, FLUID_CAP));
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return this.saveCustomOnly(registries);
    }
}
