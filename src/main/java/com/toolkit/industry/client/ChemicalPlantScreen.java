package com.toolkit.industry.client;

import com.toolkit.industry.IndustryMod;
import com.toolkit.industry.block.ChemicalPlantBlockEntity;
import com.toolkit.industry.menu.ChemicalPlantMenu;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

public class ChemicalPlantScreen extends AbstractContainerScreen<ChemicalPlantMenu> {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(IndustryMod.MODID, "textures/gui/container/chemical_plant.png");

    public ChemicalPlantScreen(ChemicalPlantMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        this.imageWidth = 176;
        this.imageHeight = 190;
    }

    private static int fluidColor(int kind) {
        return switch (kind) {
            case 1 -> 0xFF3A2614;
            case 2 -> 0xFFD89020;
            default -> 0xFF40B8C0;
        };
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        g.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, leftPos, topPos, 0.0F, 0.0F, imageWidth, imageHeight, 256, 256);
        int max = menu.getMaxProgress();
        int progress = menu.getProgress();
        if (max > 0 && progress > 0) {
            int w = Math.min(24, (progress * 24 + max - 1) / max);
            if (w > 0) {
                g.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, leftPos + 92, topPos + 21, 200.0F, 0.0F, w, 17, 256, 256);
            }
        }
        int cap = ChemicalPlantBlockEntity.FLUID_CAP;
        int hIn = Math.min(48, menu.getFluidInAmount() * 48 / cap);
        if (hIn > 0) {
            g.fill(leftPos + 25, topPos + 50 + 48 - hIn, leftPos + 39, topPos + 50 + 48, fluidColor(menu.getFluidInKind()));
        }
        int hOut = Math.min(48, menu.getFluidOutAmount() * 48 / cap);
        if (hOut > 0) {
            g.fill(leftPos + 141, topPos + 50 + 48 - hOut, leftPos + 155, topPos + 50 + 48, fluidColor(menu.getFluidOutKind()));
        }
        int e = Math.min(48, menu.getEnergy() * 48 / Math.max(1, menu.getCap()));
        if (e > 0) {
            g.fill(leftPos + 69, topPos + 50 + 48 - e, leftPos + 75, topPos + 50 + 48, 0xFF35B6C8);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(this.font, this.title, this.titleLabelX, this.titleLabelY, 0xFF404040, false);
    }
}
