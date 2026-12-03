package com.deathbelow.shincolle.client;

import com.deathbelow.shincolle.item.CommandScepterItem;
import com.deathbelow.shincolle.item.TargetWrenchItem;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;

/** Small client-side checks used from common code (only called on the client). */
public final class ClientHooks {
    public static boolean holdingFleetTool() {
        Player p = Minecraft.getInstance().player;
        if (p == null) {
            return false;
        }
        return p.getMainHandItem().getItem() instanceof TargetWrenchItem || p.getMainHandItem().getItem() instanceof CommandScepterItem
                || p.getOffhandItem().getItem() instanceof TargetWrenchItem || p.getOffhandItem().getItem() instanceof CommandScepterItem;
    }

    private ClientHooks() {}

    /** Admiral's Desk warning: one of your ships is out of ammo, heavy ammo or grudge, or in a sour mood. */
    public static boolean anyShipInTrouble() {
        net.minecraft.world.entity.player.Player me = net.minecraft.client.Minecraft.getInstance().player;
        if (me == null) {
            return false;
        }
        java.util.Set<String> live = new java.util.HashSet<>();
        for (com.deathbelow.shincolle.entity.ShipEntity s : me.level().getEntitiesOfClass(com.deathbelow.shincolle.entity.ShipEntity.class,
                me.getBoundingBox().inflate(128), s -> s.isOwnedBy(me))) {
            live.add(s.getUUID().toString());
            if (outOfSomething(s.getSupplyFlags())) {
                return true;
            }
        }
        for (var e : me.getData(com.deathbelow.shincolle.ModAttachments.SHIPS).entrySet()) {
            if (!live.contains(e.getKey()) && e.getValue().status().isEmpty() && outOfSomething(e.getValue().supply())) {
                return true;
            }
        }
        return false;
    }

    private static boolean outOfSomething(int flags) {
        for (int slot = 0; slot < 4; slot++) {
            if (com.deathbelow.shincolle.ShipRecord.flag(flags, slot) == 2) {
                return true;
            }
        }
        return false;
    }
}
