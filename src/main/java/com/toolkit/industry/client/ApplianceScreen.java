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

public class ApplianceScreen extends AbstractContainerScreen<ApplianceMenu> {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(IndustryMod.MODID, "textures/gui/container/appliance.png");

    public ApplianceScreen(ApplianceMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        this.imageWidth = 176;
        this.imageHeight = 166;
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        g.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, leftPos, topPos, 0.0F, 0.0F, imageWidth, imageHeight, 256, 256);
        int status = menu.getStatus();
        boolean signal = status != ApplianceBlockEntity.STATUS_NO_SIGNAL;
        g.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, leftPos + 8, topPos + 6, signal ? 192.0F : 176.0F, 40.0F, 12, 12, 256, 256);
        int max = menu.getMaxProgress();
        int progress = menu.getProgress();
        if (max > 0 && progress > 0) {
            int w = Math.min(24, (progress * 24 + max - 1) / max);
            if (w > 0) {
                g.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, leftPos + 80, topPos + 35, 200.0F, 0.0F, w, 17, 256, 256);
            }
        }
    }
}
