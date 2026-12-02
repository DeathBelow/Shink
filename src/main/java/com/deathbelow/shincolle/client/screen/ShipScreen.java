package com.deathbelow.shincolle.client.screen;

import com.deathbelow.shincolle.ShinColle;
import com.deathbelow.shincolle.entity.ShipEntity;
import com.deathbelow.shincolle.menu.ShipMenu;
import com.deathbelow.shincolle.network.RenameShipPayload;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.IntSupplier;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

/**
 * Ship screen on the original GuiShipInventory art (cleaned up):
 * - small icon tabs on the left edge: Status / Combat / Behavior
 * - stats panel with one small page button (page 1: HP, kills, XP, ammo, fuel; page 2: firepower, reload, movement, range)
 * - options panel in the original style: check/X rows and thin sliders
 * Hover anything for an explanation.
 */
public class ShipScreen extends AbstractContainerScreen<ShipMenu> {
    private static final Identifier TEXTURE =
            Identifier.fromNamespaceAndPath(ShinColle.MOD_ID, "textures/gui/ship_inventory.png");
    private static final Identifier MORALE_ICONS = Identifier.fromNamespaceAndPath(ShinColle.MOD_ID, "textures/gui/morale_icons.png");
    private static final int TEXT = 0xFF404040;
    private static final int RED = 0xFFC02020;
    private static final int OPT_X = 174, OPT_Y = 133, OPT_W = 63;
    private static final int STATS_X = 76, PAGES = 4;

    private enum Tab {
        STATUS(new ItemStack(Items.BOOK)),
        COMBAT(new ItemStack(Items.IRON_SWORD)),
        BEHAVIOR(new ItemStack(Items.COMPASS)),
        WORK(new ItemStack(Items.IRON_PICKAXE));

        final ItemStack icon;

        Tab(ItemStack icon) {
            this.icon = icon;
        }

        String key() {
            return "gui.shincolle.tab." + name().toLowerCase();
        }
    }

    private static Tab tab = Tab.STATUS;   // remembered while the game runs
    private static int statsPage = 0;

    private final List<AbstractWidget> statusWidgets = new ArrayList<>();
    private final List<AbstractWidget> combatWidgets = new ArrayList<>();
    private final List<AbstractWidget> behaviorWidgets = new ArrayList<>();
    private final List<AbstractWidget> workWidgets = new ArrayList<>();
    private EditBox nameBox;

    public ShipScreen(ShipMenu menu, Inventory playerInv, Component title) {
        super(menu, playerInv, title, 256, 214);
        this.inventoryLabelY = -1000;
        this.titleLabelY = -1000; // the name box replaces the title
    }

