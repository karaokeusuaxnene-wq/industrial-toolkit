package com.toolkit.industry.client;

import com.toolkit.industry.IndustryConfig;
import com.toolkit.industry.IndustryMod;
import com.toolkit.industry.block.MiningMachineBlockEntity;
import com.toolkit.industry.menu.MiningMachineMenu;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

/**
 * 采矿机界面（200×244）：
 *  滑条 1/2  X 半径、Y 半径（0..max）
 *  滑条 3/4  Z 最低 / Z 最高（绝对高度 -64..320；挖的是高度落在这个区间内的矩形）
 *  右栏     钻头槽 (175,22) + 钻头倍率/功率
 *  右栏按钮 (169,72) 开始 / 停止
 */
public class MiningMachineScreen extends AbstractContainerScreen<MiningMachineMenu> {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(IndustryMod.MODID, "textures/gui/container/mining_machine.png");
    private static final int ROW_X = 55;
    private static final int SLIDER_W = 102;
    private static final int SLIDER_H = 12;

    private ParamSlider sliderX;
    private ParamSlider sliderY;
    private ParamSlider sliderZMin;
    private ParamSlider sliderZMax;
    private Button powerButton;
    private boolean shownRunning;

    public MiningMachineScreen(MiningMachineMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        this.imageWidth = 200;
        this.imageHeight = 244;
    }

