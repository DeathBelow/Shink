package com.deathbelow.shincolle.client.screen;

import com.deathbelow.shincolle.ShinColle;
import com.deathbelow.shincolle.entity.ShipEntity;
import com.deathbelow.shincolle.menu.ShipMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.world.entity.player.Inventory;

/** Ship screen drawn on the original ShinColle GuiShipInventory texture. */
public class ShipScreen extends AbstractContainerScreen<ShipMenu> {
    private static final Identifier TEXTURE =
            Identifier.fromNamespaceAndPath(ShinColle.MOD_ID, "textures/gui/ship_inventory.png");
    private static final int TEXT = 0xFF404040;
    private static final int TEXT_LIGHT = 0xFFFFFFFF;

    private Button sitButton;
    private Button combatButton;

    public ShipScreen(ShipMenu menu, Inventory playerInv, Component title) {
        super(menu, playerInv, title, 256, 214);
        this.inventoryLabelY = -1000; // the texture has no room for the "Inventory" caption
        this.titleLabelX = 8;
        this.titleLabelY = 6;
    }

    @Override
    protected void init() {
        super.init();
        int x = leftPos + 172;
        sitButton = addRenderableWidget(Button.builder(Component.empty(),
                b -> click(ShipMenu.BUTTON_SIT)).bounds(x, topPos + 132, 74, 18).build());
        combatButton = addRenderableWidget(Button.builder(Component.empty(),
                b -> click(ShipMenu.BUTTON_COMBAT)).bounds(x, topPos + 154, 74, 18).build());
        updateButtons();
    }

    private void click(int id) {
        if (minecraft != null && minecraft.gameMode != null) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
        }
    }

    private void updateButtons() {
        ShipEntity ship = menu.getShip();
        sitButton.setMessage(Component.translatable(ship.isInSittingPose() ? "gui.shincolle.sitting" : "gui.shincolle.standing"));
        combatButton.setMessage(Component.translatable(ship.isPassive() ? "gui.shincolle.combat_off" : "gui.shincolle.combat_on"));
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        updateButtons();
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(g, mouseX, mouseY, partialTick);
        g.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, leftPos, topPos, 0.0F, 0.0F, imageWidth, imageHeight, 256, 256);

        ShipEntity ship = menu.getShip();
        // Ship preview in the red panel, following the mouse.
        int size = (int) (48.0F / Math.max(1.0F, ship.getBbHeight()));
        InventoryScreen.extractEntityInInventoryFollowsMouse(g, leftPos + 166, topPos + 16, leftPos + 250, topPos + 124,
                size, 0.0625F, mouseX, mouseY, ship);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        super.extractLabels(g, mouseX, mouseY);
        ShipEntity ship = menu.getShip();
        int level = ship.getShipLevel();

        String lv = "Lv " + level;
        g.text(font, lv, imageWidth - 8 - font.width(lv), 6, TEXT_LIGHT, true);

        // Stats panel (middle column of the original texture): one short line each.
        int x = 72;
        g.text(font, Component.translatable("gui.shincolle.hp", Math.round(ship.getHealth()), Math.round(ship.getMaxHealth())), x, 20, TEXT, false);
        g.text(font, Component.translatable("gui.shincolle.firepower", String.format("%.1f", ship.getFirepower())), x, 32, TEXT, false);
        g.text(font, Component.translatable("gui.shincolle.range", Math.round(ship.stats().attackRange())), x, 44, TEXT, false);
        g.text(font, Component.translatable("gui.shincolle.reload", String.format("%.1f", ship.stats().attackInterval() / 20.0F)), x, 56, TEXT, false);

        // Supplies (red when empty).
        g.text(font, Component.translatable("gui.shincolle.ammo", ship.getAmmo()), x, 68, ship.getAmmo() > 0 ? TEXT : 0xFFC02020, false);
        int fuelSec = ship.getFuel() / 20;
        g.text(font, Component.translatable("gui.shincolle.fuel", fuelSec / 60, String.format("%02d", fuelSec % 60)), x, 80,
                ship.getFuel() > 0 ? TEXT : 0xFFC02020, false);

        // XP: numbers, then the bar.
        int barX = 72, barY = 104, barW = 60;
        Component xpText = level >= ShipEntity.MAX_LEVEL
                ? Component.translatable("gui.shincolle.xp_max")
                : Component.translatable("gui.shincolle.xp", ship.getXp(), ShipEntity.xpToNextLevel(level));
        g.text(font, xpText, barX, 92, TEXT, false);
        g.fill(barX, barY, barX + barW, barY + 4, 0xFF202020);
        if (level >= ShipEntity.MAX_LEVEL) {
            g.fill(barX, barY, barX + barW, barY + 4, 0xFFFFD040);
        } else {
            int filled = Math.round(barW * ship.getXp() / (float) ShipEntity.xpToNextLevel(level));
            g.fill(barX, barY, barX + filled, barY + 4, 0xFF60E060);
        }
    }
}