    @Override
    protected void init() {
        super.init();
        statusWidgets.clear();
        combatWidgets.clear();
        behaviorWidgets.clear();
        workWidgets.clear();
        ShipEntity ship = menu.getShip();

        // Left-edge tabs.
        Tab[] tabs = Tab.values();
        for (int i = 0; i < tabs.length; i++) {
            addRenderableWidget(new TabWidget(leftPos - 21, topPos + 18 + i * 24, tabs[i]));
        }

        // Name in the title bar (click, type, Enter).
        nameBox = new EditBox(font, leftPos + 8, topPos + 5, 58, 10, Component.translatable("gui.shincolle.name"));
        nameBox.setMaxLength(RenameShipPayload.MAX_LENGTH);
        nameBox.setBordered(false);
        nameBox.setTextColor(0xFF202020);
        nameBox.setTextShadow(false); // dark text without a shadow reads cleanly on the gray title bar
        nameBox.setValue(ship.getDisplayName().getString());
        nameBox.setTooltip(Tooltip.create(Component.translatable("gui.shincolle.name.tip")));
        addRenderableWidget(nameBox);

        // Stats page button, just above the stats panel.
        addRenderableWidget(new PageButton(leftPos + 73, topPos + 4));

        int x = leftPos + OPT_X, y = topPos + OPT_Y;
        // Status
        statusWidgets.add(addRenderableWidget(new CheckRow(x, y, ShipMenu.BUTTON_SIT, "gui.shincolle.sit", ship::isInSittingPose)));
        statusWidgets.add(addRenderableWidget(new CheckRow(x, y + 14, ShipMenu.BUTTON_TURRET, "gui.shincolle.turret", ship::isTurretMode)));
        statusWidgets.add(addRenderableWidget(new FlatButton(x, y + 30, ShipMenu.BUTTON_RESUPPLY, "gui.shincolle.resupply")));
        statusWidgets.add(addRenderableWidget(new FleetRow(x, y + 48)));
        // Combat
        combatWidgets.add(addRenderableWidget(new CheckRow(x, y, ShipMenu.BUTTON_COMBAT, "gui.shincolle.combat", () -> !ship.isPassive())));
        combatWidgets.add(addRenderableWidget(new CheckRow(x, y + 14, ShipMenu.BUTTON_LIGHT, "gui.shincolle.use_light", ship::usesLightGuns)));
        combatWidgets.add(addRenderableWidget(new CheckRow(x, y + 28, ShipMenu.BUTTON_HEAVY, "gui.shincolle.use_heavy", ship::usesHeavyGuns)));
        combatWidgets.add(addRenderableWidget(new CheckRow(x, y + 42, ShipMenu.BUTTON_ONSIGHT, "gui.shincolle.onsight", ship::isOnsight)));
        combatWidgets.add(addRenderableWidget(new Slider(x, y + 56, ShipMenu.SETTING_FLEE, 0, ShipEntity.FLEE_MAX, 5,
                ship::getFleeHp, "gui.shincolle.flee", "%")));
        // Behavior
        behaviorWidgets.add(addRenderableWidget(new Slider(x, y, ShipMenu.SETTING_FOLLOW_MIN,
                ShipEntity.FOLLOW_MIN_LIMIT, ShipEntity.FOLLOW_MAX_LIMIT - 1, 1, ship::getFollowMin, "gui.shincolle.follow_min", "")));
        behaviorWidgets.add(addRenderableWidget(new Slider(x, y + 26, ShipMenu.SETTING_FOLLOW_MAX,
                ShipEntity.FOLLOW_MIN_LIMIT + 1, ShipEntity.FOLLOW_MAX_LIMIT, 1, ship::getFollowMax, "gui.shincolle.follow_max", "")));
        behaviorWidgets.add(addRenderableWidget(new CheckRow(x, y + 54, ShipMenu.BUTTON_PICKUP, "gui.shincolle.pickup", ship::isPickupEnabled)));

        // Work
        workWidgets.add(addRenderableWidget(new TaskButton(x, y)));

        selectTab(tab);
    }

    private void selectTab(Tab t) {
        tab = t;
        statusWidgets.forEach(w -> w.visible = t == Tab.STATUS);
        combatWidgets.forEach(w -> w.visible = t == Tab.COMBAT);
        behaviorWidgets.forEach(w -> w.visible = t == Tab.BEHAVIOR);
        workWidgets.forEach(w -> w.visible = t == Tab.WORK);
        menu.workSlotsActive = t == Tab.WORK;
    }

