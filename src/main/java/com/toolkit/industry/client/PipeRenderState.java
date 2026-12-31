package com.toolkit.industry.client;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;

/** 物流管道渲染状态：本 tick 里每一条仍在管内的视觉物品及其位置/朝向。 */
public class PipeRenderState extends BlockEntityRenderState {
    public static final class Entry {
        public final ItemStackRenderState item = new ItemStackRenderState();
        public float x;
        public float y;
        public float z;
        public float rot;
    }

    public final List<Entry> entries = new ArrayList<>();
}
