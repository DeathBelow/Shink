package com.deathbelow.shincolle.client.screen;

import com.deathbelow.shincolle.ShinColle;
import com.deathbelow.shincolle.block.SmallShipyardBlockEntity;
import com.deathbelow.shincolle.menu.ShipyardMenu;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

/**
 * Small Shipyard screen on the original GuiSmallShipyard texture.
 * The two buttons at the top right pick what to build: Ships or Equipment.
 * Click once = build once, again = repeat, again = off (dark frame = once, running red frame = repeat).
 */
public class ShipyardScreen extends AbstractContainerScreen<ShipyardMenu> {
    private static final Identifier TEXTURE =
            Identifier.fromNamespaceAndPath(ShinColle.MOD_ID, "textures/gui/small_shipyard.png");

    public ShipyardScreen(ShipyardMenu menu, Inventory playerInv, Component title) {
        super(menu, playerInv, title, 176, 164);
        this.inventoryLabelY = -1000;
    }

    @Override
    protected void init() {
        super.init();
        addRenderableWidget(new ModeButton(leftPos + 123, topPos + 17, 0, SmallShipyardBlockEntity.MODE_SHIP, "ships"));
        addRenderableWidget(new ModeButton(leftPos + 143, topPos + 17, 1, SmallShipyardBlockEntity.MODE_EQUIP, "equipment"));
    }

    /** Invisible hit box over a mode icon (the icon is in the background art); draws the selection frame. */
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
                // Once: plain frame. Repeat: the original's running red frame (6 frames).
                int v = menu.repeat() ? 65 + (int) ((System.currentTimeMillis() / 150) % 6) * 18 : 47;
                g.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, getX(), getY(), 176.0F, v, 18, 18, 256, 256);
            }
            if (isHovered()) {
                g.fill(getX() + 1, getY() + 1, getX() + 17, getY() + 17, 0x40FFFFFF);
                String state = menu.mode() != mode ? "off" : menu.repeat() ? "repeat" : "once";
                g.setTooltipForNextFrame(font, font.split(Component.translatable("gui.shincolle.shipyard." + key)
                        .append(": ").append(Component.translatable("gui.shincolle.shipyard.mode." + state))
                        .append("\n").append(Component.translatable("gui.shincolle.shipyard.mode.tip")), 180), mouseX, mouseY);
            }
        }

        @Override
        public void onClick(MouseButtonEvent event, boolean doubleClick) {
            if (minecraft != null && minecraft.gameMode != null) {
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId, buttonId);
            }
            ShipyardScreen.this.setFocused(null);
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput out) {
            defaultButtonNarrationText(out);
        }
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(g, mouseX, mouseY, partialTick);
        g.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, leftPos, topPos, 0.0F, 0.0F, imageWidth, imageHeight, 256, 256);
        // Fuel gauge (original: 12 x 31 bar, filled from the bottom).
        if (menu.fuelMax() > 0 && menu.fuelLeft() > 0) {
            int h = Math.max(1, Math.round(31.0F * menu.fuelLeft() / menu.fuelMax()));
            g.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, leftPos + 10, topPos + 48 - h, 176.0F, 47.0F - h, 12, h, 256, 256);
        }
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        g.centeredText(font, this.title, imageWidth / 2, 6, 0xFF404040);
        // Time left (original position), then any problem underneath.
        int secs = menu.goal() > 0 ? Math.max(0, menu.goal() - menu.progress()) / 20 : 0;
        String time = String.format("%02d:%02d:%02d", secs / 3600, (secs / 60) % 60, secs % 60);
        g.centeredText(font, time, 71, 51, 0xFF404040);
        if (menu.goal() == 0 && menu.mode() == SmallShipyardBlockEntity.MODE_NONE) {
            g.centeredText(font, Component.translatable("gui.shincolle.shipyard.pick_mode"), 80, 67, 0xFFFF3333);
        } else if (menu.goal() > 0 && menu.fuelLeft() <= 0) {
            g.centeredText(font, Component.translatable("gui.shincolle.shipyard.need_fuel"), 80, 67, 0xFFFF3333);
        } else if (menu.goal() == 0 && menu.missingMaterials()) {
            g.centeredText(font, Component.translatable("gui.shincolle.shipyard.need_materials"), 80, 67, 0xFFFF3333);
        }
    }
}
