package com.toolkit.industry.client;

import com.toolkit.industry.IndustryMod;
import com.toolkit.industry.block.FuelGeneratorBlockEntity;
import com.toolkit.industry.menu.FuelGeneratorMenu;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

public class FuelGeneratorScreen extends AbstractContainerScreen<FuelGeneratorMenu> {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(IndustryMod.MODID, "textures/gui/container/fuel_generator.png");

    public FuelGeneratorScreen(FuelGeneratorMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        this.imageWidth = 176;
        this.imageHeight = 166;
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        g.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, leftPos, topPos, 0.0F, 0.0F, imageWidth, imageHeight, 256, 256);
        int fh = Math.min(52, (int) ((long) menu.getFluid() * 52 / FuelGeneratorBlockEntity.TANK_CAP));
        if (fh > 0) {
            g.fill(leftPos + 24, topPos + 18 + 52 - fh, leftPos + 36, topPos + 70, 0xFFD89020);
        }
        int eh = Math.min(52, (int) ((long) menu.getEnergy() * 52 / FuelGeneratorBlockEntity.ENERGY_CAP));
        if (eh > 0) {
            g.fill(leftPos + 44, topPos + 18 + 52 - eh, leftPos + 56, topPos + 70, 0xFF35B6C8);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(this.font, this.title, this.titleLabelX, this.titleLabelY, 0xFF404040, false);
        String key = switch (menu.getStatus()) {
            case FuelGeneratorBlockEntity.STATUS_RUNNING -> "gui.industry.status.fg_running";
            case FuelGeneratorBlockEntity.STATUS_NO_OIL -> "gui.industry.status.fg_no_oil";
            case FuelGeneratorBlockEntity.STATUS_REDSTONE -> "gui.industry.status.fg_redstone";
            default -> "gui.industry.status.fg_idle";
        };
        int color = (menu.getStatus() == FuelGeneratorBlockEntity.STATUS_NO_OIL || menu.getStatus() == FuelGeneratorBlockEntity.STATUS_REDSTONE) ? 0xFFAA2222 : 0xFF404040;
        g.drawString(this.font, Component.translatable(key), 64, 24, color, false);
        g.drawString(this.font, Component.translatable("gui.industry.fluid", menu.getFluid(), FuelGeneratorBlockEntity.TANK_CAP), 64, 40, 0xFF404040, false);
        g.drawString(this.font, Component.translatable("gui.industry.power", 35), 64, 52, 0xFF606060, false);
        g.drawString(this.font, Component.translatable("gui.industry.energy", menu.getEnergy(), FuelGeneratorBlockEntity.ENERGY_CAP), 64, 64, 0xFF404040, false);
    }
}
