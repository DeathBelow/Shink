package com.deathbelow.shincolle.client;

import com.deathbelow.shincolle.ShinColle;
import com.deathbelow.shincolle.client.model.AkatsukiModel;
import com.deathbelow.shincolle.client.model.AkatsukiModelLayer;
import com.deathbelow.shincolle.client.renderer.AkatsukiRenderer;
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
    }

    private static void registerLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(AkatsukiModel.LAYER, AkatsukiModelLayer::create);
    }

    private static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.AKATSUKI.get(), AkatsukiRenderer::new);
    }
}
