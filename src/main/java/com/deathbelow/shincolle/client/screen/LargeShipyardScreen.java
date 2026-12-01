package com.deathbelow.shincolle.client.screen;

import com.deathbelow.shincolle.ShinColle;
import com.deathbelow.shincolle.block.ShipyardRecipes;
import com.deathbelow.shincolle.block.SmallShipyardBlockEntity;
import com.deathbelow.shincolle.menu.LargeShipyardMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;

/**
 * Large Shipyard screen on the original GuiLargeShipyard art.
 * Each material row: build amount (black box: click +100 / right-click -100, shift for 10, scroll for 10)
 * and stock (gray box: click to take out a stack). Bottom row: fuel slot, then one deposit slot per material.
 */
public class LargeShipyardScreen extends AbstractContainerScreen<LargeShipyardMenu> {
    private static final Identifier TEXTURE =
            Identifier.fromNamespaceAndPath(ShinColle.MOD_ID, "textures/gui/large_shipyard.png");
    private static final String[] MATERIALS = {"grudge", "abyssium", "ammo", "polymetal"};

    public LargeShipyardScreen(LargeShipyardMenu menu, Inventory playerInv, Component title) {
        super(menu, playerInv, title, 208, 222);
        this.inventoryLabelY = -1000;
        this.titleLabelY = -1000;
    }

    @Override
    protected void init() {
        super.init();
        addRenderableWidget(new ModeButton(leftPos + 157, topPos + 24, LargeShipyardMenu.BUTTON_SHIPS, SmallShipyardBlockEntity.MODE_SHIP, "ships"));
        addRenderableWidget(new ModeButton(leftPos + 177, topPos + 24, LargeShipyardMenu.BUTTON_EQUIP, SmallShipyardBlockEntity.MODE_EQUIP, "equipment"));
        for (int m = 0; m < 4; m++) {
            addRenderableWidget(new AmountBox(leftPos + 50, topPos + 16 + m * 19, m));
            addRenderableWidget(new StockBox(leftPos + 101, topPos + 16 + m * 19, m));
        }
    }

