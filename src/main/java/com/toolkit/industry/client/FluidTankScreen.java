package com.toolkit.industry.client;

import com.toolkit.industry.IndustryMod;
import com.toolkit.industry.menu.FluidTankMenu;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

public class FluidTankScreen extends AbstractContainerScreen<FluidTankMenu> {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(IndustryMod.MODID, "textures/gui/container/storage_tank.png");

    public FluidTankScreen(FluidTankMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        this.imageWidth = 176;
        this.imageHeight = 110;
        this.inventoryLabelY = -1000;
    }

    private static int colorFor(int kind) {
        return switch (kind) {
            case 1 -> 0xFF3A2614;
            case 2 -> 0xFFD89020;
            default -> 0xFF40B8C0;
        };
    }

    private static Component fluidName(int kind) {
        return switch (kind) {
            case 1 -> Component.translatable("fluid_type.industry.crude_oil");
            case 2 -> Component.translatable("fluid_type.industry.refined_oil");
            default -> Component.translatable("gui.industry.no_fluid");
        };
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        g.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, leftPos, topPos, 0.0F, 0.0F, imageWidth, imageHeight, 256, 256);
        int cap = menu.getCap();
        int amount = menu.getAmount();
        int h = cap <= 0 ? 0 : (int) Math.min(58, (long) amount * 58 / cap);
        if (h > 0) {
            g.fill(leftPos + 81, topPos + 19 + 58 - h, leftPos + 97, topPos + 19 + 58, colorFor(menu.getKind()));
        }
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(this.font, this.title, this.titleLabelX, this.titleLabelY, 0xFF404040, false);
        Component amount = Component.translatable("gui.industry.fluid", menu.getAmount(), menu.getCap());
        g.drawString(this.font, fluidName(menu.getKind()), 8, 84, 0xFF404040, false);
        g.drawString(this.font, amount, 8, 96, 0xFF404040, false);
    }
}
