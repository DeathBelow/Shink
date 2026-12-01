package com.deathbelow.shincolle.entity;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.Level;

/** The dropped Shipwreck: an item on the ground that nothing can destroy (except falling out of the world) and never despawns. */
public class ShipwreckEntity extends ItemEntity {
    public ShipwreckEntity(EntityType<? extends ShipwreckEntity> type, Level level) {
        super(type, level);
        this.setUnlimitedLifetime();
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean fireImmune() {
        return true;
    }
}
