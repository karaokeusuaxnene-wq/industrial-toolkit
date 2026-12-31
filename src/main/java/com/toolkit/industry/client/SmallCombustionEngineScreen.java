package com.toolkit.industry.client;

import com.toolkit.industry.IndustryMod;
import com.toolkit.industry.block.SmallCombustionEngineBlockEntity;
import com.toolkit.industry.menu.SmallCombustionEngineMenu;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

public class SmallCombustionEngineScreen extends AbstractContainerScreen<SmallCombustionEngineMenu> {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(IndustryMod.MODID, "textures/gui/container/small_combustion_engine.png");

    public SmallCombustionEngineScreen(SmallCombustionEngineMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        this.imageWidth = 176;
        this.imageHeight = 166;
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        g.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, leftPos, topPos, 0.0F, 0.0F, imageWidth, imageHeight, 256, 256);
        int total = menu.getBurnTotal();
        int burn = menu.getBurnTime();
        if (total > 0 && burn > 0) {
            int l = Math.min(14, (int) Math.ceil(burn * 14.0 / total));
            if (l > 0) {
                g.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, leftPos + 57, topPos + 18 + 14 - l, 192.0F, 14.0F - l, 14, l, 256, 256);
            }
        }
        int energy = menu.getEnergy();
        int w = Math.min(66, energy * 66 / SmallCombustionEngineBlockEntity.CAPACITY);
        if (w > 0) {
            g.fill(leftPos + 87, topPos + 38, leftPos + 87 + w, topPos + 46, 0xFF3FB8C8);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(this.font, this.title, this.titleLabelX, this.titleLabelY, 0xFF404040, false);
        g.drawString(this.font, Component.translatable("gui.industry.energy", menu.getEnergy(), SmallCombustionEngineBlockEntity.CAPACITY), 8, 62, 0xFF404040, false);
        g.drawString(this.font, Component.translatable("gui.industry.power", com.toolkit.industry.IndustryConfig.SMALL_ENGINE_OUTPUT.get()), 8, 72, 0xFF404040, false);
    }
}
