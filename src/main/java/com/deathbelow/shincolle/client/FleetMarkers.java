package com.deathbelow.shincolle.client;

import com.deathbelow.shincolle.entity.ShipEntity;
import com.deathbelow.shincolle.item.CommandScepterItem;
import java.util.List;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * While you hold the Command Scepter, a gold marker floats over each ship in its fleet, and the fleet's
 * guard point (if any) is marked on the ground with a gold ring and a light column.
 */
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
        BlockPos guard = CommandScepterItem.guardPos(held);
        if (guard != null && guard.distSqr(player.blockPosition()) < 96 * 96) {
            double cx = guard.getX() + 0.5, cy = guard.getY() + 0.05, cz = guard.getZ() + 0.5;
            float spin = player.tickCount * 0.05F;
            for (int i = 0; i < 12; i++) {
                double a = spin + i * Math.PI * 2 / 12;
                mc.level.addParticle(GOLD, cx + Math.cos(a) * 1.2, cy, cz + Math.sin(a) * 1.2, 0, 0, 0);
            }
            mc.level.addParticle(ParticleTypes.END_ROD, cx, cy + 0.2, cz, 0, 0.12, 0);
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
