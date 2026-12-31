package com.toolkit.industry.item;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

/** 采矿机钻头：三档，决定速度倍率、最大输入功率、可挖硬度上限与（超导档）时运。 */
public class DrillItem extends Item {
    public enum Tier {
        STEEL("steel_drill", 1.0, 120, 30.0F, 0, 1200),
        TUNGSTEN("tungsten_drill", 1.8, 240, 60.0F, 0, 4000),
        SUPERCONDUCTOR("superconductor_drill", 3.0, 480, 60.0F, 3, 10000);

        public final String id;
        public final double speedMul;
        public final int maxPower;
        public final float hardnessCap;
        public final int fortune;
        public final int durability;

        Tier(String id, double speedMul, int maxPower, float hardnessCap, int fortune, int durability) {
            this.id = id;
            this.speedMul = speedMul;
            this.maxPower = maxPower;
            this.hardnessCap = hardnessCap;
            this.fortune = fortune;
            this.durability = durability;
        }
    }

    private final Tier tier;

    public DrillItem(Tier tier, Properties properties) {
        super(properties);
        this.tier = tier;
    }

    public Tier tier() {
        return tier;
    }

    public static Tier tierOf(ItemStack stack) {
        return stack != null && stack.getItem() instanceof DrillItem d ? d.tier : null;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, java.util.function.Consumer<Component> tooltip, TooltipFlag flag) {
        tooltip.accept(Component.translatable("tooltip.industry.drill",
                String.format(java.util.Locale.ROOT, "%.1f", tier.speedMul), tier.maxPower, (int) tier.hardnessCap));
    }
}
