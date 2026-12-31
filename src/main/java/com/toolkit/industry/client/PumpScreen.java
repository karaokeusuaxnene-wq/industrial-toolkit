package com.toolkit.industry.client;

import com.toolkit.industry.IndustryMod;
import com.toolkit.industry.block.PumpBlockEntity;
import com.toolkit.industry.menu.PumpMenu;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

public class PumpScreen extends AbstractContainerScreen<PumpMenu> {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(IndustryMod.MODID, "textures/gui/container/pump.png");

    public PumpScreen(PumpMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        this.imageWidth = 176;
        this.imageHeight = 166;
    }

    private static int fluidColor(int kind) {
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
        int fh = Math.min(52, (int) ((long) menu.getFluid() * 52 / PumpBlockEntity.TANK_CAP));
        if (fh > 0) {
            g.fill(leftPos + 24, topPos + 18 + 52 - fh, leftPos + 36, topPos + 70, fluidColor(menu.getKind()));
        }
        int eh = Math.min(52, (int) ((long) menu.getEnergy() * 52 / PumpBlockEntity.ENERGY_CAP));
        if (eh > 0) {
            g.fill(leftPos + 44, topPos + 18 + 52 - eh, leftPos + 56, topPos + 70, 0xFF35B6C8);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(this.font, this.title, this.titleLabelX, this.titleLabelY, 0xFF404040, false);
        String key = switch (menu.getStatus()) {
            case PumpBlockEntity.STATUS_PUMPING -> "gui.industry.status.pump_pumping";
            case PumpBlockEntity.STATUS_NO_POWER -> "gui.industry.status.pump_no_power";
            case PumpBlockEntity.STATUS_DRY -> "gui.industry.status.pump_dry";
            case PumpBlockEntity.STATUS_FULL -> "gui.industry.status.pump_full";
            default -> "gui.industry.status.pump_idle";
        };
        int color = menu.getStatus() == PumpBlockEntity.STATUS_NO_POWER ? 0xFFAA2222 : 0xFF404040;
        g.drawString(this.font, Component.translatable(key), 64, 24, color, false);
        g.drawString(this.font, Component.translatable("gui.industry.fluid", menu.getFluid(), PumpBlockEntity.TANK_CAP), 64, 40, 0xFF404040, false);
        g.drawString(this.font, fluidName(menu.getKind()), 64, 52, 0xFF606060, false);
        g.drawString(this.font, Component.translatable("gui.industry.energy", menu.getEnergy(), PumpBlockEntity.ENERGY_CAP), 64, 64, 0xFF404040, false);
    }
}