    private void click(int id) {
        if (minecraft != null && minecraft.gameMode != null) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
        }
        this.setFocused(null);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(g, mouseX, mouseY, partialTick);
        g.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, leftPos, topPos, 0.0F, 0.0F, imageWidth, imageHeight, 256, 256);
        // Fuel gauge: 12 x 64, filled from the bottom.
        if (menu.fuelMax() > 0 && menu.fuelLeft() > 0) {
            int h = Math.max(1, Math.round(64.0F * menu.fuelLeft() / menu.fuelMax()));
            g.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, leftPos + 9, topPos + 83 - h, 208.0F, 64.0F - h, 12, h, 256, 256);
        }
        int rx = mouseX - leftPos, ry = mouseY - topPos;
        if (rx >= 8 && rx < 22 && ry >= 18 && ry < 84) {
            g.setTooltipForNextFrame(font, font.split(Component.translatable("gui.shincolle.large_shipyard.fuel.tip"), 180), mouseX, mouseY);
        }
        if (hoveredSlot != null && !hoveredSlot.hasItem() && hoveredSlot.index > 0 && hoveredSlot.index < 6) {
            Component tip = hoveredSlot.index == 1 ? Component.translatable("gui.shincolle.large_shipyard.fuel_slot.tip")
                    : Component.translatable("gui.shincolle.material." + MATERIALS[hoveredSlot.index - 2])
                            .append("\n").append(Component.translatable("gui.shincolle.large_shipyard.deposit.tip"));
            g.setTooltipForNextFrame(font, font.split(tip, 180), mouseX, mouseY);
        }
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        for (int m = 0; m < 4; m++) {
            boolean short_ = menu.stock(m) < menu.amount(m);
            g.centeredText(font, String.valueOf(menu.amount(m)), 74, 19 + m * 19, short_ ? 0xFFFF5555 : 0xFFFFFFFF);
            g.centeredText(font, String.valueOf(menu.stock(m)), 125, 19 + m * 19, 0xFFFFFF55);
        }
        int secs = menu.goal() > 0 ? Math.max(0, menu.goal() - menu.progress()) / 20 : 0;
        g.centeredText(font, String.format("%02d:%02d:%02d", secs / 3600, (secs / 60) % 60, secs % 60), 176, 77, 0xFF404040);
        Component problem = null;
        if (!menu.structureOk()) {
            problem = Component.translatable("gui.shincolle.large_shipyard.broken");
        } else if (menu.goal() == 0 && menu.mode() == SmallShipyardBlockEntity.MODE_NONE) {
            problem = Component.translatable("gui.shincolle.shipyard.pick_mode");
        } else if (menu.goal() > 0 && menu.fuelLeft() <= 0) {
            problem = Component.translatable("gui.shincolle.shipyard.need_fuel");
        } else if (menu.goal() == 0) {
            for (int m = 0; m < 4; m++) {
                if (menu.stock(m) < menu.amount(m)) {
                    problem = Component.translatable("gui.shincolle.large_shipyard.need_stock");
                }
            }
        }
        if (problem != null) {
            g.centeredText(font, problem, 104, 99, 0xFFFF3333);
        }
    }

    /** Build amount for one material. */
    private class AmountBox extends AbstractWidget {
        private final int material;

        AmountBox(int x, int y, int material) {
            super(x, y, 48, 12, Component.translatable("gui.shincolle.large_shipyard.amount"));
            this.material = material;
        }

        private void change(int delta) {
            int v = Mth.clamp(menu.amount(material) + delta, ShipyardRecipes.LARGE_MIN, ShipyardRecipes.LARGE_MAX);
            click(LargeShipyardMenu.AMOUNT_BASE + material * 2000 + v);
        }

        @Override
        protected boolean isValidClickButton(MouseButtonInfo info) {
            return info.button() == 0 || info.button() == 1;
        }

        @Override
        public void onClick(MouseButtonEvent event, boolean doubleClick) {
            int step = event.hasShiftDown() ? 10 : 100;
            change(event.button() == 1 ? -step : step);
        }

        @Override
        public boolean mouseScrolled(double mx, double my, double sx, double sy) {
            if (!isHovered() || sy == 0) {
                return false;
            }
            change(sy > 0 ? 10 : -10);
            return true;
        }

        @Override
        protected void extractWidgetRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float pt) {
            if (isHovered()) {
                g.fill(getX(), getY(), getX() + width, getY() + height, 0x30FFFFFF);
                g.setTooltipForNextFrame(font, font.split(Component.translatable("gui.shincolle.material." + MATERIALS[material])
                        .append("\n").append(Component.translatable("gui.shincolle.large_shipyard.amount.tip")), 190), mouseX, mouseY);
            }
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput out) {
            defaultButtonNarrationText(out);
        }
    }

    /** Stock of one material; click to take a stack out. */
    private class StockBox extends AbstractWidget {
        private final int material;

        StockBox(int x, int y, int material) {
            super(x, y, 48, 12, Component.translatable("gui.shincolle.large_shipyard.stock"));
            this.material = material;
        }

        @Override
        public void onClick(MouseButtonEvent event, boolean doubleClick) {
            click(LargeShipyardMenu.BUTTON_WITHDRAW + material);
        }

        @Override
        protected void extractWidgetRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float pt) {
            if (isHovered()) {
                g.fill(getX(), getY(), getX() + width, getY() + height, 0x30FFFFFF);
                g.setTooltipForNextFrame(font, font.split(Component.translatable("gui.shincolle.material." + MATERIALS[material])
                        .append("\n").append(Component.translatable("gui.shincolle.large_shipyard.stock.tip")), 190), mouseX, mouseY);
            }
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput out) {
            defaultButtonNarrationText(out);
        }
    }

    /** Invisible hit box over a mode icon; draws the selection frame (same rules as the Vent). */
    private class ModeButton extends AbstractWidget {
        private final int buttonId, mode;
        private final String key;

        ModeButton(int x, int y, int buttonId, int mode, String key) {
            super(x, y, 18, 18, Component.translatable("gui.shincolle.shipyard." + key));
            this.buttonId = buttonId;
            this.mode = mode;
            this.key = key;
        }

        @Override
        protected void extractWidgetRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float pt) {
            if (menu.mode() == mode) {
                int v = menu.repeat() ? 103 + (int) ((System.currentTimeMillis() / 150) % 6) * 18 : 64;
                g.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, getX(), getY(), 208.0F, v, 18, 18, 256, 256);
            }
            if (isHovered()) {
                g.fill(getX() + 1, getY() + 1, getX() + 17, getY() + 17, 0x40FFFFFF);
                String state = menu.mode() != mode ? "off" : menu.repeat() ? "repeat" : "once";
                g.setTooltipForNextFrame(font, font.split(Component.translatable("gui.shincolle.shipyard." + key)
                        .append(": ").append(Component.translatable("gui.shincolle.shipyard.mode." + state))
                        .append("\n").append(Component.translatable("gui.shincolle.large_shipyard.mode.tip")), 180), mouseX, mouseY);
            }
        }

        @Override
        public void onClick(MouseButtonEvent event, boolean doubleClick) {
            click(buttonId);
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput out) {
            defaultButtonNarrationText(out);
        }
    }
}
