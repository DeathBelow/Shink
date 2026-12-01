package com.deathbelow.shincolle.client.screen;

import com.deathbelow.shincolle.ShinColle;
import com.deathbelow.shincolle.entity.ShipEntity;
import com.deathbelow.shincolle.menu.ShipMenu;
import com.deathbelow.shincolle.network.RenameShipPayload;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

/**
 * Ship screen on the original GuiShipInventory art, reorganised into tabs:
 * Status (supplies, resupply, sit), Combat (combat / on-sight / flee) and Behavior (follow distances, pick up).
 * Every option has a tooltip; hover the stats for explanations too.
 */
public class ShipScreen extends AbstractContainerScreen<ShipMenu> {
    private static final Identifier TEXTURE =
            Identifier.fromNamespaceAndPath(ShinColle.MOD_ID, "textures/gui/ship_inventory.png");
    private static final int TEXT = 0xFF404040;
    private static final int RED = 0xFFC02020;
    private static final int PANEL_X = 172, PANEL_Y = 132, PANEL_W = 74;

    private enum Tab { STATUS, COMBAT, BEHAVIOR }

    private Tab tab = Tab.STATUS;
    private final List<Button> tabButtons = new ArrayList<>();
    private final List<AbstractWidget> statusWidgets = new ArrayList<>();
    private final List<AbstractWidget> combatWidgets = new ArrayList<>();
    private final List<AbstractWidget> behaviorWidgets = new ArrayList<>();
    private Button sitButton, combatButton, onsightButton, pickupButton;
    private EditBox nameBox;

    public ShipScreen(ShipMenu menu, Inventory playerInv, Component title) {
        super(menu, playerInv, title, 256, 214);
        this.inventoryLabelY = -1000;
        this.titleLabelY = -1000; // the name box replaces the title
    }

    @Override
    protected void init() {
        super.init();
        tabButtons.clear();
        statusWidgets.clear();
        combatWidgets.clear();
        behaviorWidgets.clear();
        ShipEntity ship = menu.getShip();

        // Tabs above the window.
        Tab[] tabs = Tab.values();
        for (int i = 0; i < tabs.length; i++) {
            Tab t = tabs[i];
            Button b = Button.builder(Component.translatable("gui.shincolle.tab." + t.name().toLowerCase()), x -> { selectTab(t); setFocused(null); })
                    .bounds(leftPos + 4 + i * 64, topPos - 18, 62, 18).build();
            b.setTooltip(Tooltip.create(Component.translatable("gui.shincolle.tab." + t.name().toLowerCase() + ".tip")));
            tabButtons.add(addRenderableWidget(b));
        }

        // Name box in the title bar (Enter to rename, empty = default name).
        nameBox = new EditBox(font, leftPos + 7, topPos + 4, 120, 10, Component.translatable("gui.shincolle.name"));
        nameBox.setMaxLength(RenameShipPayload.MAX_LENGTH);
        nameBox.setBordered(false);
        nameBox.setValue(ship.getDisplayName().getString());
        nameBox.setTooltip(Tooltip.create(Component.translatable("gui.shincolle.name.tip")));
        addRenderableWidget(nameBox);

        int x = leftPos + PANEL_X, y = topPos + PANEL_Y;

        // ---- Status
        sitButton = button(statusWidgets, x, y, ShipMenu.BUTTON_SIT, "gui.shincolle.sit.tip");
        Button resupply = button(statusWidgets, x, y + 18, ShipMenu.BUTTON_RESUPPLY, "gui.shincolle.resupply.tip");
        resupply.setMessage(Component.translatable("gui.shincolle.resupply"));

        // ---- Combat
        combatButton = button(combatWidgets, x, y, ShipMenu.BUTTON_COMBAT, "gui.shincolle.combat.tip");
        onsightButton = button(combatWidgets, x, y + 18, ShipMenu.BUTTON_ONSIGHT, "gui.shincolle.onsight.tip");
        combatWidgets.add(addRenderableWidget(new SettingSlider(x, y + 38, ShipMenu.SETTING_FLEE, 0, ShipEntity.FLEE_MAX, 5,
                ship.getFleeHp(), "gui.shincolle.flee", "gui.shincolle.flee.tip")));

        // ---- Behavior
        behaviorWidgets.add(addRenderableWidget(new SettingSlider(x, y, ShipMenu.SETTING_FOLLOW_MIN,
                ShipEntity.FOLLOW_MIN_LIMIT, ShipEntity.FOLLOW_MAX_LIMIT - 1, 1, ship.getFollowMin(),
                "gui.shincolle.follow_min", "gui.shincolle.follow_min.tip")));
        behaviorWidgets.add(addRenderableWidget(new SettingSlider(x, y + 20, ShipMenu.SETTING_FOLLOW_MAX,
                ShipEntity.FOLLOW_MIN_LIMIT + 1, ShipEntity.FOLLOW_MAX_LIMIT, 1, ship.getFollowMax(),
                "gui.shincolle.follow_max", "gui.shincolle.follow_max.tip")));
        pickupButton = button(behaviorWidgets, x, y + 40, ShipMenu.BUTTON_PICKUP, "gui.shincolle.pickup.tip");

        selectTab(tab);
        updateLabels();
    }

