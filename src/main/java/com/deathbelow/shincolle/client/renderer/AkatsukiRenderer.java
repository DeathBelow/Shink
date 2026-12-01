package com.deathbelow.shincolle.client.renderer;

import com.deathbelow.shincolle.ShinColle;
import com.deathbelow.shincolle.client.model.AkatsukiModel;
import com.deathbelow.shincolle.entity.AkatsukiEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;

public class AkatsukiRenderer extends MobRenderer<AkatsukiEntity, LivingEntityRenderState, AkatsukiModel> {
    private static final Identifier TEXTURE =
            Identifier.fromNamespaceAndPath(ShinColle.MOD_ID, "textures/entity/akatsuki.png");

    public AkatsukiRenderer(EntityRendererProvider.Context context) {
        super(context, new AkatsukiModel(context.bakeLayer(AkatsukiModel.LAYER)), 0.4F);
    }

    @Override
    public LivingEntityRenderState createRenderState() {
        return new LivingEntityRenderState();
    }

    @Override
    public Identifier getTextureLocation(LivingEntityRenderState state) {
        return TEXTURE;
    }
}
