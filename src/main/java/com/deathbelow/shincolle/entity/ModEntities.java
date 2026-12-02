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

    // ---- Added ships ----
    public static final DeferredHolder<EntityType<?>, EntityType<Ships.Hibiki>> HIBIKI =
            ENTITIES.registerEntityType("hibiki", Ships.Hibiki::new, MobCategory.CREATURE,
                    b -> b.sized(0.6F, 1.3F).eyeHeight(1.1F).clientTrackingRange(10));
    public static final DeferredHolder<EntityType<?>, EntityType<Ships.Ikazuchi>> IKAZUCHI =
            ENTITIES.registerEntityType("ikazuchi", Ships.Ikazuchi::new, MobCategory.CREATURE,
                    b -> b.sized(0.6F, 1.3F).eyeHeight(1.1F).clientTrackingRange(10));
    public static final DeferredHolder<EntityType<?>, EntityType<Ships.Inazuma>> INAZUMA =
            ENTITIES.registerEntityType("inazuma", Ships.Inazuma::new, MobCategory.CREATURE,
                    b -> b.sized(0.6F, 1.3F).eyeHeight(1.1F).clientTrackingRange(10));
    public static final DeferredHolder<EntityType<?>, EntityType<Ships.DestroyerRo>> DESTROYER_RO =
            ENTITIES.registerEntityType("destroyer_ro", Ships.DestroyerRo::new, MobCategory.MONSTER,
                    b -> b.sized(1.0F, 1.0F).eyeHeight(0.8F).clientTrackingRange(10));
    public static final DeferredHolder<EntityType<?>, EntityType<Ships.DestroyerHa>> DESTROYER_HA =
            ENTITIES.registerEntityType("destroyer_ha", Ships.DestroyerHa::new, MobCategory.MONSTER,
                    b -> b.sized(1.0F, 1.0F).eyeHeight(0.8F).clientTrackingRange(10));
    public static final DeferredHolder<EntityType<?>, EntityType<Ships.DestroyerNi>> DESTROYER_NI =
            ENTITIES.registerEntityType("destroyer_ni", Ships.DestroyerNi::new, MobCategory.MONSTER,
                    b -> b.sized(0.9F, 0.9F).eyeHeight(0.7F).clientTrackingRange(10));

    // ---- Projectiles ----
    public static final DeferredHolder<EntityType<?>, EntityType<HeavyShell>> HEAVY_SHELL =
            ENTITIES.registerEntityType("heavy_shell", HeavyShell::new, MobCategory.MISC,
                    b -> b.sized(0.3F, 0.3F).clientTrackingRange(8).updateInterval(2));

    public static final DeferredHolder<EntityType<?>, EntityType<LightShell>> LIGHT_SHELL =
            ENTITIES.registerEntityType("light_shell", LightShell::new, MobCategory.MISC,
                    b -> b.sized(0.2F, 0.2F).clientTrackingRange(8).updateInterval(20));
    public static final DeferredHolder<EntityType<?>, EntityType<CombatText>> COMBAT_TEXT =
            ENTITIES.registerEntityType("combat_text", CombatText::new, MobCategory.MISC,
                    b -> b.sized(0.0F, 0.0F).clientTrackingRange(6).updateInterval(200).noSave());

    public static void onAttributes(EntityAttributeCreationEvent event) {
        event.put(AKATSUKI.get(), ShipEntity.shipAttributes(30, 4, 0.30).build());
        event.put(KONGOU.get(), ShipEntity.shipAttributes(70, 10, 0.25).build());
        event.put(DESTROYER_I.get(), ShipEntity.shipAttributes(24, 3, 0.28).build());
        event.put(HIBIKI.get(), ShipEntity.shipAttributes(38, 3.5, 0.3).build());
        event.put(IKAZUCHI.get(), ShipEntity.shipAttributes(30, 3, 0.3).build());
        event.put(INAZUMA.get(), ShipEntity.shipAttributes(30, 3, 0.3).build());
        event.put(DESTROYER_RO.get(), ShipEntity.shipAttributes(26, 3.5, 0.28).build());
        event.put(DESTROYER_HA.get(), ShipEntity.shipAttributes(28, 3, 0.28).build());
        event.put(DESTROYER_NI.get(), ShipEntity.shipAttributes(32, 4, 0.28).build());
    }

    public static void onSpawnPlacements(RegisterSpawnPlacementsEvent event) {
        event.register(DESTROYER_I.get(), SpawnPlacementTypes.NO_RESTRICTIONS, Heightmap.Types.MOTION_BLOCKING,
                ShipEntity::checkSeaSpawn, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(DESTROYER_RO.get(), SpawnPlacementTypes.NO_RESTRICTIONS, Heightmap.Types.MOTION_BLOCKING,
                ShipEntity::checkSeaSpawn, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(DESTROYER_HA.get(), SpawnPlacementTypes.NO_RESTRICTIONS, Heightmap.Types.MOTION_BLOCKING,
                ShipEntity::checkSeaSpawn, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(DESTROYER_NI.get(), SpawnPlacementTypes.NO_RESTRICTIONS, Heightmap.Types.MOTION_BLOCKING,
                ShipEntity::checkSeaSpawn, RegisterSpawnPlacementsEvent.Operation.REPLACE);
    }

    private ModEntities() {}
}
