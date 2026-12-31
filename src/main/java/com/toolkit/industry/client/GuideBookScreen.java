package com.toolkit.industry.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/**
 * 玩法指导手册界面：羊皮纸面板（340×210），8 页内容（语言键 guide.industry.pN.title / .body，正文用 \n 分段，自动换行），
 * 底部「上一页 / 下一页」按钮 + 页码，Esc 关闭。纯客户端界面，不需要服务端菜单。
 */
public class GuideBookScreen extends Screen {
    public static final int PAGES = 8;
    private static final int PANEL_W = 340;
    private static final int PANEL_H = 212;

    private int page = 0;
    private Button prevBtn;
    private Button nextBtn;

    public GuideBookScreen() {
        super(Component.translatable("guide.industry.title"));
    }

    public static void open() {
        Minecraft.getInstance().setScreen(new GuideBookScreen());
    }

    private int x0() {
        return (this.width - PANEL_W) / 2;
    }

    private int y0() {
        return (this.height - PANEL_H) / 2;
    }

    @Override
    protected void init() {
        super.init();
        int x = x0();
        int y = y0();
        this.prevBtn = this.addRenderableWidget(Button.builder(Component.translatable("guide.industry.prev"), b -> {
            if (page > 0) {
                page--;
                refreshButtons();
            }
        }).bounds(x + 18, y + PANEL_H - 26, 64, 18).build());
        this.nextBtn = this.addRenderableWidget(Button.builder(Component.translatable("guide.industry.next"), b -> {
            if (page < PAGES - 1) {
                page++;
                refreshButtons();
            }
        }).bounds(x + PANEL_W - 82, y + PANEL_H - 26, 64, 18).build());
        refreshButtons();
    }

    private void refreshButtons() {
        if (prevBtn != null) prevBtn.active = page > 0;
        if (nextBtn != null) nextBtn.active = page < PAGES - 1;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        // 遮罩
        g.fill(0, 0, this.width, this.height, 0x80000000);
        int x = x0();
        int y = y0();
        // 羊皮纸面板 + 边框
        g.fill(x, y, x + PANEL_W, y + PANEL_H, 0xFFF2E6C9);
        g.fill(x, y, x + PANEL_W, y + 2, 0xFF8A6A3A);
        g.fill(x, y + PANEL_H - 2, x + PANEL_W, y + PANEL_H, 0xFF8A6A3A);
        g.fill(x, y, x + 2, y + PANEL_H, 0xFF8A6A3A);
        g.fill(x + PANEL_W - 2, y, x + PANEL_W, y + PANEL_H, 0xFF8A6A3A);
        // 书脊装饰
        g.fill(x + 6, y + 4, x + 8, y + PANEL_H - 4, 0xFFD8C08A);
        // 页标题
        Component title = Component.translatable("guide.industry.p" + (page + 1) + ".title");
        g.drawCenteredString(this.font, title, x + PANEL_W / 2, y + 10, 0xFF5A3A1A);
        g.fill(x + PANEL_W / 2 - 60, y + 22, x + PANEL_W / 2 + 60, y + 23, 0xFFB89A60);
        // 正文（每个 \n 段落先按宽度折行）
        String body = Component.translatable("guide.industry.p" + (page + 1) + ".body").getString();
        int tx = x + 16;
        int ty = y + 28;
        int maxW = PANEL_W - 32;
        int lineH = 10;
        for (String para : body.split("\n", -1)) {
            if (para.isEmpty()) {
                ty += 5;
                continue;
            }
            for (FormattedCharSequence line : this.font.split(Component.literal(para), maxW)) {
                if (ty > y + PANEL_H - 34) break;
                g.drawString(this.font, line, tx, ty, 0xFF3A2A14, false);
                ty += lineH;
            }
        }
        // 页码
        g.drawCenteredString(this.font, Component.translatable("guide.industry.page", page + 1, PAGES),
                x + PANEL_W / 2, y + PANEL_H - 21, 0xFF6A5030);
        // 按钮（在最上层）
        super.render(g, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
