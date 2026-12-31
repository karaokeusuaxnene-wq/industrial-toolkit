package com.toolkit.industry.entity;

import java.util.function.Supplier;

import com.toolkit.industry.IndustryConfig;
import com.toolkit.industry.ModItems;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.vehicle.boat.Boat;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** 铁船：2 座，比木船慢（0.8×）。 */
public class IronBoatEntity extends Boat {
    public IronBoatEntity(EntityType<? extends Boat> type, Level level) {
        this(type, level, () -> ModItems.IRON_BOAT.get());
    }

    protected IronBoatEntity(EntityType<? extends Boat> type, Level level, Supplier<Item> dropItem) {
        super(type, level, dropItem);
    }

    protected double speedCap() {
        return IndustryConfig.BOAT_BASE_SPEED.get() * 0.8;
    }

    @Override
    public void tick() {
        super.tick();
        applySpeedControl();
    }

    protected void applySpeedControl() {
        Vec3 v = getDeltaMovement();
        double h = Math.hypot(v.x, v.z);
        if (h > 1e-4) {
            double cap = speedCap();
            if (h > cap) {
                double k = cap / h;
                setDeltaMovement(v.x * k, v.y, v.z * k);
            }
        }
    }
}