    private void click(int id) {
        if (minecraft != null && minecraft.gameMode != null) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
        }
        this.setFocused(null);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (nameBox.isFocused()) {
            if (event.isConfirmation()) {
                ClientPacketDistributor.sendToServer(new RenameShipPayload(menu.getShip().getId(), nameBox.getValue()));
                nameBox.setFocused(false);
                this.setFocused(null);
                return true;
            }
            if (!event.isEscape()) {
                nameBox.keyPressed(event); // typing must not trigger inventory keys (E closes the screen)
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
        // Morale face in the corner of the portrait, like the original (pink excited ... gray exhausted).
        int mood = ship.getMoraleLevel();
        g.blit(RenderPipelines.GUI_TEXTURED, MORALE_ICONS, leftPos + 239, topPos + 18, mood * 11.0F, 0.0F, 11, 11, 64, 16);
        if (tab == Tab.WORK) {
            for (int i = 0; i < 2; i++) {
                int sx = leftPos + ShipMenu.WORK_X + i * 22 - 1, sy = topPos + ShipMenu.WORK_Y - 1;
                g.fill(sx, sy, sx + 18, sy + 18, 0xFF373737);
                g.fill(sx + 1, sy + 1, sx + 18, sy + 18, 0xFFFFFFFF);
                g.fill(sx + 1, sy + 1, sx + 17, sy + 17, 0xFF8B8B8B);
            }
        }
        int rx = mouseX - leftPos, ry = mouseY - topPos;
        if (rx >= 238 && rx < 251 && ry >= 17 && ry < 30) {
            g.setTooltipForNextFrame(font, font.split(Component.translatable("gui.shincolle.morale." + mood)
                    .append("\n").append(Component.translatable("gui.shincolle.morale.effect." + mood))
                    .append("\n").append(Component.translatable("gui.shincolle.stat.morale.tip")), 190), mouseX, mouseY);
            return;
        }
        statTooltip(g, mouseX, mouseY);
    }

    // ------------------------------------------------------------------ stats panel

    private record Stat(String tip, Component text, int color) {}

    private List<Stat> stats() {
        ShipEntity ship = menu.getShip();
        List<Stat> list = new ArrayList<>();
        if (statsPage == 0) {
            int level = ship.getShipLevel();
            int fuelSec = ship.getFuel() / 20;
            list.add(new Stat("hp", Component.translatable("gui.shincolle.hp", Math.round(ship.getHealth()), Math.round(ship.getMaxHealth())), TEXT));
            list.add(new Stat("fuel", Component.translatable("gui.shincolle.fuel", fuelSec / 60, String.format("%02d", fuelSec % 60)),
                    ship.getFuel() > 0 ? TEXT : RED));
            list.add(new Stat("ammo", Component.translatable("gui.shincolle.ammo", ship.getAmmo()), ship.getAmmo() > 0 ? TEXT : RED));
            list.add(new Stat("heavy_ammo", Component.translatable("gui.shincolle.heavy_ammo", ship.getHeavyAmmo()), ship.getHeavyAmmo() > 0 ? TEXT : RED));
            list.add(new Stat("kills", Component.translatable("gui.shincolle.kills", ship.getKills()), TEXT));
            list.add(new Stat("level", Component.translatable("gui.shincolle.level", level), TEXT));
            list.add(new Stat("xp", level >= ship.levelCap() ? Component.translatable("gui.shincolle.xp_max")
                    : Component.translatable("gui.shincolle.xp", ship.getXp(), ShipEntity.xpToNextLevel(level)), TEXT));
        } else if (statsPage == 1) {
            list.add(new Stat("firepower", Component.translatable("gui.shincolle.firepower", String.format("%.1f", ship.getFirepower())), TEXT));
            list.add(new Stat("heavy", Component.translatable("gui.shincolle.heavy", String.format("%.1f", ship.getHeavyDamage())), TEXT));
            list.add(new Stat("defense", Component.translatable("gui.shincolle.defense", pct(ship.getDefense())), TEXT));
            list.add(new Stat("reload", Component.translatable("gui.shincolle.reload", String.format("%.1f", ship.getAttackInterval() / 20.0F)), TEXT));
            list.add(new Stat("movement", Component.translatable("gui.shincolle.movement",
                    String.format("%.2f", ship.getAttributeValue(Attributes.MOVEMENT_SPEED))), TEXT));
            list.add(new Stat("range", Component.translatable("gui.shincolle.range", String.format("%.1f", ship.getAttackRange()).replace(".0", "")), TEXT));
            list.add(new Stat("accuracy", Component.translatable("gui.shincolle.accuracy", pct(ship.getHitChance())), TEXT));
        } else if (statsPage == 2) {
            list.add(new Stat("crit", Component.translatable("gui.shincolle.crit", pct(ship.getCritChance())), TEXT));
            list.add(new Stat("dodge", Component.translatable("gui.shincolle.dodge", pct(ship.getDodge())), TEXT));
            list.add(new Stat("anti_air", Component.translatable("gui.shincolle.anti_air", String.format("%.1f", ship.equipStats().antiAir())), TEXT));
            list.add(new Stat("anti_sub", Component.translatable("gui.shincolle.anti_sub", String.format("%.1f", ship.equipStats().antiSub())), TEXT));
        } else {
            list.add(new Stat("bond", Component.translatable(ship.isMarried() ? "gui.shincolle.bond.married" : "gui.shincolle.bond",
                    ship.getAffection()), ship.isMarried() ? 0xFFC03080 : TEXT));
            if (ship.totalBonusPoints() > 0) {
                list.add(new Stat("modern", Component.translatable("gui.shincolle.modern", ship.totalBonusPoints()), TEXT));
            }
            if (ship.stats().carrier()) {
                list.add(new Stat("air", Component.translatable("gui.shincolle.air", ship.getFightersReady(), ship.maxFighters(),
                        ship.getBombersReady(), ship.maxBombers()), TEXT));
            }
            if (ship.getFormationId() > 0) {
                list.add(new Stat("formation", Component.translatable("formation.shincolle." + ship.formation().key()), 0xFF305080));
            }
        }
        return list;
    }

    private static int pct(float v) {
        return Math.round(v * 100);
    }

    /** Stats panel inside the frame: x 73..135, y 18..124. Rows are spread evenly and centered vertically. */
    private static final int PANEL_TOP = 18, PANEL_H = 106, PANEL_TEXT_W = 57;

    private int statY(int i) {
        int n = Math.max(1, stats().size());
        int step = Math.min(14, (PANEL_H - 12) / n);
        return PANEL_TOP + (PANEL_H - ((n - 1) * step + 8)) / 2 + i * step;
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        if (tab == Tab.WORK && menu.getShip().getTask() != com.deathbelow.shincolle.entity.ShipWork.TASK_NONE) {
            int st = menu.getShip().getTaskState();
            int color = st == com.deathbelow.shincolle.entity.ShipWork.STATE_WORKING ? 0xFF207020
                    : st == com.deathbelow.shincolle.entity.ShipWork.STATE_IDLE ? TEXT : RED;
            g.text(font, Component.translatable("gui.shincolle.work.state." + com.deathbelow.shincolle.entity.ShipWork.STATE_KEYS[st]),
                    OPT_X, ShipMenu.WORK_Y + 22, color, false);
        }
        List<Stat> list = stats();
        for (int i = 0; i < list.size(); i++) {
            Component text = list.get(i).text();
            int w = font.width(text);
            if (w <= PANEL_TEXT_W) {
                g.text(font, text, STATS_X, statY(i), list.get(i).color(), false);
            } else {
                // Long values (big XP numbers) shrink to fit instead of running over the frame.
                float k = PANEL_TEXT_W / (float) w;
                g.pose().pushMatrix();
                g.pose().translate(STATS_X, statY(i) + (1 - k) * 4);
                g.pose().scale(k, k);
                g.text(font, text, 0, 0, list.get(i).color(), false);
                g.pose().popMatrix();
            }
        }
    }

    private void statTooltip(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        // Work slots and status line: what goes there / what's going on.
        if (tab == Tab.WORK) {
            int task = menu.getShip().getTask();
            if (hoveredSlot != null && !hoveredSlot.hasItem() && hoveredSlot.container == menu.getShip().getWork()) {
                String key = task == 0 ? "gui.shincolle.work.slot.none"
                        : "gui.shincolle.work.slot." + com.deathbelow.shincolle.entity.ShipWork.TASK_KEYS[task] + "." + hoveredSlot.getContainerSlot();
                g.setTooltipForNextFrame(font, font.split(Component.translatable(key), 170), mouseX, mouseY);
                return;
            }
            int wx = mouseX - leftPos, wy = mouseY - topPos;
            if (wx >= OPT_X && wx < OPT_X + OPT_W && wy >= ShipMenu.WORK_Y + 20 && wy < ShipMenu.WORK_Y + 32) {
                g.setTooltipForNextFrame(font, font.split(Component.translatable("gui.shincolle.work.state.tip"), 170), mouseX, mouseY);
                return;
            }
        }
        // Empty equipment slot: say what goes there.
        if (hoveredSlot != null && !hoveredSlot.hasItem() && hoveredSlot.container == menu.getShip().getEquipment()) {
            g.setTooltipForNextFrame(font, font.split(Component.translatable("gui.shincolle.equip_slot.tip"), 170), mouseX, mouseY);
            return;
        }
        int rx = mouseX - leftPos, ry = mouseY - topPos;
        if (rx < 73 || rx > 134) {
            return;
        }
        List<Stat> list = stats();
        for (int i = 0; i < list.size(); i++) {
            if (ry >= statY(i) - 3 && ry < statY(i) + 12) {
                g.setTooltipForNextFrame(font, font.split(Component.translatable("gui.shincolle.stat." + list.get(i).tip() + ".tip"), 170),
                        mouseX, mouseY);
                return;
            }
        }
    }

    private static final Identifier ICONS = TEXTURE; // check (0,214) / cross (11,214) / slider knob (22,214)

    // ------------------------------------------------------------------ widgets

    /** Small tab on the left edge with an item icon. */
    private class TabWidget extends AbstractWidget {
        private final Tab t;

        TabWidget(int x, int y, Tab t) {
            super(x, y, 22, 22, Component.translatable(t.key()));
            this.t = t;
            setTooltip(Tooltip.create(Component.translatable(t.key()).append("\n").append(Component.translatable(t.key() + ".tip"))));
        }

        @Override
        protected void extractWidgetRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float pt) {
            boolean selected = tab == t;
            int x0 = getX(), y0 = getY(), x1 = x0 + (selected ? 24 : 21), y1 = y0 + 22;
            g.fill(x0, y0, x1, y1, 0xFF000000);                                       // outline
            g.fill(x0 + 1, y0 + 1, x1, y1 - 1, selected ? 0xFFC6C6C6 : (isHovered() ? 0xFFB0B0B0 : 0xFF8B8B8B));
            g.fill(x0 + 1, y0 + 1, x1, y0 + 2, 0xFFFFFFFF);                           // top highlight
            g.item(t.icon, x0 + 4, y0 + 3);
        }

        @Override
        public void onClick(MouseButtonEvent event, boolean doubleClick) {
            selectTab(t);
            ShipScreen.this.setFocused(null);
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput out) {
            defaultButtonNarrationText(out);
        }
    }

