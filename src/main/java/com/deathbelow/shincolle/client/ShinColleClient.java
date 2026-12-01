package com.deathbelow.shincolle.client;

import com.deathbelow.shincolle.ShinColle;
import com.deathbelow.shincolle.client.model.AkatsukiModelLayer;
import com.deathbelow.shincolle.client.model.DestroyerIModel;
import com.deathbelow.shincolle.client.model.DestroyerIModelLayer;
import com.deathbelow.shincolle.client.model.AkatsukiModel;
import com.deathbelow.shincolle.client.model.KongouModel;
import com.deathbelow.shincolle.client.model.KongouModelLayer;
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
    }

    private static void registerLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(ModModelLayers.AKATSUKI, AkatsukiModelLayer::create);
        event.registerLayerDefinition(ModModelLayers.KONGOU, KongouModelLayer::create);
        event.registerLayerDefinition(ModModelLayers.DESTROYER_I, DestroyerIModelLayer::create);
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
        event.registerEntityRenderer(ModEntities.HEAVY_SHELL.get(), net.minecraft.client.renderer.entity.ThrownItemRenderer::new);
    }
}
