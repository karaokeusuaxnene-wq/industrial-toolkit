package com.toolkit.industry.client;

import com.toolkit.industry.IndustryMod;
import com.toolkit.industry.block.ApplianceBlockEntity;
import com.toolkit.industry.menu.ApplianceMenu;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

/** 小家电（面包机 / 电烤箱 / 小型粉碎机）：输入槽 (56,35)、输出槽 (116,35)、箭头 (80,35)。 */
public class ApplianceScreen extends AbstractContainerScreen<ApplianceMenu> {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(IndustryMod.MODID, "textures/gui/container/appliance.png");

    public ApplianceScreen(ApplianceMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        this.imageWidth = 176;
        this.imageHeight = 166;
        // 贴图左上角自带天线徽标（约 x 1..17），标题右移避开它
        this.titleLabelX = 26;
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        g.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, leftPos, topPos, 0.0F, 0.0F, imageWidth, imageHeight, 256, 256);
        int max = menu.getMaxProgress();
        int progress = menu.getProgress();
        if (max > 0 && progress > 0) {
            int w = Math.min(24, (progress * 24 + max - 1) / max);
            if (w > 0) {
                g.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, leftPos + 80, topPos + 35, 200.0F, 0.0F, w, 17, 256, 256);
            }
        }
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        super.renderLabels(g, mouseX, mouseY);
        int status = menu.getStatus();
        String key = switch (status) {
            case ApplianceBlockEntity.STATUS_RUNNING -> "gui.industry.status.running";
            case ApplianceBlockEntity.STATUS_NO_SIGNAL -> "gui.industry.status.no_signal";
            case ApplianceBlockEntity.STATUS_NO_POWER -> "gui.industry.status.no_power";
            case ApplianceBlockEntity.STATUS_OUTPUT_FULL -> "gui.industry.status.output_full";
            default -> "gui.industry.status.idle";
        };
        boolean bad = status == ApplianceBlockEntity.STATUS_NO_SIGNAL || status == ApplianceBlockEntity.STATUS_NO_POWER
                || status == ApplianceBlockEntity.STATUS_OUTPUT_FULL;
        int color = bad ? 0xFFAA2222 : (status == ApplianceBlockEntity.STATUS_RUNNING ? 0xFF206020 : 0xFF404040);
        g.drawString(this.font, Component.translatable("gui.industry.status", Component.translatable(key)), 8, 58, color, false);
        // 能量：右下角右对齐（小家电靠无线传能器供电，需要蓄电器上放传能器、机器在半径内）
        String eu = menu.getEnergy() + "/" + ApplianceBlockEntity.BUFFER + " EU";
        g.drawString(this.font, eu, imageWidth - 8 - this.font.width(eu), 58, 0xFF606060, false);
    }
}
