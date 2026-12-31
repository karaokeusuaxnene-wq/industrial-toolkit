package com.toolkit.industry.client;

import com.toolkit.industry.IndustryMod;
import com.toolkit.industry.menu.AccumulatorMenu;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

public class AccumulatorScreen extends AbstractContainerScreen<AccumulatorMenu> {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(IndustryMod.MODID, "textures/gui/container/energy_storage.png");

    public AccumulatorScreen(AccumulatorMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        this.imageWidth = 176;
        this.imageHeight = 110;
        this.inventoryLabelY = -1000;
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        g.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, leftPos, topPos, 0.0F, 0.0F, imageWidth, imageHeight, 256, 256);
        long energy = menu.getEnergy();
        long cap = menu.getCap();
        int h = cap <= 0 ? 0 : (int) Math.min(56, energy * 56 / cap);
        if (h > 0) {
            g.fill(leftPos + 81, topPos + 18 + 56 - h, leftPos + 95, topPos + 18 + 56, 0xFF35B6C8);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(this.font, this.title, this.titleLabelX, this.titleLabelY, 0xFF404040, false);
        g.drawString(this.font, Component.translatable("gui.industry.energy", menu.getEnergy(), menu.getCap()), 8, 86, 0xFF404040, false);
        g.drawString(this.font, Component.translatable("gui.industry.power", menu.getRate()), 8, 97, 0xFF404040, false);
    }
}
