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
}
