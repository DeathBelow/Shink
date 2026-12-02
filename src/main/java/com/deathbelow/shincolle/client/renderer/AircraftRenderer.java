package com.deathbelow.shincolle.client.renderer;

import com.deathbelow.shincolle.ShinColle;
import com.deathbelow.shincolle.client.model.AircraftModel;
import com.deathbelow.shincolle.entity.Aircraft;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;

/** Carrier aircraft: model + texture. */
public class AircraftRenderer extends MobRenderer<Aircraft, LivingEntityRenderState, AircraftModel> {
    private final Identifier texture;

    public AircraftRenderer(EntityRendererProvider.Context context, AircraftModel model, String textureName) {
        super(context, model, 0.2F);
        this.texture = Identifier.fromNamespaceAndPath(ShinColle.MOD_ID, "textures/entity/" + textureName + ".png");
    }

    @Override
    public LivingEntityRenderState createRenderState() {
        return new LivingEntityRenderState();
    }

    @Override
    public Identifier getTextureLocation(LivingEntityRenderState state) {
        return texture;
    }
}