    /** Tiny button above the stats panel that flips stat pages. */
    private class PageButton extends AbstractWidget {
        PageButton(int x, int y) {
            super(x, y, 13, 12, Component.translatable("gui.shincolle.page"));
            setTooltip(Tooltip.create(Component.translatable("gui.shincolle.page.tip")));
        }

        @Override
        protected void extractWidgetRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float pt) {
            int x0 = getX(), y0 = getY(), x1 = x0 + width, y1 = y0 + height;
            // Raised button: black outline, light top-left, dark bottom-right.
            g.fill(x0, y0, x1, y1, 0xFF000000);
            g.fill(x0 + 1, y0 + 1, x1 - 1, y1 - 1, 0xFF555555);
            g.fill(x0 + 1, y0 + 1, x1 - 2, y1 - 2, 0xFFFFFFFF);
            g.fill(x0 + 2, y0 + 2, x1 - 2, y1 - 2, isHovered() ? 0xFFA8A8C8 : 0xFF8B8B8B);
            // Swap icon: arrow right on top, arrow left below.
            int c = 0xFF202020, ix = x0 + 3, iy = y0 + 3;
            g.fill(ix, iy + 1, ix + 6, iy + 2, c);
            g.fill(ix + 4, iy, ix + 5, iy + 3, c);
            g.fill(ix + 5, iy + 1, ix + 6, iy + 2, c);
            g.fill(ix + 1, iy + 5, ix + 7, iy + 6, c);
            g.fill(ix + 2, iy + 4, ix + 3, iy + 7, c);
            g.fill(ix + 1, iy + 5, ix + 2, iy + 6, c);
        }

