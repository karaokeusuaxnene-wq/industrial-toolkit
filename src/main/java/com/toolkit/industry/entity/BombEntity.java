package com.toolkit.industry.entity;

import com.toolkit.industry.ModEntities;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** 可调爆炸威力的炸弹实体（原版 TNT 写死 4.0）。 */
public class BombEntity extends PrimedTnt {
    private float power = 6.0f;

    public BombEntity(EntityType<? extends BombEntity> type, Level level) {
        super(type, level);
    }

    public void setPower(float power) {
        this.power = power;
    }

    public float getPower() {
        return power;
    }

    @Override
    protected void explode() {
        Level lvl = this.level();
        if (lvl instanceof net.minecraft.server.level.ServerLevel sl) {
            int radius = power >= 8.0F ? 4 : 3;
            int cap = power >= 8.0F ? 40 : 16;
            java.util.List<com.toolkit.industry.energy.BlastMining.OreHit> hits =
                    com.toolkit.industry.energy.BlastMining.collectOres(sl, this.blockPosition(), radius);
            lvl.explode(this, this.getX(), this.getY(0.0625), this.getZ(), power, Level.ExplosionInteraction.TNT);
            com.toolkit.industry.energy.BlastMining.award(sl, new net.minecraft.world.phys.Vec3(this.getX(), this.getY(), this.getZ()), hits, cap);
            return;
        }
        lvl.explode(this, this.getX(), this.getY(0.0625), this.getZ(), power, Level.ExplosionInteraction.TNT);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putFloat("Power", power);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        power = input.getFloatOr("Power", 6.0f);
    }
}
