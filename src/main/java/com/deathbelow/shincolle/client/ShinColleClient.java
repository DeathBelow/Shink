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
    }

    private static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(ModMenus.SHIP.get(), ShipScreen::new);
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
        event.registerEntityRenderer(ModEntities.HEAVY_SHELL.get(), net.minecraft.client.renderer.entity.ThrownItemRenderer::new);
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
