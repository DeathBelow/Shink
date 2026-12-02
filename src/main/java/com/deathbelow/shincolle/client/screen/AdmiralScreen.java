package com.deathbelow.shincolle.client.screen;

import com.deathbelow.shincolle.entity.ShipEntity;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;

/**
 * The Admiral's screen (original Admiral's Desk, Book and Radar): a guide, a radar of ships around you,
 * and a list of your ships nearby. The Guide Book opens the guide, the Radar opens radar + ship list,
 * the Admiral's Desk opens all three.
 */
public class AdmiralScreen extends Screen {
    public static final int GUIDE = 1, RADAR = 2, SHIPS = 4;
    private static final int W = 280, H = 200, GUIDE_PAGES = 12;
    private static final int RADAR_RANGE = 96;
    private static final int BG = 0xF01A1F2E, FRAME = 0xFF7A8BB0, TEXT = 0xFFE8ECF5, DIM = 0xFF9AA6C0, ACCENT = 0xFFFFD060;

    private final int allowed;
    private int tab;
    private int page;
    private int scroll;
    private int left, top;

    public AdmiralScreen(int allowed, int startTab) {
        super(Component.translatable("gui.shincolle.admiral"));
        this.allowed = allowed;
        this.tab = startTab;
    }

    @Override
    protected void init() {
        left = (width - W) / 2;
        top = (height - H) / 2;
        int x = left + 6;
        for (int t : new int[] {GUIDE, RADAR, SHIPS}) {
            if ((allowed & t) != 0) {
                final int tt = t;
                addRenderableWidget(Button.builder(Component.translatable("gui.shincolle.admiral.tab." + t), b -> {
                    tab = tt;
                    scroll = 0;
                }).bounds(x, top - 20, 64, 18).build());
                x += 66;
            }
        }
        addRenderableWidget(Button.builder(Component.literal("<"), b -> page = Math.max(0, page - 1))
                .bounds(left + W - 52, top + H - 22, 20, 16).build());
        addRenderableWidget(Button.builder(Component.literal(">"), b -> page = Math.min(GUIDE_PAGES - 1, page + 1))
                .bounds(left + W - 28, top + H - 22, 20, 16).build());
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float pt) {
        g.fill(left, top, left + W, top + H, BG);
        g.outline(left, top, W, H, FRAME);
        super.extractRenderState(g, mouseX, mouseY, pt);
        switch (tab) {
            case GUIDE -> guide(g);
            case RADAR -> radar(g, mouseX, mouseY);
            default -> ships(g);
        }
    }

    // ---- guide ----

    private void guide(GuiGraphicsExtractor g) {
        g.text(font, Component.translatable("guide.shincolle." + page + ".title"), left + 10, top + 8, ACCENT, true);
        List<FormattedCharSequence> lines = font.split(Component.translatable("guide.shincolle." + page + ".text"), W - 20);
        int y = top + 24;
        for (FormattedCharSequence line : lines) {
            if (y > top + H - 30) {
                break;
            }
            g.text(font, line, left + 10, y, TEXT, false);
            y += 10;
        }
        g.text(font, (page + 1) + " / " + GUIDE_PAGES, left + 10, top + H - 18, DIM, false);
    }

    // ---- radar ----

