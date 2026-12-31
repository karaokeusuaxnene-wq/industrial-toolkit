package com.toolkit.industry.client;

import com.toolkit.industry.IndustryMod;
import com.toolkit.industry.block.FarmCoreBlockEntity;
import com.toolkit.industry.menu.FarmMachineMenu;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

public class FarmMachineScreen extends AbstractContainerScreen<FarmMachineMenu> {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(IndustryMod.MODID, "textures/gui/container/farm_machine.png");

    public FarmMachineScreen(FarmMachineMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        this.imageWidth = 176;
        this.imageHeight = 236;
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        g.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, leftPos, topPos, 0.0F, 0.0F, imageWidth, imageHeight, 256, 256);
        int eh = menu.getCap() <= 0 ? 0 : Math.min(44, (int) ((long) menu.getEnergy() * 44 / menu.getCap()));
        if (eh > 0) {
            g.fill(leftPos + 76, topPos + 20 + 44 - eh, leftPos + 84, topPos + 64, 0xFF35B6C8);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(this.font, this.title, this.titleLabelX, this.titleLabelY, 0xFF404040, false);
        String key = switch (menu.getStatus()) {
            case FarmCoreBlockEntity.STATUS_RUNNING -> "gui.industry.status.farm_running";
            case FarmCoreBlockEntity.STATUS_NO_POWER -> "gui.industry.status.farm_no_power";
            case FarmCoreBlockEntity.STATUS_INVALID -> "gui.industry.status.farm_invalid";
            case FarmCoreBlockEntity.STATUS_NO_FIELD -> "gui.industry.status.farm_no_field";
            case FarmCoreBlockEntity.STATUS_OUTPUT_FULL -> "gui.industry.status.farm_output_full";
            default -> "gui.industry.status.farm_idle";
        };
        int color = (menu.getStatus() == FarmCoreBlockEntity.STATUS_NO_POWER
                || menu.getStatus() == FarmCoreBlockEntity.STATUS_INVALID
                || menu.getStatus() == FarmCoreBlockEntity.STATUS_OUTPUT_FULL) ? 0xFFAA2222 : 0xFF404040;
        g.drawString(this.font, Component.translatable(key), 8, 82, color, false);
        g.drawString(this.font, Component.translatable("gui.industry.farm_field", menu.getFieldSize()), 8, 96, 0xFF404040, false);
        g.drawString(this.font, Component.translatable("gui.industry.energy", menu.getEnergy(), menu.getCap()), 8, 110, 0xFF606060, false);
    }
}
