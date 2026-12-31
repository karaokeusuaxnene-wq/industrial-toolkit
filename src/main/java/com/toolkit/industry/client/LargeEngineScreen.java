package com.toolkit.industry.client;

import java.util.Locale;

import com.toolkit.industry.IndustryMod;
import com.toolkit.industry.menu.LargeEngineMenu;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

public class LargeEngineScreen extends AbstractContainerScreen<LargeEngineMenu> {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(IndustryMod.MODID, "textures/gui/container/large_engine.png");

    public LargeEngineScreen(LargeEngineMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        this.imageWidth = 176;
        this.imageHeight = 120;
        this.inventoryLabelY = -1000;
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        g.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, leftPos, topPos, 0.0F, 0.0F, imageWidth, imageHeight, 256, 256);
        int pct = Math.min(1000, menu.getFuelPct());
        int h = pct * 52 / 1000;
        if (h > 0) {
            g.fill(leftPos + 149, topPos + 74 - h, leftPos + 159, topPos + 74, 0xFFE0902E);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(this.font, this.title, this.titleLabelX, this.titleLabelY, 0xFF404040, false);
        if (menu.isValid()) {
            double out = menu.getOutW100() / 100.0;
            int eff = menu.getUnits() > 0 ? (int) Math.round(out / (10.0 * menu.getUnits()) * 100.0) : 0;
            g.drawString(this.font, Component.translatable("gui.industry.engine.on", menu.getUnits()), 8, 24, 0xFF206020, false);
            g.drawString(this.font, Component.literal(String.format(Locale.ROOT, "效率: %d%%  输出: %.1f W", eff, out)), 8, 38, 0xFF404040, false);
            g.drawString(this.font, Component.translatable("gui.industry.energy", menu.getEnergy(), menu.getCap()), 8, 52, 0xFF404040, false);
            g.drawString(this.font, Component.translatable("gui.industry.engine.hint"), 8, 68, 0xFF606060, false);
            g.drawString(this.font, Component.translatable("gui.industry.engine.hint2"), 8, 84, 0xFF606060, false);
        } else {
            g.drawString(this.font, Component.translatable("gui.industry.engine.off"), 8, 24, 0xFFA02020, false);
            g.drawString(this.font, Component.translatable("gui.industry.engine.off2"), 8, 38, 0xFF606060, false);
        }
    }
}
