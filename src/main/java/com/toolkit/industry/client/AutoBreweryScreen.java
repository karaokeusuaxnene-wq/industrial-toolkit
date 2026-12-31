package com.toolkit.industry.client;

import java.util.List;

import com.toolkit.industry.brewery.AutoBreweryBlockEntity;
import com.toolkit.industry.brewery.AutoBreweryMenu;
import com.toolkit.industry.IndustryMod;
import com.toolkit.industry.brewery.BrewGraph;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;

/**
 * 自动化炼药台 GUI（248×232 面板，贴图 256×256）。
 * 贴图左上 248×232 是面板（槽位底图已画在里面），(0,232)/(16,232) 是空的/点燃的火焰 14×14 精灵。
 * 进度条、状态行、目标按钮、偏好按钮、目标药水弹窗全部用代码绘制。
 */
public class AutoBreweryScreen extends AbstractContainerScreen<AutoBreweryMenu> {
    private static final Identifier TEXTURE =
            Identifier.fromNamespaceAndPath(IndustryMod.MODID, "textures/gui/container/auto_brewery.png");
    private static final int OK_COLOR = 0x404040;
    private static final int BAD_COLOR = 0xAA2222;
    private static final int POPUP_COLS = 6;
    private static final int POPUP_ROWS = 7;

    private BrewGraph graph;
    private boolean popupOpen;
    private int popupScroll;
    private int popupX;
    private int popupY;
    private int popupW;
    private int popupH;

    public AutoBreweryScreen(AutoBreweryMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = 248;
        this.imageHeight = 232;
        this.titleLabelX = 8;
        this.titleLabelY = 6;
        this.inventoryLabelX = AutoBreweryMenu.INV_X;
        this.inventoryLabelY = 142;
    }

    @Override
    protected void init() {
        super.init();
        this.popupW = 4 + POPUP_COLS * 18 + 4;
        this.popupH = 12 + POPUP_ROWS * 18 + 4;
        this.popupX = this.leftPos + this.imageWidth - this.popupW - 4;
        this.popupY = this.topPos + 22;
    }

    private BrewGraph graph() {
        if (this.graph == null && this.minecraft != null && this.minecraft.level != null) {
            this.graph = BrewGraph.get(this.minecraft.level);
        }
        return this.graph;
    }

