package com.toolkit.industry.client;

import com.toolkit.industry.network.OpenPipeFilterPayload;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

/**
 * 管道配置界面（176×132，无物品槽）：6 个面各一行 —— 方向名 + 模式按钮（无→输出→输入 轮换，红/白/浅蓝） + 过滤按钮。
 * 按钮 id = 面序号（Direction.ordinal()）；过滤按钮发 {@link OpenPipeFilterPayload} 由服务端打开该面的过滤白名单。
 */
public class PipeConfigScreen extends AbstractContainerScreen<com.toolkit.industry.menu.PipeConfigMenu> {
    private static final int ROWS = 6;
    private final Button[] modeButtons = new Button[ROWS];

    public PipeConfigScreen(com.toolkit.industry.menu.PipeConfigMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        this.imageWidth = 176;
        this.imageHeight = 132;
    }

    @Override
    protected void init() {
        super.init();
        for (int i = 0; i < ROWS; i++) {
            final int face = i;
            int y = topPos + 20 + i * 18;
            this.modeButtons[i] = this.addRenderableWidget(Button.builder(modeLabel(i), b -> {
                if (this.minecraft != null && this.minecraft.gameMode != null) {
                    this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, face);
                }
            }).bounds(leftPos + 46, y, 82, 16).build());
            this.addRenderableWidget(Button.builder(Component.translatable("gui.industry.pipe_filter_btn"), b ->
                    ClientPacketDistributor.sendToServer(new OpenPipeFilterPayload(this.menu.pipePos(), face))
            ).bounds(leftPos + 132, y, 36, 16).build());
        }
    }

    private Component modeLabel(int face) {
        int m = this.menu.getFaceMode(face);
        return switch (m) {
            case 1 -> Component.translatable("gui.industry.pipe_mode.out").withStyle(ChatFormatting.WHITE);
            case 2 -> Component.translatable("gui.industry.pipe_mode.in").withStyle(ChatFormatting.AQUA);
            default -> Component.translatable("gui.industry.pipe_mode.none").withStyle(ChatFormatting.RED);
        };
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        for (int i = 0; i < ROWS; i++) {
            if (this.modeButtons[i] != null) this.modeButtons[i].setMessage(modeLabel(i));
        }
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        int l = leftPos, t = topPos, r = leftPos + imageWidth, b = topPos + imageHeight;
        g.fill(l, t, r, b, 0xFFC6C6C6);
        g.fill(l, t, r, t + 1, 0xFF373737);
        g.fill(l, b - 1, r, b, 0xFFFFFFFF);
        g.fill(l, t, l + 1, b, 0xFF373737);
        g.fill(r - 1, t, r, b, 0xFFFFFFFF);
        for (int i = 0; i < ROWS; i++) {
            int y = t + 20 + i * 18;
            g.fill(l + 40, y, l + 130, y + 16, 0xFFB0B0B0);
            g.fill(l + 131, y, l + 169, y + 16, 0xFFB0B0B0);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(this.font, this.title, 8, 6, 0xFF404040, false);
        for (int i = 0; i < ROWS; i++) {
            Direction d = Direction.from3DDataValue(i);
            Component name = Component.translatable("gui.industry.pipe_dir." + d.getSerializedName());
            g.drawString(this.font, name, 10, 24 + i * 18, 0xFF404040, false);
        }
    }
}