    private Button button(List<AbstractWidget> group, int x, int y, int id, String tip) {
        Button b = Button.builder(Component.empty(), btn -> click(id)).bounds(x, y, PANEL_W, 16).build();
        b.setTooltip(Tooltip.create(Component.translatable(tip)));
        group.add(addRenderableWidget(b));
        return b;
    }

    private void selectTab(Tab t) {
        tab = t;
        for (int i = 0; i < tabButtons.size(); i++) {
            tabButtons.get(i).active = Tab.values()[i] != t;
        }
        statusWidgets.forEach(w -> w.visible = t == Tab.STATUS);
        combatWidgets.forEach(w -> w.visible = t == Tab.COMBAT);
        behaviorWidgets.forEach(w -> w.visible = t == Tab.BEHAVIOR);
    }

    private void click(int id) {
        if (minecraft != null && minecraft.gameMode != null) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
        }
        // Don't leave the focus outline on whatever was just clicked.
        this.setFocused(null);
    }

    private static Component onOff(String key, boolean on) {
        return Component.translatable(key, Component.translatable(on ? "gui.shincolle.on" : "gui.shincolle.off"));
    }

    private void updateLabels() {
        ShipEntity ship = menu.getShip();
        sitButton.setMessage(Component.translatable(ship.isInSittingPose() ? "gui.shincolle.sitting" : "gui.shincolle.standing"));
        combatButton.setMessage(onOff("gui.shincolle.combat", !ship.isPassive()));
        onsightButton.setMessage(onOff("gui.shincolle.onsight", ship.isOnsight()));
        pickupButton.setMessage(onOff("gui.shincolle.pickup", ship.isPickupEnabled()));
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        updateLabels();
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (nameBox.isFocused()) {
            if (event.isConfirmation()) {
                ClientPacketDistributor.sendToServer(new RenameShipPayload(menu.getShip().getId(), nameBox.getValue()));
                nameBox.setFocused(false);
                return true;
            }
            if (!event.isEscape()) {
                // Typing in the name box must not trigger inventory keys (E closes the screen, etc.).
                nameBox.keyPressed(event);
                return true;
            }
        }
        return super.keyPressed(event);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(g, mouseX, mouseY, partialTick);
        g.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, leftPos, topPos, 0.0F, 0.0F, imageWidth, imageHeight, 256, 256);
        ShipEntity ship = menu.getShip();
        int size = (int) (48.0F / Math.max(1.0F, ship.getBbHeight()));
        InventoryScreen.extractEntityInInventoryFollowsMouse(g, leftPos + 166, topPos + 16, leftPos + 250, topPos + 124,
                size, 0.0625F, mouseX, mouseY, ship);
        statTooltips(g, mouseX - leftPos, mouseY - topPos, mouseX, mouseY);
    }

    // Stats panel rows (relative y) and what each explains.
    private static final int[] STAT_ROWS = {20, 32, 44, 56, 68, 80, 92};
    private static final String[] STAT_TIPS = {"hp", "firepower", "range", "reload", "ammo", "fuel", "xp"};

    private void statTooltips(GuiGraphicsExtractor g, int rx, int ry, int mouseX, int mouseY) {
        if (rx < 70 || rx > 138) {
            return;
        }
        for (int i = 0; i < STAT_ROWS.length; i++) {
            if (ry >= STAT_ROWS[i] - 1 && ry < STAT_ROWS[i] + (i == STAT_ROWS.length - 1 ? 18 : 11)) {
                g.setTooltipForNextFrame(font, font.split(Component.translatable("gui.shincolle.stat." + STAT_TIPS[i] + ".tip"), 170),
                        mouseX, mouseY);
                return;
            }
        }
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        ShipEntity ship = menu.getShip();
        int level = ship.getShipLevel();
        String lv = "Lv " + level;
        g.text(font, lv, imageWidth - 8 - font.width(lv), 6, 0xFFFFFFFF, true);

        int x = 72;
        g.text(font, Component.translatable("gui.shincolle.hp", Math.round(ship.getHealth()), Math.round(ship.getMaxHealth())), x, 20, TEXT, false);
        g.text(font, Component.translatable("gui.shincolle.firepower", String.format("%.1f", ship.getFirepower())), x, 32, TEXT, false);
        g.text(font, Component.translatable("gui.shincolle.range", Math.round(ship.stats().attackRange())), x, 44, TEXT, false);
        g.text(font, Component.translatable("gui.shincolle.reload", String.format("%.1f", ship.stats().attackInterval() / 20.0F)), x, 56, TEXT, false);
        g.text(font, Component.translatable("gui.shincolle.ammo", ship.getAmmo()), x, 68, ship.getAmmo() > 0 ? TEXT : RED, false);
        int fuelSec = ship.getFuel() / 20;
        g.text(font, Component.translatable("gui.shincolle.fuel", fuelSec / 60, String.format("%02d", fuelSec % 60)), x, 80,
                ship.getFuel() > 0 ? TEXT : RED, false);

        int barX = 72, barW = 60;
        Component xpText = level >= ShipEntity.MAX_LEVEL
                ? Component.translatable("gui.shincolle.xp_max")
                : Component.translatable("gui.shincolle.xp", ship.getXp(), ShipEntity.xpToNextLevel(level));
        g.text(font, xpText, barX, 92, TEXT, false);
        bar(g, barX, 104, barW, level >= ShipEntity.MAX_LEVEL ? 1F : ship.getXp() / (float) ShipEntity.xpToNextLevel(level), 0xFF60E060);
        bar(g, barX, 112, barW, ship.getHealth() / ship.getMaxHealth(), 0xFFE04040);

        if (tab == Tab.STATUS) {
            // Supply gauges under the Status buttons (full = what Resupply tops up to).
            int px = PANEL_X, py = PANEL_Y + 40;
            int ammoCap = ShipEntity.RESUPPLY_AMMO_ITEMS * (ship.stats().heavyGuns() ? ShipEntity.SHOTS_PER_HEAVY_AMMO : ShipEntity.SHOTS_PER_AMMO);
            g.text(font, Component.translatable("gui.shincolle.ammo", ship.getAmmo()), px, py, ship.getAmmo() > 0 ? TEXT : RED, false);
            bar(g, px, py + 10, PANEL_W, ship.getAmmo() / (float) ammoCap, 0xFFE0C040);
            g.text(font, Component.translatable("gui.shincolle.fuel", fuelSec / 60, String.format("%02d", fuelSec % 60)), px, py + 18,
                    ship.getFuel() > 0 ? TEXT : RED, false);
            bar(g, px, py + 28, PANEL_W, ship.getFuel() / (float) ShipEntity.RESUPPLY_FUEL, 0xFF8060E0);
        }
    }

    private static void bar(GuiGraphicsExtractor g, int x, int y, int w, float frac, int color) {
        frac = Math.max(0F, Math.min(1F, frac));
        g.fill(x, y, x + w, y + 4, 0xFF202020);
        g.fill(x, y, x + Math.round(w * frac), y + 4, color);
    }

    /** Integer slider that sends its value to the server as a menu button click. */
    private class SettingSlider extends AbstractSliderButton {
        private final int setting, min, max, step;
        private final String key;

        SettingSlider(int x, int y, int setting, int min, int max, int step, int current, String key, String tip) {
            super(x, y, PANEL_W, 18, Component.empty(), (current - min) / (double) (max - min));
            this.setting = setting;
            this.min = min;
            this.max = max;
            this.step = step;
            this.key = key;
            setTooltip(Tooltip.create(Component.translatable(tip)));
            updateMessage();
        }

        private int current() {
            int raw = min + (int) Math.round(value * (max - min));
            return Math.round(raw / (float) step) * step;
        }

        @Override
        protected void updateMessage() {
            setMessage(Component.translatable(key, current()));
        }

        @Override
        protected void applyValue() {
            click(setting * 1000 + current());
        }
    }
}