    @Override
    protected void init() {
        super.init();
        int max = Math.max(1, IndustryConfig.MINING_MAX_RANGE.get());
        this.sliderX = this.addRenderableWidget(new ParamSlider(leftPos + ROW_X, topPos + 17, SLIDER_W, SLIDER_H, 0, 0, max, menu.getRangeX(), this));
        this.sliderY = this.addRenderableWidget(new ParamSlider(leftPos + ROW_X, topPos + 30, SLIDER_W, SLIDER_H, 1, 0, max, menu.getRangeY(), this));
        this.sliderZMin = this.addRenderableWidget(new ParamSlider(leftPos + ROW_X, topPos + 43, SLIDER_W, SLIDER_H, 2,
                MiningMachineBlockEntity.Z_MIN_BOUND, MiningMachineBlockEntity.Z_MAX_BOUND, menu.getZMin(), this));
        this.sliderZMax = this.addRenderableWidget(new ParamSlider(leftPos + ROW_X, topPos + 56, SLIDER_W, SLIDER_H, 3,
                MiningMachineBlockEntity.Z_MIN_BOUND, MiningMachineBlockEntity.Z_MAX_BOUND, menu.getZMax(), this));
        this.shownRunning = menu.isRunning();
        this.powerButton = this.addRenderableWidget(Button.builder(buttonLabel(this.shownRunning), b -> {
            if (this.minecraft != null && this.minecraft.gameMode != null) {
                this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, MiningMachineMenu.BTN_TOGGLE);
            }
        }).bounds(leftPos + 169, topPos + 72, 22, 16).build());
    }

    private static Component buttonLabel(boolean running) {
        return Component.translatable(running ? "gui.industry.stop" : "gui.industry.start");
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        if (sliderX != null) sliderX.syncFromMenu(menu.getRangeX());
        if (sliderY != null) sliderY.syncFromMenu(menu.getRangeY());
        if (sliderZMin != null) sliderZMin.syncFromMenu(menu.getZMin());
        if (sliderZMax != null) sliderZMax.syncFromMenu(menu.getZMax());
        boolean running = menu.isRunning();
        if (powerButton != null && running != shownRunning) {
            shownRunning = running;
            powerButton.setMessage(buttonLabel(running));
        }
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        g.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, leftPos, topPos, 0.0F, 0.0F, imageWidth, imageHeight, 256, 256);
        int energy = menu.getEnergy();
        int cap = IndustryConfig.MINING_BUFFER.get();
        int w = cap <= 0 ? 0 : (int) Math.min(72, (long) energy * 72 / cap);
        if (w > 0) {
            g.fill(leftPos + 8, topPos + 70, leftPos + 8 + w, topPos + 78, 0xFF35B6C8);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(this.font, this.title, this.titleLabelX, this.titleLabelY, 0xFF404040, false);
        g.drawString(this.font, Component.translatable("gui.industry.x_range"), 8, 19, 0xFF404040, false);
        g.drawString(this.font, Component.translatable("gui.industry.y_range"), 8, 32, 0xFF404040, false);
        g.drawString(this.font, Component.translatable("gui.industry.z_min"), 8, 45, 0xFF404040, false);
        g.drawString(this.font, Component.translatable("gui.industry.z_max"), 8, 58, 0xFF404040, false);
        // 能量数字画在能量槽右侧、火焰图标之前（右对齐到 x=127）
        String eu = menu.getEnergy() + " EU";
        g.drawString(this.font, eu, 127 - this.font.width(eu), 70, 0xFF404040, false);
        int status = menu.getStatus();
        String key = switch (status) {
            case MiningMachineBlockEntity.STATUS_RUNNING -> "gui.industry.status.running";
            case MiningMachineBlockEntity.STATUS_NO_POWER -> "gui.industry.status.no_power";
            case MiningMachineBlockEntity.STATUS_OUTPUT_FULL -> "gui.industry.status.output_full";
            case MiningMachineBlockEntity.STATUS_REDSTONE -> "gui.industry.status.redstone";
            case MiningMachineBlockEntity.STATUS_DONE -> "gui.industry.status.done";
            case MiningMachineBlockEntity.STATUS_NO_DRILL -> "gui.industry.status.no_drill";
            case MiningMachineBlockEntity.STATUS_STOPPED -> "gui.industry.status.stopped";
            default -> "gui.industry.status.idle";
        };
        int color = (status == MiningMachineBlockEntity.STATUS_NO_POWER || status == MiningMachineBlockEntity.STATUS_OUTPUT_FULL
                || status == MiningMachineBlockEntity.STATUS_REDSTONE || status == MiningMachineBlockEntity.STATUS_NO_DRILL)
                ? 0xFFAA2222
                : status == MiningMachineBlockEntity.STATUS_STOPPED ? 0xFF806020 : 0xFF404040;
        g.drawString(this.font, Component.translatable("gui.industry.status", Component.translatable(key)), 8, 82, color, false);
        g.drawString(this.font, Component.literal("X " + (2 * menu.getRangeX() + 1) + "  Y " + (2 * menu.getRangeY() + 1)), 92, 82, 0xFF606060, false);
        // 右栏钻头信息
        g.drawString(this.font, Component.translatable("gui.industry.drill"), 172, 11, 0xFF404040, false);
        var tier = com.toolkit.industry.item.DrillItem.tierOf(menu.getSlot(0).getItem());
        if (tier == null) {
            g.drawString(this.font, Component.translatable("gui.industry.no_drill"), 172, 46, 0xFFAA2222, false);
        } else {
            g.drawString(this.font, Component.literal("×" + String.format(java.util.Locale.ROOT, "%.1f", tier.speedMul)), 173, 46, 0xFF404040, false);
            g.drawString(this.font, Component.literal(tier.maxPower + "W"), 173, 58, 0xFF606060, false);
        }
    }

    /** 通用参数滑条：把 [lo, hi] 整数映射到滑条，并通过按钮 id 发给服务端。 */
    static final class ParamSlider extends AbstractSliderButton {
        private final int kind;
        private final MiningMachineScreen screen;
        private final int lo;
        private final int hi;

        ParamSlider(int x, int y, int w, int h, int kind, int lo, int hi, int initial, MiningMachineScreen screen) {
            super(x, y, w, h, Component.literal(String.valueOf(initial)), toFraction(initial, lo, hi));
            this.kind = kind;
            this.lo = lo;
            this.hi = hi;
            this.screen = screen;
        }

        private static double toFraction(int v, int lo, int hi) {
            if (hi <= lo) return 0.0;
            return Math.max(0.0, Math.min(1.0, (v - lo) / (double) (hi - lo)));
        }

        int currentValue() {
            return lo + (int) Math.round(this.value * (hi - lo));
        }

        @Override
        protected void updateMessage() {
            this.setMessage(Component.literal(String.valueOf(currentValue())));
        }

        @Override
        protected void applyValue() {
            int v = currentValue();
            int id;
            switch (kind) {
                case 0 -> id = v;
                case 1 -> id = 64 + v;
                case 2 -> id = MiningMachineMenu.BTN_Z_MIN + (v - MiningMachineBlockEntity.Z_MIN_BOUND);
                default -> id = MiningMachineMenu.BTN_Z_MAX + (v - MiningMachineBlockEntity.Z_MIN_BOUND);
            }
            if (screen != null && screen.minecraft != null && screen.minecraft.gameMode != null) {
                screen.minecraft.gameMode.handleInventoryButtonClick(screen.getMenu().containerId, id);
            }
        }

        void syncFromMenu(int serverValue) {
            if (this.dragging) return;
            if (currentValue() != serverValue) {
                this.value = toFraction(serverValue, lo, hi);
                this.updateMessage();
            }
        }
    }
}
