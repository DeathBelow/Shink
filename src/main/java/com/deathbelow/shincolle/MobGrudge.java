package com.deathbelow.shincolle;

import com.deathbelow.shincolle.entity.ShipEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;

/** Hostile mobs rarely drop one Grudge when killed by a player or a ship (chance in the config). */
public final class MobGrudge {
    private MobGrudge() { }

    public static void onDrops(LivingDropsEvent event) {
        var mob = event.getEntity();
        if (!(mob instanceof Enemy) || mob instanceof ShipEntity || mob.level().isClientSide()) {
            return;
        }
        var killer = event.getSource().getEntity();
        if (!(killer instanceof net.minecraft.world.entity.player.Player) && !(killer instanceof ShipEntity)) {
            return;
        }
        if (mob.getRandom().nextDouble() * 100.0 >= ShinColleConfig.get(ShinColleConfig.MOB_GRUDGE_CHANCE)) {
            return;
        }
        event.getDrops().add(new ItemEntity(mob.level(), mob.getX(), mob.getY(), mob.getZ(), new ItemStack(ModItems.GRUDGE.get())));
    }
}