    // ------------------------------------------------------------ 背景绘制

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, leftPos, topPos, 0.0F, 0.0F, imageWidth, imageHeight, 256, 256);

        // 三个酿造位：把本批正在炼的瓶子画在显示格里
        for (int i = 0; i < AutoBreweryBlockEntity.MAX_BOTTLES; i++) {
            Potion potion = menu.getBottlePotion(i);
            if (potion != null) {
                graphics.renderItem(BrewGraph.potionStack(potion),
                        leftPos + AutoBreweryMenu.BREW_X + 18 * i, topPos + AutoBreweryMenu.BREW_Y);
            }
        }

        // 进度条：灰底 + 琥珀色填充
        int bx = leftPos + AutoBreweryMenu.BAR_X;
        int by = topPos + AutoBreweryMenu.BAR_Y;
        int bw = AutoBreweryMenu.BAR_W;
        int bh = AutoBreweryMenu.BAR_H;
        graphics.fill(bx - 1, by - 1, bx + bw + 1, by + bh + 1, 0xFF373737);
        graphics.fill(bx, by, bx + bw, by + bh, 0xFF8B8B8B);
        int progress = menu.getProgress();
        int max = menu.getMaxProgress();
        if (progress > 0 && max > 0) {
            int width = Mth.clamp((progress * bw + max - 1) / max, 0, bw);
            if (width > 0) {
                graphics.fill(bx, by, bx + width, by + bh, 0xFFFFC13C);
            }
        }

        // 火焰：空火焰 + 有燃料点时叠亮火焰
        int fx = leftPos + AutoBreweryMenu.FLAME_X;
        int fy = topPos + AutoBreweryMenu.FLAME_Y;
        graphics.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, fx, fy, 0.0F, 232.0F, 14, 14, 256, 256);
        if (menu.getFuelPoints() > 0) {
            graphics.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, fx, fy, 16.0F, 232.0F, 14, 14, 256, 256);
        }
    }

    // ------------------------------------------------------------ 文本与自绘按钮

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderLabels(graphics, mouseX, mouseY);

        // 状态行 1
        Component line1 = buildLine1();
        int color1 = isBadStatus() ? BAD_COLOR : OK_COLOR;
        graphics.drawString(font, font.plainSubstrByWidth(line1.getString(), 232), 8, 121, color1, false);

        // 状态行 2：产物
        Component line2 = buildLine2();
        graphics.drawString(font, font.plainSubstrByWidth(line2.getString(), AutoBreweryMenu.PREFER_BTN_X - 12),
                8, 132, OK_COLOR, false);

        // 燃料点数
        int fuel = menu.getFuelPoints();
        graphics.drawString(font, String.valueOf(fuel), AutoBreweryMenu.FUEL_TEXT_X, AutoBreweryMenu.FUEL_TEXT_Y,
                fuel > 0 ? OK_COLOR : BAD_COLOR, false);

        // 目标选择按钮
        int tx = AutoBreweryMenu.TARGET_BTN_X;
        int ty = AutoBreweryMenu.TARGET_BTN_Y;
        int tw = AutoBreweryMenu.TARGET_BTN_W;
        int th = AutoBreweryMenu.TARGET_BTN_H;
        boolean hoverTarget = hoveringPanel(tx, ty, tw, th, mouseX, mouseY);
        drawButton(graphics, tx, ty, tw, th, targetButtonText(), hoverTarget, menu.getTargetPotion() == null);

        // 偏好按钮
        int px = AutoBreweryMenu.PREFER_BTN_X;
        int py = AutoBreweryMenu.PREFER_BTN_Y;
        int pw = AutoBreweryMenu.PREFER_BTN_W;
        int ph = AutoBreweryMenu.PREFER_BTN_H;
        boolean hoverPrefer = hoveringPanel(px, py, pw, ph, mouseX, mouseY);
        Component preferText = Component.translatable(menu.isPreferStrong()
                ? "gui.industry.brewery.prefer.strong" : "gui.industry.brewery.prefer.long");
        drawButton(graphics, px, py, pw, ph, preferText, hoverPrefer, false);
    }

    /** renderLabels 的坐标系已经平移到面板左上角；把绝对鼠标坐标换算成面板坐标再判断悬停。 */
    private boolean hoveringPanel(int x, int y, int w, int h, int mouseX, int mouseY) {
        int relX = mouseX - leftPos;
        int relY = mouseY - topPos;
        return relX >= x && relX < x + w && relY >= y && relY < y + h;
    }

    private void drawButton(GuiGraphics graphics, int x, int y, int w, int h, Component text, boolean hovered, boolean muted) {
        graphics.fill(x, y, x + w, y + h, hovered ? 0xFFFFE08A : 0xFF1E232B);
        graphics.fill(x + 1, y + 1, x + w - 1, y + h - 1, hovered ? 0xFF4A5468 : 0xFF343C4C);
        String label = font.plainSubstrByWidth(text.getString(), w - 6);
        int color = muted ? 0xFFB0B6C0 : 0xFFF2F5FA;
        graphics.drawCenteredString(font, label, x + w / 2, y + (h - 8) / 2, color);
    }

    private boolean isBadStatus() {
        int status = menu.getStatus();
        return status == AutoBreweryBlockEntity.STATUS_MISSING_MATERIALS
                || status == AutoBreweryBlockEntity.STATUS_NO_FUEL
                || status == AutoBreweryBlockEntity.STATUS_OUTPUT_FULL
                || status == AutoBreweryBlockEntity.STATUS_REDSTONE;
    }

    private Component targetButtonText() {
        Potion product = displayProductPotion();
        if (product == null) {
            return Component.translatable("gui.industry.brewery.target.none");
        }
        return potionComponent(product, true);
    }

    private Component potionComponent(Potion potion, boolean withTime) {
        Component name = BrewGraph.potionName(potion);
        if (!withTime || potion.hasInstantEffects()) {
            return name;
        }
        int ticks = BrewGraph.maxDurationTicks(potion);
        if (ticks <= 0) {
            return name;
        }
        return Component.translatable("gui.industry.brewery.with_time", name, BrewGraph.formatDuration(ticks));
    }

    /** 当前应展示的"产物"：进行中的批次用本批最终药水；空闲时用目标 + 当前选中的形态。 */
    private Potion displayProductPotion() {
        Potion batch = menu.getBatchPotion();
        if (batch != null) {
            return batch;
        }
        Potion target = menu.getTargetPotion();
        if (target == null) {
            return null;
        }
        BrewGraph g = graph();
        return g == null ? target : g.variantPotion(target, menu.getVariantKind());
    }

    private Component buildLine1() {
        int status = menu.getStatus();
        int batch = menu.getBatchCount();
        switch (status) {
            case AutoBreweryBlockEntity.STATUS_IDLE:
                return Component.translatable(menu.getTargetPotion() == null
                        ? "gui.industry.brewery.idle_no_target" : "gui.industry.brewery.idle_ready");
            case AutoBreweryBlockEntity.STATUS_REDSTONE:
                return Component.translatable("gui.industry.brewery.status.redstone");
            case AutoBreweryBlockEntity.STATUS_OUTPUT_FULL:
                return Component.translatable("gui.industry.brewery.output_full_line");
            case AutoBreweryBlockEntity.STATUS_MISSING_MATERIALS: {
                Item item = menu.getMissingItem();
                Component name = item == null ? Component.empty() : new ItemStack(item).getHoverName();
                if (batch > 0) {
                    return Component.translatable("gui.industry.brewery.missing_line_batch", name, menu.getMissingCount(), batch);
                }
                return Component.translatable("gui.industry.brewery.missing_line", name, menu.getMissingCount());
            }
            case AutoBreweryBlockEntity.STATUS_NO_FUEL:
                if (batch <= 0) {
                    return Component.translatable("gui.industry.brewery.no_fuel_idle");
                }
                return stepLine(Component.translatable("gui.industry.brewery.status.no_fuel"), batch);
            case AutoBreweryBlockEntity.STATUS_RUNNING:
                return stepLine(Component.translatable("gui.industry.brewery.status.running"), batch);
            default:
                return Component.empty();
        }
    }

    private Component stepLine(Component statusName, int batch) {
        BrewGraph g = graph();
        Potion batchPotion = menu.getBatchPotion();
        int stepCount = menu.getStepCount();
        int stepIndex = menu.getStepIndex();
        if (g == null || batchPotion == null || stepCount <= 0) {
            return statusName;
        }
        List<BrewGraph.Step> path = g.pathTo(new BrewGraph.State(Items.POTION, batchPotion));
        if (path == null || path.isEmpty()) {
            return statusName;
        }
        BrewGraph.Step step = path.get(Mth.clamp(stepIndex, 0, path.size() - 1));
        Component material = new ItemStack(step.ingredient()).getHoverName();
        Component product = BrewGraph.potionName(step.to().potion());
        return Component.translatable("gui.industry.brewery.step_line", statusName, stepIndex + 1, stepCount, material, product, batch);
    }

    private Component buildLine2() {
        Potion product = displayProductPotion();
        if (product == null) {
            return Component.translatable("gui.industry.brewery.product_none");
        }
        return Component.translatable("gui.industry.brewery.product", potionComponent(product, true));
    }

    // ------------------------------------------------------------ 目标选择弹窗

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        if (popupOpen) {
            renderPopup(graphics, mouseX, mouseY);
        }
    }

    private void renderPopup(GuiGraphics graphics, int mouseX, int mouseY) {
        BrewGraph g = graph();
        if (g == null) {
            return;
        }
        List<Potion> targets = g.baseTargets();
        int px = popupX;
        int py = popupY;
        int pw = popupW;
        int ph = popupH;
        graphics.fill(px, py, px + pw, py + ph, 0xF0121620);
        graphics.fill(px, py, px + pw, py + 1, 0xFF8A93A5);
        graphics.fill(px, py + ph - 1, px + pw, py + ph, 0xFF8A93A5);
        graphics.fill(px, py, px + 1, py + ph, 0xFF8A93A5);
        graphics.fill(px + pw - 1, py, px + pw, py + ph, 0xFF8A93A5);
        graphics.drawString(font, Component.translatable("gui.industry.brewery.popup.title"), px + 5, py + 3, 0xFFD8DEEA, false);

        int rows = (targets.size() + POPUP_COLS - 1) / POPUP_COLS;
        int maxScroll = Math.max(0, rows - POPUP_ROWS);
        popupScroll = Mth.clamp(popupScroll, 0, maxScroll);
        for (int r = 0; r < POPUP_ROWS; r++) {
            int rowIndex = popupScroll + r;
            for (int c = 0; c < POPUP_COLS; c++) {
                int idx = rowIndex * POPUP_COLS + c;
                if (idx >= targets.size()) {
                    break;
                }
                int cx = px + 4 + c * 18;
                int cy = py + 12 + r * 18;
                boolean hover = mouseX >= cx && mouseX < cx + 16 && mouseY >= cy && mouseY < cy + 16;
                if (hover) {
                    graphics.fill(cx, cy, cx + 16, cy + 16, 0x50FFFFFF);
                }
                graphics.renderItem(BrewGraph.potionStack(targets.get(idx)), cx, cy);
                if (hover) {
                    graphics.setTooltipForNextFrame(font, potionComponent(targets.get(idx), true), mouseX, mouseY);
                }
            }
        }
        if (maxScroll > 0) {
            int barX = px + pw - 4;
            int barTop = py + 12;
            int barH = POPUP_ROWS * 18;
            graphics.fill(barX, barTop, barX + 2, barTop + barH, 0xFF262C38);
            int thumbH = Math.max(10, barH * POPUP_ROWS / rows);
            int thumbY = barTop + (barH - thumbH) * popupScroll / maxScroll;
            graphics.fill(barX, thumbY, barX + 2, thumbY + thumbH, 0xFFB8C0D0);
        }
    }

    private int popupIndexAt(double mx, double my, List<Potion> targets) {
        if (mx < popupX + 4 || my < popupY + 12) {
            return -1;
        }
        int col = (int) ((mx - (popupX + 4)) / 18);
        int row = (int) ((my - (popupY + 12)) / 18);
        if (col < 0 || col >= POPUP_COLS || row < 0 || row >= POPUP_ROWS) {
            return -1;
        }
        int idx = (popupScroll + row) * POPUP_COLS + col;
        return idx >= 0 && idx < targets.size() ? idx : -1;
    }

    // ------------------------------------------------------------ 输入事件

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mx = event.x();
        double my = event.y();
        if (event.button() == 0) {
            if (popupOpen) {
                BrewGraph g = graph();
                if (g != null) {
                    List<Potion> targets = g.baseTargets();
                    int idx = popupIndexAt(mx, my, targets);
                    if (idx >= 0) {
                        sendButton(100 + BuiltInRegistries.POTION.getId(targets.get(idx)));
                    }
                }
                popupOpen = false;
                return true;
            }
            if (inRect(mx, my, leftPos + AutoBreweryMenu.TARGET_BTN_X, topPos + AutoBreweryMenu.TARGET_BTN_Y,
                    AutoBreweryMenu.TARGET_BTN_W, AutoBreweryMenu.TARGET_BTN_H)) {
                popupOpen = true;
                popupScroll = 0;
                return true;
            }
            if (inRect(mx, my, leftPos + AutoBreweryMenu.PREFER_BTN_X, topPos + AutoBreweryMenu.PREFER_BTN_Y,
                    AutoBreweryMenu.PREFER_BTN_W, AutoBreweryMenu.PREFER_BTN_H)) {
                sendButton(1);
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        BrewGraph g = graph();
        if (popupOpen && g != null
                && mouseX >= popupX && mouseX < popupX + popupW
                && mouseY >= popupY && mouseY < popupY + popupH) {
            int rows = (g.baseTargets().size() + POPUP_COLS - 1) / POPUP_COLS;
            int maxScroll = Math.max(0, rows - POPUP_ROWS);
            popupScroll = Mth.clamp(popupScroll - (int) Math.signum(scrollY), 0, maxScroll);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    private static boolean inRect(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private void sendButton(int id) {
        if (this.minecraft != null && this.minecraft.gameMode != null) {
            this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, id);
        }
    }
}