    private void radar(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        Player me = Minecraft.getInstance().player;
        if (me == null) {
            return;
        }
        int cx = left + 100, cy = top + H / 2, r = 86;
        g.fill(cx - r, cy - r, cx + r, cy + r, 0xFF0E2236);
        g.outline(cx - r, cy - r, r * 2, r * 2, FRAME);
        g.fill(cx - r, cy, cx + r, cy + 1, 0x403A6A8A);
        g.fill(cx, cy - r, cx + 1, cy + r, 0x403A6A8A);
        g.fill(cx - 1, cy - 1, cx + 2, cy + 2, 0xFFFFFFFF);
        String hovered = null;
        for (ShipEntity s : nearbyShips(me, false)) {
            double dx = s.getX() - me.getX(), dz = s.getZ() - me.getZ();
            int px = cx + (int) (dx / RADAR_RANGE * r), pz = cy + (int) (dz / RADAR_RANGE * r);
            if (Math.abs(px - cx) >= r || Math.abs(pz - cy) >= r) {
                continue;
            }
            boolean mine = s.isOwnedBy(me);
            int color = !mine ? 0xFFE04040 : s.getHealth() < s.getMaxHealth() * 0.3F ? 0xFFFFA030 : 0xFF50E070;
            g.fill(px - 2, pz - 2, px + 2, pz + 2, color);
            if (Math.abs(mouseX - px) <= 3 && Math.abs(mouseY - pz) <= 3) {
                hovered = s.getDisplayName().getString() + "  Lv " + s.getShipLevel() + "  " + Math.round(s.getHealth()) + "/" + Math.round(s.getMaxHealth());
            }
        }
        int tx = left + 196;
        g.text(font, Component.translatable("gui.shincolle.admiral.radar.range", RADAR_RANGE), tx, top + 10, DIM, false);
        g.fill(tx, top + 26, tx + 4, top + 30, 0xFF50E070);
        g.text(font, Component.translatable("gui.shincolle.admiral.radar.mine"), tx + 8, top + 24, TEXT, false);
        g.fill(tx, top + 38, tx + 4, top + 42, 0xFFFFA030);
        g.text(font, Component.translatable("gui.shincolle.admiral.radar.hurt"), tx + 8, top + 36, TEXT, false);
        g.fill(tx, top + 50, tx + 4, top + 54, 0xFFE04040);
        g.text(font, Component.translatable("gui.shincolle.admiral.radar.enemy"), tx + 8, top + 48, TEXT, false);
        g.text(font, Component.translatable("gui.shincolle.admiral.radar.north"), cx - 3, cy - r + 2, DIM, false);
        if (hovered != null) {
            g.setTooltipForNextFrame(font, Component.literal(hovered), mouseX, mouseY);
        }
    }

    // ---- ship list ----

    private void ships(GuiGraphicsExtractor g) {
        Player me = Minecraft.getInstance().player;
        if (me == null) {
            return;
        }
        List<ShipEntity> list = nearbyShips(me, true);
        g.text(font, Component.translatable("gui.shincolle.admiral.ships.title", list.size()), left + 10, top + 8, ACCENT, true);
        int y = top + 24, rows = (H - 34) / 20;
        scroll = Mth.clamp(scroll, 0, Math.max(0, list.size() - rows));
        for (int i = scroll; i < list.size() && i < scroll + rows; i++) {
            ShipEntity s = list.get(i);
            int dist = (int) Math.sqrt(s.distanceToSqr(me));
            g.text(font, s.getDisplayName(), left + 10, y, TEXT, false);
            g.text(font, Component.translatable("gui.shincolle.admiral.ships.row", s.getShipLevel(), Math.round(s.getHealth()),
                    Math.round(s.getMaxHealth()), s.getFuel() / 20 / 60, dist), left + 10, y + 9, DIM, false);
            if (s.inFleet()) {
                g.text(font, s.getFleetName(), left + W - 10 - font.width(s.getFleetName()), y, 0xFF8FB0FF, false);
            }
            y += 20;
        }
        if (list.isEmpty()) {
            g.text(font, Component.translatable("gui.shincolle.admiral.ships.none"), left + 10, y, DIM, false);
        }
    }

    private static List<ShipEntity> nearbyShips(Player me, boolean ownOnly) {
        List<ShipEntity> out = new ArrayList<>(me.level().getEntitiesOfClass(ShipEntity.class, me.getBoundingBox().inflate(RADAR_RANGE * 1.5),
                s -> !ownOnly || s.isOwnedBy(me)));
        out.sort(Comparator.comparingDouble(s -> s.distanceToSqr(me)));
        return out;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double dx, double dy) {
        scroll -= (int) Math.signum(dy);
        return true;
    }

    public static void open(int allowed, int startTab) {
        Minecraft.getInstance().gui.setScreen(new AdmiralScreen(allowed, startTab));
    }
}
