package com.deathbelow.shincolle.entity;

import com.deathbelow.shincolle.ShinColle;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModEntities {
    public static final DeferredRegister.Entities ENTITIES = DeferredRegister.createEntities(ShinColle.MOD_ID);

    public static final DeferredHolder<EntityType<?>, EntityType<AkatsukiEntity>> AKATSUKI =
            ENTITIES.registerEntityType("akatsuki", AkatsukiEntity::new, MobCategory.CREATURE,
                    b -> b.sized(0.6F, 1.3F).eyeHeight(1.1F).clientTrackingRange(10));

    public static void onAttributes(EntityAttributeCreationEvent event) {
        event.put(AKATSUKI.get(), AkatsukiEntity.createAttributes().build());
    }

    private ModEntities() {}
}
