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

    public static final DeferredHolder<EntityType<?>, EntityType<Ships.Kirishima>> KIRISHIMA =
            ENTITIES.registerEntityType("kirishima", Ships.Kirishima::new, MobCategory.CREATURE,
                    b -> b.sized(0.7F, 1.85F).eyeHeight(1.6F).clientTrackingRange(10));

    // ---- Carriers ----
    public static final DeferredHolder<EntityType<?>, EntityType<Ships.CarrierWo>> CARRIER_WO =
            ENTITIES.registerEntityType("carrier_wo", Ships.CarrierWo::new, MobCategory.MONSTER,
                    b -> b.sized(0.7F, 1.9F).eyeHeight(1.6F).clientTrackingRange(10));
    public static final DeferredHolder<EntityType<?>, EntityType<Ships.Akagi>> CARRIER_AKAGI =
            ENTITIES.registerEntityType("carrier_akagi", Ships.Akagi::new, MobCategory.CREATURE,
                    b -> b.sized(0.7F, 1.85F).eyeHeight(1.6F).clientTrackingRange(10));
    public static final DeferredHolder<EntityType<?>, EntityType<Ships.Kaga>> CARRIER_KAGA =
            ENTITIES.registerEntityType("carrier_kaga", Ships.Kaga::new, MobCategory.CREATURE,
                    b -> b.sized(0.7F, 1.85F).eyeHeight(1.6F).clientTrackingRange(10));

    public static final DeferredHolder<EntityType<?>, EntityType<Ships.SubmarineKa>> SUBMARINE_KA =
            ENTITIES.registerEntityType("submarine_ka", Ships.SubmarineKa::new, MobCategory.MONSTER,
                    b -> b.sized(0.6F, 1.8F).eyeHeight(1.55F).clientTrackingRange(10));
    public static final DeferredHolder<EntityType<?>, EntityType<Ships.Ro500>> SUBMARINE_RO500 =
            ENTITIES.registerEntityType("submarine_ro500", Ships.Ro500::new, MobCategory.CREATURE,
                    b -> b.sized(0.6F, 1.3F).eyeHeight(1.1F).clientTrackingRange(10));

    // ---- Aircraft ----
    public static final DeferredHolder<EntityType<?>, EntityType<Aircraft>> AIRCRAFT_ABYSS =
            ENTITIES.registerEntityType("aircraft_abyss", Aircraft::fighter, MobCategory.MISC,
                    b -> b.sized(0.6F, 0.4F).clientTrackingRange(8).updateInterval(1).noSave());
    public static final DeferredHolder<EntityType<?>, EntityType<Aircraft>> AIRCRAFT_TAKOYAKI =
            ENTITIES.registerEntityType("aircraft_takoyaki", Aircraft::bomber, MobCategory.MISC,
                    b -> b.sized(0.6F, 0.6F).clientTrackingRange(8).updateInterval(1).noSave());
    public static final DeferredHolder<EntityType<?>, EntityType<Aircraft>> AIRCRAFT_ZERO =
            ENTITIES.registerEntityType("aircraft_zero", Aircraft::fighter, MobCategory.MISC,
                    b -> b.sized(0.7F, 0.4F).clientTrackingRange(8).updateInterval(1).noSave());
    public static final DeferredHolder<EntityType<?>, EntityType<Aircraft>> AIRCRAFT_T =
            ENTITIES.registerEntityType("aircraft_t", Aircraft::bomber, MobCategory.MISC,
                    b -> b.sized(0.7F, 0.4F).clientTrackingRange(8).updateInterval(1).noSave());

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
        event.put(KIRISHIMA.get(), ShipEntity.shipAttributes(70, 10, 0.25).build());
        event.put(CARRIER_WO.get(), ShipEntity.shipAttributes(60, 5, 0.24).build());
        event.put(CARRIER_AKAGI.get(), ShipEntity.shipAttributes(64, 6, 0.25).build());
        event.put(CARRIER_KAGA.get(), ShipEntity.shipAttributes(72, 6, 0.23).build());
        event.put(SUBMARINE_KA.get(), ShipEntity.shipAttributes(26, 4, 0.27).build());
        event.put(SUBMARINE_RO500.get(), ShipEntity.shipAttributes(28, 4, 0.3).build());
        event.put(AIRCRAFT_ABYSS.get(), Aircraft.attributes(8).build());
        event.put(AIRCRAFT_TAKOYAKI.get(), Aircraft.attributes(12).build());
        event.put(AIRCRAFT_ZERO.get(), Aircraft.attributes(8).build());
        event.put(AIRCRAFT_T.get(), Aircraft.attributes(12).build());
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
        event.register(SUBMARINE_KA.get(), SpawnPlacementTypes.NO_RESTRICTIONS, Heightmap.Types.MOTION_BLOCKING,
                ShipEntity::checkSeaSpawn, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(CARRIER_WO.get(), SpawnPlacementTypes.NO_RESTRICTIONS, Heightmap.Types.MOTION_BLOCKING,
                ShipEntity::checkSeaSpawn, RegisterSpawnPlacementsEvent.Operation.REPLACE);
    }

    private ModEntities() {}
}
