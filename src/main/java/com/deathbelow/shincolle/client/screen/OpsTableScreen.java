package com.deathbelow.shincolle.client.screen;

import com.deathbelow.shincolle.ModItems;
import com.deathbelow.shincolle.block.OpsTableBlockEntity;
import com.deathbelow.shincolle.entity.SiteWork;
import com.deathbelow.shincolle.menu.OpsTableMenu;
import com.deathbelow.shincolle.network.RenameTablePayload;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.inventory.Slot;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

/**
 * Operations Table screen: the area's name and size, its job (icon buttons), the two job slots, and a list of the
 * assigned fleet's ships (status, standby toggle) or of the cranes in the area (tag, mode, chest fill).
 */
public class OpsTableScreen extends AbstractContainerScreen<OpsTableMenu> {
    private static final int W = 256, H = 240;
    private static final int BG = 0xFFC6C6C6, DARK = 0xFF555555, LIGHT = 0xFFFFFFFF, TEXT = 0xFF404040, RED = 0xFFB02020,
            GREEN = 0xFF207020, GOLD = 0xFF8A5A00, LIST_BG = 0xFF8B8B8B, ROW_A = 0xFF9A9A9A, ROW_B = 0xFF929292;
    private static final int JOB_Y = 25, LIST_Y = 78, ROW_H = 11, ROWS = 6;
    private static final ItemStack[] JOB_ICONS = {
            new ItemStack(Items.BARRIER), new ItemStack(Items.IRON_PICKAXE), new ItemStack(Items.IRON_AXE),
            new ItemStack(Items.IRON_HOE), new ItemStack(Items.FISHING_ROD), new ItemStack(Items.FURNACE),
            new ItemStack(Items.CRAFTING_TABLE), new ItemStack(Items.SHEARS), new ItemStack(Items.CHEST)};

    private EditBox nameBox;
    private boolean cranesTab;
    private int scroll;

