package com.deathbelow.shincolle.client;

import com.deathbelow.shincolle.entity.ShipEntity;
import com.deathbelow.shincolle.item.CommandScepterItem;
import java.util.List;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/** While you hold the Command Scepter, a gold marker floats over each ship in its fleet. */
public final class FleetMarkers {
    private static final DustParticleOptions GOLD = new DustParticleOptions(0xFFD040, 1.0F);

    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null || mc.level == null || player.tickCount % 6 != 0) {
            return;
        }
        ItemStack held = player.getMainHandItem().getItem() instanceof CommandScepterItem ? player.getMainHandItem()
                : player.getOffhandItem().getItem() instanceof CommandScepterItem ? player.getOffhandItem() : ItemStack.EMPTY;
        if (held.isEmpty()) {
            return;
        }
        List<UUID> fleet = CommandScepterItem.fleet(held);
        if (fleet.isEmpty()) {
            return;
        }
        for (ShipEntity ship : mc.level.getEntitiesOfClass(ShipEntity.class, player.getBoundingBox().inflate(64))) {
            if (fleet.contains(ship.getUUID())) {
                mc.level.addParticle(GOLD, ship.getX(), ship.getY() + ship.getBbHeight() + 0.4, ship.getZ(), 0, 0, 0);
            }
        }
    }

    private FleetMarkers() {}
}
