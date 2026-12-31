package com.toolkit.industry.energy;

import net.minecraft.world.Container;

/** 声明哪些槽位允许管道抽取/插入。 */
public interface ItemPort {
    Container container();
    int[] extractSlots();
    int[] insertSlots();
}