        @Override
        public void onClick(MouseButtonEvent event, boolean doubleClick) {
            statsPage = (statsPage + 1) % PAGES;
            ShipScreen.this.setFocused(null);
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput out) {
            defaultButtonNarrationText(out);
        }
    }

    /**
     * Her fleet, if she's in one (added with a Command Scepter): the fleet's name, and click to leave it
     * (also the way out if that scepter is lost).
     */
    private class FleetRow extends AbstractWidget {
        FleetRow(int x, int y) {
            super(x, y, OPT_W, 24, Component.translatable("gui.shincolle.fleet.leave"));
        }

        @Override
        protected void extractWidgetRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float pt) {
            ShipEntity ship = menu.getShip();
            if (!ship.inFleet()) {
                return;
            }
            String name = ship.getFleetName();
            while (font.width(name) > width && name.length() > 1) {
                name = name.substring(0, name.length() - 1);
            }
            g.text(font, Component.translatable("gui.shincolle.fleet"), getX(), getY(), TEXT, false);
            g.text(font, name, getX(), getY() + 10, 0xFF305080, false);
            if (isHovered()) {
                g.fill(getX() - 1, getY() - 1, getX() + width, getY() + height - 3, 0x20000000);
                g.setTooltipForNextFrame(font, font.split(Component.translatable("gui.shincolle.fleet.tip", ship.getFleetName()), 180),
                        mouseX, mouseY);
            }
        }

        @Override
        public void onClick(MouseButtonEvent event, boolean doubleClick) {
            if (menu.getShip().inFleet()) {
                click(ShipMenu.BUTTON_LEAVE_FLEET);
            }
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput out) {
            defaultButtonNarrationText(out);
        }
    }

    /** Original-style option row: check / X icon and a label. */
    private class CheckRow extends AbstractWidget {
        private final int id;
        private final BooleanSupplier state;

        CheckRow(int x, int y, int id, String key, BooleanSupplier state) {
            super(x, y, OPT_W, 12, Component.translatable(key));
            this.id = id;
            this.state = state;
            setTooltip(Tooltip.create(Component.translatable(key + ".tip")));
        }

        @Override
        protected void extractWidgetRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float pt) {
            g.blit(RenderPipelines.GUI_TEXTURED, ICONS, getX(), getY(), state.getAsBoolean() ? 0.0F : 11.0F, 214.0F, 11, 11, 256, 256);
            g.text(font, getMessage(), getX() + 14, getY() + 2, isHovered() ? 0xFFFFFFA0 : 0xFF202020, false);
        }

        @Override
        public void onClick(MouseButtonEvent event, boolean doubleClick) {
            click(id);
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput out) {
            defaultButtonNarrationText(out);
        }
    }

    /** Flat action button that matches the panel. */
    private class FlatButton extends AbstractWidget {
        private final int id;

        FlatButton(int x, int y, int id, String key) {
            super(x, y, OPT_W, 12, Component.translatable(key));
            this.id = id;
            setTooltip(Tooltip.create(Component.translatable(key + ".tip")));
        }

        @Override
        protected void extractWidgetRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float pt) {
            g.fill(getX(), getY(), getX() + width, getY() + height, isHovered() ? 0xFF7A7A9A : 0xFF6E6E6E);
            g.fill(getX(), getY(), getX() + width, getY() + 1, 0xFFA0A0A0);
            g.centeredText(font, getMessage(), getX() + width / 2, getY() + 2, 0xFFFFFFFF);
        }

        @Override
        public void onClick(MouseButtonEvent event, boolean doubleClick) {
            click(id);
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput out) {
            defaultButtonNarrationText(out);
        }
    }

    /** Work task: click to cycle through None / Mining / Fishing / Cooking / Crafting. */
    private class TaskButton extends AbstractWidget {
        TaskButton(int x, int y) {
            super(x, y, OPT_W, 12, Component.translatable("gui.shincolle.work.task", ""));
            setTooltip(Tooltip.create(Component.translatable("gui.shincolle.work.task.tip")));
        }

        @Override
        protected void extractWidgetRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float pt) {
            int task = menu.getShip().getTask();
            Component label = Component.translatable("gui.shincolle.work.task",
                    Component.translatable("gui.shincolle.work.task." + com.deathbelow.shincolle.entity.ShipWork.TASK_KEYS[task]));
            g.fill(getX(), getY(), getX() + width, getY() + height, isHovered() ? 0xFF7A7A9A : 0xFF6E6E6E);
            g.fill(getX(), getY(), getX() + width, getY() + 1, 0xFFA0A0A0);
            g.centeredText(font, label, getX() + width / 2, getY() + 2, 0xFFFFFFFF);
        }

        @Override
        public void onClick(MouseButtonEvent event, boolean doubleClick) {
            click(ShipMenu.BUTTON_TASK);
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput out) {
            defaultButtonNarrationText(out);
        }
    }

    /** Original-style slider: label, yellow value, thin track with the original knob. */
    private class Slider extends AbstractWidget {
        private static final int TRACK_X = 18, TRACK_W = 44;
        private final int setting, min, max, step;
        private final IntSupplier current;
        private final String unit;
        private int shown;

        Slider(int x, int y, int setting, int min, int max, int step, IntSupplier current, String key, String unit) {
            super(x, y, OPT_W, 24, Component.translatable(key));
            this.setting = setting;
            this.min = min;
            this.max = max;
            this.step = step;
            this.current = current;
            this.unit = unit;
            this.shown = current.getAsInt();
            setTooltip(Tooltip.create(Component.translatable(key + ".tip")));
        }

        @Override
        protected void extractWidgetRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float pt) {
            if (!isHovered()) {
                shown = current.getAsInt(); // follow the server value when not being dragged
            }
            g.text(font, getMessage(), getX(), getY(), 0xFF202020, false);
            g.text(font, shown + unit, getX(), getY() + 12, 0xFFFFFF55, true);
            int tx = getX() + TRACK_X, ty = getY() + 16;
            g.fill(tx, ty, tx + TRACK_W, ty + 2, 0xFF141414);
            int knob = tx + Math.round((shown - min) / (float) (max - min) * (TRACK_W - 6));
            g.blit(RenderPipelines.GUI_TEXTURED, ICONS, knob, getY() + 11, 22.0F, 214.0F, 6, 11, 256, 256);
        }

        private void setFromMouse(double mouseX) {
            double frac = (mouseX - (getX() + TRACK_X)) / (TRACK_W - 6);
            int value = min + (int) Math.round(Math.max(0, Math.min(1, frac)) * (max - min));
            value = Math.max(min, Math.min(max, Math.round(value / (float) step) * step));
            if (value != shown) {
                shown = value;
                click(setting * 1000 + value);
            }
        }

        @Override
        public void onClick(MouseButtonEvent event, boolean doubleClick) {
            setFromMouse(event.x());
        }

        @Override
        protected void onDrag(MouseButtonEvent event, double dx, double dy) {
            setFromMouse(event.x());
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput out) {
            defaultButtonNarrationText(out);
        }
    }
}