    public OpsTableScreen(OpsTableMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, W, H);
        this.titleLabelY = -1000;
        this.inventoryLabelX = 48;
        this.inventoryLabelY = OpsTableMenu.INV_Y - 11;
    }

    private OpsTableBlockEntity table() {
        return menu.getTable();
    }

    @Override
    protected void init() {
        super.init();
        OpsTableBlockEntity t = table();
        nameBox = new EditBox(font, leftPos + 9, topPos + 7, 118, 10, Component.translatable("gui.shincolle.ops.name"));
        nameBox.setMaxLength(32);
        nameBox.setBordered(false);
        nameBox.setTextColor(0xFF202020);
        nameBox.setTextShadow(false);
        nameBox.setHint(Component.translatable("gui.shincolle.ops.name.hint"));
        nameBox.setValue(t == null ? "" : t.getName());
        nameBox.setTooltip(Tooltip.create(Component.translatable("gui.shincolle.ops.name.tip")));
        addRenderableWidget(nameBox);
    }

    private void sendName() {
        if (table() != null && !nameBox.getValue().equals(table().getName())) {
            ClientPacketDistributor.sendToServer(new RenameTablePayload(menu.getPos(), nameBox.getValue()));
        }
    }

    @Override
    public void removed() {
        sendName();
        super.removed();
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (nameBox.isFocused()) {
            if (event.isConfirmation()) {
                sendName();
                nameBox.setFocused(false);
                this.setFocused(null);
                return true;
            }
            if (!event.isEscape()) {
                nameBox.keyPressed(event);
                return true;
            }
        }
        return super.keyPressed(event);
    }

    private void click(int id) {
        if (minecraft != null && minecraft.gameMode != null) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
        }
    }

    // ------------------------------------------------------------------ drawing

    private void panel(GuiGraphicsExtractor g, int x, int y, int w, int h, int fill) {
        g.fill(x, y, x + w, y + h, DARK);
        g.fill(x + 1, y + 1, x + w, y + h, LIGHT);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, fill);
    }

    private void slotBg(GuiGraphicsExtractor g, int x, int y) {
        g.fill(x, y, x + 18, y + 18, 0xFF373737);
        g.fill(x + 1, y + 1, x + 18, y + 18, LIGHT);
        g.fill(x + 1, y + 1, x + 17, y + 17, LIST_BG);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float pt) {
        super.extractBackground(g, mouseX, mouseY, pt);
        int x = leftPos, y = topPos;
        // frame
        g.fill(x, y, x + W, y + H, 0xFF000000);
        g.fill(x + 1, y + 1, x + W - 1, y + H - 1, LIGHT);
        g.fill(x + 2, y + 2, x + W - 1, y + H - 1, DARK);
        g.fill(x + 2, y + 2, x + W - 2, y + H - 2, BG);
        // name field
        panel(g, x + 6, y + 5, 124, 13, 0xFFE0E0E0);
        // job buttons
        int job = table() == null ? 0 : table().getJob();
        for (int i = 0; i < SiteWork.JOBS; i++) {
            int bx = x + 7 + i * 22, by = y + JOB_Y;
            boolean hover = mouseX >= bx && mouseX < bx + 20 && mouseY >= by && mouseY < by + 20;
            g.fill(bx, by, bx + 20, by + 20, i == job ? 0xFFFFD040 : 0xFF373737);
            g.fill(bx + 1, by + 1, bx + 19, by + 19, i == job ? 0xFFB0B0B0 : hover ? 0xFFA8A8C8 : 0xFF8B8B8B);
            g.item(JOB_ICONS[i], bx + 2, by + 2);
        }
        // job slots
        for (int i = 0; i < 2; i++) {
            slotBg(g, x + OpsTableMenu.JOB_X - 1 + i * 20, y + OpsTableMenu.JOB_Y - 1);
        }
        // tabs
        tab(g, x + 7, y + 62, Component.translatable("gui.shincolle.ops.tab.ships", table() == null ? 0 : table().shipRows().size()), !cranesTab, mouseX, mouseY);
        tab(g, x + 79, y + 62, Component.translatable("gui.shincolle.ops.tab.cranes", table() == null ? 0 : table().craneRows().size()), cranesTab, mouseX, mouseY);
        // list
        g.fill(x + 7, y + LIST_Y - 1, x + W - 7, y + LIST_Y + ROWS * ROW_H + 1, 0xFF373737);
        g.fill(x + 8, y + LIST_Y, x + W - 8, y + LIST_Y + ROWS * ROW_H, LIST_BG);
        // inventory slots
        for (Slot s : menu.slots) {
            if (s.index >= 2) {
                slotBg(g, x + s.x - 1, y + s.y - 1);
            }
        }
    }

    private void tab(GuiGraphicsExtractor g, int x, int y, Component label, boolean on, int mx, int my) {
        boolean hover = mx >= x && mx < x + 70 && my >= y && my < y + 13;
        g.fill(x, y, x + 70, y + 13, on ? 0xFF373737 : 0xFF6E6E6E);
        g.fill(x + 1, y + 1, x + 69, y + 13, on ? 0xFFDADADA : hover ? 0xFFA8A8C8 : 0xFF9A9A9A);
        g.centeredText(font, label, x + 35, y + 3, on ? TEXT : 0xFF303030);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        super.extractLabels(g, mouseX, mouseY);
        OpsTableBlockEntity t = table();
        if (t == null) {
            return;
        }
        // area line
        Component area;
        int color = TEXT;
        if (t.areaValid()) {
            area = Component.translatable("gui.shincolle.ops.area", t.maxX() - t.minX() - 1, t.maxZ() - t.minZ() - 1, t.topY() - t.ringY() + 1);
        } else {
            area = Component.translatable("gui.shincolle.ops.area." + OpsTableBlockEntity.AREA_KEYS[t.areaState()]);
            color = RED;
        }
        g.text(font, fit(area, 116), 134, 8, color, false);
        // job line
        Component jobLine = t.blockedAt() != null && t.getJob() == SiteWork.QUARRY
                ? Component.translatable("gui.shincolle.ops.blocked", t.blockedAt().getX(), t.blockedAt().getY(), t.blockedAt().getZ())
                : Component.translatable("gui.shincolle.ops.job.line." + SiteWork.JOB_KEYS[t.getJob()]);
        g.text(font, fit(jobLine, 240), 8, 50, t.blockedAt() != null && t.getJob() == SiteWork.QUARRY ? RED : GOLD, false);
        // fleet
        Component fleet = t.getFleetId().isEmpty() ? Component.translatable("gui.shincolle.ops.no_fleet")
                : Component.translatable("gui.shincolle.ops.fleet", t.getFleetName());
        g.text(font, fit(fleet, 92), 156, 65, t.getFleetId().isEmpty() ? RED : TEXT, false);
        // rows
        List<String> rows = cranesTab ? t.craneRows() : t.shipRows();
        if (rows.isEmpty()) {
            g.text(font, Component.translatable(cranesTab ? "gui.shincolle.ops.no_cranes" : "gui.shincolle.ops.no_ships"), 12, LIST_Y + 3, 0xFF303030, false);
        }
        int rx = mouseX - leftPos, ry = mouseY - topPos;
        for (int i = scroll; i < Math.min(rows.size(), scroll + ROWS); i++) {
            int y = LIST_Y + (i - scroll) * ROW_H;
            g.fill(8, y, W - 8, y + ROW_H, (i & 1) == 0 ? ROW_A : ROW_B);
            String[] f = rows.get(i).split("\\|");
            if (cranesTab) {
                // tag, mode button, chest fill, position
                g.text(font, fit(Component.literal(f[3]), 40), 12, y + 2, 0xFF202020, false);
                int mode = Integer.parseInt(f[4]);
                button(g, 56, y + 1, 72, Component.translatable("message.shincolle.crane.mode." + mode), rx, ry);
                int used = Integer.parseInt(f[5]), size = Integer.parseInt(f[6]);
                g.text(font, size == 0 ? Component.translatable("gui.shincolle.ops.no_chest") : Component.literal(used + "/" + size),
                        134, y + 2, size == 0 ? RED : used >= size ? RED : 0xFF202020, false);
                g.text(font, f[0] + ", " + f[1] + ", " + f[2], 180, y + 2, 0xFF404040, false);
            } else {
                int st = Integer.parseInt(f[2]);
                g.text(font, fit(Component.literal(f[1]), 84), 12, y + 2, 0xFF202020, false);
                int kind = SiteWork.stateKind(st);
                g.text(font, fit(Component.translatable("gui.shincolle.work.state." + SiteWork.STATE_KEYS[st]), 100), 100, y + 2,
                        kind == 1 ? GREEN : kind == 2 ? RED : 0xFF303030, false);
                boolean standby = st == SiteWork.ST_STANDBY;
                button(g, W - 60, y + 1, 50, Component.translatable(standby ? "gui.shincolle.ops.standby" : "gui.shincolle.ops.active"), rx, ry);
            }
        }
        if (rows.size() > ROWS) {
            g.text(font, (scroll + 1) + "-" + Math.min(rows.size(), scroll + ROWS) + "/" + rows.size(), W - 40, LIST_Y + ROWS * ROW_H + 2, 0xFF505050, false);
        }
    }

    private void button(GuiGraphicsExtractor g, int x, int y, int w, Component label, int mx, int my) {
        boolean hover = mx >= x && mx < x + w && my >= y && my < y + 9;
        g.fill(x, y, x + w, y + 9, hover ? 0xFFB8B8D8 : 0xFF6E6E6E);
        g.centeredText(font, fit(label, w - 4), x + w / 2, y + 1, 0xFFFFFFFF);
    }

    private Component fit(Component c, int w) {
        if (font.width(c) <= w) {
            return c;
        }
        String s = c.getString();
        while (s.length() > 1 && font.width(s + "..") > w) {
            s = s.substring(0, s.length() - 1);
        }
        return Component.literal(s + "..");
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float pt) {
        super.extractRenderState(g, mouseX, mouseY, pt);
        int rx = mouseX - leftPos, ry = mouseY - topPos;
        // job button tooltips
        for (int i = 0; i < SiteWork.JOBS; i++) {
            int bx = 7 + i * 22;
            if (rx >= bx && rx < bx + 20 && ry >= JOB_Y && ry < JOB_Y + 20) {
                tip(g, mouseX, mouseY, Component.translatable("gui.shincolle.ops.job." + SiteWork.JOB_KEYS[i]),
                        Component.translatable("gui.shincolle.ops.job.tip." + SiteWork.JOB_KEYS[i]));
                return;
            }
        }
        // empty job slots: what goes there for this job
        if (hoveredSlot != null && hoveredSlot.index < 2 && !hoveredSlot.hasItem() && table() != null) {
            tip(g, mouseX, mouseY, Component.translatable("gui.shincolle.ops.slot." + SiteWork.JOB_KEYS[table().getJob()] + "." + hoveredSlot.index));
            return;
        }
        if (rx >= 134 && rx < 250 && ry >= 6 && ry < 18 && table() != null) {
            tip(g, mouseX, mouseY, Component.translatable("gui.shincolle.ops.area.tip"));
            return;
        }
        if (!cranesTab && rx >= 100 && rx < W - 62 && ry >= LIST_Y && ry < LIST_Y + ROWS * ROW_H && table() != null) {
            int i = scroll + (ry - LIST_Y) / ROW_H;
            if (i < table().shipRows().size()) {
                int st = Integer.parseInt(table().shipRows().get(i).split("\\|")[2]);
                tip(g, mouseX, mouseY, Component.translatable("gui.shincolle.work.state.tip." + SiteWork.STATE_KEYS[st]));
                return;
            }
        }
    }

    private void tip(GuiGraphicsExtractor g, int mx, int my, Component... lines) {
        List<FormattedCharSequence> out = new java.util.ArrayList<>();
        for (int i = 0; i < lines.length; i++) {
            out.addAll(font.split(i == 0 && lines.length > 1 ? lines[i].copy().withStyle(net.minecraft.ChatFormatting.YELLOW) : lines[i], 200));
        }
        g.setTooltipForNextFrame(font, out, mx, my);
    }

    // ------------------------------------------------------------------ input

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        int rx = (int) event.x() - leftPos, ry = (int) event.y() - topPos;
        OpsTableBlockEntity t = table();
        if (t != null) {
            for (int i = 0; i < SiteWork.JOBS; i++) {
                int bx = 7 + i * 22;
                if (rx >= bx && rx < bx + 20 && ry >= JOB_Y && ry < JOB_Y + 20) {
                    click(i);
                    return true;
                }
            }
            if (ry >= 62 && ry < 75) {
                if (rx >= 7 && rx < 77) {
                    cranesTab = false;
                    scroll = 0;
                    return true;
                }
                if (rx >= 79 && rx < 149) {
                    cranesTab = true;
                    scroll = 0;
                    return true;
                }
            }
            if (ry >= LIST_Y && ry < LIST_Y + ROWS * ROW_H) {
                int i = scroll + (ry - LIST_Y) / ROW_H;
                int y = LIST_Y + (i - scroll) * ROW_H;
                if (ry >= y + 1 && ry < y + 10) {
                    if (cranesTab && i < t.craneRows().size() && rx >= 56 && rx < 128) {
                        click(100 + i);
                        return true;
                    }
                    if (!cranesTab && i < t.shipRows().size() && rx >= W - 60 && rx < W - 10) {
                        click(200 + i);
                        return true;
                    }
                }
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double dx, double dy) {
        OpsTableBlockEntity t = table();
        if (t != null) {
            int n = (cranesTab ? t.craneRows() : t.shipRows()).size();
            scroll = Math.max(0, Math.min(Math.max(0, n - ROWS), scroll - (int) Math.signum(dy)));
            return true;
        }
        return super.mouseScrolled(x, y, dx, dy);
    }
}
