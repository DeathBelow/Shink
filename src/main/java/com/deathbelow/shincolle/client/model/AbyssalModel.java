package com.deathbelow.shincolle.client.model;

import com.deathbelow.shincolle.client.renderer.ShipRenderState;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/**
 * Shared base for the small abyssal destroyers (Ro, Ha, Ni): a back/neck/head chain with a glow copy,
 * swappable faces, and the "Kisaragi" accessory hidden. Each pose places the model with its lowest point
 * on the ground (heights from tools/lowest_point.py).
 */
public abstract class AbyssalModel extends ShipModel {
    protected final ModelPart back, neck, head, glowBack, glowNeck, glowHead;
    private final ModelPart[][] faces;
    private final float scale;

    /** @param faceSets parts for face 0, 1 and 2 (each set may have one or two parts) */
    protected AbyssalModel(ModelPart root, float scale, String[][] faceSets) {
        super(root);
        this.scale = scale;
        back = part("back");
        neck = part("neck_back");
        head = part("head");
        glowBack = part("glow_back");
        glowNeck = part("glow_neck_back");
        glowHead = part("glow_head");
        faces = new ModelPart[faceSets.length][];
        for (int i = 0; i < faceSets.length; i++) {
            faces[i] = new ModelPart[faceSets[i].length];
            for (int j = 0; j < faceSets[i].length; j++) {
                faces[i][j] = part(faceSets[i][j]);
            }
        }
        hide("k00", "k01", "k02", "k03");
    }

    protected void setFace(int face) {
        for (int i = 0; i < faces.length; i++) {
            for (ModelPart p : faces[i]) {
                p.visible = i == face;
            }
        }
    }

    /** Pose for walking/idle; returns root Y (pixels) that puts this pose on the ground. */
    protected abstract float normalPose(ShipRenderState state, float wave);

    protected abstract float sitPose(ShipRenderState state, float wave);

    protected abstract float stopPose(ShipRenderState state, float wave);

    @Override
    public void setupAnim(ShipRenderState state) {
        super.setupAnim(state);
        root.xScale = root.yScale = root.zScale = scale;
        float wave = Mth.cos(state.ageInTicks * 0.125F);
        setFace(0);
        float y;
        if (state.noFuel) {
            setFace(2);
            y = stopPose(state, wave);
        } else {
            y = state.sitting ? sitPose(state, wave) : normalPose(state, wave);
        }
        root.y = y;
        copyRotation(back, glowBack);
        copyRotation(neck, glowNeck);
        copyRotation(head, glowHead);
    }

    /** Original head tracking: 0.005 rad per degree of yaw/pitch. */
    protected void watch(ShipRenderState state) {
        neck.xRot = state.xRot * 0.005F;
        neck.yRot = state.yRot * 0.005F;
        head.xRot = state.xRot * 0.005F;
        head.yRot = state.yRot * 0.005F;
    }
}
