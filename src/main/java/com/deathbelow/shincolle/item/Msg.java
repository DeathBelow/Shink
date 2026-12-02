package com.deathbelow.shincolle.item;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/** Short feedback on the action bar. */
final class Msg {
    static void bar(Player player, Component msg) {
        if (player instanceof ServerPlayer sp) {
            sp.sendSystemMessage(msg, true);
        }
    }

    private Msg() {}
}
