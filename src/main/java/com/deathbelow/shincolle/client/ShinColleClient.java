package com.deathbelow.shincolle.client;

import com.deathbelow.shincolle.ShinColle;
import com.deathbelow.shincolle.client.model.AkatsukiModelLayer;
import com.deathbelow.shincolle.client.model.DestroyerIModel;
import com.deathbelow.shincolle.client.model.DestroyerIModelLayer;
import com.deathbelow.shincolle.client.model.AkatsukiModel;
import com.deathbelow.shincolle.client.model.KongouModel;
import com.deathbelow.shincolle.client.model.KongouModelLayer;
import com.deathbelow.shincolle.client.model.Dd6Model;
import com.deathbelow.shincolle.client.model.DestroyerRoModel;
import com.deathbelow.shincolle.client.model.DestroyerHaModel;
import com.deathbelow.shincolle.client.model.DestroyerNiModel;
import com.deathbelow.shincolle.client.renderer.ShipRenderer;
import com.deathbelow.shincolle.client.screen.ShipScreen;
import com.deathbelow.shincolle.client.screen.ShipyardScreen;
import com.deathbelow.shincolle.menu.ModMenus;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import com.deathbelow.shincolle.entity.ModEntities;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Client-only setup: models and renderers. */
@Mod(value = ShinColle.MOD_ID, dist = Dist.CLIENT)
public final class ShinColleClient {

    public ShinColleClient(IEventBus modBus) {
        modBus.addListener(ShinColleClient::registerLayers);
        modBus.addListener(ShinColleClient::registerRenderers);
        modBus.addListener(ShinColleClient::registerScreens);
        modBus.addListener(ShinColleClient::registerParticles);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(EquipTooltip::onTooltip);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(FleetMarkers::onClientTick);
    }

