package com.deathbelow.shincolle.client.renderer;

import com.deathbelow.shincolle.ShinColle;
import com.deathbelow.shincolle.client.model.ShipModel;
import com.deathbelow.shincolle.entity.ShipEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;

/** One renderer class for every ship: just a model and a texture. */
public class ShipRenderer<T extends ShipEntity> extends MobRenderer<T, ShipRenderState, ShipModel> {
    private final Identifier texture;

    public ShipRenderer(EntityRendererProvider.Context context, ShipModel model, String textureName, float shadow) {
        super(context, model, shadow);
        this.texture = Identifier.fromNamespaceAndPath(ShinColle.MOD_ID, "textures/entity/" + textureName + ".png");
    }

    @Override
    public ShipRenderState createRenderState() {
        return new ShipRenderState();
    }

    @Override
    public void extractRenderState(T entity, ShipRenderState state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.sitting = entity.isInSittingPose();
        state.noFuel = !entity.hasFuel();
        state.submerged = entity.isSubmerged() && !entity.isInSittingPose() && entity.hasFuel();
        state.onWater = ShipEntity.onWater(entity);
        if (entity.isCamouflaged()) {
            // Submarine camouflage: drawn as a faint ghost (the vanilla see-invisible look) for everyone.
            state.isInvisible = true;
            state.isInvisibleToPlayer = false;
        }
        state.poseSeed = Math.floorMod(entity.getUUID().hashCode(), 512);
    }

    @Override
    public Identifier getTextureLocation(ShipRenderState state) {
        return texture;
    }
}
