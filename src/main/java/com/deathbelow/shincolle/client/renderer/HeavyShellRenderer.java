package com.deathbelow.shincolle.client.renderer;

import com.deathbelow.shincolle.ShinColle;
import com.deathbelow.shincolle.client.ModModelLayers;
import com.deathbelow.shincolle.client.model.MissileModel;
import com.deathbelow.shincolle.entity.HeavyShell;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;

/** Heavy shells, bombs and torpedoes drawn with the original abyss missile model, nose along the flight path. */
public class HeavyShellRenderer extends EntityRenderer<HeavyShell, HeavyShellRenderer.State> {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(ShinColle.MOD_ID, "textures/entity/abyss_missile.png");
    private final MissileModel model;

    public static class State extends EntityRenderState {
        public float yaw, pitch, scale = 1F;
    }

    public HeavyShellRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.model = new MissileModel(context.bakeLayer(ModModelLayers.ABYSS_MISSILE));
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(HeavyShell shell, State state, float partialTick) {
        super.extractRenderState(shell, state, partialTick);
        Vec3 d = shell.flightDirection();
        state.yaw = (float) Math.atan2(d.x, d.z);
        state.pitch = (float) Math.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z));
        state.scale = shell.isBomblet() ? 0.6F : 1F;
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        pose.pushPose();
        pose.translate(0F, 0.15F, 0F);
        pose.rotateDegrees(Axis.YP, (float) Math.toDegrees(state.yaw));
        pose.rotateDegrees(Axis.XP, (float) -Math.toDegrees(state.pitch));
        pose.rotateDegrees(Axis.YP, 180F); // the model's nose is at -Z
        pose.scale(state.scale, state.scale, state.scale);
        collector.submitModel(model, state, pose, TEXTURE, state.lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
        pose.popPose();
        super.submit(state, pose, collector, camera);
    }
}