    private static void registerLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(ModModelLayers.AKATSUKI, AkatsukiModelLayer::create);
        event.registerLayerDefinition(ModModelLayers.KONGOU, KongouModelLayer::create);
        event.registerLayerDefinition(ModModelLayers.DESTROYER_I, DestroyerIModelLayer::create);
        event.registerLayerDefinition(ModModelLayers.HIBIKI, com.deathbelow.shincolle.client.model.HibikiModelLayer::create);
        event.registerLayerDefinition(ModModelLayers.IKAZUCHI, com.deathbelow.shincolle.client.model.IkazuchiModelLayer::create);
        event.registerLayerDefinition(ModModelLayers.INAZUMA, com.deathbelow.shincolle.client.model.InazumaModelLayer::create);
        event.registerLayerDefinition(ModModelLayers.DESTROYER_RO, com.deathbelow.shincolle.client.model.DestroyerRoModelLayer::create);
        event.registerLayerDefinition(ModModelLayers.DESTROYER_HA, com.deathbelow.shincolle.client.model.DestroyerHaModelLayer::create);
        event.registerLayerDefinition(ModModelLayers.DESTROYER_NI, com.deathbelow.shincolle.client.model.DestroyerNiModelLayer::create);
        event.registerLayerDefinition(ModModelLayers.ABYSS_MISSILE, com.deathbelow.shincolle.client.model.MissileModel::create);
        event.registerLayerDefinition(ModModelLayers.KIRISHIMA, com.deathbelow.shincolle.client.model.KirishimaModelLayer::create);
        event.registerLayerDefinition(ModModelLayers.CARRIER_WO, com.deathbelow.shincolle.client.model.WoModelLayer::create);
        event.registerLayerDefinition(ModModelLayers.CARRIER_AKAGI, com.deathbelow.shincolle.client.model.AkagiModelLayer::create);
        event.registerLayerDefinition(ModModelLayers.CARRIER_KAGA, com.deathbelow.shincolle.client.model.KagaModelLayer::create);
        event.registerLayerDefinition(ModModelLayers.SUBMARINE_KA, com.deathbelow.shincolle.client.model.SubKaModelLayer::create);
        event.registerLayerDefinition(ModModelLayers.SUBMARINE_RO500, com.deathbelow.shincolle.client.model.SubRo500ModelLayer::create);
        event.registerLayerDefinition(ModModelLayers.AIRCRAFT_ABYSS, com.deathbelow.shincolle.client.model.AbyssPlaneModelLayer::create);
        event.registerLayerDefinition(ModModelLayers.AIRCRAFT_TAKOYAKI, com.deathbelow.shincolle.client.model.TakoyakiModelLayer::create);
        event.registerLayerDefinition(ModModelLayers.AIRCRAFT_ZERO, com.deathbelow.shincolle.client.model.AirplaneZeroModelLayer::create);
        event.registerLayerDefinition(ModModelLayers.AIRCRAFT_T, com.deathbelow.shincolle.client.model.AirplaneTModelLayer::create);
    }

    private static void registerParticles(net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent event) {
        P(event, com.deathbelow.shincolle.ModParticles.HEART.get(), 8);
        P(event, com.deathbelow.shincolle.ModParticles.SWEAT.get(), 8);
        P(event, com.deathbelow.shincolle.ModParticles.QUESTION.get(), 8);
        P(event, com.deathbelow.shincolle.ModParticles.EXCLAIM.get(), 8);
        P(event, com.deathbelow.shincolle.ModParticles.DOTS.get(), 8);
        P(event, com.deathbelow.shincolle.ModParticles.ANGER.get(), 8);
        P(event, com.deathbelow.shincolle.ModParticles.NOTE.get(), 16);
        P(event, com.deathbelow.shincolle.ModParticles.CRY.get(), 8);
    }

    private static void P(net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent event,
                          net.minecraft.core.particles.SimpleParticleType type, int frames) {
        event.registerSpriteSet(type, sprites -> new EmotionParticle.Provider(sprites, frames));
    }

    private static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(ModMenus.SHIP.get(), ShipScreen::new);
        event.register(ModMenus.OPS_TABLE.get(), com.deathbelow.shincolle.client.screen.OpsTableScreen::new);
        event.register(ModMenus.SHIPYARD.get(), ShipyardScreen::new);
        event.register(ModMenus.LARGE_SHIPYARD.get(), com.deathbelow.shincolle.client.screen.LargeShipyardScreen::new);
    }

    private static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        // Scale/offset values are the original mod's defaults for each model.
        event.registerEntityRenderer(ModEntities.AKATSUKI.get(), ctx -> new ShipRenderer<>(ctx,
                new AkatsukiModel(ctx.bakeLayer(ModModelLayers.AKATSUKI)),
                "akatsuki", 0.4F));
        event.registerEntityRenderer(ModEntities.KONGOU.get(), ctx -> new ShipRenderer<>(ctx,
                new KongouModel(ctx.bakeLayer(ModModelLayers.KONGOU)),
                "kongou", 0.5F));
        event.registerEntityRenderer(ModEntities.DESTROYER_I.get(), ctx -> new ShipRenderer<>(ctx,
                new DestroyerIModel(ctx.bakeLayer(ModModelLayers.DESTROYER_I)),
                "destroyer_i", 0.7F));
        event.registerEntityRenderer(ModEntities.HIBIKI.get(), ctx -> new ShipRenderer<>(ctx,
                new Dd6Model(ctx.bakeLayer(ModModelLayers.HIBIKI), Dd6Model.Sit.KNEELING, 1.4F, 1.37F, "hat_base2"), "hibiki", 0.4F));
        event.registerEntityRenderer(ModEntities.IKAZUCHI.get(), ctx -> new ShipRenderer<>(ctx,
                new Dd6Model(ctx.bakeLayer(ModModelLayers.IKAZUCHI), Dd6Model.Sit.SPLAYED, 1.55F, 1.24F), "ikazuchi", 0.4F));
        event.registerEntityRenderer(ModEntities.INAZUMA.get(), ctx -> new ShipRenderer<>(ctx,
                new Dd6Model(ctx.bakeLayer(ModModelLayers.INAZUMA), Dd6Model.Sit.KNEELING, 1.55F, 1.24F), "inazuma", 0.4F));
        event.registerEntityRenderer(ModEntities.DESTROYER_RO.get(), ctx -> new ShipRenderer<>(ctx,
                new DestroyerRoModel(ctx.bakeLayer(ModModelLayers.DESTROYER_RO)), "destroyer_ro", 0.7F));
        event.registerEntityRenderer(ModEntities.DESTROYER_HA.get(), ctx -> new ShipRenderer<>(ctx,
                new DestroyerHaModel(ctx.bakeLayer(ModModelLayers.DESTROYER_HA)), "destroyer_ha", 0.7F));
        event.registerEntityRenderer(ModEntities.DESTROYER_NI.get(), ctx -> new ShipRenderer<>(ctx,
                new DestroyerNiModel(ctx.bakeLayer(ModModelLayers.DESTROYER_NI)), "destroyer_ni", 0.6F));
        event.registerEntityRenderer(ModEntities.KIRISHIMA.get(), ctx -> new ShipRenderer<>(ctx,
                new com.deathbelow.shincolle.client.model.HumanoidShipModel(ctx.bakeLayer(ModModelLayers.KIRISHIMA), 0.45F, 1.79F).poses(com.deathbelow.shincolle.client.model.Poses::sitKirishima, com.deathbelow.shincolle.client.model.Poses.SITKIRISHIMA_OFFSET, com.deathbelow.shincolle.client.model.Poses::deadKirishima, com.deathbelow.shincolle.client.model.Poses.DEADKIRISHIMA_OFFSET), "kirishima", 0.5F));
        event.registerEntityRenderer(ModEntities.CARRIER_WO.get(), ctx -> new ShipRenderer<>(ctx,
                new com.deathbelow.shincolle.client.model.WoModel(ctx.bakeLayer(ModModelLayers.CARRIER_WO)), "carrier_wo", 0.5F));
        event.registerEntityRenderer(ModEntities.CARRIER_AKAGI.get(), ctx -> new ShipRenderer<>(ctx,
                new com.deathbelow.shincolle.client.model.CarrierModel(ctx.bakeLayer(ModModelLayers.CARRIER_AKAGI)).poses(com.deathbelow.shincolle.client.model.Poses::sitAkagi, com.deathbelow.shincolle.client.model.Poses.SITAKAGI_OFFSET, com.deathbelow.shincolle.client.model.Poses::deadAkagi, com.deathbelow.shincolle.client.model.Poses.DEADAKAGI_OFFSET), "carrier_akagi", 0.5F));
        event.registerEntityRenderer(ModEntities.CARRIER_KAGA.get(), ctx -> new ShipRenderer<>(ctx,
                new com.deathbelow.shincolle.client.model.CarrierModel(ctx.bakeLayer(ModModelLayers.CARRIER_KAGA)).poses(com.deathbelow.shincolle.client.model.Poses::sitKaga, com.deathbelow.shincolle.client.model.Poses.SITKAGA_OFFSET, com.deathbelow.shincolle.client.model.Poses::deadKaga, com.deathbelow.shincolle.client.model.Poses.DEADKAGA_OFFSET), "carrier_kaga", 0.5F));
        event.registerEntityRenderer(ModEntities.SUBMARINE_KA.get(), ctx -> new ShipRenderer<>(ctx,
                new com.deathbelow.shincolle.client.model.SubmarineModel(ctx.bakeLayer(ModModelLayers.SUBMARINE_KA), 0.47F, 1.78F, 0.5F,
                        "body_main1", "butt1", "boob_l", "boob_r").poses(com.deathbelow.shincolle.client.model.Poses::sitKa, com.deathbelow.shincolle.client.model.Poses.SITKA_OFFSET, com.deathbelow.shincolle.client.model.Poses::deadKa, com.deathbelow.shincolle.client.model.Poses.DEADKA_OFFSET), "submarine_ka", 0.4F));
        event.registerEntityRenderer(ModEntities.SUBMARINE_RO500.get(), ctx -> new ShipRenderer<>(ctx,
                new com.deathbelow.shincolle.client.model.SubmarineModel(ctx.bakeLayer(ModModelLayers.SUBMARINE_RO500), 0.36F, 2.86F, 0.52F, "flower_base").poses(com.deathbelow.shincolle.client.model.Poses::sitRo, com.deathbelow.shincolle.client.model.Poses.SITRO_OFFSET, com.deathbelow.shincolle.client.model.Poses::deadRo, com.deathbelow.shincolle.client.model.Poses.DEADRO_OFFSET),
                "submarine_ro500", 0.4F));
        event.registerEntityRenderer(ModEntities.AIRCRAFT_ABYSS.get(), ctx -> new com.deathbelow.shincolle.client.renderer.AircraftRenderer(ctx,
                new com.deathbelow.shincolle.client.model.AircraftModel(ctx.bakeLayer(ModModelLayers.AIRCRAFT_ABYSS), 0.5F, 2.5F), "aircraft_abyss"));
        event.registerEntityRenderer(ModEntities.AIRCRAFT_TAKOYAKI.get(), ctx -> new com.deathbelow.shincolle.client.renderer.AircraftRenderer(ctx,
                new com.deathbelow.shincolle.client.model.AircraftModel(ctx.bakeLayer(ModModelLayers.AIRCRAFT_TAKOYAKI), 0.45F, 2.7F), "aircraft_takoyaki"));
        event.registerEntityRenderer(ModEntities.AIRCRAFT_ZERO.get(), ctx -> new com.deathbelow.shincolle.client.renderer.AircraftRenderer(ctx,
                new com.deathbelow.shincolle.client.model.AircraftModel(ctx.bakeLayer(ModModelLayers.AIRCRAFT_ZERO), 0.4F, 3.22F), "aircraft_zero"));
        event.registerEntityRenderer(ModEntities.AIRCRAFT_T.get(), ctx -> new com.deathbelow.shincolle.client.renderer.AircraftRenderer(ctx,
                new com.deathbelow.shincolle.client.model.AircraftModel(ctx.bakeLayer(ModModelLayers.AIRCRAFT_T), 0.4F, 3.22F), "aircraft_t"));
        event.registerEntityRenderer(ModEntities.HEAVY_SHELL.get(), com.deathbelow.shincolle.client.renderer.HeavyShellRenderer::new);
        event.registerEntityRenderer(ModEntities.LIGHT_SHELL.get(), net.minecraft.client.renderer.entity.NoopRenderer::new);
        registerTextRenderer(event);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void registerTextRenderer(net.neoforged.neoforge.client.event.EntityRenderersEvent.RegisterRenderers event) {
        // Combat text is a text display that rises and fades; it reuses the vanilla text display renderer.
        event.registerEntityRenderer(ModEntities.COMBAT_TEXT.get(),
                (net.minecraft.client.renderer.entity.EntityRendererProvider) ctx -> new net.minecraft.client.renderer.entity.DisplayRenderer.TextDisplayRenderer(ctx) {});
    }
}
