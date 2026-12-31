package com.toolkit.industry.entity;

import com.toolkit.industry.IndustryConfig;
import com.toolkit.industry.ModFluids;

import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.boat.Boat;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/** 动力铁船：烧精炼油，满油时最高 2.5× 木船速度；没油退化为铁船速度。 */
public class PoweredIronBoatEntity extends IronBoatEntity {
    public static final int TANK = 2000;
    private static final EntityDataAccessor<Integer> DATA_FUEL = SynchedEntityData.defineId(PoweredIronBoatEntity.class, EntityDataSerializers.INT);
    private boolean inputUp;
    private int fuelUseCounter;

    public PoweredIronBoatEntity(EntityType<? extends Boat> type, Level level) {
        super(type, level, () -> com.toolkit.industry.ModItems.POWERED_IRON_BOAT.get());
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_FUEL, 0);
    }

    public int getFuel() {
        return entityData.get(DATA_FUEL);
    }

    public void setFuel(int value) {
        entityData.set(DATA_FUEL, Math.max(0, Math.min(TANK, value)));
    }

    public boolean isPowered() {
        return getFuel() > 0;
    }

    @Override
    public void setInput(boolean left, boolean right, boolean up, boolean down) {
        super.setInput(left, right, up, down);
        this.inputUp = up;
    }

    @Override
    protected double speedCap() {
        boolean driven = getControllingPassenger() != null;
        double base = IndustryConfig.BOAT_BASE_SPEED.get();
        return isPowered() && driven ? base * 2.5 : base * 0.8;
    }

    @Override
    protected void applySpeedControl() {
        Vec3 v = getDeltaMovement();
        double h = Math.hypot(v.x, v.z);
        boolean driven = getControllingPassenger() != null;
        if (isPowered() && driven && inputUp && h > 1e-4) {
            double target = IndustryConfig.BOAT_BASE_SPEED.get() * 2.5;
            if (h > target) {
                double k = target / h;
                setDeltaMovement(v.x * k, v.y, v.z * k);
            } else {
                double k = Math.min(target / h, 1.10);
                setDeltaMovement(v.x * k, v.y, v.z * k);
            }
            if (!level().isClientSide()) {
                if (++fuelUseCounter >= IndustryConfig.BOAT_TICKS_PER_MB.get()) {
                    fuelUseCounter = 0;
                    setFuel(getFuel() - 1);
                }
            }
        } else {
            super.applySpeedControl();
        }
    }

    /**
     * 骑乘状态下的右键入口。原版坐在船上时准星射线是从玩家眼睛往前的，几乎不会命中船体，
     * 所以 {@link #interact} 在骑乘时基本收不到调用；改由 PlayerInteractEvent 主动调用这里。
     * @return true 表示已经消耗掉这次右键（应拦截原版继续处理）。
     */
    public boolean tryRefuel(Player player, InteractionHand hand) {
        ItemStack st = player.getItemInHand(hand);
        if (!st.is(ModFluids.REFINED_OIL_BUCKET.get())) {
            return false;
        }
        if (getFuel() + 1000 <= TANK) {
            setFuel(getFuel() + 1000);
            if (!player.getAbilities().instabuild) {
                player.setItemInHand(hand, new ItemStack(Items.BUCKET));
            }
            player.displayClientMessage(Component.translatable("message.industry.boat_fuel", getFuel(), TANK), true);
        } else {
            player.displayClientMessage(Component.translatable("message.industry.boat_full", getFuel(), TANK), true);
        }
        return true;
    }

    /** 空手右键：只提示当前油量（客户端本地显示即可，油量随口令数据同步）。 */
    public void showFuel(Player player) {
        player.displayClientMessage(Component.translatable("message.industry.boat_fuel", getFuel(), TANK), true);
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (player.getVehicle() == this) {
            if (!level().isClientSide()) {
                if (!tryRefuel(player, hand) && player.getItemInHand(hand).isEmpty()) {
                    showFuel(player);
                }
            }
            return InteractionResult.SUCCESS;
        }
        return super.interact(player, hand);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putInt("OilFuel", getFuel());
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        setFuel(input.getIntOr("OilFuel", 0));
    }
}
