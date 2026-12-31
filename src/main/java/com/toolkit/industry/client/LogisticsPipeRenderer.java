package com.toolkit.industry.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.toolkit.industry.block.LogisticsPipeBlockEntity;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * 物流管道客户端渲染：把服务端下发的「视觉物品」画在玻璃管里。
 * 坐标以方块中心为原点：进入点在 innerSide 方向边界，离开点在 outerSide 方向边界；
 * 直通（进/出正对）走直线，拐弯则经中心折线。
 */
public class LogisticsPipeRenderer implements BlockEntityRenderer<LogisticsPipeBlockEntity, PipeRenderState> {
    private final ItemModelResolver itemModelResolver;

    public LogisticsPipeRenderer(BlockEntityRendererProvider.Context context) {
        this.itemModelResolver = context.itemModelResolver();
    }

    @Override
    public PipeRenderState createRenderState() {
        return new PipeRenderState();
    }

    private static Vec3 sideVec(int dir) {
        Direction d = Direction.from3DDataValue(dir);
        return new Vec3(d.getStepX(), d.getStepY(), d.getStepZ());
    }

    @Override
    public void extractRenderState(LogisticsPipeBlockEntity be, PipeRenderState state, float partialTick, Vec3 cameraPos,
            ModelFeatureRenderer.CrumblingOverlay crumbling) {
        BlockEntityRenderer.super.extractRenderState(be, state, partialTick, cameraPos, crumbling);
        state.entries.clear();
        Level level = be.getLevel();
        if (level == null) return;
        double now = level.getGameTime() + partialTick;
        for (LogisticsPipeBlockEntity.Visual v : be.visuals) {
            if (v.stack() == null || v.stack().isEmpty()) continue;
            if (v.inDir() < 0 || v.inDir() > 5 || v.outDir() < 0 || v.outDir() > 5) continue;
            double t = (now - v.start()) / (double) v.duration();
            if (t < 0.0 || t > 1.0) continue;
            Vec3 center = new Vec3(0.5, 0.5, 0.5);
            Vec3 inSide = sideVec(v.inDir());
            Vec3 outSide = sideVec(v.outDir());
            Vec3 a = center.add(inSide.scale(0.5));
            Vec3 b = center.add(outSide.scale(0.5));
            Vec3 pos;
            if (inSide.dot(outSide) < -0.5) {
                pos = a.lerp(b, t);
            } else if (t < 0.5) {
                pos = a.lerp(center, t * 2.0);
            } else {
                pos = center.lerp(b, (t - 0.5) * 2.0);
            }
            PipeRenderState.Entry e = new PipeRenderState.Entry();
            e.x = (float) pos.x;
            e.y = (float) pos.y;
            e.z = (float) pos.z;
            e.rot = (float) ((now * 5.0 + v.inDir() * 55.0) % 360.0);
            this.itemModelResolver.updateForTopItem(e.item, v.stack(), ItemDisplayContext.NONE, level, be,
                    (int) (v.start() * 31L + v.inDir() * 7L + v.outDir()));
            state.entries.add(e);
        }
    }

    @Override
    public void submit(PipeRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        for (PipeRenderState.Entry e : state.entries) {
            poseStack.pushPose();
            poseStack.translate(e.x, e.y, e.z);
            poseStack.mulPose(Axis.YP.rotationDegrees(e.rot));
            poseStack.scale(0.28F, 0.28F, 0.28F);
            e.item.submit(poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
            poseStack.popPose();
        }
    }
}
