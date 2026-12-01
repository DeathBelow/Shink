package com.deathbelow.shincolle.client;

import com.deathbelow.shincolle.ShinColle;
import com.deathbelow.shincolle.client.model.AkatsukiModelLayer;
import com.deathbelow.shincolle.client.model.DestroyerIModel;
import com.deathbelow.shincolle.client.model.DestroyerIModelLayer;
import com.deathbelow.shincolle.client.model.HumanoidShipModel;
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
    }

    private static void registerLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(ModModelLayers.AKATSUKI, AkatsukiModelLayer::create);
        event.registerLayerDefinition(ModModelLayers.KONGOU, KongouModelLayer::create);
        event.registerLayerDefinition(ModModelLayers.DESTROYER_I, DestroyerIModelLayer::create);
    }

    private static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(ModMenus.SHIP.get(), ShipScreen::new);
        event.register(ModMenus.SHIPYARD.get(), ShipyardScreen::new);
    }

    private static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        // Scale/offset values are the original mod's defaults for each model.
        event.registerEntityRenderer(ModEntities.AKATSUKI.get(), ctx -> new ShipRenderer<>(ctx,
                new HumanoidShipModel(ctx.bakeLayer(ModModelLayers.AKATSUKI), 0.4F, 2.28F),
                "akatsuki", 0.4F));
        // Kongou: alternate ahoge (ahoke00) is off by default, like the original.
        event.registerEntityRenderer(ModEntities.KONGOU.get(), ctx -> new ShipRenderer<>(ctx,
                new HumanoidShipModel(ctx.bakeLayer(ModModelLayers.KONGOU), 0.45F, 1.79F, "ahoke00"),
                "kongou", 0.5F));
        event.registerEntityRenderer(ModEntities.DESTROYER_I.get(), ctx -> new ShipRenderer<>(ctx,
                new DestroyerIModel(ctx.bakeLayer(ModModelLayers.DESTROYER_I)),
                "destroyer_i", 0.7F));
    }
}
