package com.deathbelow.shincolle.entity;

import com.deathbelow.shincolle.ShinColle;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModEntities {
    public static final DeferredRegister.Entities ENTITIES = DeferredRegister.createEntities(ShinColle.MOD_ID);

    // ---- Ship girls ----
    public static final DeferredHolder<EntityType<?>, EntityType<Ships.Akatsuki>> AKATSUKI =
            ENTITIES.registerEntityType("akatsuki", Ships.Akatsuki::new, MobCategory.CREATURE,
                    b -> b.sized(0.6F, 1.3F).eyeHeight(1.1F).clientTrackingRange(10));
    public static final DeferredHolder<EntityType<?>, EntityType<Ships.Kongou>> KONGOU =
            ENTITIES.registerEntityType("kongou", Ships.Kongou::new, MobCategory.CREATURE,
                    b -> b.sized(0.7F, 1.8F).eyeHeight(1.6F).clientTrackingRange(10));

    // ---- Abyssals ----
    public static final DeferredHolder<EntityType<?>, EntityType<Ships.DestroyerI>> DESTROYER_I =
            ENTITIES.registerEntityType("destroyer_i", Ships.DestroyerI::new, MobCategory.MONSTER,
                    b -> b.sized(1.0F, 1.1F).eyeHeight(0.8F).clientTrackingRange(10));

    // ---- Projectiles ----
    public static final DeferredHolder<EntityType<?>, EntityType<HeavyShell>> HEAVY_SHELL =
            ENTITIES.registerEntityType("heavy_shell", HeavyShell::new, MobCategory.MISC,
                    b -> b.sized(0.3F, 0.3F).clientTrackingRange(8).updateInterval(2));

    public static void onAttributes(EntityAttributeCreationEvent event) {
        event.put(AKATSUKI.get(), ShipEntity.shipAttributes(30, 4, 0.30).build());
        event.put(KONGOU.get(), ShipEntity.shipAttributes(70, 10, 0.25).build());
        event.put(DESTROYER_I.get(), ShipEntity.shipAttributes(24, 3, 0.28).build());
    }

    public static void onSpawnPlacements(RegisterSpawnPlacementsEvent event) {
        event.register(DESTROYER_I.get(), SpawnPlacementTypes.NO_RESTRICTIONS, Heightmap.Types.MOTION_BLOCKING,
                ShipEntity::checkSeaSpawn, RegisterSpawnPlacementsEvent.Operation.REPLACE);
    }

    private ModEntities() {}
}
