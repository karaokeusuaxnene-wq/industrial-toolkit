package com.toolkit.industry.client;

import com.toolkit.industry.IndustryMod;
import com.toolkit.industry.block.PrecisionFabBlockEntity;
import com.toolkit.industry.menu.PrecisionFabMenu;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

/**
 * 精密制造台界面（176×166）：
 * 能量条可填充区 x=20..29, y=24..67（自底向上）；进度箭头底图 (86,33) 24×17、填充 sprite 画布 (200,0) 24×17；
 * 状态行 (8,70)；不画「物品栏」标签以免与状态行重叠。
 */
public class PrecisionFabScreen extends AbstractContainerScreen<PrecisionFabMenu> {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(IndustryMod.MODID, "textures/gui/container/precision_fab.png");

    public PrecisionFabScreen(PrecisionFabMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        this.imageWidth = 176;
        this.imageHeight = 166;
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        g.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, leftPos, topPos, 0.0F, 0.0F, imageWidth, imageHeight, 256, 256);
        int e = menu.getEnergy();
        int cap = Math.max(1, menu.getCap());
        int h = (int) Math.min(44L, (long) e * 44L / cap);
        if (h > 0) {
            g.fill(leftPos + 20, topPos + 24 + 44 - h, leftPos + 30, topPos + 68, 0xFF35B6C8);
        }
        int p = menu.getProgress();
        int m = menu.getMax();
        if (p > 0 && m > 0) {
            int w = Math.min(24, (p * 24 + m - 1) / m);
            if (w > 0) {
                g.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, leftPos + 86, topPos + 33, 200.0F, 0.0F, w, 17, 256, 256);
            }
        }
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(this.font, this.title, this.titleLabelX, this.titleLabelY, 0xFF404040, false);
        int status = menu.getStatus();
        String key = switch (status) {
            case PrecisionFabBlockEntity.STATUS_RUNNING -> "gui.industry.status.running";
            case PrecisionFabBlockEntity.STATUS_NO_POWER -> "gui.industry.status.no_power";
            case PrecisionFabBlockEntity.STATUS_NO_RECIPE -> "gui.industry.status.no_recipe";
            case PrecisionFabBlockEntity.STATUS_STRUCTURE -> "gui.industry.status.structure";
            case PrecisionFabBlockEntity.STATUS_OUTPUT_FULL -> "gui.industry.status.output_full";
            default -> "gui.industry.status.idle";
        };
        int color = (status == PrecisionFabBlockEntity.STATUS_NO_POWER || status == PrecisionFabBlockEntity.STATUS_NO_RECIPE
                || status == PrecisionFabBlockEntity.STATUS_STRUCTURE || status == PrecisionFabBlockEntity.STATUS_OUTPUT_FULL)
                ? 0xFFAA2222
                : status == PrecisionFabBlockEntity.STATUS_RUNNING ? 0xFF206020 : 0xFF404040;
        g.drawString(this.font, Component.translatable("gui.industry.precision.status", Component.translatable(key)), 8, 70, color, false);
        String eu = menu.getEnergy() + "/" + menu.getCap() + " EU";
        g.drawString(this.font, eu, 168 - this.font.width(eu), 70, 0xFF606060, false);
    }
}
